package ir.amirab.downloader.skstream

import ir.amirab.downloader.connection.Connection
import ir.amirab.downloader.connection.HttpDownloaderClient
import ir.amirab.downloader.connection.response.HttpResponseInfo
import ir.amirab.downloader.destination.ABDMFileHandle
import ir.amirab.downloader.destination.DestWriter
import ir.amirab.downloader.destination.DownloadDestination
import ir.amirab.downloader.downloaditem.http.HttpDownloadCredentials
import ir.amirab.downloader.part.DownloadPart
import ir.amirab.downloader.part.MediaSegment
import ir.amirab.downloader.part.PartDownloader
import ir.amirab.downloader.utils.speedlimiter.SpeedLimiter
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import okhttp3.internal.closeQuietly
import okio.FileSystem
import okio.Path.Companion.toOkioPath
import java.io.File
import kotlin.coroutines.cancellation.CancellationException

/** The id of a part: the track in the millions, the segment below. */
object SkPartId {
    const val TRACK_SPAN = 1_000_000L
    fun of(track: Int, segment: Int) = track * TRACK_SPAN + segment
    fun track(id: Long) = (id / TRACK_SPAN).toInt()

    private const val RANGE = "#skrange="

    fun link(segment: SkSegment): String {
        if (segment.rangeStart == null && segment.rangeEnd == null) return segment.url
        return segment.url.substringBefore('#') + RANGE + (segment.rangeStart ?: 0) + "-" + (segment.rangeEnd?.toString() ?: "")
    }

    fun url(link: String) = link.substringBefore(RANGE)
    fun range(link: String): Pair<Long?, Long?> {
        val r = link.substringAfter(RANGE, "").takeIf { it.isNotEmpty() } ?: return null to null
        return r.substringBefore('-').toLongOrNull() to r.substringAfter('-', "").toLongOrNull()
    }
}

class SkStreamPartDownloader(
    part: MediaSegment,
    getDestWriter: () -> DestWriter,
    private val credentialsFor: (String) -> HttpDownloadCredentials,
    private val client: HttpDownloaderClient,
    private val speedLimiters: List<SpeedLimiter>,
) : PartDownloader<MediaSegment>(part = part, getDestWriter = getDestWriter) {
    override fun howMuchCanRead(maxAllowed: Long): Long = maxAllowed

    override suspend fun connectAndVerify(): Connection<HttpResponseInfo> {
        val (start, end) = SkPartId.range(part.link)
        val connect = client.connect(credentialsFor(SkPartId.url(part.link)), start, end)
        if (stop || !currentCoroutineContext().isActive) {
            connect.close()
            throw CancellationException()
        }
        if (!connect.responseInfo.isSuccessFul) {
            connect.close()
            throw CancellationException()
        }
        part.length = connect.responseInfo.contentLength
        return connect.copy(source = speedLimiters.fold(connect.source) { acc, thr -> thr.source(acc) })
    }

    override fun onCanceled(e: Throwable) {
        if (!part.isCompleted) part.resetCurrent()
        super.onCanceled(e)
    }

    override fun onFinish() {
        part.isCompleted = true
        super.onFinish()
    }
}

/**
 * Keeps every segment in a file of its own; when all are there, the muxer joins the tracks into
 * one Matroska file.
 */
class SkStreamDestination(
    val tempDirectory: File,
    val getAllParts: () -> List<DownloadPart>,
    val getTracks: () -> List<SkStreamTrack>,
    val getTitle: () -> String?,
    outputFile: File,
) : DownloadDestination(outputFile) {
    fun fileOf(part: DownloadPart): File = tempDirectory.resolve(part.getID().toString())

    override fun getWriterFor(part: DownloadPart): DestWriter {
        tempDirectory.mkdirs()
        val file = fileOf(part)
        val writer = FileSystem.SYSTEM.openReadWrite(file.toOkioPath(), mustCreate = false, mustExist = false)
            .let(::ABDMFileHandle)
        writer.resize(0)
        val destWriter = DestWriter(id = part.getID(), file = file, seekPos = 0, writer = writer)
        synchronized(this) { fileParts.add(destWriter) }
        return destWriter
    }

    override fun onPartCancelled(part: DownloadPart) {
        super.onPartCancelled(part)
        synchronized(this) {
            fileParts.find { it.id == part.getID() }?.writer?.closeQuietly()
        }
    }

    override fun canGetFileWriter() = true
    override suspend fun prepareFile(onProgressUpdate: (Int?) -> Unit) {}
    override suspend fun isDownloadedPartsIsValid() = tempDirectory.exists()
    fun isDownloadPartValid(part: DownloadPart) = fileOf(part).exists()

    override fun cleanUpJunkFiles() {
        runCatching { FileSystem.SYSTEM.deleteRecursively(tempDirectory.toOkioPath()) }
    }

    override fun onAllPartsCompleted(onProgressUpdate: (Int?) -> Unit) {
        prepareDestinationFolder(outputFile)
        val tracks = getTracks()
        val byTrack = getAllParts().sortedBy { it.getID() }.groupBy { SkPartId.track(it.getID()) }
        val inputs = byTrack.mapNotNull { (index, parts) ->
            val track = tracks.getOrNull(index) ?: return@mapNotNull null
            SkMuxInput(track, parts.map { fileOf(it) })
        }
        val partial = File(outputFile.parentFile, outputFile.name + ".part")
        SkStreamMuxer.mux(
            inputs = inputs,
            workDirectory = tempDirectory,
            output = partial,
            title = getTitle(),
            onProgress = { onProgressUpdate(it) },
        )
        if (outputFile.exists()) outputFile.delete()
        if (!partial.renameTo(outputFile)) {
            partial.copyTo(outputFile, overwrite = true)
            partial.delete()
        }
        super.onAllPartsCompleted(onProgressUpdate)
    }

    override fun flush() {
        synchronized(this) { fileParts.forEach { it.writer.flushOrThrowIfRuined() } }
    }
}

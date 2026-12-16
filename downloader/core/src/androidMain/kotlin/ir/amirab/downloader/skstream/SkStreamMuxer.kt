package ir.amirab.downloader.skstream

import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.util.Locale

/** One chosen track and its downloaded pieces, in order. */
class SkMuxInput(val track: SkStreamTrack, val files: List<File>)

/**
 * 白い熊: joins the downloaded tracks into one Matroska file — the video, every chosen audio
 * (with its language) and every chosen subtitle (as text). Android's MediaExtractor reads the
 * media; [SkMkvWriter] writes the file. Nothing is re-encoded.
 */
object SkStreamMuxer {
    private class Source(
        val extractor: MediaExtractor,
        val mkvTrack: Int,
        val isVideo: Boolean,
        val convertAnnexB: Boolean,
        var buffer: ByteBuffer,
    ) {
        var nextTimeUs = Long.MIN_VALUE
        var done = false
        var written = 0L
    }

    fun mux(
        inputs: List<SkMuxInput>,
        workDirectory: File,
        output: File,
        title: String?,
        onProgress: (Int) -> Unit,
    ) {
        workDirectory.mkdirs()
        val writer = SkMkvWriter(output)
        val sources = mutableListOf<Source>()
        val subtitles = mutableListOf<Pair<Int, List<SkCue>>>()
        var totalBytes = 0L
        var firstVideo = true
        var firstAudio = true
        try {
            // media tracks
            inputs.filter { it.track.kind != SkTrackKind.SUBTITLE }.forEachIndexed { n, input ->
                val file = joined(input.files, workDirectory.resolve("joined_$n"))
                totalBytes += file.length()
                val probe = MediaExtractor().apply { setDataSource(file.absolutePath) }
                for (i in 0 until probe.trackCount) {
                    val format = probe.getTrackFormat(i)
                    val mime = format.getString(MediaFormat.KEY_MIME) ?: continue
                    val isVideo = mime.startsWith("video/")
                    val isAudio = mime.startsWith("audio/")
                    val wanted = when (input.track.kind) {
                        SkTrackKind.VIDEO -> isVideo || (isAudio && input.track.hasOwnAudio)
                        SkTrackKind.AUDIO -> isAudio
                        else -> false
                    }
                    if (!wanted) continue
                    val ex = MediaExtractor().apply { setDataSource(file.absolutePath); selectTrack(i) }
                    val language = if (input.track.kind == SkTrackKind.AUDIO) input.track.language
                    else format.getStringOrNull(MediaFormat.KEY_LANGUAGE)
                    val entry = SkMkvCodecs.entry(
                        format = format,
                        mime = mime,
                        language = language,
                        name = if (input.track.kind == SkTrackKind.AUDIO) input.track.name else null,
                        isDefault = if (isVideo) firstVideo else firstAudio,
                        firstSample = { peekFirstSample(file, i) },
                    ) ?: continue
                    if (isVideo) firstVideo = false else firstAudio = false
                    val number = writer.addTrack(entry)
                    val size = format.getIntOrNull(MediaFormat.KEY_MAX_INPUT_SIZE)?.coerceAtLeast(1 shl 16) ?: (4 shl 20)
                    sources += Source(ex, number, isVideo, entry.annexBToLengthPrefixed, ByteBuffer.allocate(size))
                }
                probe.release()
            }
            require(sources.isNotEmpty()) { "No playable audio or video was found in the downloaded stream. / ダウンロードしたストリームに再生できる音声も映像もありません。" }

            // subtitle tracks
            inputs.filter { it.track.kind == SkTrackKind.SUBTITLE }.forEach { input ->
                val cues = SkVtt.parse(input.files)
                if (cues.isEmpty()) return@forEach
                val number = writer.addTrack(
                    SkMkvTrackEntry(
                        type = SkMkvTrackEntry.SUBTITLE,
                        codecId = "S_TEXT/UTF8",
                        language = input.track.language,
                        name = input.track.name,
                        isDefault = false,
                    )
                )
                subtitles += number to cues
            }

            writer.begin(title)

            // A source whose first time is unknown is rewound once; still unknown, it is left out —
            // never written at Long.MAX_VALUE (that made a stray block and a garbage Duration).
            sources.forEach { s ->
                var t0 = s.extractor.sampleTime
                if (!sane(t0, Long.MIN_VALUE)) {
                    runCatching { s.extractor.seekTo(0, MediaExtractor.SEEK_TO_PREVIOUS_SYNC) }
                    t0 = s.extractor.sampleTime
                }
                if (sane(t0, Long.MIN_VALUE)) s.nextTimeUs = t0 else s.done = true
            }
            require(sources.any { !it.done }) { "The downloaded stream has no readable timestamps. / ダウンロードしたストリームの時刻を読み取れません。" }
            val baseUs = sources.filter { !it.done }.minOf { it.nextTimeUs }
            // a negative start (priming) moves the media later; the cues follow it
            val cueShiftMs = if (baseUs < 0) -baseUs / 1000 else 0L
            val pendingCues = subtitles.flatMap { (n, cues) -> cues.map { n to it } }.sortedBy { it.second.startMs }.toMutableList()
            var readBytes = 0L
            var lastPercent = -1
            while (true) {
                val next = sources.filter { !it.done }.minByOrNull { it.nextTimeUs }
                val nextMs = next?.let { (it.nextTimeUs - baseUs) / 1000 } ?: Long.MAX_VALUE
                while (pendingCues.isNotEmpty() && pendingCues.first().second.startMs + cueShiftMs <= nextMs) {
                    val (n, cue) = pendingCues.removeAt(0)
                    writer.writeText(n, cue.startMs + cueShiftMs, cue.endMs - cue.startMs, cue.text)
                }
                if (next == null) break
                val ex = next.extractor
                var size: Int
                while (true) {
                    try {
                        size = ex.readSampleData(next.buffer, 0)
                        break
                    } catch (e: IllegalArgumentException) {
                        next.buffer = ByteBuffer.allocate(next.buffer.capacity() * 2)
                    }
                }
                if (size < 0) {
                    next.done = true
                    continue
                }
                val bytes = ByteArray(size)
                next.buffer.position(0)
                next.buffer.get(bytes, 0, size)
                val data = if (next.convertAnnexB) SkNal.toLengthPrefixed(bytes) else bytes
                val key = (ex.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0 || !next.isVideo
                writer.writeMedia(next.mkvTrack, ((next.nextTimeUs - baseUs) / 1000).coerceAtLeast(0), key, next.isVideo, data)
                next.written++
                readBytes += size
                if (!ex.advance()) {
                    next.done = true
                } else {
                    // an unknown time, or a jump of more than an hour (a broken last fragment), ends the track
                    val t = ex.sampleTime
                    if (sane(t, next.nextTimeUs)) next.nextTimeUs = t else next.done = true
                }
                if (totalBytes > 0) {
                    val p = (readBytes * 100 / totalBytes).toInt().coerceIn(0, 99)
                    if (p != lastPercent) {
                        lastPercent = p
                        onProgress(p)
                    }
                }
            }
            // an audio track that came out empty is an error, never a silent file
            val longest = sources.maxOf { it.written }
            sources.filter { !it.isVideo }.firstOrNull { it.written < 2 && longest > 100 }?.let {
                error("The audio track came out empty (${it.written} samples); the file was not saved. / 音声トラックが空になったため、ファイルを保存しませんでした（${it.written} サンプル）。")
            }
            writer.finish()
            onProgress(100)
        } catch (e: Throwable) {
            writer.abort()
            output.delete()
            throw e
        } finally {
            sources.forEach { runCatching { it.extractor.release() } }
        }
    }

    /**
     * A sample time that can be written: known, not Long.MAX_VALUE, and no absurd jump ahead of [lastUs].
     * A little below zero is real: an edit list that skips the encoder's priming frames starts AAC at
     * about −43 ms (Vimeo). Every track is then shifted by the earliest start, so the sync stays.
     */
    private fun sane(t: Long, lastUs: Long): Boolean =
        t != -1L && t > MIN_SANE_US && t < MAX_SANE_US && (lastUs == Long.MIN_VALUE || t - lastUs < MAX_JUMP_US)

    private const val MAX_SANE_US = 7L * 24 * 3600 * 1_000_000 // a week
    private const val MIN_SANE_US = -60L * 1_000_000 // a minute before zero
    private const val MAX_JUMP_US = 3600L * 1_000_000 // an hour

    private fun joined(files: List<File>, target: File): File {
        if (files.size == 1) return files.first()
        target.outputStream().buffered(1 shl 20).use { out ->
            files.forEach { f -> f.inputStream().use { it.copyTo(out, 1 shl 20) } }
        }
        return target
    }

    private fun peekFirstSample(file: File, track: Int): ByteArray? {
        val ex = MediaExtractor()
        return try {
            ex.setDataSource(file.absolutePath)
            ex.selectTrack(track)
            val buf = ByteBuffer.allocate(8 shl 20)
            val n = ex.readSampleData(buf, 0)
            if (n <= 0) null else ByteArray(n).also { buf.get(it, 0, n) }
        } catch (_: Exception) {
            null
        } finally {
            ex.release()
        }
    }
}

internal fun MediaFormat.getStringOrNull(key: String) = if (containsKey(key)) getString(key) else null
internal fun MediaFormat.getIntOrNull(key: String) = if (containsKey(key)) runCatching { getInteger(key) }.getOrNull() else null
internal fun MediaFormat.bytes(key: String): ByteArray? {
    if (!containsKey(key)) return null
    val b = getByteBuffer(key) ?: return null
    val d = b.duplicate()
    d.position(0)
    return ByteArray(d.remaining()).also { d.get(it) }
}

// ----------------------------------------------------------------------------- codecs

class SkMkvTrackEntry(
    val type: Int,
    val codecId: String,
    val codecPrivate: ByteArray? = null,
    val language: String? = null,
    val name: String? = null,
    val isDefault: Boolean = false,
    val width: Int? = null,
    val height: Int? = null,
    val sampleRate: Double? = null,
    val channels: Int? = null,
    val codecDelayNs: Long? = null,
    val seekPreRollNs: Long? = null,
    val annexBToLengthPrefixed: Boolean = false,
) {
    companion object {
        const val VIDEO = 1
        const val AUDIO = 2
        const val SUBTITLE = 0x11
    }
}

object SkMkvCodecs {
    fun entry(
        format: MediaFormat,
        mime: String,
        language: String?,
        name: String?,
        isDefault: Boolean,
        firstSample: () -> ByteArray?,
    ): SkMkvTrackEntry? {
        val width = format.getIntOrNull(MediaFormat.KEY_WIDTH)
        val height = format.getIntOrNull(MediaFormat.KEY_HEIGHT)
        val rate = format.getIntOrNull(MediaFormat.KEY_SAMPLE_RATE)?.toDouble()
        val channels = format.getIntOrNull(MediaFormat.KEY_CHANNEL_COUNT)
        val csd0 = format.bytes("csd-0")
        val csd1 = format.bytes("csd-1")
        val csd2 = format.bytes("csd-2")
        fun video(codec: String, private: ByteArray?, annexB: Boolean = false) = SkMkvTrackEntry(
            SkMkvTrackEntry.VIDEO, codec, private, language, name, isDefault, width, height, annexBToLengthPrefixed = annexB,
        )

        fun audio(codec: String, private: ByteArray? = null, delay: Long? = null, preRoll: Long? = null) = SkMkvTrackEntry(
            SkMkvTrackEntry.AUDIO, codec, private, language, name, isDefault, sampleRate = rate, channels = channels,
            codecDelayNs = delay, seekPreRollNs = preRoll,
        )
        return when (mime) {
            MediaFormat.MIMETYPE_VIDEO_AVC -> {
                var nals = SkNal.split(csd0) + SkNal.split(csd1)
                if (nals.none { (it[0].toInt() and 0x1F) == 7 }) nals = SkNal.split(firstSample())
                video("V_MPEG4/ISO/AVC", SkNal.avcC(nals) ?: return null, annexB = true)
            }

            MediaFormat.MIMETYPE_VIDEO_HEVC -> {
                var nals = SkNal.split(csd0)
                if (nals.none { ((it[0].toInt() shr 1) and 0x3F) == 33 }) nals = SkNal.split(firstSample())
                video("V_MPEGH/ISO/HEVC", SkNal.hvcC(nals) ?: return null, annexB = true)
            }

            MediaFormat.MIMETYPE_VIDEO_VP9 -> video("V_VP9", null)
            MediaFormat.MIMETYPE_VIDEO_VP8 -> video("V_VP8", null)
            MediaFormat.MIMETYPE_VIDEO_AV1 -> video("V_AV1", csd0)
            MediaFormat.MIMETYPE_AUDIO_AAC -> audio("A_AAC", csd0)
            MediaFormat.MIMETYPE_AUDIO_OPUS -> audio(
                "A_OPUS", csd0,
                delay = csd1?.let { ByteBuffer.wrap(it).order(java.nio.ByteOrder.nativeOrder()).long },
                preRoll = csd2?.let { ByteBuffer.wrap(it).order(java.nio.ByteOrder.nativeOrder()).long },
            )

            MediaFormat.MIMETYPE_AUDIO_MPEG -> audio("A_MPEG/L3")
            MediaFormat.MIMETYPE_AUDIO_AC3 -> audio("A_AC3")
            MediaFormat.MIMETYPE_AUDIO_EAC3 -> audio("A_EAC3")
            MediaFormat.MIMETYPE_AUDIO_FLAC -> audio("A_FLAC", csd0)
            MediaFormat.MIMETYPE_AUDIO_VORBIS -> {
                val id = csd0 ?: return null
                val setup = csd1 ?: return null
                val comment = byteArrayOf(3) + "vorbis".toByteArray() + ByteArray(8) + byteArrayOf(1)
                val out = ByteArrayOutputStream()
                out.write(2)
                for (len in listOf(id.size, comment.size)) {
                    var l = len
                    while (l >= 255) { out.write(255); l -= 255 }
                    out.write(l)
                }
                out.write(id); out.write(comment); out.write(setup)
                audio("A_VORBIS", out.toByteArray())
            }

            else -> null
        }
    }
}

/** H.264 / H.265 NAL units: Annex-B ↔ length-prefixed, and the decoder configuration records. */
object SkNal {
    fun split(data: ByteArray?): List<ByteArray> {
        if (data == null || data.size < 4) return emptyList()
        if (!isAnnexB(data)) return emptyList()
        val out = mutableListOf<ByteArray>()
        var i = 0
        var start = -1
        while (i + 2 < data.size) {
            if (data[i].toInt() == 0 && data[i + 1].toInt() == 0 && data[i + 2].toInt() == 1) {
                if (start >= 0) {
                    var end = i
                    while (end > start && data[end - 1].toInt() == 0) end--
                    if (end > start) out += data.copyOfRange(start, end)
                }
                i += 3
                start = i
            } else i++
        }
        if (start in 0 until data.size) out += data.copyOfRange(start, data.size)
        return out
    }

    fun isAnnexB(d: ByteArray) = d.size >= 4 && d[0].toInt() == 0 && d[1].toInt() == 0 &&
        (d[2].toInt() == 1 || (d[2].toInt() == 0 && d[3].toInt() == 1))

    fun toLengthPrefixed(sample: ByteArray): ByteArray {
        if (!isAnnexB(sample)) return sample
        val nals = split(sample)
        val out = ByteArrayOutputStream(sample.size + nals.size * 4)
        for (n in nals) {
            out.write(n.size ushr 24); out.write(n.size ushr 16); out.write(n.size ushr 8); out.write(n.size)
            out.write(n)
        }
        return out.toByteArray()
    }

    fun avcC(nals: List<ByteArray>): ByteArray? {
        val sps = nals.filter { (it[0].toInt() and 0x1F) == 7 }.distinctBy { it.contentHashCode() }
        val pps = nals.filter { (it[0].toInt() and 0x1F) == 8 }.distinctBy { it.contentHashCode() }
        if (sps.isEmpty() || pps.isEmpty() || sps[0].size < 4) return null
        val out = ByteArrayOutputStream()
        out.write(1); out.write(sps[0][1].toInt()); out.write(sps[0][2].toInt()); out.write(sps[0][3].toInt())
        out.write(0xFF)
        out.write(0xE0 or sps.size)
        sps.forEach { out.write(it.size ushr 8); out.write(it.size); out.write(it) }
        out.write(pps.size)
        pps.forEach { out.write(it.size ushr 8); out.write(it.size); out.write(it) }
        return out.toByteArray()
    }

    fun hvcC(nals: List<ByteArray>): ByteArray? {
        fun type(n: ByteArray) = (n[0].toInt() shr 1) and 0x3F
        val vps = nals.filter { type(it) == 32 }
        val sps = nals.filter { type(it) == 33 }
        val pps = nals.filter { type(it) == 34 }
        if (sps.isEmpty() || pps.isEmpty()) return null
        val rbsp = unescape(sps[0].copyOfRange(2, sps[0].size))
        if (rbsp.size < 13) return null
        val out = ByteArrayOutputStream()
        out.write(1)
        out.write(rbsp, 1, 12) // profile space/tier/idc, compatibility flags, constraint flags, level
        out.write(0xF0); out.write(0x00)
        out.write(0xFC); out.write(0xFD); out.write(0xF8); out.write(0xF8)
        out.write(0); out.write(0)
        out.write(0x0F)
        val arrays = listOf(32 to vps, 33 to sps, 34 to pps).filter { it.second.isNotEmpty() }
        out.write(arrays.size)
        for ((t, list) in arrays) {
            out.write(0x80 or t)
            out.write(list.size ushr 8); out.write(list.size)
            list.forEach { out.write(it.size ushr 8); out.write(it.size); out.write(it) }
        }
        return out.toByteArray()
    }

    private fun unescape(d: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(d.size)
        var zeros = 0
        for (b in d) {
            if (zeros >= 2 && b.toInt() == 3) {
                zeros = 0
                continue
            }
            out.write(b.toInt())
            zeros = if (b.toInt() == 0) zeros + 1 else 0
        }
        return out.toByteArray()
    }
}

// ----------------------------------------------------------------------------- subtitles

class SkCue(val startMs: Long, val endMs: Long, val text: String)

/** WebVTT (and SRT) into cues; HLS subtitle segments are put back on one timeline. */
object SkVtt {
    private val TIME = Regex("(?:(\\d+):)?(\\d{1,2}):(\\d{2})[.,](\\d{1,3})")
    private val MAP = Regex("X-TIMESTAMP-MAP=.*?MPEGTS:(\\d+).*?LOCAL:([\\d:.,]+)|X-TIMESTAMP-MAP=.*?LOCAL:([\\d:.,]+).*?MPEGTS:(\\d+)")

    fun parse(files: List<File>): List<SkCue> {
        val perFile = files.mapNotNull { f ->
            val text = runCatching { f.readText(Charsets.UTF_8) }.getOrNull()?.removePrefix("﻿") ?: return@mapNotNull null
            if (!text.contains("-->")) return@mapNotNull null
            val m = MAP.find(text)
            val offset = m?.let {
                val mpegts = (it.groupValues[1].ifEmpty { it.groupValues[4] }).toLong()
                val local = time(it.groupValues[2].ifEmpty { it.groupValues[3] }) ?: 0L
                mpegts / 90 - local
            }
            offset to cues(text)
        }
        val base = perFile.mapNotNull { it.first }.minOrNull() ?: 0L
        return perFile.flatMap { (offset, cues) ->
            val shift = (offset ?: base) - base
            cues.map { SkCue(it.startMs + shift, it.endMs + shift, it.text) }
        }
            .distinctBy { Triple(it.startMs, it.endMs, it.text) }
            .sortedBy { it.startMs }
    }

    private fun cues(text: String): List<SkCue> {
        val out = mutableListOf<SkCue>()
        val blocks = text.replace("\r\n", "\n").replace('\r', '\n').split(Regex("\n{2,}"))
        for (block in blocks) {
            val lines = block.lines()
            val at = lines.indexOfFirst { it.contains("-->") }
            if (at < 0) continue
            val (a, b) = lines[at].split("-->").map { it.trim() }
            val start = time(a) ?: continue
            val end = time(b.substringBefore(' ')) ?: continue
            val body = lines.drop(at + 1).joinToString("\n").let(::clean).trim()
            if (body.isNotEmpty() && end > start) out += SkCue(start, end, body)
        }
        return out
    }

    private fun clean(s: String): String = s
        .replace(Regex("<(?!/?[ibu]>)[^>]*>"), "")
        .replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ").replace("&amp;", "&")

    private fun time(s: String): Long? {
        val m = TIME.find(s) ?: return null
        val (h, mi, se, ms) = m.destructured
        return ((h.toLongOrNull() ?: 0) * 3600 + mi.toLong() * 60 + se.toLong()) * 1000 + ms.padEnd(3, '0').toLong()
    }
}

// ----------------------------------------------------------------------------- Matroska

/** A plain Matroska writer: header, tracks, clusters of blocks, cues; sizes patched at the end. */
class SkMkvWriter(file: File) {
    private val raf = RandomAccessFile(file, "rw").also { it.setLength(0) }
    private val tracks = mutableListOf<SkMkvTrackEntry>()
    private var segmentSizePos = 0L
    private var segmentStart = 0L
    private val seekPositions = mutableMapOf<Long, Long>() // element id → where its SeekPosition is stored
    private var durationPos = 0L
    private var infoPos = 0L
    private var tracksPos = 0L
    private var cluster: ByteArrayOutputStream? = null
    private var clusterTime = 0L
    private var clusterStartsWithKey = false
    private val cues = mutableListOf<Pair<Long, Long>>() // time ms → cluster position (relative)
    private var maxTimeMs = 0L

    private companion object {
        const val MAX_MS = 7L * 24 * 3600 * 1000
        const val JUMP_MS = 3600L * 1000
    }
    private var hasVideo = false
    private var videoTrack = 0

    fun addTrack(entry: SkMkvTrackEntry): Int {
        tracks += entry
        if (entry.type == SkMkvTrackEntry.VIDEO && !hasVideo) {
            hasVideo = true
            videoTrack = tracks.size
        }
        return tracks.size
    }

    fun begin(title: String?) {
        raf.write(element(0x1A45DFA3, concat(
            uintEl(0x4286, 1), uintEl(0x42F7, 1), uintEl(0x42F2, 4), uintEl(0x42F3, 8),
            strEl(0x4282, "matroska"), uintEl(0x4287, 4), uintEl(0x4285, 2),
        )))
        raf.write(id(0x18538067))
        segmentSizePos = raf.filePointer
        raf.write(unknownSize8())
        segmentStart = raf.filePointer

        // SeekHead with fixed-width positions, patched later
        val seekIds = listOf(0x1549A966L, 0x1654AE6BL, 0x1C53BB6BL)
        val seekHead = ByteArrayOutputStream()
        val local = mutableMapOf<Long, Int>()
        for (sid in seekIds) {
            val seekIdEl = binEl(0x53AB, id(sid))
            val posHeader = id(0x53AC) + vint(8, 1)
            val seekBody = concat(seekIdEl, posHeader, ByteArray(8))
            val seek = id(0x4DBB) + vint(seekBody.size.toLong(), 1)
            local[sid] = seekHead.size() + seek.size + seekIdEl.size + posHeader.size
            seekHead.write(seek); seekHead.write(seekBody)
        }
        val shHeader = id(0x114D9B74) + vint(seekHead.size().toLong(), 2)
        val shStart = raf.filePointer + shHeader.size
        raf.write(shHeader); raf.write(seekHead.toByteArray())
        local.forEach { (k, v) -> seekPositions[k] = shStart + v }

        // Info
        infoPos = raf.filePointer
        val app = "白い熊 取得管理"
        val infoBody = ByteArrayOutputStream()
        infoBody.write(uintEl(0x2AD7B1, 1_000_000))
        infoBody.write(strEl(0x4D80, app))
        infoBody.write(strEl(0x5741, app))
        if (!title.isNullOrBlank()) infoBody.write(strEl(0x7BA9, title))
        val durHeader = id(0x4489) + vint(8, 1)
        val durOffsetInBody = infoBody.size() + durHeader.size
        infoBody.write(durHeader); infoBody.write(ByteArray(8))
        val infoHeader = id(0x1549A966) + vint(infoBody.size().toLong(), 4)
        durationPos = infoPos + infoHeader.size + durOffsetInBody
        raf.write(infoHeader); raf.write(infoBody.toByteArray())

        // Tracks
        tracksPos = raf.filePointer
        val all = ByteArrayOutputStream()
        tracks.forEachIndexed { i, t -> all.write(trackEntry(i + 1, t)) }
        raf.write(element(0x1654AE6B, all.toByteArray()))
    }

    private fun trackEntry(n: Int, t: SkMkvTrackEntry): ByteArray {
        val b = ByteArrayOutputStream()
        b.write(uintEl(0xD7, n.toLong()))
        b.write(uintEl(0x73C5, (n.toLong() * 2654435761L) and 0x7FFFFFFFL or 1L))
        b.write(uintEl(0x83, t.type.toLong()))
        b.write(uintEl(0x9C, 0))
        b.write(uintEl(0x88, if (t.isDefault) 1 else 0))
        b.write(strEl(0x86, t.codecId))
        t.codecPrivate?.let { b.write(binEl(0x63A2, it)) }
        t.codecDelayNs?.let { b.write(uintEl(0x56AA, it)) }
        t.seekPreRollNs?.let { b.write(uintEl(0x56BB, it)) }
        val lang = t.language?.trim()?.takeIf { it.isNotEmpty() && it != "und" }
        b.write(strEl(0x22B59C, lang?.let(::iso639_2) ?: "und"))
        lang?.let { b.write(strEl(0x22B59D, it)) }
        t.name?.takeIf { it.isNotBlank() }?.let { b.write(strEl(0x536E, it)) }
        if (t.type == SkMkvTrackEntry.VIDEO && t.width != null && t.height != null) {
            b.write(element(0xE0, concat(uintEl(0xB0, t.width.toLong()), uintEl(0xBA, t.height.toLong()))))
        }
        if (t.type == SkMkvTrackEntry.AUDIO) {
            val a = ByteArrayOutputStream()
            t.sampleRate?.let { a.write(floatEl(0xB5, it)) }
            t.channels?.let { a.write(uintEl(0x9F, it.toLong())) }
            if (a.size() > 0) b.write(element(0xE1, a.toByteArray()))
        }
        return element(0xAE, b.toByteArray())
    }

    fun writeMedia(track: Int, timeMs: Long, keyframe: Boolean, isVideo: Boolean, data: ByteArray) {
        // a time no real file has (beyond a week, or an hour past everything written so far) is
        // dropped, so it can neither open a stray cluster nor become the Duration
        if (timeMs < 0 || timeMs > MAX_MS || (maxTimeMs > 0 && timeMs - maxTimeMs > JUMP_MS)) return
        val c = cluster
        val age = timeMs - clusterTime
        val newCluster = c == null ||
            age > 30_000 || age < -30_000 ||
            (hasVideo && isVideo && track == videoTrack && keyframe && age >= 1_000) ||
            (!hasVideo && age >= 2_000) ||
            age >= 5_000
        if (newCluster) startCluster(timeMs, keyframe && isVideo || !hasVideo)
        val body = ByteArrayOutputStream(data.size + 8)
        body.write(vint(track.toLong(), 1))
        val rel = (timeMs - clusterTime).toInt()
        body.write(rel shr 8); body.write(rel)
        body.write(if (keyframe) 0x80 else 0x00)
        body.write(data)
        cluster!!.write(element(0xA3, body.toByteArray()))
        maxTimeMs = maxOf(maxTimeMs, timeMs)
    }

    fun writeText(track: Int, timeMs: Long, durationMs: Long, text: String) {
        if (timeMs < 0 || timeMs + durationMs > MAX_MS) return
        val age = timeMs - clusterTime
        if (cluster == null || age > 30_000 || age < -30_000) startCluster(timeMs, false)
        val block = ByteArrayOutputStream()
        block.write(vint(track.toLong(), 1))
        val rel = (timeMs - clusterTime).toInt()
        block.write(rel shr 8); block.write(rel)
        block.write(0)
        block.write(text.toByteArray(Charsets.UTF_8))
        cluster!!.write(element(0xA0, concat(binEl(0xA1, block.toByteArray()), uintEl(0x9B, durationMs.coerceAtLeast(1)))))
        maxTimeMs = maxOf(maxTimeMs, timeMs + durationMs)
    }

    private fun startCluster(timeMs: Long, startsWithKey: Boolean) {
        flushCluster()
        cluster = ByteArrayOutputStream(1 shl 20).also { it.write(uintEl(0xE7, timeMs.coerceAtLeast(0))) }
        clusterTime = timeMs.coerceAtLeast(0)
        clusterStartsWithKey = startsWithKey
    }

    private fun flushCluster() {
        val c = cluster ?: return
        val pos = raf.filePointer - segmentStart
        if (clusterStartsWithKey) cues += clusterTime to pos
        raf.write(id(0x1F43B675)); raf.write(vint(c.size().toLong(), 8)); c.writeTo(RafStream(raf))
        cluster = null
    }

    fun finish() {
        flushCluster()
        val cuesPos = raf.filePointer
        if (cues.isNotEmpty()) {
            val body = ByteArrayOutputStream()
            val cueTrack = if (hasVideo) videoTrack else 1
            for ((t, p) in cues) {
                body.write(element(0xBB, concat(
                    uintEl(0xB3, t),
                    element(0xB7, concat(uintEl(0xF7, cueTrack.toLong()), uintEl(0xF1, p))),
                )))
            }
            raf.write(element(0x1C53BB6B, body.toByteArray()))
        }
        val end = raf.filePointer
        // patch: segment size, seek positions, duration
        raf.seek(segmentSizePos); raf.write(vint(end - segmentStart, 8))
        fun patchSeek(idv: Long, pos: Long) {
            raf.seek(seekPositions.getValue(idv)); raf.write(fixed8(pos - segmentStart))
        }
        patchSeek(0x1549A966, infoPos)
        patchSeek(0x1654AE6B, tracksPos)
        patchSeek(0x1C53BB6B, if (cues.isNotEmpty()) cuesPos else infoPos)
        raf.seek(durationPos); raf.writeDouble(maxTimeMs.toDouble())
        raf.close()
    }

    fun abort() {
        runCatching { raf.close() }
    }

    // --- EBML primitives

    private class RafStream(val raf: RandomAccessFile) : java.io.OutputStream() {
        override fun write(b: Int) = raf.write(b)
        override fun write(b: ByteArray, off: Int, len: Int) = raf.write(b, off, len)
    }

    private fun id(v: Long): ByteArray {
        val n = when {
            v >= 0x1000000 -> 4
            v >= 0x10000 -> 3
            v >= 0x100 -> 2
            else -> 1
        }
        return ByteArray(n) { i -> (v ushr (8 * (n - 1 - i))).toByte() }
    }

    private fun vint(value: Long, minLength: Int): ByteArray {
        var len = minLength
        while (len < 8 && value >= (1L shl (7 * len)) - 1) len++
        val out = ByteArray(len)
        for (i in 0 until len) out[i] = (value ushr (8 * (len - 1 - i))).toByte()
        out[0] = (out[0].toInt() or (0x80 ushr (len - 1))).toByte()
        return out
    }

    private fun unknownSize8() = byteArrayOf(0x01, -1, -1, -1, -1, -1, -1, -1)
    private fun fixed8(v: Long) = ByteArray(8) { i -> (v ushr (8 * (7 - i))).toByte() }
    private fun element(idv: Long, body: ByteArray) = concat(id(idv), vint(body.size.toLong(), 1), body)
    private fun binEl(idv: Long, body: ByteArray) = element(idv, body)
    private fun strEl(idv: Long, s: String) = element(idv, s.toByteArray(Charsets.UTF_8))
    private fun floatEl(idv: Long, d: Double) = element(idv, ByteBuffer.allocate(8).putDouble(d).array())
    private fun uintEl(idv: Long, v: Long): ByteArray {
        var n = 1
        while (n < 8 && (v ushr (8 * n)) != 0L) n++
        return element(idv, ByteArray(n) { i -> (v ushr (8 * (n - 1 - i))).toByte() })
    }

    private fun element(idv: Int, body: ByteArray) = element(idv.toLong(), body)
    private fun binEl(idv: Int, body: ByteArray) = element(idv.toLong(), body)
    private fun strEl(idv: Int, s: String) = strEl(idv.toLong(), s)
    private fun floatEl(idv: Int, d: Double) = floatEl(idv.toLong(), d)
    private fun uintEl(idv: Int, v: Long) = uintEl(idv.toLong(), v)
    private fun uintEl(idv: Int, v: Int) = uintEl(idv.toLong(), v.toLong())
    private fun id(v: Int) = id(v.toLong())
    private fun concat(vararg parts: ByteArray): ByteArray {
        val out = ByteArrayOutputStream(parts.sumOf { it.size })
        parts.forEach { out.write(it) }
        return out.toByteArray()
    }

    private fun iso639_2(tag: String): String = runCatching {
        Locale.forLanguageTag(tag).isO3Language.takeIf { it.length == 3 }
    }.getOrNull() ?: "und"
}

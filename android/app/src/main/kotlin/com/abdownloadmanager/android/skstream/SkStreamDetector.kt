package com.abdownloadmanager.android.skstream

import ir.amirab.downloader.connection.HttpDownloaderClient
import ir.amirab.downloader.downloaditem.http.HttpDownloadCredentials
import ir.amirab.downloader.skstream.SkCookies
import ir.amirab.downloader.skstream.SkStreamOffer
import ir.amirab.downloader.skstream.SkStreamParsers
import ir.amirab.downloader.skstream.SkStreamTrack
import ir.amirab.downloader.skstream.SkTrackKind
import ir.amirab.downloader.skstream.SkTrackSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import okio.Buffer
import okio.buffer

/** A stream found on a page, with what is needed to fetch it later. */
data class SkDetectedStream(
    val offer: SkStreamOffer,
    val page: String?,
    val headers: Map<String, String>,
    val userAgent: String?,
) {
    val trackKeys: Set<String> = (offer.videos + offer.audios).map { it.url.substringBefore('#') }.toSet()
}

/**
 * 白い熊: watches every request the in-app browser makes and picks out streams — HLS playlists,
 * DASH manifests, Vimeo's player config and playlist JSON, plain video files — on any site. Each
 * candidate is fetched once more through the app's own client (with the browser's cookies) and
 * described as an offer: its qualities, audio languages and subtitles. Nothing is downloaded here.
 */
class SkStreamDetector(
    private val scope: CoroutineScope,
    private val client: HttpDownloaderClient,
) {
    private val _streams = MutableStateFlow<List<SkDetectedStream>>(emptyList())
    val streams: StateFlow<List<SkDetectedStream>> = _streams.asStateFlow()

    private val seen = LinkedHashSet<String>()
    private val probes = Semaphore(3)

    /** Called for every request of every tab, on the main thread. */
    fun onRequest(url: String, requestHeaders: Map<String, String>, page: String?) {
        val kind = classify(url) ?: return
        synchronized(seen) {
            if (!seen.add(url)) return
            if (seen.size > 2000) seen.remove(seen.first())
        }
        val headers = keptHeaders(requestHeaders)
        val userAgent = requestHeaders.entries.firstOrNull { it.key.equals("User-Agent", true) }?.value
        scope.launch(Dispatchers.IO) {
            probes.withPermit {
                val offer = runCatching {
                    when (kind) {
                        Kind.TEXT -> {
                            val text = fetchText(url, headers, userAgent, MAX_TEXT)
                            SkStreamParsers.probe(url, text) { fetchText(it, headers, userAgent, MAX_TEXT) }
                        }

                        Kind.FILE -> probeFile(url, headers, userAgent)
                    }
                }.getOrNull() ?: return@withPermit
                if (offer.videos.isEmpty() && offer.audios.isEmpty() && !offer.isProtected) return@withPermit
                add(SkDetectedStream(offer, page, headers, userAgent))
            }
        }
    }

    /** Forget everything found — a new page is shown. */
    fun clear() {
        _streams.value = emptyList()
        synchronized(seen) { seen.clear() }
    }

    /** The streams belonging to the page now shown (its address without query and fragment). */
    fun forPage(all: List<SkDetectedStream>, pageUrl: String?): List<SkDetectedStream> {
        if (pageUrl == null) return all
        val key = pageKey(pageUrl)
        val mine = all.filter { it.page == null || pageKey(it.page) == key }
        return mine.ifEmpty { all }
    }

    private fun add(found: SkDetectedStream) {
        _streams.update { list ->
            // a stream whose tracks another one already holds adds nothing
            if (list.any { it.page == found.page && found.trackKeys.isNotEmpty() && it.trackKeys.containsAll(found.trackKeys) && it.richness() >= found.richness() }) {
                return@update list
            }
            val adaptive = found.isAdaptive()
            val kept = list.filterNot { old ->
                old.page == found.page && (
                    (old.trackKeys.isNotEmpty() && found.trackKeys.containsAll(old.trackKeys) && found.richness() >= old.richness()) ||
                        (adaptive && old.offer.videos.all { it.source == SkTrackSource.FILE } && !old.isFromConfig())
                    )
            }
            // a plain file next to an adaptive stream of the same page is a piece of it
            if (!adaptive && found.offer.videos.all { it.source == SkTrackSource.FILE } &&
                kept.any { it.page == found.page && it.isAdaptive() }
            ) {
                return@update kept
            }
            (kept + found).takeLast(20)
        }
    }

    private fun SkDetectedStream.isAdaptive() =
        offer.videos.any { it.source != SkTrackSource.FILE } || offer.audios.isNotEmpty()

    private fun SkDetectedStream.isFromConfig() = offer.sourceUrl.contains("/config")

    private fun SkDetectedStream.richness() =
        offer.videos.size + offer.audios.size + offer.subtitles.size + (if (offer.title != null) 1 else 0)

    private suspend fun fetchText(url: String, headers: Map<String, String>, userAgent: String?, limit: Long): String {
        val credentials = HttpDownloadCredentials(
            link = url,
            headers = SkCookies.withCookies(url, headers),
            userAgent = userAgent,
        )
        return client.connect(credentials, null, null).use { connection ->
            val info = connection.responseInfo
            if (!info.isSuccessFul) throw info.unsuccessFullException ?: IllegalStateException("HTTP error")
            val buffer = Buffer()
            val source = connection.source.buffer()
            while (buffer.size < limit && source.read(buffer, 64 * 1024) != -1L) Unit
            buffer.readUtf8()
        }
    }

    private suspend fun probeFile(url: String, headers: Map<String, String>, userAgent: String?): SkStreamOffer? {
        val credentials = HttpDownloadCredentials(
            link = url,
            headers = SkCookies.withCookies(url, headers),
            userAgent = userAgent,
        )
        return client.connect(credentials, 0, 0).use { connection ->
            val info = connection.responseInfo
            if (!info.isSuccessFul) return null
            val type = info.responseHeaders["content-type"].orEmpty()
            val total = info.totalLength ?: return null
            if (!type.startsWith("video/") && !type.contains("octet-stream")) return null
            if (total < MIN_FILE) return null
            val name = info.fileName ?: url.substringBefore('?').substringAfterLast('/')
            SkStreamOffer(
                sourceUrl = url,
                title = name.substringBeforeLast('.').ifBlank { null },
                videos = listOf(
                    SkStreamTrack(SkTrackKind.VIDEO, SkTrackSource.FILE, url, hasOwnAudio = true, bandwidth = null, name = name)
                ),
                audios = emptyList(),
                subtitles = emptyList(),
                durationSeconds = null,
                isProtected = false,
            )
        }
    }

    private enum class Kind { TEXT, FILE }

    private fun classify(url: String): Kind? {
        if (!url.startsWith("http")) return null
        val path = url.substringBefore('#').substringBefore('?').lowercase()
        return when {
            path.endsWith(".m3u8") || path.endsWith(".m3u") -> Kind.TEXT
            path.endsWith(".mpd") -> Kind.TEXT
            path.endsWith("/playlist.json") || path.endsWith("/master.json") -> Kind.TEXT
            VIMEO_CONFIG.containsMatchIn(path) -> Kind.TEXT
            FILE_EXTENSIONS.any { path.endsWith(it) } &&
                SEGMENT_HINTS.none { url.lowercase().contains(it) } -> Kind.FILE

            else -> null
        }
    }

    private fun keptHeaders(headers: Map<String, String>): Map<String, String> =
        headers.filterKeys { k -> KEPT_HEADERS.any { it.equals(k, ignoreCase = true) } }

    private fun pageKey(url: String) = url.substringBefore('#').substringBefore('?')
        .removePrefix("https://").removePrefix("http://").removePrefix("www.").trimEnd('/')

    companion object {
        private const val MAX_TEXT = 8L shl 20
        private const val MIN_FILE = 2L shl 20
        private val VIMEO_CONFIG = Regex("player\\.vimeo\\.com/video/\\d+/config")
        private val FILE_EXTENSIONS = listOf(".mp4", ".m4v", ".webm", ".mkv", ".mov")
        private val SEGMENT_HINTS = listOf("/segment", "range=", "/sep/", "/seg-", "frag", "chunk", ".m4s")
        private val KEPT_HEADERS = listOf("Referer", "Origin", "Accept-Language")
    }
}

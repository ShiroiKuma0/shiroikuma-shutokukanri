package ir.amirab.downloader.skstream

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.util.Base64

/**
 * 白い熊: a stream download — one video, any number of audio tracks and subtitles, fetched
 * separately and joined into one Matroska (MKV) file.
 *
 * What was chosen in the picker travels inside the download's link, after `#skstream=`, so
 * that the item needs no fields upstream does not know and every request still goes to the
 * plain URL in front of the fragment.
 */
@Serializable
enum class SkTrackKind { VIDEO, AUDIO, SUBTITLE }

/** Where a track's segments come from. */
@Serializable
enum class SkTrackSource {
    /** an HLS media playlist (`url`) */
    HLS,

    /** a representation (`streamId`) of a DASH MPD (`url`) */
    DASH,

    /** a stream (`streamId`) of Vimeo's own JSON playlist (`url`) */
    VIMEO_JSON,

    /** one plain file (`url`), media or a WebVTT text */
    FILE,
}

@Serializable
data class SkStreamTrack(
    val kind: SkTrackKind,
    val source: SkTrackSource,
    val url: String,
    val streamId: String? = null,
    val language: String? = null,
    val name: String? = null,
    val codecs: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val bandwidth: Long? = null,
    /** the media file already carries audio (a muxed HLS variant, a plain MP4) */
    val hasOwnAudio: Boolean = false,
)

@Serializable
data class SkStreamSelection(
    val title: String? = null,
    val tracks: List<SkStreamTrack>,
    val durationSeconds: Double? = null,
)

object SkStreamLink {
    private const val MARK = "#skstream="
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = false }

    fun isStreamLink(link: String) = link.contains(MARK)

    fun encode(baseUrl: String, selection: SkStreamSelection): String {
        val payload = Base64.getUrlEncoder().withoutPadding()
            .encodeToString(json.encodeToString(SkStreamSelection.serializer(), selection).toByteArray())
        return baseUrl.substringBefore('#') + MARK + payload
    }

    fun decode(link: String): SkStreamSelection? {
        val payload = link.substringAfter(MARK, "").takeIf { it.isNotEmpty() } ?: return null
        return runCatching {
            json.decodeFromString(
                SkStreamSelection.serializer(),
                String(Base64.getUrlDecoder().decode(payload)),
            )
        }.getOrNull()
    }

    fun baseUrl(link: String) = link.substringBefore(MARK)
}

/** One piece of a track: a URL, optionally a byte range of it, or bytes given inline. */
data class SkSegment(
    val url: String,
    val rangeStart: Long? = null,
    val rangeEnd: Long? = null,
    val duration: Double = 0.0,
    val inline: ByteArray? = null,
)

/** A track resolved into its pieces, in playing order; an init segment comes first. */
data class SkResolvedTrack(
    val track: SkStreamTrack,
    val segments: List<SkSegment>,
    val encrypted: Boolean,
)

class SkStreamProtectedException : Exception(
    "This video is protected by DRM or encryption and cannot be downloaded. / この動画は DRM または暗号化で保護されているため、ダウンロードできません。"
)

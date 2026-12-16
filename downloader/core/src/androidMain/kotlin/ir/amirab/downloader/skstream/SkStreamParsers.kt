package ir.amirab.downloader.skstream

import android.util.Xml
import io.lindstrom.m3u8.model.KeyMethod
import io.lindstrom.m3u8.model.MediaType
import io.lindstrom.m3u8.parser.MasterPlaylistParser
import io.lindstrom.m3u8.parser.MediaPlaylistParser
import io.lindstrom.m3u8.parser.ParsingMode
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import org.xmlpull.v1.XmlPullParser
import java.io.StringReader
import java.util.Base64

/** What one manifest (or one player config) on a page offers, for the picker. */
data class SkStreamOffer(
    val sourceUrl: String,
    val title: String?,
    val videos: List<SkStreamTrack>,
    val audios: List<SkStreamTrack>,
    val subtitles: List<SkStreamTrack>,
    val durationSeconds: Double?,
    val isProtected: Boolean,
)

typealias SkFetch = suspend (url: String) -> String

fun skResolveUrl(base: String, relative: String): String {
    if (relative.startsWith("http://") || relative.startsWith("https://")) return relative
    return base.substringBefore('#').toHttpUrlOrNull()?.resolve(relative)?.toString() ?: relative
}

object SkStreamParsers {
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    enum class Kind { HLS, DASH, VIMEO_JSON, VIMEO_CONFIG, UNKNOWN }

    fun sniff(text: String): Kind {
        val head = text.trimStart().take(4096)
        return when {
            head.startsWith("#EXTM3U") -> Kind.HLS
            head.startsWith("<") && head.contains("<MPD", ignoreCase = true) -> Kind.DASH
            head.startsWith("{") && head.contains("\"clip_id\"") -> Kind.VIMEO_JSON
            head.startsWith("{") && (head.contains("\"request\"") || head.contains("\"files\"")) -> Kind.VIMEO_CONFIG
            else -> Kind.UNKNOWN
        }
    }

    // ---------------------------------------------------------------- probing (for the picker)

    suspend fun probe(url: String, text: String, fetch: SkFetch): SkStreamOffer? {
        return when (sniff(text)) {
            Kind.HLS -> probeHls(url, text, fetch)
            Kind.DASH -> probeDash(url, text)
            Kind.VIMEO_JSON -> probeVimeoJson(url, text)
            Kind.VIMEO_CONFIG -> probeVimeoConfig(url, text, fetch)
            Kind.UNKNOWN -> null
        }
    }

    private suspend fun probeHls(url: String, text: String, fetch: SkFetch): SkStreamOffer? {
        if (!text.contains("#EXT-X-STREAM-INF")) {
            // a media playlist on its own: one track with whatever it carries
            val resolved = resolveHlsMedia(SkStreamTrack(SkTrackKind.VIDEO, SkTrackSource.HLS, url, hasOwnAudio = true), text)
            return SkStreamOffer(
                sourceUrl = url,
                title = null,
                videos = listOf(resolved.track),
                audios = emptyList(),
                subtitles = emptyList(),
                durationSeconds = resolved.segments.sumOf { it.duration }.takeIf { it > 0 },
                isProtected = resolved.encrypted,
            )
        }
        val master = MasterPlaylistParser(ParsingMode.LENIENT).readPlaylist(text)
        val audioGroups = master.alternativeRenditions().filter { it.type() == MediaType.AUDIO }
        val videos = master.variants()
            .distinctBy { it.uri() }
            .map { v ->
                val codecs = v.codecs().joinToString(",")
                val audioInside = !v.audio().isPresent &&
                    (codecs.isEmpty() || AUDIO_CODECS.any { codecs.contains(it, ignoreCase = true) })
                SkStreamTrack(
                    kind = SkTrackKind.VIDEO,
                    source = SkTrackSource.HLS,
                    url = skResolveUrl(url, v.uri()),
                    codecs = codecs.ifEmpty { null },
                    width = v.resolution().orElse(null)?.width(),
                    height = v.resolution().orElse(null)?.height(),
                    bandwidth = v.averageBandwidth().orElse(v.bandwidth()),
                    hasOwnAudio = audioInside,
                )
            }
            .sortedWith(compareByDescending<SkStreamTrack> { it.height ?: 0 }.thenByDescending { it.bandwidth ?: 0 })
        val audios = audioGroups
            .filter { it.uri().isPresent }
            .distinctBy { it.uri().get() }
            .map { r ->
                SkStreamTrack(
                    kind = SkTrackKind.AUDIO,
                    source = SkTrackSource.HLS,
                    url = skResolveUrl(url, r.uri().get()),
                    language = r.language().orElse(null),
                    name = r.name() + if (audioGroups.count { it.name() == r.name() } > 1) " (${r.groupId()})" else "",
                    streamId = r.groupId(),
                )
            }
        val subtitles = master.alternativeRenditions()
            .filter { it.type() == MediaType.SUBTITLES && it.uri().isPresent }
            .distinctBy { it.uri().get() }
            .map { r ->
                SkStreamTrack(
                    kind = SkTrackKind.SUBTITLE,
                    source = SkTrackSource.HLS,
                    url = skResolveUrl(url, r.uri().get()),
                    language = r.language().orElse(null),
                    name = r.name(),
                )
            }
        // protection shows only in the media playlists: look at the first video and audio
        var isProtected = master.sessionKeys().any { it.method() != KeyMethod.NONE }
        var duration: Double? = null
        for (probe in listOfNotNull(videos.firstOrNull(), audios.firstOrNull())) {
            val r = runCatching { resolveHlsMedia(probe, fetch(probe.url)) }.getOrNull() ?: continue
            isProtected = isProtected || r.encrypted
            if (duration == null) duration = r.segments.sumOf { it.duration }.takeIf { it > 0 }
        }
        return SkStreamOffer(url, null, videos, audios, subtitles, duration, isProtected)
    }

    private fun probeDash(url: String, text: String): SkStreamOffer {
        val mpd = SkXml.parse(text)
        val period = mpd.child("Period") ?: mpd
        val videos = mutableListOf<SkStreamTrack>()
        val audios = mutableListOf<SkStreamTrack>()
        val subtitles = mutableListOf<SkStreamTrack>()
        var isProtected = false
        for (set in period.children("AdaptationSet")) {
            if (set.children("ContentProtection").isNotEmpty()) isProtected = true
            for (rep in set.children("Representation")) {
                if (rep.children("ContentProtection").isNotEmpty()) isProtected = true
                val mime = rep.attr("mimeType") ?: set.attr("mimeType") ?: ""
                val type = set.attr("contentType") ?: mime.substringBefore('/')
                val codecs = rep.attr("codecs") ?: set.attr("codecs")
                val lang = set.attr("lang") ?: rep.attr("lang")
                val id = rep.attr("id") ?: continue
                val label = set.child("Label")?.text?.trim()?.ifEmpty { null } ?: set.attr("label")
                when {
                    type == "video" -> videos += SkStreamTrack(
                        SkTrackKind.VIDEO, SkTrackSource.DASH, url, streamId = id, codecs = codecs,
                        width = (rep.attr("width") ?: set.attr("width"))?.toIntOrNull(),
                        height = (rep.attr("height") ?: set.attr("height"))?.toIntOrNull(),
                        bandwidth = rep.attr("bandwidth")?.toLongOrNull(),
                    )

                    type == "audio" -> audios += SkStreamTrack(
                        SkTrackKind.AUDIO, SkTrackSource.DASH, url, streamId = id, codecs = codecs,
                        language = lang, name = label, bandwidth = rep.attr("bandwidth")?.toLongOrNull(),
                    )

                    type == "text" || mime.contains("vtt") || codecs == "wvtt" -> subtitles += SkStreamTrack(
                        SkTrackKind.SUBTITLE, SkTrackSource.DASH, url, streamId = id, language = lang, name = label,
                    )
                }
            }
        }
        return SkStreamOffer(
            sourceUrl = url,
            title = null,
            videos = videos.sortedWith(compareByDescending<SkStreamTrack> { it.height ?: 0 }.thenByDescending { it.bandwidth ?: 0 }),
            audios = audios.sortedByDescending { it.bandwidth ?: 0 },
            subtitles = subtitles,
            durationSeconds = mpd.attr("mediaPresentationDuration")?.let(::isoDuration),
            isProtected = isProtected || url.contains("/drm/"),
        )
    }

    private fun probeVimeoJson(url: String, text: String): SkStreamOffer {
        val root = json.parseToJsonElement(text).jsonObj()
        fun streams(key: String, kind: SkTrackKind) = (root[key] as? JsonArray).orEmpty().mapNotNull { e ->
            val s = e as? JsonObject ?: return@mapNotNull null
            SkStreamTrack(
                kind = kind,
                source = SkTrackSource.VIMEO_JSON,
                url = url,
                streamId = s.str("id") ?: return@mapNotNull null,
                codecs = s.str("codecs"),
                width = s.num("width")?.toInt(),
                height = s.num("height")?.toInt(),
                bandwidth = (s.num("avg_bitrate") ?: s.num("bitrate"))?.toLong(),
                language = s.str("language") ?: s.str("lang"),
                name = s.str("label") ?: s.str("language_label"),
            )
        }
        val videos = streams("video", SkTrackKind.VIDEO)
            .sortedWith(compareByDescending<SkStreamTrack> { it.height ?: 0 }.thenByDescending { it.bandwidth ?: 0 })
        val audios = streams("audio", SkTrackKind.AUDIO).sortedByDescending { it.bandwidth ?: 0 }
        val duration = (root["video"] as? JsonArray)?.firstOrNull()?.jsonObj()?.num("duration")
        return SkStreamOffer(url, null, videos, audios, emptyList(), duration, url.contains("/drm/"))
    }

    /** Vimeo's player config: the HLS master (with every audio and subtitle), the text tracks, the title. */
    private suspend fun probeVimeoConfig(url: String, text: String, fetch: SkFetch): SkStreamOffer? {
        val root = json.parseToJsonElement(text).jsonObj()
        val request = root.obj("request") ?: return null
        val files = request.obj("files") ?: return null
        val title = root.obj("video")?.str("title")
        val isDrm = request["drm"] != null && request["drm"] !is kotlinx.serialization.json.JsonNull
        fun cdnUrl(key: String): String? {
            val f = files.obj(key) ?: return null
            val cdns = f.obj("cdns") ?: return null
            val chosen = f.str("default_cdn")?.let { cdns.obj(it) } ?: cdns.values.firstOrNull()?.jsonObj()
            return chosen?.str("url")
        }
        val textTracks = (request["text_tracks"] as? JsonArray).orEmpty().mapNotNull { e ->
            val t = e as? JsonObject ?: return@mapNotNull null
            val u = t.str("url") ?: return@mapNotNull null
            SkStreamTrack(
                SkTrackKind.SUBTITLE, SkTrackSource.FILE, skResolveUrl("https://player.vimeo.com/", u),
                language = t.str("lang") ?: t.str("language"), name = t.str("label"),
            )
        }
        val progressive = (files["progressive"] as? JsonArray).orEmpty().mapNotNull { e ->
            val p = e as? JsonObject ?: return@mapNotNull null
            SkStreamTrack(
                SkTrackKind.VIDEO, SkTrackSource.FILE, p.str("url") ?: return@mapNotNull null,
                width = p.num("width")?.toInt(), height = p.num("height")?.toInt(), hasOwnAudio = true,
                codecs = "avc1,mp4a",
            )
        }
        val hls = cdnUrl("hls")?.let { m -> runCatching { probeHls(m, fetch(m), fetch) }.getOrNull() }
        val base = hls ?: cdnUrl("dash")?.let { m ->
            runCatching {
                val t = fetch(m)
                if (sniff(t) == Kind.DASH) probeDash(m, t) else probeVimeoJson(m, t)
            }.getOrNull()
        }
        // a protected adaptive stream is left out; plain files, if any, stay downloadable
        val adaptiveProtected = base?.isProtected ?: isDrm
        val usable = if (adaptiveProtected) null else base
        val videos = (usable?.videos.orEmpty() + progressive)
            .sortedWith(compareByDescending<SkStreamTrack> { it.height ?: 0 }.thenByDescending { it.bandwidth ?: 0 })
        val subtitles = (usable?.subtitles.orEmpty() + textTracks).distinctBy { (it.language ?: "") + "|" + (it.name ?: it.url) }
        return SkStreamOffer(
            sourceUrl = url,
            title = title,
            videos = videos,
            audios = usable?.audios.orEmpty(),
            subtitles = subtitles,
            durationSeconds = base?.durationSeconds ?: root.obj("video")?.num("duration"),
            isProtected = videos.isEmpty() && adaptiveProtected,
        )
    }

    // ---------------------------------------------------------------- resolving (for the download)

    suspend fun resolve(track: SkStreamTrack, fetch: SkFetch): SkResolvedTrack {
        return when (track.source) {
            SkTrackSource.HLS -> resolveHlsMedia(track, fetch(track.url))
            SkTrackSource.DASH -> resolveDash(track, fetch(track.url))
            SkTrackSource.VIMEO_JSON -> resolveVimeoJson(track, fetch(track.url))
            SkTrackSource.FILE -> SkResolvedTrack(track, listOf(SkSegment(track.url)), encrypted = false)
        }
    }

    fun resolveHlsMedia(track: SkStreamTrack, text: String): SkResolvedTrack {
        val playlist = MediaPlaylistParser(ParsingMode.LENIENT).readPlaylist(text)
        val segments = mutableListOf<SkSegment>()
        var encrypted = false
        var lastMap: String? = null
        val nextOffset = mutableMapOf<String, Long>()
        for (s in playlist.mediaSegments()) {
            if (s.segmentKeys().any { it.method() != KeyMethod.NONE }) encrypted = true
            s.segmentMap().orElse(null)?.let { map ->
                val key = map.uri() + map.byteRange().map { "@" + it.offset().orElse(0) }.orElse("")
                if (key != lastMap) {
                    lastMap = key
                    val r = map.byteRange().orElse(null)
                    val off = r?.offset()?.orElse(0L)
                    segments += SkSegment(
                        url = skResolveUrl(track.url, map.uri()),
                        rangeStart = off,
                        rangeEnd = r?.let { off!! + it.length() - 1 },
                    )
                }
            }
            val abs = skResolveUrl(track.url, s.uri())
            val r = s.byteRange().orElse(null)
            if (r != null) {
                val off = r.offset().orElse(nextOffset[abs] ?: 0L)
                nextOffset[abs] = off + r.length()
                segments += SkSegment(abs, off, off + r.length() - 1, s.duration())
            } else {
                segments += SkSegment(abs, duration = s.duration())
            }
        }
        if (text.contains("#EXT-X-KEY") && text.contains("SAMPLE-AES", ignoreCase = true)) encrypted = true
        return SkResolvedTrack(track, segments, encrypted)
    }

    private fun resolveDash(track: SkStreamTrack, text: String): SkResolvedTrack {
        val mpd = SkXml.parse(text)
        val period = mpd.child("Period") ?: mpd
        for (set in period.children("AdaptationSet")) {
            val rep = set.children("Representation").firstOrNull { it.attr("id") == track.streamId } ?: continue
            val encrypted = set.children("ContentProtection").isNotEmpty() || rep.children("ContentProtection").isNotEmpty()
            var base = track.url
            for (node in listOf(mpd, period, set, rep)) {
                node.child("BaseURL")?.text?.trim()?.takeIf { it.isNotEmpty() }?.let { base = skResolveUrl(base, it) }
            }
            val vars = mapOf(
                "RepresentationID" to (rep.attr("id") ?: ""),
                "Bandwidth" to (rep.attr("bandwidth") ?: ""),
            )
            val template = rep.child("SegmentTemplate") ?: set.child("SegmentTemplate")
            val list = rep.child("SegmentList") ?: set.child("SegmentList")
            val segments = mutableListOf<SkSegment>()
            when {
                template != null -> {
                    val timescale = (template.attr("timescale") ?: "1").toDouble()
                    template.attr("initialization")?.let { segments += SkSegment(skResolveUrl(base, fillTemplate(it, vars, null, null))) }
                    val media = template.attr("media") ?: return SkResolvedTrack(track, segments, encrypted)
                    var number = (template.attr("startNumber") ?: "1").toLong()
                    val timeline = template.child("SegmentTimeline")
                    if (timeline != null) {
                        var t = 0L
                        for (s in timeline.children("S")) {
                            s.attr("t")?.toLongOrNull()?.let { t = it }
                            val d = s.attr("d")?.toLongOrNull() ?: continue
                            val repeat = s.attr("r")?.toLongOrNull() ?: 0L
                            for (i in 0..repeat.coerceAtLeast(0)) {
                                segments += SkSegment(skResolveUrl(base, fillTemplate(media, vars, number, t)), duration = d / timescale)
                                number++; t += d
                            }
                        }
                    } else {
                        val d = template.attr("duration")?.toDoubleOrNull() ?: return SkResolvedTrack(track, segments, encrypted)
                        val total = mpd.attr("mediaPresentationDuration")?.let(::isoDuration) ?: 0.0
                        val count = kotlin.math.ceil(total / (d / timescale)).toLong().coerceAtLeast(1)
                        repeat(count.toInt()) {
                            segments += SkSegment(skResolveUrl(base, fillTemplate(media, vars, number, null)), duration = d / timescale)
                            number++
                        }
                    }
                }

                list != null -> {
                    list.child("Initialization")?.let { init ->
                        val (a, b) = range(init.attr("range"))
                        segments += SkSegment(skResolveUrl(base, init.attr("sourceURL") ?: ""), a, b)
                    }
                    for (u in list.children("SegmentURL")) {
                        val (a, b) = range(u.attr("mediaRange"))
                        segments += SkSegment(skResolveUrl(base, u.attr("media") ?: ""), a, b)
                    }
                }

                // SegmentBase, or nothing: the representation is one file
                else -> segments += SkSegment(base)
            }
            return SkResolvedTrack(track, segments, encrypted)
        }
        error("The stream ${track.streamId} is no longer in the manifest. / ストリーム ${track.streamId} はマニフェストにもうありません。")
    }

    private fun resolveVimeoJson(track: SkStreamTrack, text: String): SkResolvedTrack {
        val root = json.parseToJsonElement(text).jsonObj()
        val key = if (track.kind == SkTrackKind.AUDIO) "audio" else "video"
        val stream = (root[key] as? JsonArray).orEmpty()
            .mapNotNull { it as? JsonObject }
            .firstOrNull { it.str("id") == track.streamId }
            ?: error("The stream ${track.streamId} is no longer in the playlist. / ストリーム ${track.streamId} はプレイリストにもうありません。")
        val base = skResolveUrl(skResolveUrl(track.url, root.str("base_url") ?: ""), stream.str("base_url") ?: "")
        val segments = mutableListOf<SkSegment>()
        val init = stream.str("init_segment")
        val initUrl = stream.str("init_segment_url")
        when {
            !init.isNullOrEmpty() -> segments += SkSegment(base, inline = Base64.getDecoder().decode(init))
            !initUrl.isNullOrEmpty() -> segments += SkSegment(skResolveUrl(base, initUrl))
        }
        for (e in (stream["segments"] as? JsonArray).orEmpty()) {
            val s = e as? JsonObject ?: continue
            val start = s.num("start") ?: 0.0
            val end = s.num("end") ?: start
            segments += SkSegment(skResolveUrl(base, s.str("url") ?: continue), duration = end - start)
        }
        return SkResolvedTrack(track, segments, encrypted = track.url.contains("/drm/"))
    }

    // ---------------------------------------------------------------- helpers

    private val AUDIO_CODECS = listOf("mp4a", "ac-3", "ec-3", "opus", "mp3", "flac", "vorbis")

    private fun fillTemplate(t: String, vars: Map<String, String>, number: Long?, time: Long?): String {
        return Regex("\\$(\\w*)(%0(\\d+)d)?\\$").replace(t) { m ->
            val name = m.groupValues[1]
            val width = m.groupValues[3].toIntOrNull()
            val value: String = when (name) {
                "" -> "$"
                "Number" -> number?.toString() ?: ""
                "Time" -> time?.toString() ?: ""
                else -> vars[name] ?: m.value
            }
            if (width != null && value.all { it.isDigit() }) value.padStart(width, '0') else value
        }
    }

    private fun range(r: String?): Pair<Long?, Long?> {
        if (r == null) return null to null
        val a = r.substringBefore('-').toLongOrNull()
        val b = r.substringAfter('-', "").toLongOrNull()
        return a to b
    }

    fun isoDuration(s: String): Double? {
        val m = Regex("P(?:(\\d+)D)?T?(?:(\\d+)H)?(?:(\\d+)M)?(?:([\\d.]+)S)?").matchEntire(s.trim()) ?: return null
        val (d, h, mi, se) = m.destructured
        return (d.toDoubleOrNull() ?: 0.0) * 86400 + (h.toDoubleOrNull() ?: 0.0) * 3600 +
            (mi.toDoubleOrNull() ?: 0.0) * 60 + (se.toDoubleOrNull() ?: 0.0)
    }

    private fun JsonElement.jsonObj() = this as? JsonObject ?: JsonObject(emptyMap())
    private fun JsonObject.obj(k: String) = this[k] as? JsonObject
    private fun JsonObject.str(k: String) = (this[k] as? JsonPrimitive)?.contentOrNull
    private fun JsonObject.num(k: String) = (this[k] as? JsonPrimitive)?.let { it.doubleOrNull ?: it.longOrNull?.toDouble() }
    @Suppress("unused")
    private fun JsonObject.bool(k: String) = (this[k] as? JsonPrimitive)?.booleanOrNull
}

/** A small XML tree, enough for a DASH manifest. */
class SkXml(val name: String, val attrs: Map<String, String>, val children: List<SkXml>, val text: String) {
    fun attr(n: String) = attrs[n]
    fun child(n: String) = children.firstOrNull { it.name == n }
    fun children(n: String) = children.filter { it.name == n }

    companion object {
        fun parse(xml: String): SkXml {
            val p = Xml.newPullParser()
            p.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
            p.setInput(StringReader(xml))
            data class Building(val name: String, val attrs: Map<String, String>, val children: MutableList<SkXml>, val text: StringBuilder)
            val stack = ArrayList<Building>()
            var root: SkXml? = null
            while (true) {
                when (p.next()) {
                    XmlPullParser.START_TAG -> {
                        val attrs = (0 until p.attributeCount).associate { p.getAttributeName(it).substringAfter(':') to p.getAttributeValue(it) }
                        stack += Building(p.name.substringAfter(':'), attrs, mutableListOf(), StringBuilder())
                    }

                    XmlPullParser.TEXT -> stack.lastOrNull()?.text?.append(p.text)
                    XmlPullParser.END_TAG -> {
                        val b = stack.removeAt(stack.size - 1)
                        val node = SkXml(b.name, b.attrs, b.children, b.text.toString())
                        if (stack.isEmpty()) root = node else stack.last().children += node
                    }

                    XmlPullParser.END_DOCUMENT -> break
                }
            }
            return root ?: SkXml("", emptyMap(), emptyList(), "")
        }
    }
}

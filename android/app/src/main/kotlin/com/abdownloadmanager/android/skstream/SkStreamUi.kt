package com.abdownloadmanager.android.skstream

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdownloadmanager.android.ui.configurable.ConfigurableSheet
import com.abdownloadmanager.android.util.SkS
import com.abdownloadmanager.shared.ui.theme.sk.SkPill
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.skColor
import com.abdownloadmanager.shared.ui.widget.CheckBox
import com.abdownloadmanager.shared.ui.widget.MyTextField
import com.abdownloadmanager.shared.ui.widget.RadioButton
import com.abdownloadmanager.shared.ui.widget.Text
import com.abdownloadmanager.shared.ui.widget.TransparentIconActionButton
import com.abdownloadmanager.shared.util.FilenameFixer
import com.abdownloadmanager.shared.util.ui.icon.MyIcons
import com.abdownloadmanager.shared.util.ui.theme.mySpacings
import com.abdownloadmanager.shared.util.ui.widget.MyIcon
import com.abdownloadmanager.resources.Res
import ir.amirab.downloader.skstream.SkStreamTrack
import ir.amirab.downloader.skstream.SkTrackSource
import ir.amirab.util.compose.asStringSource
import java.util.Locale

/** The floating ↓ ring at the right edge of the browser, shown while the page has a stream. */
@Composable
fun SkStreamRing(
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = skColor(SkRole.ACCENT)
    Box(modifier.size(60.dp)) {
        Box(
            Modifier
                .align(Alignment.Center)
                .size(52.dp)
                .clip(CircleShape)
                .background(skColor(SkRole.BACKGROUND).copy(alpha = 0.85f))
                .border(3.dp, accent, CircleShape)
                .clickable(role = Role.Button, onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            MyIcon(MyIcons.download, SkS.streamRing.text(), Modifier.size(26.dp), tint = accent)
        }
        if (count > 1) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = (-2).dp, y = 2.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(accent),
                contentAlignment = Alignment.Center,
            ) {
                Text("$count", color = skColor(SkRole.ON_ACCENT), fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** The picker: one quality, any number of audio languages and subtitles, the file name. */
@Composable
fun SkStreamPickerSheet(
    streams: List<SkDetectedStream>,
    isOpened: Boolean,
    onDismiss: () -> Unit,
    onDownload: (SkDetectedStream, List<SkStreamTrack>, String) -> Unit,
) {
    ConfigurableSheet(
        title = SkS.streamSheetTitle.get().asStringSource(),
        isOpened = isOpened,
        onDismiss = onDismiss,
        headerActions = {
            TransparentIconActionButton(
                MyIcons.close,
                contentDescription = Res.string.close.asStringSource(),
                onClick = onDismiss,
            )
        },
    ) {
        if (streams.isEmpty()) return@ConfigurableSheet
        var streamIndex by remember(streams.size) { mutableStateOf(streams.lastIndex) }
        val found = streams[streamIndex.coerceIn(0, streams.lastIndex)]
        val offer = found.offer
        val subtitles = remember(found) {
            offer.subtitles.distinctBy { (it.language ?: "") + "|" + (it.name ?: "") }
        }
        var videoIndex by remember(found) { mutableStateOf(0) }
        var audioChosen by remember(found) { mutableStateOf(if (offer.audios.isEmpty()) emptySet() else setOf(0)) }
        var subsChosen by remember(found) { mutableStateOf(emptySet<Int>()) }
        var name by remember(found) {
            mutableStateOf(FilenameFixer.fix(offer.title?.ifBlank { null } ?: "video") + ".mkv")
        }
        val video = offer.videos.getOrNull(videoIndex)
        Column(
            Modifier
                .padding(horizontal = mySpacings.mediumSpace)
                .heightIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
        ) {
            if (streams.size > 1) {
                Heading(SkS.streamSource.text())
                streams.forEachIndexed { i, s ->
                    ChoiceRow(
                        label = sourceLabel(s, i),
                        selected = i == streamIndex,
                        multi = false,
                        onClick = { streamIndex = i },
                    )
                }
            }
            if (offer.videos.isEmpty()) {
                Spacer(Modifier.height(mySpacings.mediumSpace))
                Text(SkS.streamProtected.text(), color = skColor(SkRole.ERROR))
                Spacer(Modifier.height(mySpacings.mediumSpace))
                SkPill(SkS.cancel.text(), Modifier.fillMaxWidth(), onClick = onDismiss)
                Spacer(Modifier.height(mySpacings.mediumSpace))
                return@Column
            }
            Heading(SkS.streamQuality.text())
            offer.videos.forEachIndexed { i, v ->
                ChoiceRow(videoLabel(v), selected = i == videoIndex, multi = false, onClick = { videoIndex = i })
            }
            if (offer.audios.isNotEmpty()) {
                Heading(SkS.streamAudio.text())
                offer.audios.forEachIndexed { i, a ->
                    ChoiceRow(
                        label = trackLabel(a),
                        selected = i in audioChosen,
                        multi = true,
                        onClick = { audioChosen = if (i in audioChosen) audioChosen - i else audioChosen + i },
                    )
                }
                if (audioChosen.isEmpty() && video?.hasOwnAudio != true) {
                    Note(SkS.streamNeedsAudio.text(), skColor(SkRole.WARNING))
                }
            } else if (video?.hasOwnAudio == true) {
                Heading(SkS.streamAudio.text())
                Note(SkS.streamAudioInVideo.text())
            }
            Heading(SkS.streamSubtitles.text())
            if (subtitles.isEmpty()) {
                Note(SkS.streamNoSubtitles.text())
            } else {
                subtitles.forEachIndexed { i, s ->
                    ChoiceRow(
                        label = trackLabel(s),
                        selected = i in subsChosen,
                        multi = true,
                        onClick = { subsChosen = if (i in subsChosen) subsChosen - i else subsChosen + i },
                    )
                }
            }
            Heading(SkS.streamFileName.text())
            MyTextField(
                text = name,
                onTextChange = { name = it },
                placeholder = SkS.streamFileName.text(),
                modifier = Modifier.fillMaxWidth(),
            )
            Note(SkS.streamOneMkv.text())
            Spacer(Modifier.height(mySpacings.mediumSpace))
            Row(horizontalArrangement = Arrangement.spacedBy(mySpacings.mediumSpace)) {
                SkPill(SkS.cancel.text(), Modifier.weight(1f), onClick = onDismiss)
                SkPill(
                    SkS.streamDownload.text(),
                    Modifier.weight(1f),
                    main = true,
                    enabled = video != null && name.isNotBlank(),
                    onClick = {
                        val v = video ?: return@SkPill
                        val tracks = listOf(v) +
                            audioChosen.sorted().map { offer.audios[it] } +
                            subsChosen.sorted().map { subtitles[it] }
                        onDownload(found, tracks, name)
                    },
                )
            }
            Spacer(Modifier.height(mySpacings.mediumSpace))
        }
    }
}

@Composable
private fun Heading(text: String) {
    Spacer(Modifier.height(mySpacings.mediumSpace))
    Text(text, fontWeight = FontWeight.Bold, color = skColor(SkRole.DIALOG_TITLE))
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun Note(text: String, color: androidx.compose.ui.graphics.Color = skColor(SkRole.TEXT_NOTE)) {
    Text(text, color = color, fontSize = 13.sp, modifier = Modifier.padding(vertical = 4.dp))
}

@Composable
private fun ChoiceRow(label: String, selected: Boolean, multi: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .clickable(role = if (multi) Role.Checkbox else Role.RadioButton, onClick = onClick)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (multi) {
            CheckBox(selected, { onClick() })
        } else {
            RadioButton(selected, { onClick() })
        }
        Spacer(Modifier.width(mySpacings.mediumSpace))
        Text(label, color = skColor(SkRole.DIALOG_TEXT), modifier = Modifier.widthIn(max = 600.dp))
    }
}

private fun sourceLabel(s: SkDetectedStream, i: Int): String {
    val host = runCatching { java.net.URI(s.offer.sourceUrl).host }.getOrNull().orEmpty()
    val title = s.offer.title?.takeIf { it.isNotBlank() }
    return "${i + 1}. " + listOfNotNull(title, host, "${s.offer.videos.size}×").joinToString(" · ")
}

private fun videoLabel(v: SkStreamTrack): String {
    val parts = mutableListOf<String>()
    when {
        v.height != null -> parts += "${v.height}p"
        v.name != null -> parts += v.name!!
    }
    if (v.width != null && v.height != null) parts += "${v.width}×${v.height}"
    v.bandwidth?.let { parts += String.format(Locale.ROOT, "%.1f Mb/s", it / 1_000_000.0) }
    v.codecs?.substringBefore(',')?.substringBefore('.')?.takeIf { it.isNotBlank() }?.let { parts += it }
    if (v.source == SkTrackSource.FILE) parts += "MP4"
    return parts.joinToString(" · ").ifEmpty { "—" }
}

@Composable
private fun trackLabel(t: SkStreamTrack): String {
    val language = t.language?.takeIf { it.isNotBlank() && it != "und" }?.let { tag ->
        val locale = Locale.forLanguageTag(tag)
        locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }.ifBlank { tag } + " ($tag)"
    } ?: SkS.streamUnknownLanguage.text()
    val name = t.name?.takeIf { it.isNotBlank() && !language.contains(it, ignoreCase = true) }
    val extra = t.bandwidth?.let { String.format(Locale.ROOT, "%d kb/s", it / 1000) }
    return listOfNotNull(language, name, extra).joinToString(" · ")
}

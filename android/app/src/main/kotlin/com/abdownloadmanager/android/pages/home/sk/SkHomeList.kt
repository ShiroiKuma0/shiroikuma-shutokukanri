package com.abdownloadmanager.android.pages.home.sk

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abdownloadmanager.android.util.SkS
import com.abdownloadmanager.shared.singledownloadpage.createStatusStringWithReason
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.SkText
import com.abdownloadmanager.shared.ui.theme.sk.skColor
import com.abdownloadmanager.shared.ui.widget.CheckBox
import com.abdownloadmanager.shared.ui.widget.Text
import com.abdownloadmanager.shared.util.LocalSizeUnit
import com.abdownloadmanager.shared.util.LocalSpeedUnit
import com.abdownloadmanager.shared.util.LocalUseRelativeDateTime
import com.abdownloadmanager.shared.util.TimeNames
import com.abdownloadmanager.shared.util.convertPositiveSizeToHumanReadable
import com.abdownloadmanager.shared.util.convertPositiveSpeedToHumanReadable
import com.abdownloadmanager.shared.util.convertTimeRemainingToHumanReadable
import com.abdownloadmanager.shared.util.downloaderror.DownloadErrorReason
import com.abdownloadmanager.shared.util.prettifyRelativeTime
import com.abdownloadmanager.shared.util.ui.icon.MyIcons
import com.abdownloadmanager.shared.util.ui.widget.MyIcon
import ir.amirab.downloader.downloaditem.DownloadJobStatus
import ir.amirab.downloader.monitor.IDownloadItemState
import ir.amirab.downloader.monitor.ProcessingDownloadItemState
import ir.amirab.downloader.utils.ExceptionUtils
import java.time.Instant as JInstant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.time.Clock
import kotlin.time.ExperimentalTime
import kotlin.time.Instant
import kotlinx.coroutines.delay
import kotlinx.datetime.TimeZone
import kotlinx.datetime.periodUntil

/** One line of the list: a date heading or a download. */
sealed interface SkListEntry {
    val key: Any

    data class Heading(val bucket: String, val title: SkText?, val titleText: String?, val count: Int, val bytes: Long?) : SkListEntry {
        override val key: Any get() = "h:$bucket"
    }

    data class Item(val item: IDownloadItemState, val firstInGroup: Boolean) : SkListEntry {
        override val key: Any get() = item.id
    }
}

/**
 * The downloads with their date headings — only while the list is sorted by date added; any
 * other order (and a queue's own order) has no headings.
 */
fun skListEntries(items: List<IDownloadItemState>, withHeadings: Boolean, japanese: Boolean): List<SkListEntry> {
    if (!withHeadings) return items.mapIndexed { i, it -> SkListEntry.Item(it, i == 0) }
    val bucketOf = skDateBuckets(japanese)
    val out = ArrayList<SkListEntry>(items.size + 8)
    var i = 0
    while (i < items.size) {
        val b = bucketOf(items[i].dateAdded)
        var j = i
        while (j < items.size && bucketOf(items[j].dateAdded).key == b.key) j++
        val group = items.subList(i, j)
        // a key must stay unique even when the same bucket appears twice (it cannot when sorted by date)
        out += SkListEntry.Heading(b.key, b.title, b.text, group.size, group.sumOf { it.contentLength.coerceAtLeast(0) })
        group.forEachIndexed { k, it -> out += SkListEntry.Item(it, k == 0) }
        i = j
    }
    return out
}

/** A date heading's bucket: its key, and its title as a string of the fork or a month's name. */
data class SkDateBucket(val key: String, val title: SkText?, val text: String?)

/** The date headings shared by the download list and the browser history. */
fun skDateBuckets(japanese: Boolean): (Long) -> SkDateBucket {
    val zone = ZoneId.systemDefault()
    val today = LocalDate.now(zone)
    val monthFormat = DateTimeFormatter.ofPattern(
        if (japanese) SkS.headingMonthPattern.ja else SkS.headingMonthPattern.en,
        if (japanese) Locale.JAPANESE else Locale.ENGLISH,
    )
    return { millis ->
        val day = JInstant.ofEpochMilli(millis).atZone(zone).toLocalDate()
        val days = ChronoUnit.DAYS.between(day, today)
        when {
            days <= 0L -> SkDateBucket("today", SkS.headingToday, null)
            days == 1L -> SkDateBucket("yesterday", SkS.headingYesterday, null)
            days < 7L -> SkDateBucket("week", SkS.headingThisWeek, null)
            days < 14L -> SkDateBucket("lastweek", SkS.headingLastWeek, null)
            else -> SkDateBucket("m${day.year}-${day.monthValue}", null, day.format(monthFormat))
        }
    }
}

@Composable
fun SkDateHeading(entry: SkListEntry.Heading, modifier: Modifier = Modifier) {
    val colour = skColor(SkRole.LIST_HEADING)
    val sizeUnit = LocalSizeUnit.current
    val size = entry.bytes?.let { convertPositiveSizeToHumanReadable(it, sizeUnit, true).rememberString() }
    val count = when {
        size == null -> SkS.headingCountOnly.text().format(entry.count)
        entry.count == 1 -> SkS.headingCountOne.text().format(size)
        else -> SkS.headingCount.text().format(entry.count, size)
    }
    Row(
        modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MyIcon(MyIcons.clock, null, Modifier.size(14.dp), tint = colour)
        Spacer(Modifier.width(6.dp))
        Text(
            entry.title?.text() ?: entry.titleText.orEmpty(),
            color = colour,
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
        )
        Spacer(Modifier.width(8.dp))
        Text(count, color = skColor(SkRole.LIST_HEADING_COUNT), fontSize = 12.sp, maxLines = 1)
        Spacer(Modifier.width(8.dp))
        Box(
            Modifier
                .weight(1f)
                .height(1.5.dp)
                .background(skColor(SkRole.LIST_HEADING_LINE))
        )
    }
}

/**
 * A download: the stripe in its state's colour, the tile with the type icon and the extension,
 * the name, state and size, the date, a thick bar while unfinished, and › to its details.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SkDownloadRow(
    item: IDownloadItemState,
    errorReason: DownloadErrorReason?,
    checked: Boolean?,
    showLine: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = SkDlState.of(item)
    val stateColour = skColor(state.role)
    val kind = remember(item.name) { SkFileKind.of(item.name) }
    val kindColour = skColor(kind.role)
    val lineColour = skColor(SkRole.LIST_LINE)
    Column(
        modifier
            .fillMaxWidth()
            .background(if (checked == true) stateColour.copy(alpha = 0.10f) else androidx.compose.ui.graphics.Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Button)
            .semantics { checked?.let { selected = it } }
    ) {
        if (showLine) {
            Box(
                Modifier
                    .padding(start = 76.dp, end = 14.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(lineColour)
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .padding(start = 10.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (checked != null) {
                CheckBox(value = checked, onValueChange = { onLongClick() }, size = 18.dp)
                Spacer(Modifier.width(8.dp))
            }
            // the stripe
            Box(
                Modifier
                    .width(4.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(2.dp))
                    .background(stateColour)
            )
            Spacer(Modifier.width(8.dp))
            // the tile
            Column(
                Modifier
                    .size(width = 44.dp, height = 50.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, kindColour, RoundedCornerShape(10.dp)),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                MyIcon(kind.icon, null, Modifier.size(20.dp), tint = kindColour)
                val ext = SkFileKind.extension(item.name).uppercase().take(4)
                if (ext.isNotEmpty()) {
                    Text(ext, color = kindColour, fontSize = 9.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    item.name,
                    color = skColor(SkRole.LIST_NAME),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    MyIcon(state.icon, null, Modifier.size(13.dp), tint = stateColour)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stateWord(item, state),
                        color = stateColour,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        metaText(item, state, errorReason),
                        color = skColor(SkRole.LIST_META),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    if (state != SkDlState.ACTIVE) {
                        Spacer(Modifier.width(6.dp))
                        SkAddedTime(item)
                    }
                }
                val percent = progressOf(item)
                if (state != SkDlState.DONE && percent != null) {
                    Spacer(Modifier.height(5.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(skColor(SkRole.LIST_BAR_TRACK))
                    ) {
                        val animated by animateFloatAsState(percent / 100f)
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(animated)
                                .clip(RoundedCornerShape(3.dp))
                                .background(stateColour)
                        )
                    }
                }
            }
            Spacer(Modifier.width(4.dp))
            MyIcon(MyIcons.next, null, Modifier.size(16.dp), tint = skColor(SkRole.LIST_CHEVRON))
        }
    }
}

private fun progressOf(item: IDownloadItemState): Int? = when (item) {
    is ProcessingDownloadItemState -> when (val s = item.status) {
        is DownloadJobStatus.PreparingFile -> s.percent
        else -> item.percent
    }

    else -> 100
}

@Composable
private fun stateWord(item: IDownloadItemState, state: SkDlState): String {
    val status = (item as? ProcessingDownloadItemState)?.status
    return when {
        status is DownloadJobStatus.PreparingFile -> SkS.stateFinishing.text()
        state == SkDlState.WAITING && status is DownloadJobStatus.Canceled &&
            ExceptionUtils.isNormalCancellation(status.e) -> SkS.statePaused.text()

        else -> state.label.text()
    }
}

@Composable
private fun metaText(item: IDownloadItemState, state: SkDlState, errorReason: DownloadErrorReason?): String {
    val sizeUnit = LocalSizeUnit.current
    val speedUnit = LocalSpeedUnit.current
    val total = convertPositiveSizeToHumanReadable(item.contentLength, sizeUnit, true).rememberString()
    if (item !is ProcessingDownloadItemState) return total
    val done = convertPositiveSizeToHumanReadable(item.progress, sizeUnit, true).rememberString()
    val parts = mutableListOf("$done / $total")
    when (state) {
        SkDlState.ACTIVE -> {
            if (item.status == DownloadJobStatus.Downloading) {
                parts += convertPositiveSpeedToHumanReadable(item.speed, speedUnit)
                item.remainingTime?.let { parts += convertTimeRemainingToHumanReadable(it, TimeNames.ShortNames) }
            }
            if (item.status is DownloadJobStatus.PreparingFile) {
                (item.status as DownloadJobStatus.PreparingFile).percent?.let { parts += "$it%" }
            }
        }

        SkDlState.ERROR -> parts += createStatusStringWithReason(item, errorReason).rememberString()
        else -> item.percent?.let { parts += "$it%" }
    }
    return parts.joinToString("  ·  ")
}

@OptIn(ExperimentalTime::class)
@Composable
private fun SkAddedTime(item: IDownloadItemState) {
    val relative = LocalUseRelativeDateTime.current
    var text by remember { mutableStateOf("") }
    LaunchedEffect(item.dateAdded, relative) {
        val instant = Instant.fromEpochMilliseconds(item.dateAdded)
        while (true) {
            text = if (relative) {
                prettifyRelativeTime(Clock.System.now().periodUntil(instant, TimeZone.UTC))
            } else {
                JInstant.ofEpochMilli(item.dateAdded).atZone(ZoneId.systemDefault()).toLocalDate().toString()
            }
            if (!relative) break
            delay(30_000)
        }
    }
    Text(text, color = skColor(SkRole.LIST_META), fontSize = 11.sp, maxLines = 1)
}

package com.abdownloadmanager.android.skbrowser

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.abdownloadmanager.android.pages.home.sk.SkDateHeading
import com.abdownloadmanager.android.pages.home.sk.SkListEntry
import com.abdownloadmanager.android.pages.home.sk.skDateBuckets
import com.abdownloadmanager.android.util.SkS
import com.abdownloadmanager.shared.ui.theme.sk.SkPill
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.skColor
import com.abdownloadmanager.shared.ui.widget.MyTextField
import com.abdownloadmanager.shared.ui.widget.Text
import com.abdownloadmanager.shared.util.ui.icon.MyIcons
import com.abdownloadmanager.shared.util.ui.widget.MyIcon
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/*
 * 白い熊: the browser's history — the recent pages on the empty browser screen, and the full,
 * searchable history screen. Same date headings and lines as the download list.
 */

private sealed interface HistoryLine {
    val key: Any

    data class Heading(val heading: SkListEntry.Heading) : HistoryLine {
        override val key: Any get() = heading.key
    }

    data class Visit(val entry: SkHistoryEntry, val first: Boolean) : HistoryLine {
        override val key: Any get() = "v:" + entry.url
    }
}

private fun linesOf(entries: List<SkHistoryEntry>, japanese: Boolean): List<HistoryLine> {
    val bucketOf = skDateBuckets(japanese)
    val out = ArrayList<HistoryLine>(entries.size + 8)
    var i = 0
    while (i < entries.size) {
        val b = bucketOf(entries[i].time)
        var j = i
        while (j < entries.size && bucketOf(entries[j].time).key == b.key) j++
        // a bucket can only repeat if times went backwards; keep keys unique anyway
        out += HistoryLine.Heading(SkListEntry.Heading("${b.key}@$i", b.title, b.text, j - i, null))
        for (k in i until j) out += HistoryLine.Visit(entries[k], k == i)
        i = j
    }
    return out
}

/** The host without "www.", for the tile's letter and colour. */
private fun hostOf(url: String): String =
    url.substringAfter("://").substringBefore('/').substringBefore(':').removePrefix("www.")

/** A site's colour: one of the download list's type colours, always the same for a host. */
private val TILE_ROLES = listOf(
    SkRole.LIST_TYPE_DOCUMENT, SkRole.LIST_TYPE_VIDEO, SkRole.LIST_TYPE_PROGRAM, SkRole.LIST_TYPE_IMAGE,
    SkRole.LIST_TYPE_OTHER, SkRole.LIST_TYPE_AUDIO, SkRole.LIST_TYPE_ARCHIVE,
)

private fun visitTime(millis: Long, japanese: Boolean): String {
    val zone = ZoneId.systemDefault()
    val at = Instant.ofEpochMilli(millis).atZone(zone)
    val days = ChronoUnit.DAYS.between(at.toLocalDate(), LocalDate.now(zone))
    val locale = if (japanese) Locale.JAPANESE else Locale.ENGLISH
    val pattern = when {
        days <= 1L -> "HH:mm"
        days < 7L -> if (japanese) "E HH:mm" else "EEE HH:mm"
        else -> if (japanese) "M月d日 HH:mm" else "d MMM HH:mm"
    }
    return at.format(DateTimeFormatter.ofPattern(pattern, locale))
}

@Composable
private fun isJapanese() = SkS.history.text() == SkS.history.ja

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun VisitRow(
    entry: SkHistoryEntry,
    showLine: Boolean,
    japanese: Boolean,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)?,
) {
    val host = remember(entry.url) { hostOf(entry.url) }
    val tile = skColor(TILE_ROLES[(host.hashCode() and 0x7FFFFFFF) % TILE_ROLES.size])
    Column(
        Modifier
            .fillMaxWidth()
            .combinedClickable(onClick = onClick, onLongClick = onLongClick, role = Role.Button)
    ) {
        if (showLine) {
            Box(
                Modifier
                    .padding(start = 66.dp, end = 14.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(skColor(SkRole.HISTORY_LINE))
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.5.dp, tile, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    host.firstOrNull()?.uppercase() ?: "?",
                    color = tile,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    entry.title.ifEmpty { host },
                    color = skColor(SkRole.HISTORY_TITLE),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        entry.url.substringAfter("://").removePrefix("www."),
                        color = skColor(SkRole.HISTORY_ADDRESS),
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        visitTime(entry.time, japanese),
                        color = skColor(SkRole.HISTORY_TIME),
                        fontSize = 12.sp,
                        maxLines = 1,
                    )
                }
            }
            Spacer(Modifier.width(6.dp))
            MyIcon(MyIcons.next, null, Modifier.size(16.dp), tint = skColor(SkRole.HISTORY_CHEVRON))
        }
    }
}

/** The latest visits under their date headings, for the empty browser screen. */
@Composable
fun SkRecentHistory(
    entries: List<SkHistoryEntry>,
    onOpen: (SkHistoryEntry) -> Unit,
    onShowAll: () -> Unit,
    modifier: Modifier = Modifier,
    count: Int = 6,
) {
    if (entries.isEmpty()) return
    val japanese = isJapanese()
    val lines = remember(entries, japanese, count) { linesOf(entries.take(count), japanese) }
    Column(modifier.fillMaxWidth()) {
        Text(
            SkS.recentPages.text(),
            color = skColor(SkRole.TEXT),
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(start = 14.dp, bottom = 2.dp),
        )
        for (line in lines) {
            when (line) {
                is HistoryLine.Heading -> SkDateHeading(line.heading)
                is HistoryLine.Visit -> VisitRow(line.entry, !line.first, japanese, { onOpen(line.entry) }, null)
            }
        }
        Text(
            SkS.allHistory.text(),
            color = skColor(SkRole.HISTORY_ALL),
            modifier = Modifier
                .align(Alignment.End)
                .clip(RoundedCornerShape(8.dp))
                .combinedClickable(onClick = onShowAll, role = Role.Button)
                .padding(horizontal = 14.dp, vertical = 10.dp),
        )
    }
}

/** The full history: search field with found / all, every visit, ‹ Back and Clear history. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SkHistoryScreen(
    visible: Boolean,
    entries: List<SkHistoryEntry>,
    onDismiss: () -> Unit,
    onOpen: (SkHistoryEntry) -> Unit,
    onRemove: (SkHistoryEntry) -> Unit,
    onClear: () -> Unit,
) {
    if (!visible) return
    var query by rememberSaveable { mutableStateOf("") }
    var askClear by remember { mutableStateOf(false) }
    val japanese = isJapanese()
    val found = remember(entries, query) {
        val q = query.trim()
        if (q.isEmpty()) entries
        else entries.filter { it.title.contains(q, ignoreCase = true) || it.url.contains(q, ignoreCase = true) }
    }
    val lines = remember(found, japanese) { linesOf(found, japanese) }
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .background(skColor(SkRole.BACKGROUND))
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            Row(Modifier.padding(start = 16.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                MyIcon(MyIcons.clock, null, Modifier.size(22.dp), tint = skColor(SkRole.ACCENT))
                Spacer(Modifier.width(12.dp))
                Text(SkS.history.text(), color = skColor(SkRole.ACCENT), fontWeight = FontWeight.Bold, fontSize = 20.sp)
            }
            val frame = skColor(SkRole.FILTER_FIELD_FRAME)
            MyTextField(
                text = query,
                onTextChange = { query = it },
                placeholder = SkS.searchHistory.text(),
                modifier = Modifier.padding(horizontal = 12.dp).fillMaxWidth(),
                shape = RoundedCornerShape(50),
                borderColor = frame,
                focusedBorderColor = frame,
                textPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 10.dp, horizontal = 4.dp),
                start = {
                    MyIcon(MyIcons.search, null, Modifier.align(Alignment.CenterVertically).padding(start = 14.dp, end = 4.dp).size(18.dp), tint = frame)
                },
                end = {
                    Row(Modifier.align(Alignment.CenterVertically).padding(end = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            MyIcon(
                                MyIcons.clear, SkS.clearSearch.text(),
                                Modifier
                                    .clip(RoundedCornerShape(50))
                                    .combinedClickable(onClick = { query = "" }, role = Role.Button)
                                    .padding(6.dp)
                                    .size(14.dp),
                                tint = skColor(SkRole.FILTER_TOTAL),
                            )
                        }
                        Text("${found.size}", color = skColor(SkRole.FILTER_COUNT), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Text(" / ${entries.size}", color = skColor(SkRole.FILTER_TOTAL), fontSize = 13.sp)
                    }
                },
            )
            Spacer(Modifier.height(4.dp))
            if (entries.isEmpty()) {
                Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Text(SkS.historyEmpty.text(), color = skColor(SkRole.TEXT_NOTE))
                }
            } else {
                LazyColumn(Modifier.weight(1f).fillMaxWidth()) {
                    items(lines, key = { it.key }) { line ->
                        when (line) {
                            is HistoryLine.Heading -> SkDateHeading(line.heading, Modifier.animateItem())
                            is HistoryLine.Visit -> Box(Modifier.animateItem()) {
                                VisitRow(line.entry, !line.first, japanese, { onOpen(line.entry) }, { onRemove(line.entry) })
                            }
                        }
                    }
                    item(key = "hint") {
                        Text(
                            SkS.historyHint.text(),
                            color = skColor(SkRole.TEXT_NOTE),
                            fontSize = 12.sp,
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        )
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(skColor(SkRole.HISTORY_LINE)))
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                SkPill("‹ " + SkS.back.text(), onClick = onDismiss)
                if (entries.isNotEmpty()) {
                    SkPill(SkS.clearHistory.text(), destructive = true, onClick = { askClear = true })
                }
            }
        }
        if (askClear) {
            Dialog(onDismissRequest = { askClear = false }) {
                Column(
                    Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(skColor(SkRole.DIALOG_GROUND))
                        .border(1.25.dp, skColor(SkRole.DIALOG_FRAME), RoundedCornerShape(16.dp))
                        .padding(16.dp)
                ) {
                    Text(SkS.clearHistory.text(), color = skColor(SkRole.DIALOG_TITLE), fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(8.dp))
                    Text(SkS.clearHistoryAsk.text(), color = skColor(SkRole.DIALOG_TEXT))
                    Spacer(Modifier.height(14.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SkPill(SkS.cancel.text(), Modifier.weight(1f), onClick = { askClear = false })
                        SkPill(SkS.clearHistory.text(), Modifier.weight(1f), main = true, destructive = true, onClick = {
                            askClear = false
                            onClear()
                        })
                    }
                }
            }
        }
    }
}

package com.abdownloadmanager.android.pages.home.sk

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.abdownloadmanager.android.pages.home.HomeComponent
import com.abdownloadmanager.android.util.SkS
import com.abdownloadmanager.shared.ui.theme.sk.SkPill
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.skColor
import com.abdownloadmanager.shared.ui.widget.MyTextField
import com.abdownloadmanager.shared.ui.widget.Text
import com.abdownloadmanager.shared.util.category.Category
import com.abdownloadmanager.shared.util.category.rememberIconPainter
import com.abdownloadmanager.shared.util.ui.icon.MyIcons
import com.abdownloadmanager.shared.util.ui.widget.MyIcon
import ir.amirab.downloader.db.QueueModel
import ir.amirab.util.compose.IconSource
import com.abdownloadmanager.android.storage.SkMeasure
import com.abdownloadmanager.android.storage.skMeasure
import kotlin.math.roundToInt

/*
 * 白い熊: the head of the main screen, in the filter look every 白い熊 app shares — the search
 * field with the count, the share bar of the four states, the row with what is on (or the pinned
 * chips) and the fold button, and the fold-under with one line per group.
 */

private val CHIP_HEIGHT = 32.dp

// ------------------------------------------------------------------------------ dragging

/** What is being carried: a chip (from the fold-under or the row) or a group's heading. */
data class SkCarried(
    val key: String,
    val group: SkFilterGroup?,
    val fromRow: Boolean,
    val label: String,
    val icon: IconSource?,
    val role: SkRole,
)

/** One explanation, shown when a chip is held and let go without moving. */
data class SkExplanation(val title: String, val text: String)

@Stable
class SkDrag {
    var carried by mutableStateOf<SkCarried?>(null)
    var pointer by mutableStateOf(Offset.Zero)
    var explanation by mutableStateOf<SkExplanation?>(null)
    val chipBounds = mutableStateMapOf<String, Rect>()
    val groupBounds = mutableStateMapOf<SkFilterGroup, Rect>()
    var rowBounds by mutableStateOf(Rect.Zero)
    var panelBounds by mutableStateOf<Rect?>(null)
}

/**
 * A tap, or — held — a drag that starts with a short vibration. Held and let go without
 * moving, [onExplain] says what it does.
 */
private fun Modifier.skHoldable(
    key: Any,
    coordinates: () -> LayoutCoordinates?,
    onTap: () -> Unit,
    onStart: () -> Unit,
    onMove: (Offset) -> Unit,
    onEnd: (moved: Boolean) -> Unit,
): Modifier = pointerInput(key) {
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        val held = awaitLongPressOrCancellation(down.id)
        if (held == null) {
            val up = currentEvent.changes.firstOrNull { it.id == down.id }
            if (up != null && up.changedToUpIgnoreConsumed() && !up.isConsumed) onTap()
            return@awaitEachGesture
        }
        val c = coordinates() ?: return@awaitEachGesture
        val start = c.localToRoot(held.position)
        onStart()
        onMove(start)
        var moved = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: break
            if (!change.pressed) break
            val p = c.localToRoot(change.position)
            if ((p - start).getDistance() > 14f) moved = true
            onMove(p)
            change.consume()
        }
        onEnd(moved)
    }
}

/** The carried chip, drawn under the finger above everything. */
@Composable
fun SkDragOverlay(drag: SkDrag) {
    var origin by remember { mutableStateOf(Offset.Zero) }
    Box(
        Modifier
            .fillMaxSize()
            .onGloballyPositioned { origin = it.boundsInRoot().topLeft }
    ) {
        val carried = drag.carried ?: return@Box
        val density = LocalDensity.current
        val p = drag.pointer - origin
        Box(
            Modifier
                .offset { IntOffset(p.x.roundToInt() - with(density) { 40.dp.roundToPx() }, p.y.roundToInt() - with(density) { 48.dp.roundToPx() }) }
                .graphicsLayer { alpha = 0.92f; scaleX = 1.08f; scaleY = 1.08f }
        ) {
            SkChipView(carried.label, carried.icon, skColor(carried.role), on = true, count = null)
        }
    }
}

/** What a chip does — the dialog of a chip held and let go — with the way to its colours. */
@Composable
fun SkExplanationDialog(drag: SkDrag, onOpenUiPage: () -> Unit) {
    val e = drag.explanation ?: return
    Dialog(onDismissRequest = { drag.explanation = null }) {
        Column(
            Modifier
                .clip(RoundedCornerShape(16.dp))
                .background(skColor(SkRole.DIALOG_GROUND))
                .border(1.25.dp, skColor(SkRole.DIALOG_FRAME), RoundedCornerShape(16.dp))
                .padding(16.dp)
        ) {
            Text(e.title, color = skColor(SkRole.DIALOG_TITLE), fontWeight = FontWeight.Bold, fontSize = 17.sp)
            Spacer(Modifier.height(8.dp))
            Text(e.text, color = skColor(SkRole.DIALOG_TEXT))
            Spacer(Modifier.height(6.dp))
            Text(SkS.explainDrag.text(), color = skColor(SkRole.TEXT_NOTE), fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkPill(SkS.explainColours.text(), Modifier.weight(1f), onClick = {
                    drag.explanation = null
                    onOpenUiPage()
                })
                SkPill(SkS.close.text(), Modifier.weight(1f), main = true, onClick = { drag.explanation = null })
            }
        }
    }
}

// ------------------------------------------------------------------------------ chips

/**
 * A chip: icon, label and count. Off = a thin frame in its colour; on = a 3 dp frame, bold
 * text and a soft glow. Never filled.
 */
@Composable
fun SkChipView(
    label: String,
    icon: IconSource?,
    colour: Color,
    on: Boolean,
    count: Int?,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    val glow = skColor(SkRole.FILTER_GLOW)
    val shape = RoundedCornerShape(50)
    val glowWidth = skMeasure(SkMeasure.GLOW_WIDTH).dp
    val glowStrength = skMeasure(SkMeasure.GLOW_STRENGTH)
    val frameOn = skMeasure(SkMeasure.CHIP_FRAME_ON).dp
    val frameOff = skMeasure(SkMeasure.CHIP_FRAME_OFF).dp
    Row(
        modifier
            .heightIn(min = CHIP_HEIGHT)
            .then(
                if (on) Modifier.drawBehind {
                    // the glow: soft strokes around the frame, fading outwards
                    val r = CornerRadius(size.height / 2, size.height / 2)
                    for ((w, a) in listOf(1f to 0.10f, 0.7f to 0.16f, 0.4f to 0.26f)) {
                        val width = (glowWidth * w).toPx()
                        if (width > 0f) drawRoundRect(glow.copy(alpha = (a * glowStrength).coerceIn(0f, 1f)), cornerRadius = r, style = Stroke(width))
                    }
                } else Modifier
            )
            .clip(shape)
            .border(if (on) frameOn else frameOff, colour, shape)
            .padding(start = 10.dp, end = if (trailing != null) 4.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            MyIcon(icon, null, Modifier.size(15.dp), tint = colour)
            Spacer(Modifier.width(5.dp))
        }
        Text(
            label,
            color = skColor(SkRole.FILTER_CHIP_TEXT),
            fontWeight = if (on) FontWeight.Bold else FontWeight.Normal,
            fontSize = 13.sp,
            maxLines = 1,
        )
        if (count != null) {
            Spacer(Modifier.width(6.dp))
            Box(Modifier.width(1.dp).height(14.dp).background(colour.copy(alpha = 0.6f)))
            Spacer(Modifier.width(6.dp))
            Text("$count", color = colour, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        trailing?.invoke(this)
    }
}

/** The chips of every group, as they are now. */
@Composable
fun rememberSkChips(
    filters: SkHomeFilters,
    counts: SkCounts,
    categories: List<Category>,
    queues: List<QueueModel>,
): Map<SkFilterGroup, List<SkChip>> {
    val component = filters.component
    val state = filters.state
    val category = component.filterState.typeCategoryFilter
    val queue = component.filterState.queueFilter
    val sort by component.selectedSort.collectAsState()
    val allLabel = SkS.stateAll.text()
    val stateChips = listOf(
        SkChip("state:all", SkFilterGroup.STATE, allLabel, MyIcons.folder, SkRole.FILTER_GROUP_SORT, counts.perState.values.sum(), state == null && queue == null, fixed = true)
    ) + SkDlState.entries.map {
        SkChip("state:${it.key}", SkFilterGroup.STATE, it.label.text(), it.icon, it.role, counts.perState[it] ?: 0, state == it)
    }
    val categoryChips = categories.map {
        // drawn and coloured as the rows draw the type the category holds
        val kind = it.skKind()
        SkChip(
            "cat:${it.id}", SkFilterGroup.CATEGORY, it.skLabel()?.text() ?: it.name,
            kind?.icon ?: it.rememberIconPainter(), kind?.role ?: SkRole.FILTER_GROUP_CATEGORY,
            counts.perCategory[it.id], category?.id == it.id,
        )
    }
    val typeChips = SK_TYPE_CHIPS.map { ext ->
        val kind = SkFileKind.of("x.$ext")
        SkChip("type:$ext", SkFilterGroup.TYPE, ext.uppercase(), kind.icon, kind.role, counts.perType[ext], filters.type == ext)
    }
    val queueChips = queues.map {
        SkChip("queue:${it.id}", SkFilterGroup.QUEUE, it.name, MyIcons.queue, SkRole.FILTER_GROUP_QUEUE, it.queueItems.size, queue?.id == it.id)
    }
    val sortChips = SORTS.map {
        val chosen = sort.cell == it
        val label = sortLabel(it).text() + if (chosen) (if (sort.isDescending()) " ↓" else " ↑") else ""
        SkChip("sort:${sortKey(it)}", SkFilterGroup.SORT, label, it.icon, SkRole.FILTER_GROUP_SORT, null, chosen)
    }
    return mapOf(
        SkFilterGroup.STATE to stateChips,
        SkFilterGroup.CATEGORY to categoryChips,
        SkFilterGroup.TYPE to typeChips,
        SkFilterGroup.QUEUE to queueChips,
        SkFilterGroup.SORT to sortChips,
    )
}

/** A tap on a chip, by its key. */
fun SkHomeFilters.tap(key: String, categories: List<Category>, queues: List<QueueModel>) {
    val (kind, id) = key.split(':', limit = 2).let { it[0] to it.getOrElse(1) { "" } }
    when (kind) {
        "state" -> if (id == "all") chooseState(null) else SkDlState.entries.firstOrNull { it.key == id }?.let(::toggleState)
        "cat" -> categories.firstOrNull { it.id.toString() == id }?.let(::toggleCategory)
        "type" -> toggleType(id)
        "queue" -> queues.firstOrNull { it.id.toString() == id }?.let(::toggleQueue)
        "sort" -> SORTS.firstOrNull { sortKey(it) == id }?.let(::tapSort)
    }
}

/** What a chip does, in words. */
fun explanationOf(chip: SkChip): SkExplanation = SkExplanation(
    title = chip.label,
    text = when (chip.group) {
        SkFilterGroup.STATE -> if (chip.fixed) SkS.explainAll.get() else SkS.explainState.format(chip.label)
        SkFilterGroup.CATEGORY -> SkS.explainCategory.format(chip.label)
        SkFilterGroup.QUEUE -> SkS.explainQueue.format(chip.label)
        SkFilterGroup.TYPE -> SkS.explainType.format(chip.label)
        SkFilterGroup.SORT -> SkS.explainSort.format(chip.label.removeSuffix(" ↓").removeSuffix(" ↑"))
    },
)

// ------------------------------------------------------------------------------ the head

@Composable
fun SkHomeHead(
    filters: SkHomeFilters,
    drag: SkDrag,
    counts: SkCounts,
    chips: Map<SkFilterGroup, List<SkChip>>,
    pins: List<String>,
    foldOpen: Boolean,
    onToggleFold: () -> Unit,
    categories: List<Category>,
    queues: List<QueueModel>,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(horizontal = 12.dp)) {
        SkSearchField(filters, counts)
        Spacer(Modifier.height(8.dp))
        SkShareBar(filters, counts, drag)
        Spacer(Modifier.height(8.dp))
        SkFilterRow(filters, drag, chips, pins, foldOpen, onToggleFold, categories, queues)
        Spacer(Modifier.height(4.dp))
    }
}

/** Anything on — the clearing ✕ beside the count shows while it is. */
fun SkHomeFilters.anythingOn(): Boolean =
    component.filterState.statusFilter !== com.abdownloadmanager.shared.pages.home.category.DefinedStatusCategories.All || component.filterState.typeCategoryFilter != null ||
        component.filterState.queueFilter != null || component.filterState.textToSearch.isNotEmpty() || type != null ||
        component.selectedSort.value != DEFAULT_SORT

@Composable
private fun SkSearchField(filters: SkHomeFilters, counts: SkCounts) {
    val component = filters.component
    val text = component.filterState.textToSearch
    component.selectedSort.collectAsState().value
    val frame = skColor(SkRole.FILTER_FIELD_FRAME)
    MyTextField(
        text = text,
        onTextChange = { component.filterState.textToSearch = it },
        placeholder = SkS.searchDownloads.text(),
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(50),
        borderColor = frame,
        focusedBorderColor = frame,
        textPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 10.dp, horizontal = 4.dp),
        start = {
            MyIcon(MyIcons.search, null, Modifier.align(Alignment.CenterVertically).padding(start = 14.dp, end = 4.dp).size(18.dp), tint = frame)
        },
        end = {
            Row(Modifier.align(Alignment.CenterVertically).padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (text.isNotEmpty()) {
                    IconTap(MyIcons.clear, SkS.clearSearch.text(), skColor(SkRole.FILTER_TOTAL)) {
                        component.filterState.textToSearch = ""
                    }
                }
                Text("${counts.found}", color = skColor(SkRole.FILTER_COUNT), fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text(" / ${counts.total}", color = skColor(SkRole.FILTER_TOTAL), fontSize = 13.sp)
                if (filters.anythingOn()) {
                    Spacer(Modifier.width(4.dp))
                    IconTap(MyIcons.close, SkS.clearAllFilters.text(), skColor(SkRole.FILTER_CHIP_FRAME)) { filters.clearAll() }
                } else {
                    Spacer(Modifier.width(8.dp))
                }
            }
        },
    )
}

@Composable
private fun IconTap(icon: IconSource, description: String, tint: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .size(30.dp)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClickLabel = description, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        MyIcon(icon, description, Modifier.size(14.dp), tint = tint)
    }
}

/**
 * The share bar: one rounded segment per state, as wide as its share and in its colour. A tap
 * chooses the state, a tap on the chosen one goes back to all; held, it says what it is.
 */
@Composable
private fun SkShareBar(filters: SkHomeFilters, counts: SkCounts, drag: SkDrag) {
    val present = SkDlState.entries.filter { (counts.perState[it] ?: 0) > 0 }
    if (present.isEmpty()) {
        Spacer(Modifier.height(14.dp))
        return
    }
    val chosen = filters.state
    val total = present.sumOf { counts.perState[it] ?: 0 }
    val barHeight = skMeasure(SkMeasure.BAR_HEIGHT).dp
    val chosenHeight = skMeasure(SkMeasure.BAR_CHOSEN_HEIGHT).dp
    val dimAlpha = skMeasure(SkMeasure.BAR_DIM)
    val glowWidth = skMeasure(SkMeasure.GLOW_WIDTH).dp
    val glowStrength = skMeasure(SkMeasure.GLOW_STRENGTH)
    BoxWithConstraints(Modifier.fillMaxWidth().height(maxOf(barHeight, chosenHeight) + 2.dp)) {
        val gap = 6.dp
        val avail = maxWidth - gap * (present.size - 1)
        val minW = 26.dp
        val raw = present.associateWith { avail * ((counts.perState[it] ?: 0).toFloat() / total) }
        val small = raw.filterValues { it < minW }
        val extra = small.values.fold(0.dp) { a, w -> a + (minW - w) }
        val bigTotal = raw.filterKeys { it !in small }.values.fold(0.dp) { a, w -> a + w }
        val widths = raw.mapValues { (k, w) ->
            if (k in small) minW else if (bigTotal > 0.dp) w - extra * (w / bigTotal) else w
        }
        Row(Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
            for (s in present) {
                val colour = skColor(s.role)
                val isChosen = chosen == s
                val dim = chosen != null && !isChosen
                val count = counts.perState[s] ?: 0
                val label = s.label.text()
                Box(
                    Modifier
                        .width(widths.getValue(s))
                        .height(if (isChosen) chosenHeight else barHeight)
                        .then(
                            if (isChosen) Modifier.drawBehind {
                                val r = CornerRadius(size.height / 2, size.height / 2)
                                for ((w, a) in listOf(0.8f to 0.12f, 0.5f to 0.22f)) {
                                    val width = (glowWidth * w).toPx()
                                    if (width > 0f) drawRoundRect(colour.copy(alpha = (a * glowStrength).coerceIn(0f, 1f)), cornerRadius = r, style = Stroke(width))
                                }
                            } else Modifier
                        )
                        .clip(RoundedCornerShape(50))
                        .background(colour.copy(alpha = if (dim) dimAlpha else 1f))
                        .pointerInput(s, count) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val held = awaitLongPressOrCancellation(down.id)
                                if (held == null) {
                                    val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                    if (up != null && up.changedToUpIgnoreConsumed()) filters.toggleState(s)
                                } else {
                                    drag.explanation = SkExplanation(label, SkS.explainSegment.format(label, count))
                                }
                            }
                        }
                )
            }
        }
    }
}

/** The row: what is on as tokens — or, when nothing is, the pinned chips — and the fold button. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SkFilterRow(
    filters: SkHomeFilters,
    drag: SkDrag,
    chips: Map<SkFilterGroup, List<SkChip>>,
    pins: List<String>,
    foldOpen: Boolean,
    onToggleFold: () -> Unit,
    categories: List<Category>,
    queues: List<QueueModel>,
) {
    val component = filters.component
    val sort by component.selectedSort.collectAsState()
    val all = chips.values.flatten()
    val tokens = buildList {
        filters.state?.let { s -> all.firstOrNull { it.key == "state:${s.key}" }?.let(::add) }
        component.filterState.typeCategoryFilter?.let { c -> all.firstOrNull { it.key == "cat:${c.id}" }?.let(::add) }
        filters.type?.let { e -> all.firstOrNull { it.key == "type:$e" }?.let(::add) }
        component.filterState.queueFilter?.let { q -> all.firstOrNull { it.key == "queue:${q.id}" }?.let(::add) }
        if (sort != DEFAULT_SORT) all.firstOrNull { it.key == "sort:${sortKey(sort.cell)}" }?.let(::add)
    }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .onGloballyPositioned { drag.rowBounds = it.boundsInRoot() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState())
                .padding(vertical = 6.dp, horizontal = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (tokens.isNotEmpty()) {
                for (t in tokens) {
                    SkChipView(t.label, t.icon, skColor(t.role), on = true, count = null, trailing = {
                        Spacer(Modifier.width(4.dp))
                        IconTap(MyIcons.close, SkS.clearAllFilters.text(), skColor(t.role)) {
                            when (t.group) {
                                SkFilterGroup.STATE -> filters.chooseState(null)
                                SkFilterGroup.CATEGORY -> filters.chooseCategory(null)
                                SkFilterGroup.QUEUE -> filters.clearQueue()
                                SkFilterGroup.TYPE -> filters.type = null
                                SkFilterGroup.SORT -> filters.resetSort()
                            }
                        }
                    }, modifier = Modifier.clickable { drag.explanation = explanationOf(t) })
                    if (t.group == SkFilterGroup.QUEUE) {
                        component.filterState.queueFilter?.let { QueueToggle(component, it) }
                    }
                }
            } else {
                val pinned = pins.mapNotNull { k -> all.firstOrNull { it.key == k } }
                for (chip in pinned) {
                    DraggableChip(chip, filters, drag, fromRow = true, pins = pins, chips = chips, categories = categories, queues = queues)
                }
            }
        }
        Spacer(Modifier.width(6.dp))
        FoldButton(foldOpen, tokens.size, onToggleFold)
    }
}

@Composable
private fun QueueToggle(component: HomeComponent, model: QueueModel) {
    val queue = remember(model.id) { runCatching { component.queueManager.getQueue(model.id) }.getOrNull() } ?: return
    val active by queue.activeFlow.collectAsState()
    val colour = skColor(SkRole.FILTER_GROUP_QUEUE)
    val frameOn = skMeasure(SkMeasure.CHIP_FRAME_ON).dp
    val frameOff = skMeasure(SkMeasure.CHIP_FRAME_OFF).dp
    Box(
        Modifier
            .size(CHIP_HEIGHT)
            .clip(CircleShape)
            .border(if (active) frameOn else frameOff, colour, CircleShape)
            .clickable(role = Role.Button) { if (active) component.stopQueue(model.id) else component.startQueue(model.id) },
        contentAlignment = Alignment.Center,
    ) {
        MyIcon(if (active) MyIcons.queueStop else MyIcons.queueStart, null, Modifier.size(16.dp), tint = colour)
    }
}

@Composable
private fun FoldButton(open: Boolean, badge: Int, onClick: () -> Unit) {
    val frame = skColor(SkRole.FILTER_CHIP_FRAME)
    val frameOn = skMeasure(SkMeasure.CHIP_FRAME_ON).dp
    val frameOff = skMeasure(SkMeasure.CHIP_FRAME_OFF).dp
    val badgeSize = skMeasure(SkMeasure.BADGE_SIZE).dp
    Box(Modifier.size(46.dp)) {
        Box(
            Modifier
                .align(Alignment.Center)
                .size(38.dp)
                .clip(CircleShape)
                .border(if (open) frameOn else frameOff, frame, CircleShape)
                .clickable(role = Role.Button, onClickLabel = if (open) SkS.foldClose.text() else SkS.foldOpen.text(), onClick = onClick),
            contentAlignment = Alignment.Center,
        ) {
            MyIcon(if (open) MyIcons.up else MyIcons.down, null, Modifier.size(16.dp), tint = frame)
        }
        if (badge > 0) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(badgeSize)
                    .clip(CircleShape)
                    .background(skColor(SkRole.FILTER_BADGE)),
                contentAlignment = Alignment.Center,
            ) {
                Text("$badge", color = skColor(SkRole.ON_ACCENT), fontSize = (badgeSize.value * 0.6f).sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/** A chip that can be tapped, held to have it explained, and carried. */
@Composable
private fun DraggableChip(
    chip: SkChip,
    filters: SkHomeFilters,
    drag: SkDrag,
    fromRow: Boolean,
    pins: List<String>,
    chips: Map<SkFilterGroup, List<SkChip>>,
    categories: List<Category>,
    queues: List<QueueModel>,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val boundsKey = (if (fromRow) "row:" else "panel:") + chip.key
    val carriedHere = drag.carried?.key == chip.key && drag.carried?.fromRow == fromRow
    SkChipView(
        chip.label, chip.icon, skColor(chip.role),
        // in the row, pinned chips are offers: thin until tapped
        on = !fromRow && chip.isOn,
        count = if (fromRow) null else chip.count,
        modifier = modifier
            .graphicsLayer { alpha = if (carriedHere) 0.3f else 1f }
            .onGloballyPositioned {
                coordinates = it
                drag.chipBounds[boundsKey] = it.boundsInRoot()
            }
            .skHoldable(
                key = chip.key to fromRow,
                coordinates = { coordinates },
                onTap = { filters.tap(chip.key, categories, queues) },
                onStart = {
                    if (!chip.fixed) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        drag.carried = SkCarried(chip.key, chip.group, fromRow, chip.label, chip.icon, chip.role)
                    }
                },
                onMove = { drag.pointer = it },
                onEnd = { moved ->
                    val carried = drag.carried
                    drag.carried = null
                    if (!moved || carried == null) {
                        drag.explanation = explanationOf(chip)
                    } else {
                        drop(carried, drag, filters, pins, chips)
                    }
                },
            ),
    )
}

/** Where a carried chip lands: the row pins it, its own group's line moves it, below the row unpins it. */
private fun drop(
    carried: SkCarried,
    drag: SkDrag,
    filters: SkHomeFilters,
    pins: List<String>,
    chips: Map<SkFilterGroup, List<SkChip>>,
) {
    val p = drag.pointer
    val inRow = p.y <= drag.rowBounds.bottom + 4f && p.y >= drag.rowBounds.top - 40f
    if (inRow) {
        // into (or within) the row: pin, at the place among the pinned chips
        val others = pins.filter { it != carried.key }
        val index = others.count { k -> (drag.chipBounds["row:$k"]?.center?.x ?: Float.MAX_VALUE) < p.x }
        filters.setPins(others.toMutableList().apply { add(index.coerceIn(0, size), carried.key) })
        return
    }
    if (carried.fromRow) {
        // carried down out of the row: unpinned
        filters.setPins(pins.filter { it != carried.key })
        return
    }
    val group = carried.group ?: return
    val groupChips = chips[group].orEmpty()
    val ordered = filters.ordered(groupChips, filters.ui.homeChipOrder.value).filter { !it.fixed && it.key != carried.key }
    val index = ordered.count { (drag.chipBounds["panel:${it.key}"]?.center?.x ?: Float.MAX_VALUE) < p.x }
    filters.moveChip(filters.ui.homeChipOrder.value, groupChips, carried.key, index)
}

// ------------------------------------------------------------------------------ the fold-under

/**
 * The fold-under: one line per group — its icon and name in its colour, then its chips — and a
 * foot with the size switch, a line of help and Clear. It stays open until it is folded.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SkFoldUnder(
    filters: SkHomeFilters,
    drag: SkDrag,
    chips: Map<SkFilterGroup, List<SkChip>>,
    pins: List<String>,
    allInView: Boolean,
    onToggleAll: () -> Unit,
    categories: List<Category>,
    queues: List<QueueModel>,
    modifier: Modifier = Modifier,
) {
    val groupOrder = filters.groupOrder(filters.ui.homeGroupOrder.collectAsState().value)
    val chipOrder by filters.ui.homeChipOrder.collectAsState()
    val haptics = LocalHapticFeedback.current
    val panelFrame = skMeasure(SkMeasure.PANEL_FRAME).dp
    Column(
        modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .border(panelFrame, skColor(SkRole.FILTER_PANEL_FRAME), RoundedCornerShape(14.dp))
            .onGloballyPositioned { drag.panelBounds = it.boundsInRoot() }
            .padding(vertical = 6.dp)
    ) {
        for (group in groupOrder) {
            val list = filters.ordered(chips[group].orEmpty(), chipOrder)
            if (list.isEmpty()) continue
            var lineCoordinates by remember(group) { mutableStateOf<LayoutCoordinates?>(null) }
            val colour = skColor(group.role)
            Row(
                Modifier
                    .fillMaxWidth()
                    .graphicsLayer { alpha = if (drag.carried?.key == "group:${group.key}") 0.35f else 1f }
                    .onGloballyPositioned { drag.groupBounds[group] = it.boundsInRoot() }
                    .padding(start = 10.dp, end = 6.dp, top = 3.dp, bottom = 3.dp),
                verticalAlignment = if (allInView) Alignment.Top else Alignment.CenterVertically,
            ) {
                // the heading: held, the whole line can be carried (not "Sort by", which stays last)
                Row(
                    Modifier
                        .width(92.dp)
                        .heightIn(min = CHIP_HEIGHT)
                        .onGloballyPositioned { lineCoordinates = it }
                        .skHoldable(
                            key = "group:${group.key}",
                            coordinates = { lineCoordinates },
                            onTap = {},
                            onStart = {
                                if (group != SkFilterGroup.SORT) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    drag.carried = SkCarried("group:${group.key}", null, false, group.label.get(), group.icon, group.role)
                                }
                            },
                            onMove = { drag.pointer = it },
                            onEnd = { moved ->
                                val carried = drag.carried
                                drag.carried = null
                                if (!moved || carried == null) {
                                    drag.explanation = SkExplanation(group.label.get(), SkS.explainGroup.format(group.label.get()))
                                } else {
                                    val y = drag.pointer.y
                                    val others = groupOrder.filter { it != group && it != SkFilterGroup.SORT }
                                    val index = others.count { (drag.groupBounds[it]?.center?.y ?: Float.MAX_VALUE) < y }
                                    filters.moveGroup(filters.ui.homeGroupOrder.value, group, index)
                                }
                            },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MyIcon(group.icon, null, Modifier.size(15.dp), tint = colour)
                    Spacer(Modifier.width(6.dp))
                    Text(group.label.text(), color = colour, fontWeight = FontWeight.Bold, fontSize = 13.sp, maxLines = 2)
                }
                val chipViews: @Composable () -> Unit = {
                    for (chip in list) {
                        val requester = remember { BringIntoViewRequester() }
                        if (chip.isOn) {
                            LaunchedEffect(Unit) { runCatching { requester.bringIntoView() } }
                        }
                        DraggableChip(
                            chip, filters, drag, fromRow = false, pins = pins, chips = chips,
                            categories = categories, queues = queues,
                            modifier = Modifier.bringIntoViewRequester(requester),
                        )
                    }
                    if (group == SkFilterGroup.CATEGORY || group == SkFilterGroup.QUEUE) {
                        SkChipView(
                            SkS.manageCategories.text(), MyIcons.edit, skColor(SkRole.FILTER_CHIP_FRAME), on = false, count = null,
                            modifier = Modifier.clickable { filters.component.setIsCategoryFilterShowing(true) },
                        )
                    }
                }
                if (allInView) {
                    FlowRow(
                        Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) { chipViews() }
                } else {
                    Row(
                        Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp, horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { chipViews() }
                }
            }
        }
        // the foot
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = 8.dp, end = 8.dp, top = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SkPill(
                (if (allInView) "⌃ " + SkS.foldLess.text() else "⌄ " + SkS.foldAll.text()),
                onClick = onToggleAll,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 2.dp, horizontal = 12.dp),
            )
            Text(
                SkS.foldHelp.text(),
                color = skColor(SkRole.TEXT_NOTE),
                fontSize = 11.sp,
                maxLines = 2,
                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
            )
            SkPill(
                "✕ " + SkS.foldClear.text(),
                onClick = { filters.clearAll() },
                contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 2.dp, horizontal = 12.dp),
            )
        }
    }
}


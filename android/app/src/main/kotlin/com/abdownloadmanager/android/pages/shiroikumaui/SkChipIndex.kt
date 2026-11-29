package com.abdownloadmanager.android.pages.shiroikumaui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitLongPressOrCancellation
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.abdownloadmanager.shared.ui.theme.sk.SK_FRAME_MAIN
import com.abdownloadmanager.shared.ui.theme.sk.SK_FRAME_REGULAR
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.SkSection
import com.abdownloadmanager.shared.ui.theme.sk.skColor
import com.abdownloadmanager.shared.ui.widget.Text
import com.abdownloadmanager.shared.util.ui.theme.myTextSizes
import com.abdownloadmanager.shared.util.ui.widget.MyIcon

/**
 * The index of the UI page: one small outlined chip per section, each exactly as wide as its
 * icon and label, wrapping. A tap unfolds the section and scrolls to it. A long-press lifts the
 * chip into a drag: it floats under the finger while the other chips reorder live, and the
 * sections follow on drop.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun SkChipIndex(
    sections: List<SkSection>,
    onJump: (SkSection) -> Unit,
    onReorder: (List<SkSection>) -> Unit,
) {
    var order by remember { mutableStateOf(sections) }
    var dragging by remember { mutableStateOf<SkSection?>(null) }
    // All three in root coordinates: the finger, where in the chip it took hold, and the place
    // the lifted chip holds in the grid — the chip is drawn at the finger, away from that place.
    var pointer by remember { mutableStateOf(Offset.Zero) }
    var grab by remember { mutableStateOf(Offset.Zero) }
    var slot by remember { mutableStateOf(Offset.Zero) }
    val bounds = remember { HashMap<SkSection, Rect>() }
    LaunchedEffect(sections) { if (dragging == null) order = sections }

    val fontSize = myTextSizes.sm
    val iconSize = skIconSize(fontSize, floor = false)
    val frame = skColor(SkRole.PAGE_CHIP_FRAME)
    val label = skColor(SkRole.PAGE_CHIP_TEXT)
    val ground = skColor(SkRole.BACKGROUND)

    FlowRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        order.forEach { section ->
            key(section) {
                val lifted = dragging == section
                // The outer box is the chip's place in the grid and takes the touches; the chip
                // inside it is what floats.
                Box(
                    modifier = Modifier
                        .zIndex(if (lifted) 1f else 0f)
                        .onGloballyPositioned {
                            val rect = it.boundsInRoot()
                            bounds[section] = rect
                            if (dragging == section) slot = rect.topLeft
                        }
                        .pointerInput(section) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val held = awaitLongPressOrCancellation(down.id)
                                if (held == null) {
                                    // Let go before the long-press: a tap, unless the finger
                                    // wandered off (the page scrolled instead).
                                    val up = currentEvent.changes.firstOrNull { it.id == down.id }
                                    if (up != null && !up.pressed &&
                                        (up.position - down.position).getDistance() < viewConfiguration.touchSlop
                                    ) {
                                        onJump(section)
                                    }
                                } else {
                                    val place = bounds[section]?.topLeft ?: Offset.Zero
                                    slot = place
                                    grab = held.position
                                    pointer = place + held.position
                                    dragging = section
                                    drag(held.id) { change ->
                                        pointer += change.positionChange()
                                        change.consume()
                                        order = reordered(order, section, pointer, bounds)
                                    }
                                    dragging = null
                                    onReorder(order)
                                }
                            }
                        }
                ) {
                    Row(
                        modifier = Modifier
                            .graphicsLayer {
                                if (lifted) {
                                    translationX = pointer.x - grab.x - slot.x
                                    translationY = pointer.y - grab.y - slot.y
                                    scaleX = 1.12f
                                    scaleY = 1.12f
                                }
                            }
                            .clip(CircleShape)
                            .background(ground)
                            .border(if (lifted) SK_FRAME_MAIN else SK_FRAME_REGULAR, frame, CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MyIcon(section.icon(), null, Modifier.size(iconSize), tint = skColor(section.iconRole))
                        Spacer(Modifier.width(iconSize / 3))
                        Text(
                            section.title.text(),
                            fontSize = fontSize,
                            fontWeight = if (lifted) FontWeight.Bold else null,
                            color = label,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Where the dragged chip belongs once the finger is at [at]. It takes the place of the chip under
 * the finger only when the finger has passed that chip's middle or left the dragged chip's own
 * line — without that, two chips of unequal width swap back and forth under a resting finger.
 */
private fun reordered(
    order: List<SkSection>,
    section: SkSection,
    at: Offset,
    bounds: Map<SkSection, Rect>,
): List<SkSection> {
    val own = bounds[section] ?: return order
    val target = order.firstOrNull { it != section && bounds[it]?.contains(at) == true } ?: return order
    val from = order.indexOf(section)
    val to = order.indexOf(target)
    val there = bounds.getValue(target)
    val passed = if (to > from) {
        at.y > own.bottom || at.x >= there.center.x
    } else {
        at.y < own.top || at.x <= there.center.x
    }
    if (!passed) return order
    return order.toMutableList().apply {
        removeAt(from)
        add(to, section)
    }
}

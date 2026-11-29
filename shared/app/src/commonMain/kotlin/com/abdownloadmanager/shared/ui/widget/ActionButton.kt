package com.abdownloadmanager.shared.ui.widget

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.abdownloadmanager.shared.util.div
import com.abdownloadmanager.shared.util.ui.LocalContentColor
import com.abdownloadmanager.shared.util.ui.WithContentAlpha
import com.abdownloadmanager.shared.util.ui.WithContentColor
import com.abdownloadmanager.shared.util.ui.myColors
import com.abdownloadmanager.shared.util.ui.theme.myShapes
import com.abdownloadmanager.shared.util.ui.theme.mySpacings
import com.abdownloadmanager.shared.util.ui.theme.myTextSizes

@Composable
fun ActionButton(
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
    onLongClick: (() -> Unit)? = null,
    backgroundColor: Brush = SolidColor(myColors.surface),
    disabledBackgroundColor: Brush = SolidColor(myColors.surface / 0.5f),
    borderColor: Brush = SolidColor(myColors.onBackground / 10),
    focusedBorderColor: Brush = SolidColor(myColors.focusedBorderColor),
    disabledBorderColor: Brush = SolidColor(myColors.onBackground / 10),
    contentColor: Color = LocalContentColor.current,
    contentPadding: PaddingValues = PaddingValues(vertical = 6.dp, horizontal = 24.dp),
    interactionSource: MutableInteractionSource = remember { MutableInteractionSource() },
    start: (@Composable RowScope.() -> Unit)? = null,
    end: (@Composable RowScope.() -> Unit)? = null,
) {
    // 白い熊: every button is an outlined pill, drawn from the role table. A caller that asks
    // for the error colour, or whose label deletes, gets the delete pill.
    val asksForError = (borderColor as? SolidColor)?.value == myColors.error ||
        contentColor == myColors.error
    com.abdownloadmanager.shared.ui.theme.sk.SkPill(
        text = text,
        modifier = modifier,
        enabled = enabled,
        destructive = asksForError || com.abdownloadmanager.shared.ui.theme.sk.skIsDeleteLabel(text),
        onClick = onClick,
        onLongClick = onLongClick,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        start = start,
        end = end,
    )
}

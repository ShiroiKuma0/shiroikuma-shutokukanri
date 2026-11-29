package com.abdownloadmanager.shared.ui.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.abdownloadmanager.shared.util.div
import com.abdownloadmanager.shared.util.ui.myColors


@Composable
fun PrimaryMainActionButton(
    text: String,
    modifier: Modifier,
    enabled: Boolean = true,
    onLongClick: (() -> Unit)? = null,
    onClick: () -> Unit,
) {
    // 白い熊: the main action of its block — a 3 dp outlined pill with a bold label, never filled
    com.abdownloadmanager.shared.ui.theme.sk.SkPill(
        text = text,
        modifier = modifier,
        enabled = enabled,
        main = true,
        destructive = com.abdownloadmanager.shared.ui.theme.sk.skIsDeleteLabel(text),
        onClick = onClick,
        onLongClick = onLongClick,
    )
}

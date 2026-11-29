package com.abdownloadmanager.shared.ui.widget

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import com.abdownloadmanager.shared.util.div
import com.abdownloadmanager.shared.util.ui.icon.MyIcons
import com.abdownloadmanager.shared.util.ui.myColors
import ir.amirab.util.compose.IconSource
import ir.amirab.util.compose.StringSource


@Composable
fun PrimaryMainIconButton(
    icon: IconSource,
    contentDescription: StringSource,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    // 白い熊: a ring in the main button's frame colour, never filled
    val backgroundColor = androidx.compose.ui.graphics.SolidColor(com.abdownloadmanager.shared.ui.theme.sk.skColor(com.abdownloadmanager.shared.ui.theme.sk.SkRole.BUTTON_GROUND))
    val frame = com.abdownloadmanager.shared.ui.theme.sk.skColor(com.abdownloadmanager.shared.ui.theme.sk.SkRole.BUTTON_MAIN_FRAME)
    val borderColor = androidx.compose.ui.graphics.SolidColor(frame)
    val disabledBorderColor = androidx.compose.ui.graphics.SolidColor(frame.copy(alpha = com.abdownloadmanager.shared.ui.theme.sk.SK_DISABLED_ALPHA))
    IconActionButtonWithBrush(
        icon = icon,
        contentDescription = contentDescription,
        modifier = modifier,
        enabled = enabled,
        onClick = onClick,
        backgroundColor = backgroundColor,
        disabledBackgroundColor = backgroundColor,
        borderColor = borderColor,
        disabledBorderColor = disabledBorderColor,
    )
}

package com.abdownloadmanager.android.pages.shiroikumaui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.abdownloadmanager.android.ui.configurable.ConfigurableSheet
import com.abdownloadmanager.android.util.ShiroikumaFonts
import com.abdownloadmanager.android.util.SkS
import com.abdownloadmanager.shared.ui.widget.ActionButton
import com.abdownloadmanager.shared.ui.widget.PrimaryMainActionButton
import com.abdownloadmanager.resources.Res
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import com.abdownloadmanager.shared.ui.theme.sk.skColor
import com.abdownloadmanager.shared.ui.widget.MyTextField
import com.abdownloadmanager.shared.ui.widget.Text
import com.abdownloadmanager.shared.ui.widget.TransparentIconActionButton
import com.abdownloadmanager.shared.util.div
import com.abdownloadmanager.shared.util.ui.WithContentAlpha
import com.abdownloadmanager.shared.util.ui.icon.MyIcons
import com.abdownloadmanager.shared.util.ui.myColors
import com.abdownloadmanager.shared.util.ui.theme.myShapes
import com.abdownloadmanager.shared.util.ui.theme.myTextSizes
import com.abdownloadmanager.shared.util.ui.widget.MyIcon
import ir.amirab.util.compose.asStringSource
import kotlin.math.roundToInt

/*
 * 白い熊 取得管理 — the pickers of the UI page: a colour, a font, and the plain slider.
 */

internal fun skHexString(color: Color): String =
    "#%08X".format(color.toArgb())

/** The round sample of a colour, with its ring. */
@Composable
internal fun SkColorSwatch(color: Color, size: androidx.compose.ui.unit.Dp) {
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .border(1.5.dp, skColor(SkRole.PAGE_SWATCH_FRAME), CircleShape)
    )
}

/** The colour picker as a sheet. [onReset] sends the colour back to its default. */
@Composable
internal fun SkColorSheet(
    title: String,
    isOpened: Boolean,
    initial: Color,
    onPick: (Color) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    ConfigurableSheet(
        title = title.asStringSource(),
        isOpened = isOpened,
        onDismiss = onDismiss,
        headerActions = {
            TransparentIconActionButton(
                MyIcons.close,
                contentDescription = Res.string.close.asStringSource(),
                onClick = onDismiss,
            )
        }
    ) {
        ColorPickerContent(
            initial = initial,
            onPick = onPick,
            onReset = {
                onReset()
                onDismiss()
            },
        )
    }
}

private val PALETTE = listOf(
    0xFFFFFF00, 0xFFFFC107, 0xFFFF9800, 0xFFFF5722, 0xFFF44336, 0xFFE91E63,
    0xFF9C27B0, 0xFF673AB7, 0xFF3F51B5, 0xFF2196F3, 0xFF00BCD4, 0xFF009688,
    0xFF4CAF50, 0xFF8BC34A, 0xFFCDDC39, 0xFF795548, 0xFF607D8B, 0xFF9E9E9E,
    0xFFFFFFFF, 0xFFBDBDBD, 0xFF757575, 0xFF424242, 0xFF212121, 0xFF000000,
).map { Color(it) }

@Composable
private fun ColorPickerContent(
    initial: Color,
    onPick: (Color) -> Unit,
    onReset: () -> Unit,
) {
    var current by remember { mutableStateOf(initial) }
    var hexText by remember { mutableStateOf(skHexString(initial)) }

    fun update(color: Color, fromHexField: Boolean = false) {
        current = color
        if (!fromHexField) {
            hexText = skHexString(color)
        }
        onPick(color)
    }

    val scrollState = rememberScrollState()
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // live preview + hex input
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(48.dp)
                    .clip(myShapes.defaultRounded)
                    .background(current)
                    .border(1.dp, myColors.onSurface / 0.3f, myShapes.defaultRounded)
            )
            Spacer(Modifier.width(12.dp))
            MyTextField(
                text = hexText,
                onTextChange = { newText ->
                    hexText = newText
                    parseHexColor(newText)?.let { update(it, fromHexField = true) }
                },
                placeholder = "#AARRGGBB",
                modifier = Modifier.weight(1f),
            )
        }
        // RGB channel sliders
        val argb = current.toArgb()
        val red = (argb shr 16) and 0xFF
        val green = (argb shr 8) and 0xFF
        val blue = argb and 0xFF
        ChannelSlider(
            label = "R",
            value = red,
            brush = Brush.horizontalGradient(
                listOf(Color(0, green, blue), Color(255, green, blue))
            ),
            onChange = { update(Color(it, green, blue)) },
        )
        ChannelSlider(
            label = "G",
            value = green,
            brush = Brush.horizontalGradient(
                listOf(Color(red, 0, blue), Color(red, 255, blue))
            ),
            onChange = { update(Color(red, it, blue)) },
        )
        ChannelSlider(
            label = "B",
            value = blue,
            brush = Brush.horizontalGradient(
                listOf(Color(red, green, 0), Color(red, green, 255))
            ),
            onChange = { update(Color(red, green, it)) },
        )
        // preset palette
        PALETTE.chunked(6).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { color ->
                    Box(
                        Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(color)
                            .border(
                                width = if (color == current) 2.dp else 1.dp,
                                color = if (color == current) {
                                    myColors.primary
                                } else {
                                    myColors.onSurface / 0.3f
                                },
                                shape = CircleShape,
                            )
                            .clickable { update(color) }
                    )
                }
            }
        }
        // back to the role's default
        ActionButton(
            text = SkS.colourResetOne.text(),
            onClick = onReset,
        )
        Spacer(Modifier.height(8.dp))
    }
}

private fun parseHexColor(text: String): Color? {
    val hex = text.trim().removePrefix("#")
    if (hex.length != 6 && hex.length != 8) {
        return null
    }
    val parsed = hex.toULongOrNull(16) ?: return null
    val argb = if (hex.length == 6) {
        parsed or 0xFF000000UL
    } else {
        parsed
    }
    return Color(argb.toLong())
}

@Composable
private fun ChannelSlider(
    label: String,
    value: Int,
    brush: Brush,
    onChange: (Int) -> Unit,
) {
    fun positionToValue(x: Float, width: Int): Int {
        if (width <= 0) return 0
        return ((x / width) * 255f).roundToInt().coerceIn(0, 255)
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            label,
            fontSize = myTextSizes.base,
            modifier = Modifier.width(20.dp),
        )
        BoxWithConstraints(
            Modifier
                .weight(1f)
                .height(28.dp)
                .clip(myShapes.defaultRounded)
                .background(brush)
                .border(1.dp, myColors.onSurface / 0.2f, myShapes.defaultRounded)
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        onChange(positionToValue(offset.x, size.width))
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        onChange(positionToValue(change.position.x, size.width))
                    }
                }
        ) {
            val maxWidthPx = constraints.maxWidth
            val thumbX = ((value / 255f) * maxWidthPx).roundToInt()
                .coerceIn(0, (maxWidthPx - 3).coerceAtLeast(0))
            Box(
                Modifier
                    .offset { IntOffset(thumbX, 0) }
                    .fillMaxHeight()
                    .width(3.dp)
                    .background(myColors.onBackground)
            )
        }
        Spacer(Modifier.width(8.dp))
        Text(
            value.toString(),
            fontSize = myTextSizes.base,
            modifier = Modifier.width(32.dp),
        )
    }
}

private const val FONT_SAMPLE_TEXT = "AaIiMmOoQqWw 012 白い熊相撲道"

/** The font picker as a sheet: every font drawn in its own glyphs, and "Add a font…". */
@Composable
internal fun SkFontSheet(
    isOpened: Boolean,
    value: String,
    onPick: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    // bumped after an import so the option list is re-read from disk
    var fontsVersion by remember { mutableIntStateOf(0) }
    val fontOptions = remember(fontsVersion) {
        ShiroikumaFonts.availableFonts(context)
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            val imported = ShiroikumaFonts.import(context, uri)
            if (imported != null) {
                fontsVersion++
                onPick(imported)
            }
        }
    }
    ConfigurableSheet(
        title = SkS.font.source(),
        isOpened = isOpened,
        onDismiss = onDismiss,
        headerActions = {
            TransparentIconActionButton(
                MyIcons.close,
                contentDescription = Res.string.close.asStringSource(),
                onClick = onDismiss,
            )
        }
    ) {
            val scrollState = rememberScrollState()
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
            ) {
                for (option in fontOptions) {
                    val selected = option.fileName == value
                    // each font's name and sample drawn in its own glyphs
                    val family = ShiroikumaFonts.fontFamily(context, option.fileName)
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable {
                                onPick(option.fileName)
                                onDismiss()
                            }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                option.displayName,
                                fontSize = myTextSizes.lg,
                                fontFamily = family,
                            )
                            WithContentAlpha(0.75f) {
                                Text(
                                    FONT_SAMPLE_TEXT,
                                    fontSize = myTextSizes.base,
                                    fontFamily = family,
                                )
                            }
                        }
                        if (selected) {
                            MyIcon(
                                MyIcons.check, null,
                                Modifier
                                    .padding(4.dp)
                                    .size(16.dp)
                            )
                        }
                    }
                    FontRowDivider()
                }
                PrimaryMainActionButton(
                    text = SkS.fontAdd.text(),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    onClick = { importLauncher.launch(arrayOf("*/*")) },
                )
                Spacer(Modifier.height(8.dp))
            }
        }
    }

@Composable
private fun FontRowDivider() {
    Spacer(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(skColor(SkRole.MENU_DIVIDER))
    )
}

@Composable
internal fun SkValueSlider(
    value: Int,
    min: Int,
    max: Int,
    onChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val range = (max - min).coerceAtLeast(1)
    fun positionToValue(x: Float, width: Int): Int {
        if (width <= 0) return min
        return (min + (x / width) * range).roundToInt().coerceIn(min, max)
    }
    BoxWithConstraints(
        modifier
            .height(28.dp)
            .pointerInput(min, max) {
                detectTapGestures { offset ->
                    onChange(positionToValue(offset.x, size.width))
                }
            }
            .pointerInput(min, max) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    onChange(positionToValue(change.position.x, size.width))
                }
            }
    ) {
        val maxWidthPx = constraints.maxWidth
        val fraction = (value - min).toFloat() / range
        val thumbSizePx = with(LocalDensity.current) { 16.dp.roundToPx() }
        val thumbX = ((fraction * (maxWidthPx - thumbSizePx)).roundToInt()).coerceAtLeast(0)
        // track
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth()
                .height(4.dp)
                .clip(myShapes.defaultRounded)
                .background(skColor(SkRole.PAGE_SLIDER_TRACK))
        )
        // filled part
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .fillMaxWidth(fraction)
                .height(4.dp)
                .clip(myShapes.defaultRounded)
                .background(skColor(SkRole.PAGE_SLIDER))
        )
        // thumb
        Box(
            Modifier
                .align(Alignment.CenterStart)
                .offset { IntOffset(thumbX, 0) }
                .size(16.dp)
                .clip(CircleShape)
                .background(skColor(SkRole.PAGE_SLIDER))
        )
    }
}

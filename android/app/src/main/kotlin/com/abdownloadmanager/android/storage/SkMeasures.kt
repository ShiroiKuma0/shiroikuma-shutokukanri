package com.abdownloadmanager.android.storage

import androidx.compose.runtime.Composable
import com.abdownloadmanager.android.ui.LocalShiroikumaUi
import com.abdownloadmanager.shared.ui.theme.sk.SkText

/**
 * 白い熊: the measures of the filters above the download list — each a role on the UI page
 * ("Filters"), stored as whole steps in [ShiroikumaUiModel.measures] (absent = the default).
 * A measure's value is `steps * step`, in dp or as a fraction.
 */
enum class SkMeasure(
    val key: String,
    val label: SkText,
    val min: Int,
    val max: Int,
    val default: Int,
    val step: Float,
    val percent: Boolean = false,
) {
    CHIP_FRAME_OFF("filter_chip_frame_off", SkText("Frame of a chip that is off", "オフのチップの枠"), 1, 16, 5, 0.25f),
    CHIP_FRAME_ON("filter_chip_frame_on", SkText("Frame of a chip that is on", "オンのチップの枠"), 2, 24, 12, 0.25f),
    GLOW_WIDTH("filter_glow_width", SkText("Width of the glow", "光の幅"), 0, 24, 10, 1f),
    GLOW_STRENGTH("filter_glow_strength", SkText("Strength of the glow", "光の強さ"), 0, 200, 100, 0.01f, true),
    BAR_HEIGHT("filter_bar_height", SkText("Height of the share bar", "割合バーの高さ"), 2, 16, 7, 1f),
    BAR_CHOSEN_HEIGHT("filter_bar_chosen_height", SkText("Height of the chosen segment", "選択中の区間の高さ"), 2, 24, 12, 1f),
    BAR_DIM("filter_bar_dim", SkText("Other segments while one is chosen", "選択中以外の区間の濃さ"), 0, 100, 38, 0.01f, true),
    BADGE_SIZE("filter_badge_size", SkText("Size of the badge", "数字バッジの大きさ"), 10, 32, 18, 1f),
    PANEL_FRAME("filter_panel_frame", SkText("Frame of the fold-under", "展開部の枠"), 0, 16, 5, 0.25f),
    ;

    fun valueOf(steps: Int): Float = steps.coerceIn(min, max) * step

    fun label(steps: Int): String =
        if (percent) "${steps}%" else {
            val v = valueOf(steps)
            (if (v == v.toInt().toFloat()) "${v.toInt()}" else "$v") + " dp"
        }
}

/** The measure as it is set now: dp for sizes, 0–2 for a percentage. */
@Composable
fun skMeasure(m: SkMeasure): Float = m.valueOf(LocalShiroikumaUi.current.measures[m.key] ?: m.default)

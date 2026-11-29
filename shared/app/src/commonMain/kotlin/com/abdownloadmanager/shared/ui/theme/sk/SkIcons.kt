package com.abdownloadmanager.shared.ui.theme.sk

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp
import ir.amirab.util.compose.IconSource

/**
 * The icons upstream's set has no glyph for: outline icons on a 24-unit grid, drawn here so that
 * a section of the UI page shows what it is about. They are masks — the colour comes from the
 * role where the icon is used.
 */
object SkIcons {
    private fun icon(name: String, build: ImageVector.Builder.() -> Unit): IconSource =
        IconSource.VectorIconSource(
            ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply(build).build(),
            requiredTint = true,
        )

    private fun ImageVector.Builder.line(width: Float = 2f, block: PathBuilder.() -> Unit) {
        path(
            fill = null,
            stroke = SolidColor(Color.Black),
            strokeLineWidth = width,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round,
            pathBuilder = block,
        )
    }

    private fun ImageVector.Builder.solid(block: PathBuilder.() -> Unit) {
        path(fill = SolidColor(Color.Black), pathFillType = PathFillType.NonZero, pathBuilder = block)
    }

    private fun PathBuilder.roundRect(l: Float, t: Float, r: Float, b: Float, c: Float) {
        moveTo(l + c, t)
        lineTo(r - c, t)
        arcTo(c, c, 0f, false, true, r, t + c)
        lineTo(r, b - c)
        arcTo(c, c, 0f, false, true, r - c, b)
        lineTo(l + c, b)
        arcTo(c, c, 0f, false, true, l, b - c)
        lineTo(l, t + c)
        arcTo(c, c, 0f, false, true, l + c, t)
        close()
    }

    private fun PathBuilder.dot(x: Float, y: Float, r: Float) {
        moveTo(x - r, y)
        arcTo(r, r, 0f, true, true, x + r, y)
        arcTo(r, r, 0f, true, true, x - r, y)
        close()
    }

    /** A button: an outlined pill with its label line. */
    val pill = icon("skPill") {
        line { roundRect(2.5f, 7f, 21.5f, 17f, 5f) }
        line { moveTo(8f, 12f); lineTo(16f, 12f) }
    }

    /** A switch: an outlined pill with the dot at the right. */
    val toggle = icon("skToggle") {
        line { roundRect(2.5f, 7f, 21.5f, 17f, 5f) }
        solid { dot(16.5f, 12f, 2.6f) }
    }

    /** A top bar: a screen with its bar marked off. */
    val bar = icon("skBar") {
        line { roundRect(3f, 4f, 21f, 20f, 2.5f) }
        line { moveTo(3f, 9f); lineTo(21f, 9f) }
        line { moveTo(6.5f, 6.5f); lineTo(10f, 6.5f) }
    }

    /** A dialog: a panel with two lines of text and its button. */
    val dialog = icon("skDialog") {
        line { roundRect(3f, 5f, 21f, 19f, 2.5f) }
        line { moveTo(7f, 9.5f); lineTo(17f, 9.5f) }
        line { moveTo(7f, 13f); lineTo(13f, 13f) }
        line { roundRect(13.5f, 14.5f, 18.5f, 16.5f, 1f) }
    }

    /** A text field: a box with the cursor in it. */
    val field = icon("skField") {
        line { roundRect(2.5f, 7f, 21.5f, 17f, 2.5f) }
        line { moveTo(7f, 9.5f); lineTo(7f, 14.5f) }
        line { moveTo(10f, 14.5f); lineTo(13f, 14.5f) }
    }

    /** Layout: three rows with the space between them measured. */
    val layout = icon("skLayout") {
        line { moveTo(4f, 5f); lineTo(15f, 5f) }
        line { moveTo(4f, 12f); lineTo(15f, 12f) }
        line { moveTo(4f, 19f); lineTo(15f, 19f) }
        line { moveTo(19.5f, 6f); lineTo(19.5f, 18f) }
        line { moveTo(17.5f, 8f); lineTo(19.5f, 6f); lineTo(21.5f, 8f) }
        line { moveTo(17.5f, 16f); lineTo(19.5f, 18f); lineTo(21.5f, 16f) }
    }

    /** A brief message: a speech bubble with a line in it. */
    val toast = icon("skToast") {
        line {
            moveTo(5.5f, 5f)
            lineTo(18.5f, 5f)
            arcTo(2.5f, 2.5f, 0f, false, true, 21f, 7.5f)
            lineTo(21f, 13.5f)
            arcTo(2.5f, 2.5f, 0f, false, true, 18.5f, 16f)
            lineTo(11f, 16f)
            lineTo(7f, 19.5f)
            lineTo(7f, 16f)
            lineTo(5.5f, 16f)
            arcTo(2.5f, 2.5f, 0f, false, true, 3f, 13.5f)
            lineTo(3f, 7.5f)
            arcTo(2.5f, 2.5f, 0f, false, true, 5.5f, 5f)
            close()
        }
        line { moveTo(7.5f, 10.5f); lineTo(16.5f, 10.5f) }
    }

    /** Maintenance: a spanner. */
    val spanner = icon("skSpanner") {
        line {
            moveTo(14.5f, 6.5f)
            arcTo(4.2f, 4.2f, 0f, false, false, 9.3f, 11.7f)
            lineTo(3.8f, 17.2f)
            arcTo(2.1f, 2.1f, 0f, false, false, 6.8f, 20.2f)
            lineTo(12.3f, 14.7f)
            arcTo(4.2f, 4.2f, 0f, false, false, 17.5f, 9.5f)
            lineTo(15f, 12f)
            lineTo(12f, 9f)
            close()
        }
    }

    /** A colour: a drop. */
    val drop = icon("skDrop") {
        line {
            moveTo(12f, 3.5f)
            curveTo(12f, 3.5f, 5.5f, 10.5f, 5.5f, 14.5f)
            arcTo(6.5f, 6.5f, 0f, false, false, 18.5f, 14.5f)
            curveTo(18.5f, 10.5f, 12f, 3.5f, 12f, 3.5f)
            close()
        }
    }
}

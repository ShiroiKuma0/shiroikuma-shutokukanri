package com.abdownloadmanager.android.util

import android.app.ActivityManager
import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.util.TypedValue
import android.view.Gravity
import android.widget.TextView
import android.widget.Toast
import androidx.compose.ui.graphics.toArgb
import com.abdownloadmanager.android.storage.ShiroikumaUiSettings
import com.abdownloadmanager.shared.ui.theme.sk.SkPalette
import com.abdownloadmanager.shared.ui.theme.sk.SkRole
import java.io.File

/**
 * 白い熊: every brief message ("flash") of the app in the black-yellow look — the Messages and
 * hints colours of the UI page (ground, frame, text), the app's font, a rounded frame. Replaces
 * the plain grey system Toast.
 *
 * Android draws a toast of an app's own look only while the app is in front; when a message
 * arrives with the app in the background, the system's plain toast is the only kind it shows.
 */
object SkToast {
    fun show(context: Context, text: String, long: Boolean = true) {
        val app = context.applicationContext
        if (Looper.myLooper() != Looper.getMainLooper()) {
            Handler(Looper.getMainLooper()).post { show(app, text, long) }
            return
        }
        make(app, text, long).show()
    }

    /** The toast itself, unshown — on the main thread. */
    fun make(context: Context, text: String, long: Boolean = true): Toast {
        val app = context.applicationContext
        val duration = if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
        if (!inFront()) return Toast.makeText(app, text, duration)
        val model = runCatching {
            org.koin.java.KoinJavaComponent.get<ShiroikumaUiSettings>(ShiroikumaUiSettings::class.java).data.value
        }.getOrNull()
        val palette = SkPalette(
            model?.let { m -> SkRole.entries.mapNotNull { r -> m.roleOverride(r)?.let { r.key to it } }.toMap() }
                ?: emptyMap()
        )
        val density = app.resources.displayMetrics.density
        val view = TextView(app).apply {
            this.text = text
            setTextColor(palette[SkRole.TOAST_TEXT].toArgb())
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f * (model?.textSizeScale ?: 1f))
            model?.fontFile?.takeIf { it.isNotEmpty() }?.let { name ->
                runCatching { Typeface.createFromFile(File(ShiroikumaFonts.fontsDir(app), name)) }
                    .getOrNull()?.let { typeface = it }
            }
            val h = (18 * density).toInt()
            val v = (11 * density).toInt()
            setPadding(h, v, h, v)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = 22 * density
                setColor(palette[SkRole.TOAST_GROUND].toArgb())
                setStroke((2 * density).toInt(), palette[SkRole.TOAST_FRAME].toArgb())
            }
        }
        @Suppress("DEPRECATION")
        return Toast(app).apply {
            this.duration = duration
            this.view = view
            setGravity(Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL, 0, (96 * density).toInt())
        }
    }

    private fun inFront(): Boolean {
        val info = ActivityManager.RunningAppProcessInfo()
        ActivityManager.getMyMemoryState(info)
        return info.importance <= ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
    }
}

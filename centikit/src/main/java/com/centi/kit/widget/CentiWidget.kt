package com.centi.kit.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Bundle
import android.widget.RemoteViews
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toArgb
import com.centi.kit.R
import com.centi.kit.look.Look
import com.centi.kit.look.LookStore
import com.centi.kit.look.palette
import com.centi.kit.theme.NmColors
import com.centi.kit.theme.WallpaperColors
import com.centi.kit.theme.nmColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * A home screen widget in the shared Centi look. It redraws when it is placed or resized, when the
 * system's refresh comes round, and as soon as the theme changes in any Centi app.
 */
abstract class CentiWidget : AppWidgetProvider() {
    /** Draws the widget at [size]. Runs off the main thread. */
    abstract suspend fun draw(context: Context, colors: NmColors, size: WidgetSize): RemoteViews

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) = inBackground { drawAll(context, ids, sync = true) }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle?) =
        inBackground { drawAll(context, intArrayOf(id), sync = false) }

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == LookStore.ACTION_LOOK_CHANGED) inBackground { drawAll(context, ids(context), sync = true) }
        else super.onReceive(context, intent)
    }

    private fun ids(context: Context) =
        AppWidgetManager.getInstance(context).getAppWidgetIds(ComponentName(context, this::class.java)) ?: IntArray(0)

    /** Redraws every copy of this widget now. Cheap when there are none. */
    suspend fun refresh(context: Context) = drawAll(context, ids(context), sync = false)

    private suspend fun drawAll(context: Context, ids: IntArray, sync: Boolean) {
        if (ids.isEmpty()) return
        val manager = AppWidgetManager.getInstance(context)
        val store = LookStore.get(context)
        if (sync) withTimeoutOrNull(3_000) { store.sync() }
        WallpaperColors.refresh(context)
        val colors = colorsFor(context, store.current)
        ids.forEach { id ->
            runCatching { manager.updateAppWidget(id, draw(context, colors, WidgetSize.of(manager.getAppWidgetOptions(id)))) }
        }
    }

    /** Keeps the receiver alive until [work] is done; a receiver gets about ten seconds. */
    private fun inBackground(work: suspend () -> Unit) {
        // Null when a test calls the widget directly.
        val pending = runCatching { goAsync() }.getOrNull()
        scope.launch {
            try {
                withTimeoutOrNull(9_000) { work() }
            } finally {
                runCatching { pending?.finish() }
            }
        }
    }

    companion object {
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

        fun colorsFor(context: Context, look: Look): NmColors {
            val dark = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
            return nmColors(look.theme.palette(dark), look.accent, look.pureBlack)
        }
    }
}

/** The room a widget has, in dp, as it is shown upright. */
data class WidgetSize(val width: Int, val height: Int) {
    companion object {
        fun of(options: Bundle?): WidgetSize = WidgetSize(
            options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0,
            options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0,
        )
    }
}

/** Fills a widget's card: its ImageView [id] shows a white rounded shape that takes the colour. */
fun RemoteViews.tint(id: Int, color: Color) = setInt(id, "setColorFilter", color.toArgb())

fun RemoteViews.text(id: Int, text: CharSequence, color: Color) {
    setTextViewText(id, text)
    setTextColor(id, color.toArgb())
}

/** The card behind a widget: the theme's page with a hairline edge. */
fun RemoteViews.card(colors: NmColors) {
    tint(R.id.widget_card, colors.surface)
    // The tint is painted over white, so a see-through hairline is mixed with the card first.
    tint(R.id.widget_edge, colors.divider.compositeOver(colors.surface))
}

/** [this] cropped square to [px] with rounded corners, or round when [corner] is half of it. */
fun Bitmap.rounded(px: Int, corner: Float): Bitmap {
    val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
    val soft = if (config == Bitmap.Config.HARDWARE) copy(Bitmap.Config.ARGB_8888, false) ?: this else this
    val scale = px / minOf(width, height).toFloat()
    val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    paint.shader = BitmapShader(soft, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
        setLocalMatrix(Matrix().apply {
            setScale(scale, scale)
            postTranslate((px - width * scale) / 2f, (px - height * scale) / 2f)
        })
    }
    Canvas(out).drawRoundRect(RectF(0f, 0f, px.toFloat(), px.toFloat()), corner, corner, paint)
    return out
}

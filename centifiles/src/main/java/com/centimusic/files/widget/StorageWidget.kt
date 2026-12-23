package com.centimusic.files.widget

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Environment
import android.os.StatFs
import android.widget.RemoteViews
import androidx.compose.ui.graphics.toArgb
import com.centi.kit.theme.NmColors
import com.centi.kit.widget.CentiWidget
import com.centi.kit.widget.WidgetSize
import com.centi.kit.widget.card
import com.centi.kit.widget.text
import com.centimusic.files.MainActivity
import com.centimusic.files.R
import com.centimusic.files.data.StorageStats
import com.centimusic.files.data.formatSize
import kotlin.math.roundToInt

/** How full the phone is, as a ring, with the free space beside it. Needs no permission. */
class StorageWidget : CentiWidget() {
    override suspend fun draw(context: Context, colors: NmColors, size: WidgetSize): RemoteViews =
        views(context, colors, StatFs(Environment.getExternalStorageDirectory().path).let { StorageStats(it.totalBytes, it.availableBytes) })

    companion object {
        /** Tells the app to open on the storage tab. */
        const val EXTRA_STORAGE = "open_storage"

        fun views(context: Context, colors: NmColors, stats: StorageStats): RemoteViews {
            val used = stats.usedFraction
            val percent = (used * 100).roundToInt()
            return RemoteViews(context.packageName, R.layout.widget_storage).apply {
                card(colors)
                setImageViewBitmap(R.id.widget_ring, ring(context, used, colors))
                text(R.id.widget_percent, "$percent%", colors.textPrimary)
                text(R.id.widget_free, "${formatSize(stats.free)} free", colors.textPrimary)
                text(R.id.widget_used, "of ${formatSize(stats.total)}", colors.textSecondary)
                setContentDescription(R.id.widget_percent, "$percent percent used")
                setOnClickPendingIntent(
                    R.id.widget_root,
                    PendingIntent.getActivity(
                        context, 0,
                        Intent(context, MainActivity::class.java).putExtra(EXTRA_STORAGE, true).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                    ),
                )
            }
        }

        private fun ring(context: Context, used: Float, colors: NmColors): Bitmap {
            val density = context.resources.displayMetrics.density
            val px = (56 * density).roundToInt().coerceAtLeast(1)
            val stroke = 6 * density
            val out = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = stroke; strokeCap = Paint.Cap.ROUND }
            val area = RectF(stroke / 2, stroke / 2, px - stroke / 2, px - stroke / 2)
            val canvas = Canvas(out)
            canvas.drawArc(area, 0f, 360f, false, paint.apply { color = colors.surfaceHigh.toArgb() })
            if (used > 0f) canvas.drawArc(area, -90f, 360f * used, false, paint.apply { color = colors.accent.toArgb() })
            return out
        }
    }
}

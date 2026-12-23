package com.centimusic.files.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import com.centi.kit.look.Look
import com.centi.kit.look.ThemeMode
import com.centi.kit.widget.CentiWidget
import com.centimusic.files.data.StorageStats
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Draws the home screen widget as a launcher would, on a grey wallpaper. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xhdpi")
class WidgetTest {
    private val app = RuntimeEnvironment.getApplication()

    private fun shoot(name: String, shots: List<Triple<Int, Int, RemoteViews>>) {
        val d = app.resources.displayMetrics.density
        val gap = (16 * d).toInt()
        val sheet = Bitmap.createBitmap((372 * d).toInt(), shots.sumOf { (it.second * d).toInt() + gap } + gap, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet).apply { drawColor(0xFF6E7B8B.toInt()) }
        var y = gap.toFloat()
        shots.forEach { (w, h, views) ->
            val view = views.apply(app, FrameLayout(app))
            val (pw, ph) = (w * d).toInt() to (h * d).toInt()
            view.measure(View.MeasureSpec.makeMeasureSpec(pw, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(ph, View.MeasureSpec.EXACTLY))
            view.layout(0, 0, pw, ph)
            canvas.save(); canvas.translate(gap.toFloat(), y); view.draw(canvas); canvas.restore()
            y += ph + gap
        }
        File("build/screenshots").mkdirs()
        File("build/screenshots/$name.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private fun colors(theme: ThemeMode) = CentiWidget.colorsFor(app, Look(theme))

    private fun one(theme: ThemeMode, w: Int, h: Int, free: Long) = Triple(w, h, StorageWidget.views(app, colors(theme), StorageStats(128_000_000_000, free)))

    @Test fun widgets() = shoot(
        "97_widget_storage",
        listOf(one(ThemeMode.NOTHING_DARK, 260, 76, 40_600_000_000), one(ThemeMode.ZEN, 180, 72, 3_100_000_000), one(ThemeMode.OCEAN, 340, 110, 90_000_000_000)),
    )
}

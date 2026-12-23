package com.centimusic.player.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import com.centi.kit.look.Look
import com.centi.kit.look.ThemeMode
import com.centi.kit.widget.CentiWidget
import com.centi.kit.widget.WidgetSize
import com.centi.kit.widget.rounded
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

    private val song = WidgetSong("1", "Midnight Circuit and a long name", "Nova Reyes", playing = true)
    private val cover = Bitmap.createBitmap(300, 200, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFB3472F.toInt()) }.rounded(256, 41f)

    private fun one(theme: ThemeMode, w: Int, h: Int, song: WidgetSong? = this.song, cover: Bitmap? = this.cover) =
        Triple(w, h, PlayerWidget.views(app, colors(theme), WidgetSize(w, h), song, cover))

    @Test fun widgets() = shoot(
        "97_widget_player",
        listOf(
            one(ThemeMode.IRON_MAN, 340, 72), one(ThemeMode.NOTHING_LIGHT, 340, 72, song.copy(playing = false), null), one(ThemeMode.NEON, 340, 120),
            one(ThemeMode.WINTER, 250, 72), one(ThemeMode.REGGAE, 180, 64), one(ThemeMode.EMO, 340, 72, null, null),
        ),
    )
}

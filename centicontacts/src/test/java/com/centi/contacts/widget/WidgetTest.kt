package com.centi.contacts.widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.View
import android.widget.FrameLayout
import android.widget.RemoteViews
import com.centi.kit.look.Look
import com.centi.kit.look.ThemeMode
import com.centi.kit.widget.CentiWidget
import com.centi.kit.widget.WidgetSize
import com.centi.contacts.data.Contact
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

    private val people = listOf("Aki Tanaka", "Claire Dunn", "Dad", "Zoë Martin", "Alexandrina Featherstonehaugh", "Kofi Mensah")
        .mapIndexed { i, name -> Contact(i + 1L, "k$i", name, null, true, "+44 20 7946 095$i") }

    private fun one(theme: ThemeMode, w: Int, h: Int, people: List<Contact>? = this.people) =
        Triple(w, h, FavouritesWidget.views(app, colors(theme), WidgetSize(w, h), people) { null })

    @Test fun widgets() = shoot(
        "97_widget_favourites",
        listOf(
            one(ThemeMode.IRON_MAN, 340, 92), one(ThemeMode.NOTHING_LIGHT, 300, 176), one(ThemeMode.KAWAII, 170, 92),
            one(ThemeMode.EMO, 340, 84, emptyList()), one(ThemeMode.ZEN, 340, 84, null),
        ),
    )
}

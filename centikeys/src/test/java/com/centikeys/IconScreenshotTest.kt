package com.centikeys

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import org.robolectric.RuntimeEnvironment
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.io.FileOutputStream

/** The launcher icon's layers drawn as a launcher would (round mask, and the themed version), saved to build/screenshots. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class IconScreenshotTest {
    @Test
    fun launcherIcon() {
        val ctx = RuntimeEnvironment.getApplication()
        val px = 432
        val out = Bitmap.createBitmap(px * 3 + 80, px + 40, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(Color.rgb(90, 90, 96))
        fun layer(id: Int, tint: Int? = null): Bitmap {
            val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
            val d = ctx.getDrawable(id)!!.mutate()
            d.setBounds(0, 0, px, px)
            if (tint != null) d.setTint(tint)
            d.draw(Canvas(b))
            return b
        }
        fun masked(x: Float, round: Boolean, layers: List<Bitmap>) {
            canvas.save()
            val p = Path()
            // The visible area is the middle 72/108 of the layers.
            val inset = px * 18f / 108f
            if (round) p.addCircle(x + px / 2f, 20f + px / 2f, px / 2f - inset, Path.Direction.CW)
            else p.addRoundRect(x + inset, 20f + inset, x + px - inset, 20f + px - inset, 70f, 70f, Path.Direction.CW)
            canvas.clipPath(p)
            layers.forEach { canvas.drawBitmap(it, x, 20f, Paint(Paint.ANTI_ALIAS_FLAG)) }
            canvas.restore()
        }
        val bg = layer(R.drawable.ic_launcher_background)
        val fg = layer(R.drawable.ic_launcher_foreground)
        masked(20f, round = true, layers = listOf(bg, fg))
        masked(px + 40f, round = false, layers = listOf(bg, fg))
        // Themed icon: monochrome layer tinted on a tonal tile.
        val tile = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.rgb(214, 227, 255)) }
        masked(px * 2 + 60f, round = true, layers = listOf(tile, layer(R.drawable.ic_launcher_monochrome, Color.rgb(20, 40, 90))))
        val dir = File("build/screenshots").apply { mkdirs() }
        FileOutputStream(File(dir, "icon.png")).use { out.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }
}

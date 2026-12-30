package com.centi.kit.components

import androidx.compose.foundation.shape.GenericShape
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.centi.kit.theme.WallpaperPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.pow
import kotlin.math.sin

private const val TURN = 2f * PI.toFloat()

/** A circle with [lobes] soft scallops; it reaches [r] at the tip of each. */
fun cookie(c: Offset, r: Float, lobes: Int, turn: Float, depth: Float = 0.055f * 8f / lobes + 0.015f): Path = Path().apply {
    val n = lobes * 14
    for (i in 0 until n) {
        val a = i * 2f * PI.toFloat() / n
        val d = r * (1f - depth + depth * cos(a * lobes))
        val x = c.x + d * cos(a + turn)
        val y = c.y + d * sin(a + turn)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** One of four small shapes: a scalloped circle, a dot, a soft square and a four-leaf blob. */
fun DrawScope.wallShape(at: Offset, r: Float, i: Int, color: Color, alpha: Float = 1f, turn: Float = i * 0.7f) {
    when (abs(i) % 4) {
        0 -> drawPath(cookie(at, r, 8, turn, 0.1f), color, alpha)
        1 -> drawCircle(color, r * 0.72f, at, alpha)
        2 -> rotate(turn * 57.3f, at) { drawRoundRect(color, at - Offset(r * 0.75f, r * 0.75f), Size(r * 1.5f, r * 1.5f), CornerRadius(r * 0.45f), alpha = alpha) }
        else -> drawPath(cookie(at, r, 4, turn, 0.17f), color, alpha)
    }
}

/** Distance from the middle at angle [a] for one of five soft shapes; 1 is the furthest any reaches. */
private fun outline(shape: Int, a: Float): Float = when (shape.mod(5)) {
    0 -> 0.94f + 0.06f * cos(12f * a)
    1 -> 0.83f + 0.17f * cos(4f * a)
    2 -> 0.84f / (cos(a).pow(4) + sin(a).pow(4)).pow(0.25f)
    3 -> 0.90f + 0.10f * cos(8f * a)
    else -> 0.86f + 0.14f * cos(5f * a)
}

/** A soft shape that keeps melting into the next one, once every whole number of [phase]. */
fun morph(c: Offset, r: Float, phase: Float, turn: Float): Path = Path().apply {
    val from = floor(phase).toInt()
    // Rests on each shape for half the time, then eases over.
    val p = ((phase - from - 0.5f) / 0.5f).coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }
    val n = 144
    for (i in 0 until n) {
        val a = i * TURN / n
        val d = r * (outline(from, a) * (1f - p) + outline(from + 1, a) * p)
        val x = c.x + d * cos(a + turn)
        val y = c.y + d * sin(a + turn)
        if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
}

/** The part after the decimal point: a clock that starts again every whole number. */
fun part(x: Float) = x - floor(x)

/** A fixed random number for item [i]. */
internal fun spread(i: Int, salt: Int) = part(sin(i * 12.9898f + salt * 78.233f) * 43758.547f)

/** Little shapes rising through [area], turning and swaying as they go. */
fun DrawScope.wallFloaters(one: Color, two: Color, area: Rect, n: Int, t: Float, level: Float, alpha: Float) {
    for (i in 0 until n) {
        val life = part(spread(i, 1) + t * (0.035f + 0.045f * spread(i, 2)))
        val x = area.left + area.width * spread(i, 3) + sin(t * (0.5f + spread(i, 4)) + i) * 14f * density
        val y = area.bottom - area.height * life
        val r = (5f + 9f * spread(i, 5)) * density * (1f + 0.35f * level)
        val fade = (sin(life * PI.toFloat()) * 1.6f).coerceIn(0f, 1f)
        wallShape(Offset(x, y), r, i, if (i % 3 == 1) two else one, alpha * fade, t * (0.5f + spread(i, 6)) * (if (i % 2 == 0) 1f else -1f) + i)
    }
}

/** The Wallpaper theme's backdrop: the page with two large scalloped shapes at its corners. */
fun DrawScope.wallpaperScene(p: WallpaperPalette, intensity: Float) {
    drawRect(p.page)
    val r = size.minDimension
    drawPath(cookie(Offset(size.width * 0.98f, size.height * 0.1f), r * 0.36f, 12, 0.3f), p.soft, 0.45f * intensity)
    drawPath(cookie(Offset(0f, size.height * 0.86f), r * 0.42f, 8, 0.1f), p.soft2, 0.38f * intensity)
}

/** A little scalloped fellow that sways and blinks; [t] is time in seconds. */
fun DrawScope.wallpaperMascot(t: Float, p: WallpaperPalette) {
    val r = size.minDimension * 0.42f
    val at = center + Offset(0f, r * 0.06f * sin(t * 4f))
    drawPath(cookie(at, r, 8, 0.25f * sin(t * 2f)), p.accent)
    val eye = if (t % 3.2f < 0.14f) 0.2f else 1f
    for (s in listOf(-1f, 1f)) drawOval(p.onAccent, at + Offset(s * r * 0.22f - r * 0.07f, -r * 0.14f - r * 0.09f * eye), Size(r * 0.14f, r * 0.18f * eye))
    drawArc(p.onAccent, 20f, 140f, false, at + Offset(-r * 0.2f, -r * 0.1f), Size(r * 0.4f, r * 0.34f), style = Stroke(r * 0.07f, cap = StrokeCap.Round))
}

/** An eight-lobed scalloped circle, to clip small tiles with. */
val CookieShape: Shape = GenericShape { size, _ -> addPath(cookie(Offset(size.width / 2f, size.height / 2f), size.minDimension / 2f, 8, 0f, 0.09f)) }

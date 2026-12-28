package com.centi.kit.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.centi.kit.theme.WallpaperPalette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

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

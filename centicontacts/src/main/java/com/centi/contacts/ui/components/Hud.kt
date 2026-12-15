package com.centi.contacts.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centi.contacts.ui.theme.NmTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The contact's picture inside CentiDial's HUD: the same dotted rings, ticks and red marker as its
 * call screen, turning slowly. Red in Iron Man, white or black in the Nothing themes.
 */
@Composable
fun HudPortrait(photoUri: String?, size: Dp, modifier: Modifier = Modifier, animate: Boolean = true) {
    val colors = NmTheme.colors
    var time by remember { mutableFloatStateOf(0f) }
    if (animate) LaunchedEffect(Unit) {
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                time += (now - last) / 1_000_000_000f * 0.22f
                last = now
            }
        }
    }
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val unit = this.size.minDimension / 2f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val ink = colors.hud
            val accent = if (colors.hud == colors.accent) colors.gold else colors.accent
            val dot = (unit / 100f).coerceIn(0.9.dp.toPx(), 1.7.dp.toPx())
            drawHud(c, unit, dot, time, ink, accent)
        }
        PersonPicture(photoUri, size * 0.62f, accentDot = true)
    }
}

private fun DrawScope.dotAt(c: Offset, r: Float, deg: Float, radius: Float, color: Color, alpha: Float) {
    if (alpha <= 0.01f) return
    val a = deg * PI.toFloat() / 180f
    drawCircle(color, radius = radius, center = Offset(c.x + r * cos(a), c.y + r * sin(a)), alpha = alpha.coerceIn(0f, 1f))
}

private fun DrawScope.dotArc(c: Offset, r: Float, start: Float, sweep: Float, step: Float, radius: Float, color: Color, alpha: Float) {
    val n = (sweep / step).toInt()
    for (k in 0..n) dotAt(c, r, start + k * step, radius, color, alpha)
}

/** CentiDial's HUD orbit in its calm, connected state. */
private fun DrawScope.drawHud(c: Offset, unit: Float, dot: Float, t: Float, ink: Color, accent: Color) {
    val breathe = 0.5f + 0.5f * sin(t * 4f)
    // Inner ring hugging the picture, drifting backwards.
    dotArc(c, unit * 0.67f, -t * 12f, 356f, 4f, dot * 0.7f, ink, 0.22f + 0.1f * breathe)
    // Three arc segments turning clockwise, heavier dots at their ends, a red marker leading one.
    val segStart = t * 26f
    for (s in 0 until 3) {
        val start = segStart + s * 120f
        dotArc(c, unit * 0.75f, start, 72f, 2.4f, dot * 0.85f, ink, 0.55f)
        dotAt(c, unit * 0.75f, start, dot * 1.5f, ink, 0.9f)
        dotAt(c, unit * 0.75f, start + 72f, dot * 1.5f, ink, 0.9f)
    }
    dotAt(c, unit * 0.75f, segStart + 78f, dot * 1.8f, accent, 1f)
    // Dashed ring turning the other way.
    val dashStart = -t * 44f
    for (d in 0 until 24) dotArc(c, unit * 0.84f, dashStart + d * 15f, 6f, 3f, dot * 0.75f, ink, 0.38f)
    // Outer scale: fine dots, major ticks every 30°, corner brackets.
    dotArc(c, unit * 0.95f, 0f, 357f, 3f, dot * 0.55f, ink, 0.16f)
    for (k in 0 until 12) for (j in 0 until 3) dotAt(c, unit * (0.89f + j * 0.035f), k * 30f, dot * 0.7f, ink, 0.55f)
    for (k in 0 until 4) dotArc(c, unit * 0.99f, 45f + k * 90f - 9f, 18f, 3f, dot, ink, 0.75f)
}

package com.centimusic.player.ui.themes

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Nothing Dark: pure black, white and grey, one red light. */
object Nd {
    val Black = Color(0xFF000000)
    val Card = Color(0xFF111111)
    val Raised = Color(0xFF1C1C1C)
    val White = Color(0xFFFFFFFF)
    val Muted = Color(0xFF9A9A9A)
    val Faint = Color(0xFF7A7A7A)
    val Line = Color(0xFF262626)
    val Red = Color(0xFFE8222F)
}

/** Nothing Light: clean off-white paper, ink black, the same red. */
object Nl {
    val Paper = Color(0xFFF2F2F0)
    val Card = Color(0xFFFFFFFF)
    val Raised = Color(0xFFE6E6E3)
    val Ink = Color(0xFF0D0D0D)
    val Muted = Color(0xFF5F5F5F)
    val Faint = Color(0xFF6E6E6B)
    val Line = Color(0xFFDADAD6)
    val Red = Color(0xFFD71921)
}

/** A regular grid of round dots across the whole area, [step] apart. */
fun DrawScope.drawDotGrid(color: Color, step: Float, radius: Float, alpha: Float, top: Float = 0f) {
    val pts = ArrayList<Offset>()
    var y = top + step / 2f
    while (y < size.height) {
        var x = (size.width % step) / 2f + step / 2f
        while (x < size.width) {
            pts.add(Offset(x, y))
            x += step
        }
        y += step
    }
    drawPoints(pts, PointMode.Points, color, strokeWidth = radius * 2f, cap = StrokeCap.Round, alpha = alpha)
}

/**
 * The Nothing hero scene, kept quiet: one thin ring with a few ticks, an ink arc that grows with
 * the music ([level]) and the red dot going slowly round it. [halftone] and [step] are unused,
 * kept so older callers still compile.
 */
@Suppress("UNUSED_PARAMETER")
fun DrawScope.drawNothingScene(
    c: Offset,
    radius: Float,
    ink: Color,
    red: Color,
    t: Float,
    level: Float = 0f,
    halftone: Boolean = false,
    step: Float = 12f * density,
) {
    val hair = 1f * density
    drawCircle(ink, radius, c, alpha = 0.22f, style = Stroke(hair))
    drawCircle(ink, radius * 0.7f, c, alpha = 0.08f, style = Stroke(hair))
    // Twelve short ticks outside the ring, like a watch face.
    for (i in 0 until 12) {
        val a = i * PI.toFloat() / 6f
        val r0 = radius * 1.08f
        val r1 = radius * (if (i % 3 == 0) 1.18f else 1.13f)
        drawLine(ink, Offset(c.x + cos(a) * r0, c.y + sin(a) * r0), Offset(c.x + cos(a) * r1, c.y + sin(a) * r1), strokeWidth = hair, alpha = if (i % 3 == 0) 0.5f else 0.25f)
    }
    // The level arc from 12 o'clock.
    val sweep = 36f + 220f * level.coerceIn(0f, 1f)
    drawArc(ink, -90f, sweep, false, Offset(c.x - radius, c.y - radius), Size(radius * 2f, radius * 2f), style = Stroke(2.5f * density, cap = StrokeCap.Round))
    // The red dot, once round every 12 s.
    val a = (t / 12f) * 2f * PI.toFloat() - PI.toFloat() / 2f
    val rp = Offset(c.x + cos(a) * radius, c.y + sin(a) * radius)
    drawCircle(red, 7f * density, rp, alpha = 0.18f)
    drawCircle(red, 3.5f * density, rp)
}

/**
 * Nothing mascot, "Pip": a round little head in headphones, drawn in clean ink lines. Its pill
 * eyes glance about and blink, its feet tap and a red light blinks on the right earcup.
 */
fun DrawScope.nothingMascot(t: Float, ink: Color, red: Color, face: Color) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    val sway = sin(t * tau * 0.7f) * 5f
    val bob = abs(sin(t * tau * 0.7f)) * h * 0.04f
    val line = (w * 0.04f).coerceAtLeast(1f)
    rotate(sway, Offset(w / 2f, h * 0.92f)) {
        val c = Offset(w / 2f, h * 0.5f - bob)
        val r = w * 0.3f
        // Feet, tapping in turn.
        for (side in listOf(-1f, 1f)) {
            val lift = ((sin(t * tau * 1.4f + if (side < 0) 0f else PI.toFloat()) + 1f) / 2f) * h * 0.04f
            val x = c.x + side * r * 0.42f
            drawLine(ink, Offset(x, c.y + r * 0.95f), Offset(x + side * w * 0.03f, h * 0.93f - lift), line, StrokeCap.Round)
        }
        // Head.
        drawCircle(face, r, c)
        drawCircle(ink, r, c, style = Stroke(line))
        // Headphone band and earcups.
        drawArc(ink, 200f, 140f, false, Offset(c.x - r * 1.18f, c.y - r * 1.18f), Size(r * 2.36f, r * 2.36f), style = Stroke(line, cap = StrokeCap.Round))
        for (side in listOf(-1f, 1f)) {
            val cup = Size(w * 0.11f, h * 0.2f)
            drawRoundRect(ink, Offset(c.x + side * r * 1.05f - cup.width / 2f, c.y - cup.height * 0.55f), cup, CornerRadius(cup.width / 2f))
        }
        val blink = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * 5f))
        drawCircle(red, w * 0.03f, Offset(c.x + r * 1.05f, c.y - h * 0.15f), alpha = blink)
        // Eyes: two upright pills that glance and blink.
        val look = when ((t / 1.6f).toInt() % 4) { 1 -> -1f; 3 -> 1f; else -> 0f } * r * 0.12f
        val closed = (t % 3.3f) < 0.14f
        val eh = if (closed) line else r * 0.36f
        for (side in listOf(-1f, 1f)) {
            val ex = c.x + side * r * 0.32f + look
            drawLine(ink, Offset(ex, c.y - eh / 2f), Offset(ex, c.y + eh / 2f), strokeWidth = line * 1.7f, cap = StrokeCap.Round)
        }
        // A small smile.
        drawArc(ink, 20f, 140f, false, Offset(c.x - r * 0.22f + look * 0.5f, c.y + r * 0.18f), Size(r * 0.44f, r * 0.3f), style = Stroke(line * 0.9f, cap = StrokeCap.Round))
    }
}

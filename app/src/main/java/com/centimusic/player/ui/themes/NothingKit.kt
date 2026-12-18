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
 * The Nothing scenery: a dot grid with a large ring of grid-aligned dots around [c] (they light
 * up near the ring and swell with [level]), a breathing light strip on the ring and a red dot
 * orbiting it. [halftone] fills the disc with printed halftone dots instead (Nothing Light).
 */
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
    val dot = step * 0.16f
    val band = radius * (0.16f + 0.08f * level)
    val lit = ArrayList<Offset>()
    val dim = ArrayList<Offset>()
    var y = step / 2f
    while (y < size.height) {
        var x = (size.width % step) / 2f + step / 2f
        while (x < size.width) {
            val d = hypot(x - c.x, y - c.y)
            val near = 1f - abs(d - radius) / band
            if (near > 0f) {
                // Brighter towards the ring's centre line, with a slow travelling shimmer.
                val ang = kotlin.math.atan2(y - c.y, x - c.x)
                val shimmer = 0.5f + 0.5f * sin(ang * 3f - t * 1.4f)
                val r = dot * (1.2f + 1.4f * near * (0.6f + 0.4f * shimmer))
                drawCircle(ink, r, Offset(x, y), alpha = (0.25f + 0.7f * near) * (0.55f + 0.45f * shimmer))
            } else if (halftone && d < radius) {
                // Printed halftone: dots grow towards the lower left of the disc.
                val f = ((c.x - x) + (y - c.y)) / (radius * 2f) + 0.5f
                drawCircle(ink, dot * (0.6f + 1.8f * f.coerceIn(0f, 1f)), Offset(x, y), alpha = 0.55f)
            } else if (d < radius) {
                lit.add(Offset(x, y))
            } else {
                dim.add(Offset(x, y))
            }
            x += step
        }
        y += step
    }
    drawPoints(dim, PointMode.Points, ink, strokeWidth = dot * 2f, cap = StrokeCap.Round, alpha = 0.10f)
    drawPoints(lit, PointMode.Points, ink, strokeWidth = dot * 2f, cap = StrokeCap.Round, alpha = 0.22f)
    // A light strip on the outside of the ring: three rounded segments that breathe in turn.
    val stripR = radius + band + step * 0.9f
    for (k in 0 until 3) {
        val breathe = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * 1.8f - k * 1.2f))
        drawArc(
            ink,
            startAngle = 200f + k * 34f,
            sweepAngle = 24f,
            useCenter = false,
            topLeft = Offset(c.x - stripR, c.y - stripR),
            size = Size(stripR * 2f, stripR * 2f),
            alpha = breathe,
            style = Stroke(width = dot * 2.6f, cap = StrokeCap.Round),
        )
    }
    // The red dot circling the ring.
    val a = t * 0.5f
    val rp = Offset(c.x + cos(a) * radius, c.y + sin(a) * radius)
    drawCircle(red, dot * 5f, rp, alpha = 0.22f)
    drawCircle(red, dot * 2.6f, rp)
}

/**
 * Nothing mascot: a little dot-matrix screen-face. Its eyes glance about and blink, its mouth is
 * a dotted equalizer bouncing to the beat and a red light blinks on its antenna.
 */
fun DrawScope.nothingDotBotMascot(t: Float, ink: Color, red: Color, face: Color) {
    val w = size.width
    val h = size.height
    val tilt = sin(t * 2f * PI.toFloat() * 0.7f) * 7f
    val bob = abs(sin(t * 2f * PI.toFloat() * 0.7f)) * h * 0.05f
    rotate(tilt, Offset(w / 2f, h * 0.9f)) {
        val side = w * 0.74f
        val left = (w - side) / 2f
        val top = h * 0.2f - bob
        // Antenna with the red light.
        val ax = left + side * 0.72f
        drawLine(ink, Offset(ax, top), Offset(ax + w * 0.06f, top - h * 0.12f), w * 0.03f, StrokeCap.Round)
        val blink = 0.4f + 0.6f * (0.5f + 0.5f * sin(t * 6f))
        drawCircle(red, w * 0.075f, Offset(ax + w * 0.06f, top - h * 0.14f), alpha = 0.25f * blink)
        drawCircle(red, w * 0.045f, Offset(ax + w * 0.06f, top - h * 0.14f), alpha = blink)
        // Head: a rounded screen.
        drawRoundRect(face, Offset(left, top), Size(side, side), CornerRadius(side * 0.26f))
        drawRoundRect(ink, Offset(left, top), Size(side, side), CornerRadius(side * 0.26f), style = Stroke(w * 0.035f))
        // A 7×7 dot matrix inside.
        val n = 7
        val cell = side * 0.78f / n
        val ox = left + side * 0.11f + cell / 2f
        val oy = top + side * 0.11f + cell / 2f
        val look = when ((t / 1.3f).toInt() % 4) { 1 -> -1; 3 -> 1; else -> 0 }
        val closed = (t % 3.1f) < 0.16f
        val beat = t * 7f
        for (row in 0 until n) for (col in 0 until n) {
            val eyeCol = col - look
            val isEye = (eyeCol == 1 || eyeCol == 2 || eyeCol == 4 || eyeCol == 5) &&
                (if (closed) row == 2 else row in 1..2)
            val mouthCol = col in 1..5
            val bar = 1 + ((sin(beat + col * 1.7f) + 1f) * 1.1f).toInt().coerceAtMost(2)
            val isMouth = mouthCol && row >= n - bar && row >= 4
            val p = Offset(ox + col * cell, oy + row * cell)
            if (isEye || isMouth) {
                drawCircle(ink, cell * 0.36f, p)
            } else {
                drawCircle(ink, cell * 0.2f, p, alpha = 0.16f)
            }
        }
    }
}

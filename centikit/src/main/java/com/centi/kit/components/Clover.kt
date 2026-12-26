package com.centi.kit.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Clover's colours: night fading into leaf green, with pale sage lines. */
object Clover {
    val Night = Color(0xFF11170A)
    val Bg = Color(0xFF141B0D)
    val Card = Color(0xFF1F2A18)
    val Raised = Color(0xFF2A3822)
    val Ink = Color(0xFFF1F5E6)
    val Muted = Color(0xFFC0CFB1)
    val Faint = Color(0xFFA8BA9A)
    val Line = Color(0xFF34452B)
    val Sage = Color(0xFFB5D3A1)
    val Stem = Color(0xFF7FB58C)
    val Butter = Color(0xFFEFE4A0)
    val Deep = Color(0xFF3C6A37)
    val Leaf = Color(0xFF457A40)
}

private const val TURN = (2 * PI).toFloat()

/** Four heart-shaped leaves round [c], each [r] long; [rotDeg] turns them. */
fun cloverPath(c: Offset, r: Float, rotDeg: Float = 0f): Path = Path().apply {
    for (k in 0 until 4) {
        val a = (45f + 90f * k + rotDeg) * PI.toFloat() / 180f
        val ux = cos(a) * r
        val uy = sin(a) * r
        fun x(u: Float, v: Float) = c.x + ux * u - uy * v
        fun y(u: Float, v: Float) = c.y + uy * u + ux * v
        fun curve(u1: Float, v1: Float, u2: Float, v2: Float, u3: Float, v3: Float) = cubicTo(x(u1, v1), y(u1, v1), x(u2, v2), y(u2, v2), x(u3, v3), y(u3, v3))
        moveTo(x(0.04f, 0f), y(0.04f, 0f))
        curve(0.18f, -0.14f, 0.38f, -0.46f, 0.68f, -0.45f)
        curve(1.00f, -0.44f, 1.08f, -0.12f, 0.84f, 0f)
        curve(1.08f, 0.12f, 1.00f, 0.44f, 0.68f, 0.45f)
        curve(0.38f, 0.46f, 0.18f, 0.14f, 0.04f, 0f)
        close()
    }
}

/** A clover filled with [color], or in outline when [line] (its width) is given. */
fun DrawScope.clover(c: Offset, r: Float, color: Color, alpha: Float = 1f, rotDeg: Float = 0f, line: Float? = null, stem: Boolean = false) {
    if (stem) {
        val s = Path().apply { moveTo(c.x, c.y); quadraticTo(c.x + r * 0.02f, c.y + r * 0.7f, c.x + r * 0.24f, c.y + r * 1.25f) }
        drawPath(s, color, alpha, Stroke(line ?: (r * 0.1f), cap = StrokeCap.Round))
    }
    drawPath(cloverPath(c, r, rotDeg), color, alpha, if (line == null) androidx.compose.ui.graphics.drawscope.Fill else Stroke(line, join = StrokeJoin.Round))
}

/** Two thin squares, one inside the other, with small handles on the corners. */
fun DrawScope.cloverFrame(c: Offset, half: Float, color: Color, alpha: Float, gap: Float = half * 0.09f) {
    val w = 1f * density
    drawRect(color, Offset(c.x - half, c.y - half), Size(half * 2, half * 2), alpha, Stroke(w))
    val inner = half - gap
    drawRect(color, Offset(c.x - inner, c.y - inner), Size(inner * 2, inner * 2), alpha * 0.8f, Stroke(w))
    val s = (half * 0.05f).coerceAtLeast(2.5f * density)
    for (x in listOf(-1f, 1f)) for (y in listOf(-1f, 1f)) {
        drawRect(color, Offset(c.x + x * half - s, c.y + y * half - s), Size(s * 2, s * 2), alpha, Stroke(w * 1.8f))
    }
}

/**
 * The Clover scene: a night-to-leaf fade crossed by fine lines, with a framed clover at [at]
 * (none when null). [bottom] is the colour it fades to; keep it dark behind small text.
 */
fun DrawScope.cloverScene(intensity: Float, bottom: Color = Color(0xFF294420), at: Offset? = Offset(size.width * 0.5f, size.height * 0.46f), half: Float = size.minDimension * 0.22f, t: Float = 0f, level: Float = 0f) {
    val w = size.width
    val h = size.height
    val line = 1f * density
    drawRect(Brush.verticalGradient(0f to Clover.Night, 0.35f to Color(0xFF1A260F), 1f to bottom))
    // Long sweeping curves.
    fun sweep(x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, a: Float) =
        drawPath(Path().apply { moveTo(w * x0, h * y0); quadraticTo(w * x1, h * y1, w * x2, h * y2) }, Clover.Stem, a * intensity, Stroke(line))
    sweep(0f, 0.30f, 0.42f, 0.08f, 1f, 0.06f, 0.28f)
    sweep(0f, 0.79f, 0.45f, 0.86f, 1f, 0.90f, 0.30f)
    // A dashed centre line that stops at the frame.
    val x = at?.x ?: (w * 0.5f)
    val dash = PathEffect.dashPathEffect(floatArrayOf(9f * density, 7f * density))
    if (at == null) {
        drawLine(Clover.Stem, Offset(x, 0f), Offset(x, h), line, pathEffect = dash, alpha = 0.22f * intensity)
    } else {
        drawLine(Clover.Stem, Offset(x, 0f), Offset(x, at.y - half), line, pathEffect = dash, alpha = 0.4f * intensity)
        drawLine(Clover.Stem, Offset(x, at.y + half), Offset(x, h), line, pathEffect = dash, alpha = 0.3f * intensity)
        cloverFrame(at, half, Clover.Stem, 0.6f * intensity)
        for (s in listOf(-1f, 1f)) drawLine(Clover.Stem, Offset(at.x + s * half * 0.78f, at.y), Offset(at.x + s * half * 1.42f, at.y), line, alpha = 0.4f * intensity)
        drawCircle(Clover.Stem, half * (0.47f + 0.02f * level), at, 0.45f * intensity, Stroke(line))
        drawCircle(Clover.Stem, half * (0.53f + 0.04f * level), at, 0.22f * intensity, Stroke(line))
        clover(Offset(at.x, at.y - half * 0.03f), half * (0.36f + 0.02f * level), Clover.Sage, 0.75f * intensity, 4f * sin(t * 0.8f), line = 1.2f * density, stem = true)
    }
    // Low circles, where there is room below the frame.
    if (h < w) return
    drawCircle(Clover.Sage, w * 0.18f, Offset(w * 0.86f, h * 0.93f), 0.22f * intensity, Stroke(line))
    drawCircle(Clover.Sage, w * 0.045f, Offset(w * 0.70f, h * 0.875f), 0.28f * intensity, Stroke(line))
}

/** The Clover mascot: a smiling four-leaf clover swaying on its stem; [t] is time in seconds. */
fun DrawScope.cloverMascot(t: Float) {
    val w = size.width
    val h = size.height
    val sway = sin(t * TURN * 0.4f)
    val bob = abs(sin(t * TURN * 0.8f))
    val c = Offset(w * (0.5f + 0.03f * sway), h * (0.43f - 0.03f * bob))
    val r = w * 0.38f
    val stem = Path().apply { moveTo(c.x, c.y); quadraticTo(w * 0.49f, h * 0.75f, w * 0.58f, h * 0.96f) }
    drawPath(stem, Clover.Leaf, style = Stroke(w * 0.055f, cap = StrokeCap.Round))
    clover(c, r, Clover.Sage, rotDeg = 7f * sway)
    clover(c, r, Clover.Leaf, rotDeg = 7f * sway, line = w * 0.022f)
    // A pale round face in the middle, so it reads at any size.
    drawCircle(Clover.Ink, r * 0.40f, c)
    val blink = (t * 0.45f) % 1f > 0.93f
    for (s in listOf(-1f, 1f)) {
        val e = Offset(c.x + s * r * 0.15f, c.y - r * 0.05f)
        if (blink) drawLine(Clover.Night, Offset(e.x - r * 0.05f, e.y), Offset(e.x + r * 0.05f, e.y), w * 0.018f, StrokeCap.Round)
        else drawCircle(Clover.Night, r * 0.055f, e)
    }
    drawArc(Clover.Night, 20f, 140f, false, Offset(c.x - r * 0.10f, c.y + r * 0.02f), Size(r * 0.20f, r * 0.14f), style = Stroke(w * 0.018f, cap = StrokeCap.Round))
}

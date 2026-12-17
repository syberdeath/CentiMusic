package com.centimusic.messages.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * CentiMessage's emblem in CentiMusic's other themes, so Dark, Light and Reggae don't show the
 * JARVIS power cell: a red moon with a crow (Dark), a cherry blossom (Light), a spinning vinyl in
 * red, gold and green (Reggae). [charge] 0–1 fills them in while loading; [spin] is in degrees.
 * Original line art.
 */

internal val RgRed = Color(0xFFFF3030)
internal val RgGold = Color(0xFFFFD600)
internal val RgGreen = Color(0xFF00C853)

/** Dark (Emo): a red moon with craters, a crow across it and two falling petals. */
internal fun DrawScope.emoEmblem(accent: Color, charge: Float, pulse: Float, spin: Float) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.38f * pulse * charge), Color.Transparent), c, r), r, c)
    val mr = r * 0.56f
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFF4D63), Color(0xFFD0102E), Color(0xFF6A0014)), center = c - Offset(mr * 0.3f, mr * 0.3f), radius = mr * 1.4f),
        radius = mr, center = c, alpha = 0.25f + 0.75f * charge,
    )
    for ((x, y, cr) in listOf(Triple(-0.35f, -0.2f, 0.16f), Triple(0.25f, 0.1f, 0.22f), Triple(-0.05f, 0.45f, 0.12f))) {
        drawCircle(Color(0xFF5A0012), radius = mr * cr, center = c + Offset(mr * x, mr * y), alpha = 0.4f * charge)
    }
    // A thin ring around the moon.
    drawCircle(accent.copy(alpha = 0.35f * charge), r * 0.74f, c, style = Stroke(r * 0.02f))
    // A crow crossing the moon.
    val at = c + Offset(-mr * 0.1f, -mr * 0.05f)
    val span = mr * 0.5f
    val crow = Path().apply {
        moveTo(at.x - span, at.y - span * 0.15f)
        quadraticTo(at.x - span * 0.45f, at.y - span * 0.5f, at.x, at.y)
        quadraticTo(at.x + span * 0.45f, at.y - span * 0.5f, at.x + span, at.y - span * 0.15f)
        quadraticTo(at.x + span * 0.45f, at.y - span * 0.25f, at.x, at.y + span * 0.12f)
        quadraticTo(at.x - span * 0.45f, at.y - span * 0.25f, at.x - span, at.y - span * 0.15f)
        close()
    }
    drawPath(crow, Color(0xFF050505), alpha = 0.92f * charge)
    // Petals drifting around it.
    rotate(spin * 0.25f, c) {
        for (k in 0 until 3) {
            val a = (k * 120f + 30f) * PI.toFloat() / 180f
            val p = Offset(c.x + cos(a) * r * 0.86f, c.y + sin(a) * r * 0.86f)
            rotate(k * 70f + 20f, p) {
                drawOval(accent, topLeft = Offset(p.x - r * 0.07f, p.y - r * 0.035f), size = Size(r * 0.14f, r * 0.07f), alpha = 0.8f * charge)
            }
        }
    }
}

/** Light (Zen): a five-petal cherry blossom; the petals open one by one with [charge]. */
internal fun DrawScope.zenEmblem(accent: Color, charge: Float, pulse: Float, spin: Float) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    val blossom = Color(0xFFF4A7B0)
    val pale = Color(0xFFF9D3D8)
    drawCircle(Brush.radialGradient(listOf(blossom.copy(alpha = 0.35f * pulse), Color.Transparent), c, r), r, c)
    drawCircle(Color(0xFF171717).copy(alpha = 0.12f), r * 0.86f, c, style = Stroke(r * 0.015f))
    val open = if (charge >= 1f) 5 else (charge * 5f).toInt()
    rotate(spin * 0.15f, c) {
        for (p in 0 until 5) {
            val a = (p * 72f - 90f) * PI.toFloat() / 180f
            val pc = Offset(c.x + cos(a) * r * 0.36f, c.y + sin(a) * r * 0.36f)
            drawCircle(if (p % 2 == 0) blossom else pale, r * 0.3f, pc, alpha = if (p < open) 1f else 0.25f)
            // A little notch at each petal tip.
            val tip = Offset(c.x + cos(a) * r * 0.62f, c.y + sin(a) * r * 0.62f)
            drawCircle(Color.White, r * 0.045f, tip, alpha = if (p < open) 0.9f else 0.3f)
        }
    }
    drawCircle(accent, r * 0.13f, c)
    for (k in 0 until 5) {
        val a = (k * 72f - 54f) * PI.toFloat() / 180f
        drawLine(accent.copy(alpha = 0.8f), c, Offset(c.x + cos(a) * r * 0.22f, c.y + sin(a) * r * 0.22f), r * 0.025f, StrokeCap.Round)
    }
    drawCircle(Color(0xFFFFF2B0), r * 0.05f, c)
}

/** Reggae: a vinyl record with a red, gold and green label; it turns while loading. */
internal fun DrawScope.reggaeEmblem(charge: Float, pulse: Float, spin: Float) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    drawCircle(Brush.radialGradient(listOf(RgGold.copy(alpha = 0.28f * pulse * charge), Color.Transparent), c, r), r, c)
    val vr = r * 0.8f
    drawCircle(Color(0xFF0B0D0B), vr, c)
    for (k in 1..5) drawCircle(Color.White.copy(alpha = 0.06f), vr * (0.45f + k * 0.1f), c, style = Stroke(r * 0.012f))
    // Charge ring: red, gold, green thirds that light up in turn.
    val ring = listOf(RgRed, RgGold, RgGreen)
    for (i in 0 until 3) {
        val lit = charge >= 1f || i < (charge * 3f).toInt() + 1
        drawArc(
            ring[i].copy(alpha = if (lit) 0.95f else 0.2f),
            startAngle = -90f + i * 120f + 4f, sweepAngle = 112f, useCenter = false,
            topLeft = Offset(c.x - vr, c.y - vr), size = Size(vr * 2, vr * 2),
            style = Stroke(r * 0.06f, cap = StrokeCap.Round),
        )
    }
    rotate(spin, c) {
        // A glint across the grooves.
        drawArc(Color.White.copy(alpha = 0.12f), -40f, 30f, false, Offset(c.x - vr * 0.75f, c.y - vr * 0.75f), Size(vr * 1.5f, vr * 1.5f), style = Stroke(r * 0.05f))
        // Label in three bands.
        val lr = vr * 0.38f
        drawArc(RgRed, 180f, 180f, true, Offset(c.x - lr, c.y - lr), Size(lr * 2, lr * 2))
        drawArc(RgGreen, 0f, 180f, true, Offset(c.x - lr, c.y - lr), Size(lr * 2, lr * 2))
        drawRect(RgGold, topLeft = Offset(c.x - lr * 0.98f, c.y - lr * 0.22f), size = Size(lr * 1.96f, lr * 0.44f))
    }
    drawCircle(Color(0xFF0B0D0B), r * 0.05f, c)
}

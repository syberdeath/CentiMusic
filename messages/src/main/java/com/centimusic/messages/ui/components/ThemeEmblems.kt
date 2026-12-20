package com.centimusic.messages.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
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

/**
 * Nothing: a dot-matrix speech bubble inside a dotted ring; the dots fill in with [charge] and one
 * red dot travels round the ring.
 */
internal fun DrawScope.nothingEmblem(ink: Color, red: Color, charge: Float, pulse: Float, spin: Float) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    val n = 48
    for (i in 0 until n) {
        val a = i * 2f * PI.toFloat() / n
        val lit = i < (charge * n).toInt() || charge >= 1f
        drawCircle(ink, r * 0.028f, Offset(c.x + cos(a) * r * 0.88f, c.y + sin(a) * r * 0.88f), alpha = if (lit) 0.75f else 0.18f)
    }
    // A 7×5 dot bubble with a tail, three "typing" dots inside.
    val cell = r * 0.17f
    val ox = c.x - cell * 3f
    val oy = c.y - cell * 2.3f
    for (row in 0 until 5) for (col in 0 until 7) {
        val edge = row == 0 || row == 4 || col == 0 || col == 6
        val corner = (row == 0 || row == 4) && (col == 0 || col == 6)
        if (!edge || corner) continue
        drawCircle(ink, cell * 0.26f, Offset(ox + col * cell, oy + row * cell))
    }
    drawCircle(ink, cell * 0.26f, Offset(ox + cell, oy + 5f * cell))
    for (k in 0 until 3) {
        val on = ((spin / 120f).toInt() % 3) == k
        drawCircle(if (on) red else ink, cell * (if (on) 0.34f else 0.26f), Offset(ox + (2 + k) * cell, oy + 2f * cell), alpha = if (on) 1f else 0.6f)
    }
    val a = spin * PI.toFloat() / 180f - PI.toFloat() / 2f
    drawCircle(red, r * 0.06f * (0.85f + 0.15f * pulse), Offset(c.x + cos(a) * r * 0.88f, c.y + sin(a) * r * 0.88f))
}

/** Neon: concentric glowing rings in magenta, violet and cyan around a neon speech bubble. */
internal fun DrawScope.neonEmblem(charge: Float, pulse: Float, spin: Float) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    val magenta = Color(0xFFFF2BD6)
    val violet = Color(0xFF8A5CFF)
    val cyan = Color(0xFF21E6FF)
    drawCircle(Brush.radialGradient(listOf(magenta.copy(alpha = 0.3f * pulse), Color.Transparent), c, r), r, c)
    val rings = listOf(magenta to 0.86f, violet to 0.72f, cyan to 0.58f)
    for ((k, ring) in rings.withIndex()) {
        val (col, f) = ring
        val sweep = 360f * charge.coerceIn(0.05f, 1f)
        val start = spin * (if (k % 2 == 0) 1f else -1.4f) - 90f
        val tl = Offset(c.x - r * f, c.y - r * f)
        val sz = Size(r * f * 2f, r * f * 2f)
        drawArc(col, start, sweep, false, tl, sz, alpha = 0.18f, style = Stroke(r * 0.09f, cap = StrokeCap.Round))
        drawArc(col, start, sweep, false, tl, sz, style = Stroke(r * 0.03f, cap = StrokeCap.Round))
    }
    // Bubble.
    val bubble = Path().apply {
        addRoundRect(androidx.compose.ui.geometry.RoundRect(c.x - r * 0.3f, c.y - r * 0.22f, c.x + r * 0.3f, c.y + r * 0.16f, androidx.compose.ui.geometry.CornerRadius(r * 0.12f)))
        moveTo(c.x - r * 0.12f, c.y + r * 0.16f)
        lineTo(c.x - r * 0.2f, c.y + r * 0.3f)
        lineTo(c.x - r * 0.02f, c.y + r * 0.16f)
    }
    drawPath(bubble, magenta, alpha = 0.25f, style = Stroke(r * 0.08f))
    drawPath(bubble, Color.White, style = Stroke(r * 0.025f))
}

/** Lo-fi Café: a coffee cup seen from the side, steam curling up, a ring of beans filling in. */
internal fun DrawScope.cafeEmblem(charge: Float, pulse: Float, spin: Float) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    val ink = Color(0xFF3A2A21)
    val caramel = Color(0xFFB8652B)
    drawCircle(Color(0xFFEBDDC9), r * 0.92f, c)
    val beans = 10
    for (i in 0 until beans) {
        val lit = i < (charge * beans).toInt() || charge >= 1f
        val a = (i * 36f + spin * 0.3f) * PI.toFloat() / 180f
        val p = Offset(c.x + cos(a) * r * 0.8f, c.y + sin(a) * r * 0.8f)
        rotate(i * 36f + spin * 0.3f + 90f, p) {
            drawOval(if (lit) caramel else Color(0xFFD9C7B0), Offset(p.x - r * 0.07f, p.y - r * 0.045f), Size(r * 0.14f, r * 0.09f))
        }
    }
    // Cup.
    val cup = Path().apply {
        moveTo(c.x - r * 0.34f, c.y - r * 0.12f)
        lineTo(c.x + r * 0.34f, c.y - r * 0.12f)
        lineTo(c.x + r * 0.26f, c.y + r * 0.34f)
        lineTo(c.x - r * 0.26f, c.y + r * 0.34f)
        close()
    }
    drawPath(cup, Color(0xFFFBF4EA))
    drawPath(cup, ink, style = Stroke(r * 0.05f))
    drawArc(ink, -90f, 180f, false, Offset(c.x + r * 0.24f, c.y - r * 0.04f), Size(r * 0.24f, r * 0.24f), style = Stroke(r * 0.05f))
    drawLine(caramel, Offset(c.x - r * 0.3f, c.y - r * 0.02f), Offset(c.x + r * 0.3f, c.y - r * 0.02f), r * 0.05f)
    // Steam.
    for (k in -1..1) {
        val x0 = c.x + k * r * 0.14f
        val steam = Path().apply {
            moveTo(x0, c.y - r * 0.2f)
            cubicTo(x0 - r * 0.08f, c.y - r * 0.3f, x0 + r * 0.08f, c.y - r * 0.38f, x0, c.y - r * 0.5f)
        }
        drawPath(steam, ink, alpha = 0.35f + 0.4f * pulse, style = Stroke(r * 0.035f, cap = StrokeCap.Round))
    }
}

/** Galaxy: a ringed planet with a little moon orbiting it, stars filling in with the charge. */
internal fun DrawScope.galaxyEmblem(charge: Float, pulse: Float, spin: Float) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    val purple = Color(0xFFB65CFF)
    val blue = Color(0xFF5CC8FF)
    drawCircle(Brush.radialGradient(listOf(purple.copy(alpha = 0.35f * pulse), Color.Transparent), c, r), r, c)
    val stars = 12
    for (i in 0 until stars) {
        val lit = i < (charge * stars).toInt() || charge >= 1f
        val a = i * 30f * PI.toFloat() / 180f
        drawCircle(if (lit) Color.White else Color(0xFF3A3E70), r * (if (i % 3 == 0) 0.035f else 0.022f), Offset(c.x + cos(a) * r * 0.88f, c.y + sin(a) * r * 0.88f))
    }
    drawCircle(Brush.linearGradient(listOf(Color(0xFFFF7AC8), Color(0xFF7A3CFF)), Offset(c.x - r * 0.3f, c.y - r * 0.3f), Offset(c.x + r * 0.3f, c.y + r * 0.3f)), r * 0.3f, c)
    rotate(-20f, c) {
        drawOval(blue, Offset(c.x - r * 0.56f, c.y - r * 0.1f), Size(r * 1.12f, r * 0.2f), style = Stroke(r * 0.04f))
    }
    val a = spin * PI.toFloat() / 180f
    drawCircle(Color.White, r * 0.07f, Offset(c.x + cos(a) * r * 0.62f, c.y + sin(a) * r * 0.62f * 0.55f))
}

/** Jazz Noir: a spinning record with a gold label and a gold ring that fills in with the charge. */
internal fun DrawScope.jazzEmblem(charge: Float, pulse: Float, spin: Float) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    val gold = Color(0xFFD4AF37)
    val wine = Color(0xFF7A1E2C)
    drawCircle(Brush.radialGradient(listOf(gold.copy(alpha = 0.18f * pulse), Color.Transparent), c, r), r, c)
    drawArc(gold, -90f, 360f * charge.coerceIn(0.05f, 1f), false, Offset(c.x - r * 0.9f, c.y - r * 0.9f), Size(r * 1.8f, r * 1.8f), style = Stroke(r * 0.04f, cap = StrokeCap.Round))
    drawCircle(Color(0xFF0B0908), r * 0.76f, c)
    for (k in 1..4) drawCircle(gold, r * (0.4f + 0.08f * k), c, alpha = 0.18f, style = Stroke(r * 0.012f))
    rotate(spin, c) {
        drawArc(Color.White, -40f, 50f, false, Offset(c.x - r * 0.66f, c.y - r * 0.66f), Size(r * 1.32f, r * 1.32f), alpha = 0.16f, style = Stroke(r * 0.04f))
    }
    drawCircle(wine, r * 0.28f, c)
    drawCircle(gold, r * 0.28f, c, style = Stroke(r * 0.03f))
    drawCircle(gold, r * 0.04f, c)
}

/** Ocean: a porthole of teal water with a wave line and bubbles that rise as it fills. */
internal fun DrawScope.oceanEmblem(charge: Float, pulse: Float, spin: Float) {
    val r = size.minDimension / 2f
    val c = Offset(size.width / 2f, size.height / 2f)
    val teal = Color(0xFF2EC4B6)
    val sand = Color(0xFFF2D6A2)
    drawCircle(Color(0xFF0A3240), r * 0.86f, c)
    // Water level follows the charge.
    val level = c.y + r * 0.86f - r * 1.72f * charge.coerceIn(0.1f, 0.62f)
    val wave = Path().apply {
        moveTo(c.x - r, c.y + r)
        lineTo(c.x - r, level)
        var x = -r
        while (x <= r) {
            lineTo(c.x + x, level + sin(x / r * 5f + spin * PI.toFloat() / 90f) * r * 0.05f)
            x += r / 16f
        }
        lineTo(c.x + r, c.y + r)
        close()
    }
    clipPath(Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r * 0.86f)) }) {
        drawPath(wave, teal, alpha = 0.85f)
    }
    for (k in 0 until 3) {
        val life = ((spin / 360f) + k / 3f) % 1f
        drawCircle(Color.White, r * (0.05f + 0.02f * k), Offset(c.x + (k - 1) * r * 0.25f, level + r * 0.5f - life * r * 0.6f), alpha = 0.5f * (1f - life) * pulse, style = Stroke(r * 0.02f))
    }
    drawCircle(sand, r * 0.86f, c, style = Stroke(r * 0.1f))
    for (i in 0 until 8) {
        val a = i * 45f * PI.toFloat() / 180f
        drawCircle(Color(0xFF8C6E3E), r * 0.035f, Offset(c.x + cos(a) * r * 0.86f, c.y + sin(a) * r * 0.86f))
    }
}

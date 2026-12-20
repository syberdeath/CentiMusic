package com.centi.kit.components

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
 * The CentiMusic theme scenes, drawn for the suite apps (CentiDial, CentiContact, CentiMessage).
 * They follow CentiMusic's Dark (Emo), Light (Zen) and Reggae backdrops, kept to the corners and
 * the bottom edge and softened so lists and the keypad stay easy to read. All original line art.
 */

private fun seed(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

// ---- Emo (Dark) ----

private val EmoRed = Color(0xFFFF1744)
private val EmoBlood = Color(0xFF8B0000)

internal fun DrawScope.emoScene(intensity: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0B0B), Color(0xFF110C0D), Color(0xFF0A0606), Color(0xFF050505))))
    val moon = Offset(w * 0.84f, h * 0.085f)
    val r = w * 0.10f
    // Smoke.
    for (k in 0 until 16) {
        val c = Offset(w * (seed(k, 11) * 1.2f - 0.1f), h * seed(k, 12))
        val rad = w * (0.14f + 0.3f * seed(k, 13))
        val warm = (c - moon).getDistance() < w * 0.55f && k % 3 == 0
        val tint = if (warm) Color(0xFF4A1418) else if (k % 2 == 0) Color(0xFF3A3A3A) else Color(0xFF2A2A2A)
        val a = (0.08f + 0.12f * seed(k, 14)) * intensity
        drawCircle(Brush.radialGradient(listOf(tint.copy(alpha = a), tint.copy(alpha = a * 0.4f), Color.Transparent), center = c, radius = rad), radius = rad, center = c)
    }
    // Red moon with a glow and a few craters.
    drawCircle(Brush.radialGradient(listOf(EmoRed.copy(alpha = 0.32f * intensity), EmoBlood.copy(alpha = 0.14f * intensity), Color.Transparent), center = moon, radius = r * 3.2f), radius = r * 3.2f, center = moon)
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFFFF4D63), Color(0xFFD0102E), Color(0xFF6A0014)), center = moon - Offset(r * 0.3f, r * 0.3f), radius = r * 1.4f),
        radius = r, center = moon, alpha = 0.9f * intensity,
    )
    for ((x, y, cr) in listOf(Triple(-0.35f, -0.2f, 0.16f), Triple(0.25f, 0.1f, 0.22f), Triple(-0.05f, 0.45f, 0.12f))) {
        drawCircle(Color(0xFF5A0012), radius = r * cr, center = moon + Offset(r * x, r * y), alpha = 0.35f * intensity)
    }
    // A grey cloud across the moon.
    drawOval(Color(0xFF231F1F), topLeft = Offset(moon.x - r * 1.4f, moon.y + r * 0.35f), size = Size(r * 2.4f, r * 0.32f), alpha = 0.8f)
    crow(moon + Offset(-r * 1.6f, -r * 0.5f), r * 0.2f)
    crow(moon + Offset(-r * 1.1f, -r * 0.9f), r * 0.13f)
    crow(moon + Offset(r * 1.3f, r * 0.9f), r * 0.15f)
    // Pines and gothic spires along the bottom edge.
    pineForest(h * 0.985f, h * 0.075f, Color(0xFF0B0909), 0.95f * intensity)
    gothicSkyline(h * 0.99f, Color(0xFF040404), 0.95f * intensity)
    // Petals.
    for (k in 0 until 10) {
        val x = w * seed(k, 1)
        val y = h * seed(k, 2)
        val len = (4f + 5f * seed(k, 3)) * density
        rotate(seed(k, 4) * 360f, Offset(x, y)) {
            drawOval(if (k % 5 == 0) EmoBlood else EmoRed, topLeft = Offset(x - len / 2f, y - len * 0.28f), size = Size(len, len * 0.56f), alpha = 0.4f * intensity * (0.4f + 0.6f * seed(k, 5)))
        }
    }
}

private fun DrawScope.crow(at: Offset, span: Float) {
    val p = Path().apply {
        moveTo(at.x - span, at.y - span * 0.15f)
        quadraticTo(at.x - span * 0.45f, at.y - span * 0.5f, at.x, at.y)
        quadraticTo(at.x + span * 0.45f, at.y - span * 0.5f, at.x + span, at.y - span * 0.15f)
        quadraticTo(at.x + span * 0.45f, at.y - span * 0.25f, at.x, at.y + span * 0.12f)
        quadraticTo(at.x - span * 0.45f, at.y - span * 0.25f, at.x - span, at.y - span * 0.15f)
        close()
    }
    drawPath(p, Color.Black, alpha = 0.9f)
}

private fun DrawScope.pineForest(baseY: Float, height: Float, color: Color, alpha: Float) {
    val p = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, baseY)
        var x = -size.width * 0.02f
        var k = 0
        while (x < size.width * 1.04f) {
            val tw = size.width * (0.035f + 0.03f * seed(k, 21))
            val th = height * (0.45f + 0.55f * seed(k, 22))
            lineTo(x, baseY)
            lineTo(x + tw * 0.1f, baseY - th * 0.35f)
            lineTo(x - tw * 0.05f, baseY - th * 0.35f)
            lineTo(x + tw * 0.2f, baseY - th * 0.65f)
            lineTo(x + tw * 0.08f, baseY - th * 0.65f)
            lineTo(x + tw * 0.5f, baseY - th)
            lineTo(x + tw * 0.92f, baseY - th * 0.65f)
            lineTo(x + tw * 0.8f, baseY - th * 0.65f)
            lineTo(x + tw * 1.05f, baseY - th * 0.35f)
            lineTo(x + tw * 0.9f, baseY - th * 0.35f)
            lineTo(x + tw, baseY)
            x += tw * (0.7f + 0.3f * seed(k, 23))
            k++
        }
        lineTo(size.width, baseY)
        lineTo(size.width, size.height)
        close()
    }
    drawPath(p, color, alpha = alpha)
}

private fun DrawScope.gothicSkyline(baseY: Float, color: Color, alpha: Float) {
    val w = size.width
    val s = 0.55f
    val p = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, baseY)
        fun tower(x: Float, tw: Float, th: Float, spire: Float) {
            lineTo(x, baseY)
            lineTo(x, baseY - th * s)
            lineTo(x + tw / 2f, baseY - (th + spire) * s)
            lineTo(x + tw, baseY - th * s)
            lineTo(x + tw, baseY)
        }
        tower(w * 0.04f, w * 0.05f, w * 0.10f, w * 0.08f)
        tower(w * 0.12f, w * 0.08f, w * 0.16f, w * 0.14f)
        tower(w * 0.70f, w * 0.10f, w * 0.22f, w * 0.18f)
        tower(w * 0.82f, w * 0.06f, w * 0.13f, w * 0.10f)
        lineTo(w, baseY)
        lineTo(w, size.height)
        close()
    }
    drawPath(p, color, alpha = alpha)
}

// ---- Zen (Light) ----

private val Blossom = Color(0xFFF4A7B0)
private val Pale = Color(0xFFF9D3D8)
private val Sakura = Color(0xFFE85B68)
private val Bark = Color(0xFF5B4A45)
private val ZenSun = Color(0xFFF3A59A)

internal fun DrawScope.zenScene(intensity: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFFAFAFA), Color(0xFFFBF4F2), Color(0xFFFAFAFA))))
    val sun = Offset(w * 0.22f, h * 0.10f)
    val sr = w * 0.08f
    drawCircle(Brush.radialGradient(listOf(ZenSun.copy(alpha = 0.28f * intensity), Color.Transparent), center = sun, radius = sr * 3f), radius = sr * 3f, center = sun)
    drawCircle(Brush.verticalGradient(listOf(Color(0xFFF7B9AE), ZenSun), startY = sun.y - sr, endY = sun.y + sr), radius = sr, center = sun, alpha = 0.6f * intensity)
    // Faint ranges along the bottom.
    range(h * 0.97f, h * 0.10f, listOf(0.18f, 0.42f, 0.7f, 0.9f), Color(0xFFDADBE0), 0.5f * intensity)
    range(h * 1.0f, h * 0.07f, listOf(0.1f, 0.33f, 0.58f, 0.82f), Color(0xFFC9CACF), 0.45f * intensity)
    // A cherry branch reaching in from the top-right corner.
    sakuraBranch(Offset(w * 1.02f, h * 0.0f), w * 0.55f, 158f, 0.85f * intensity)
    for (k in 0 until 10) {
        val x = w * seed(k, 41)
        val y = h * seed(k, 42)
        val len = (5f + 4f * seed(k, 43)) * density
        rotate(seed(k, 44) * 360f, Offset(x, y)) {
            drawOval(if (k % 3 == 0) Pale else Blossom, topLeft = Offset(x - len / 2f, y - len * 0.3f), size = Size(len, len * 0.6f), alpha = 0.6f * intensity * (0.5f + 0.5f * seed(k, 45)))
        }
    }
}

private fun DrawScope.sakura(at: Offset, r: Float, alpha: Float, turn: Float) {
    for (p in 0 until 5) {
        val a = turn + p * 2f * PI.toFloat() / 5f
        drawCircle(if (p % 2 == 0) Blossom else Pale, radius = r * 0.52f, center = Offset(at.x + cos(a) * r * 0.55f, at.y + sin(a) * r * 0.55f), alpha = alpha)
    }
    drawCircle(Sakura, radius = r * 0.2f, center = at, alpha = alpha)
}

private fun DrawScope.sakuraBranch(from: Offset, length: Float, deg: Float, alpha: Float) {
    fun branch(start: Offset, len: Float, d: Float, bw: Float, depth: Int, k: Int) {
        val a = (d * PI / 180f).toFloat()
        val end = Offset(start.x + cos(a) * len, start.y + sin(a) * len)
        val mid = Offset((start.x + end.x) / 2f + sin(a) * len * 0.08f, (start.y + end.y) / 2f - cos(a) * len * 0.08f)
        val p = Path().apply { moveTo(start.x, start.y); quadraticTo(mid.x, mid.y, end.x, end.y) }
        drawPath(p, Bark, alpha = alpha * 0.8f, style = Stroke(width = bw, cap = StrokeCap.Round))
        if (depth == 0) {
            sakura(end, len * 0.32f, alpha, k.toFloat())
            return
        }
        sakura(mid, len * 0.16f, alpha * 0.9f, k * 1.3f)
        branch(end, len * 0.7f, d - 22f, bw * 0.62f, depth - 1, k * 2 + 1)
        branch(end, len * 0.6f, d + 26f, bw * 0.58f, depth - 1, k * 2 + 2)
    }
    branch(from, length * 0.4f, deg, 4f * density, 3, 1)
}

private fun DrawScope.range(baseY: Float, height: Float, peaks: List<Float>, color: Color, alpha: Float) {
    val p = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, baseY)
        var lastX = 0f
        for ((i, px) in peaks.withIndex()) {
            val x = size.width * px
            val ph = height * (0.65f + 0.35f * seed(i, 51))
            quadraticTo((lastX + x) / 2f, baseY - ph * 0.35f, x, baseY - ph)
            lastX = x
        }
        quadraticTo((lastX + size.width) / 2f, baseY - height * 0.2f, size.width, baseY)
        lineTo(size.width, size.height)
        close()
    }
    drawPath(p, color, alpha = alpha)
}

// ---- Reggae ----

private val RgBlack = Color(0xFF080A08)
private val RgForest = Color(0xFF102A16)
private val RgOrange = Color(0xFFFF9800)
private val RgRed = Color(0xFFFF3030)
private val RgYellow = Color(0xFFFFD600)

internal fun DrawScope.reggaeScene(intensity: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(RgBlack, Color(0xFF0A140C), RgForest.copy(alpha = 0.9f), RgBlack)))
    val sun = Offset(w * 0.88f, h * 0.06f)
    val sr = w * 0.75f
    drawCircle(Brush.radialGradient(listOf(RgOrange.copy(alpha = 0.40f * intensity), RgRed.copy(alpha = 0.16f * intensity), Color.Transparent), center = sun, radius = sr), radius = sr, center = sun)
    drawCircle(Brush.radialGradient(listOf(RgYellow.copy(alpha = 0.28f * intensity), Color.Transparent), center = sun, radius = sr * 0.35f), radius = sr * 0.35f, center = sun)
    val ink = Color(0xFF030503)
    palm(Offset(-w * 0.04f, h * 1.02f), h * 0.30f, 0.55f, ink, 0.9f * intensity)
    palm(Offset(w * 1.04f, h * 1.02f), h * 0.26f, -0.5f, ink, 0.9f * intensity)
}

private fun DrawScope.palm(base: Offset, height: Float, lean: Float, color: Color, alpha: Float) {
    val top = Offset(base.x + lean * height * 0.35f, base.y - height)
    val trunk = Path().apply {
        val w0 = height * 0.045f
        val w1 = height * 0.018f
        moveTo(base.x - w0, base.y)
        quadraticTo(base.x + lean * height * 0.25f - w0, base.y - height * 0.55f, top.x - w1, top.y)
        lineTo(top.x + w1, top.y)
        quadraticTo(base.x + lean * height * 0.25f + w0, base.y - height * 0.55f, base.x + w0, base.y)
        close()
    }
    drawPath(trunk, color, alpha = alpha)
    val angles = floatArrayOf(-170f, -140f, -110f, -75f, -40f, -10f, 20f)
    for ((i, deg) in angles.withIndex()) {
        val a = (deg * PI / 180f).toFloat()
        val len = height * (0.42f + 0.08f * ((i * 37) % 3))
        val tip = Offset(top.x + cos(a) * len, top.y + sin(a) * len * 0.55f + len * 0.35f)
        val ctrl = Offset(top.x + cos(a) * len * 0.55f, top.y + sin(a) * len * 0.7f - len * 0.12f)
        val leaf = Path().apply {
            moveTo(top.x, top.y)
            quadraticTo(ctrl.x, ctrl.y - height * 0.05f, tip.x, tip.y)
            quadraticTo(ctrl.x, ctrl.y + height * 0.03f, top.x, top.y)
            close()
        }
        drawPath(leaf, color, alpha = alpha)
    }
}

// ---- Nothing (Dark and Light) ----

/** A dot grid over [paper], with a dotted ring in the top-right corner and one red dot on it. */
internal fun DrawScope.nothingScene(intensity: Float, ink: Color, paper: Color, red: Color) {
    val w = size.width
    val h = size.height
    drawRect(paper)
    val step = 18f * density
    val pts = ArrayList<Offset>()
    var y = step / 2f
    while (y < h) {
        var x = (w % step) / 2f + step / 2f
        while (x < w) { pts.add(Offset(x, y)); x += step }
        y += step
    }
    drawPoints(pts, androidx.compose.ui.graphics.PointMode.Points, ink, strokeWidth = 2f * density, cap = StrokeCap.Round, alpha = 0.10f * intensity)
    // Dotted ring peeking in from the corner.
    val c = Offset(w * 0.92f, h * 0.06f)
    val r = w * 0.26f
    val n = 56
    for (i in 0 until n) {
        val a = i * 2f * PI.toFloat() / n
        drawCircle(ink, 1.6f * density, Offset(c.x + cos(a) * r, c.y + sin(a) * r), alpha = 0.35f * intensity)
    }
    drawCircle(red, 4f * density, Offset(c.x + cos(2.3f) * r, c.y + sin(2.3f) * r), alpha = intensity)
}

// ---- Neon ----

private val NeonMagenta = Color(0xFFFF2BD6)
private val NeonCyan = Color(0xFF21E6FF)

/** Violet night: stars, a striped sunset sun in the top corner and a magenta grid along the bottom. */
internal fun DrawScope.neonScene(intensity: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF07040F), Color(0xFF12082A), Color(0xFF07040F))))
    for (k in 0 until 40) {
        drawCircle(if (k % 5 == 0) NeonCyan else Color.White, (0.6f + seed(k, 61)) * density, Offset(w * seed(k, 62), h * seed(k, 63) * 0.8f), alpha = 0.5f * intensity * seed(k, 64))
    }
    // A small sun setting on the horizon, low on the right.
    val horizon = h * 0.86f
    val sr = w * 0.09f
    val sun = Offset(w * 0.8f, horizon - sr * 0.3f)
    drawCircle(Brush.radialGradient(listOf(NeonMagenta.copy(alpha = 0.35f * intensity), Color.Transparent), sun, sr * 2.4f), sr * 2.4f, sun)
    drawCircle(Brush.verticalGradient(listOf(Color(0xFFFFC94A), Color(0xFFFF6A5C), NeonMagenta), startY = sun.y - sr, endY = sun.y + sr), sr, sun, alpha = 0.85f * intensity)
    for (k in 0 until 4) {
        val y = sun.y + sr * (0.1f + 0.22f * k)
        drawRect(Color(0xFF0B0518), topLeft = Offset(sun.x - sr, y), size = Size(sr * 2f, sr * (0.04f + 0.03f * k)))
    }
    // Grid floor along the bottom.
    drawLine(NeonMagenta, Offset(0f, horizon), Offset(w, horizon), 1.5f * density, alpha = 0.8f * intensity)
    for (k in 1..6) {
        val z = k / 6f
        val y = horizon + (h - horizon) * z * z
        drawLine(NeonMagenta, Offset(0f, y), Offset(w, y), 1f * density, alpha = (0.15f + 0.4f * z) * intensity)
    }
    for (i in -10..10) {
        drawLine(NeonMagenta, Offset(w / 2f + i * w * 0.03f, horizon), Offset(w / 2f + i * w * 0.2f, h), 1f * density, alpha = 0.35f * intensity)
    }
}

// ---- Lo-fi Café ----

/** Latte cream with a rainy window in the top corner and a warm lamp glow low on the left. */
internal fun DrawScope.cafeScene(intensity: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFFF6EDE0), Color(0xFFF4EADB), Color(0xFFEFE2CF))))
    // Lamp glow.
    val lamp = Offset(w * 0.08f, h * 0.9f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFF2B872).copy(alpha = 0.35f * intensity), Color.Transparent), lamp, w * 0.7f), w * 0.7f, lamp)
    // A window with rain, top right.
    val left = w * 0.62f
    val top = h * 0.03f
    val ww = w * 0.34f
    val wh = h * 0.16f
    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF8E9DB2), Color(0xFFB9C0C6)), startY = top, endY = top + wh), Offset(left, top), Size(ww, wh), androidx.compose.ui.geometry.CornerRadius(ww * 0.08f), alpha = 0.55f * intensity)
    for (k in 0 until 18) {
        val x = left + ww * seed(k, 71)
        val y = top + wh * seed(k, 72)
        drawLine(Color.White, Offset(x, y), Offset(x - 2f * density, y + wh * 0.12f), 1f * density, alpha = 0.6f * intensity)
    }
    drawRoundRect(Color(0xFF8A6A52), Offset(left, top), Size(ww, wh), androidx.compose.ui.geometry.CornerRadius(ww * 0.08f), alpha = 0.6f * intensity, style = Stroke(3f * density))
    drawLine(Color(0xFF8A6A52), Offset(left + ww / 2f, top), Offset(left + ww / 2f, top + wh), 2f * density, alpha = 0.6f * intensity)
    drawLine(Color(0xFF8A6A52), Offset(left, top + wh / 2f), Offset(left + ww, top + wh / 2f), 2f * density, alpha = 0.6f * intensity)
    // Steam curls rising from the bottom edge.
    for (k in 0 until 3) {
        val x0 = w * (0.72f + 0.07f * k)
        val p = Path().apply {
            moveTo(x0, h)
            cubicTo(x0 - w * 0.04f, h * 0.95f, x0 + w * 0.04f, h * 0.92f, x0, h * 0.88f)
        }
        drawPath(p, Color(0xFF6E5A4C), alpha = 0.18f * intensity, style = Stroke(2f * density, cap = StrokeCap.Round))
    }
}

// ---- Galaxy ----

/** Deep space: stars, two nebula clouds and a ringed planet peeking in from the top corner. */
internal fun DrawScope.galaxyScene(intensity: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B0C26), Color(0xFF070818), Color(0xFF0A0920))))
    val n1 = Offset(w * 0.9f, h * 0.12f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFFB65CFF).copy(alpha = 0.32f * intensity), Color.Transparent), n1, w * 0.7f), w * 0.7f, n1)
    val n2 = Offset(w * 0.05f, h * 0.85f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF5CC8FF).copy(alpha = 0.22f * intensity), Color.Transparent), n2, w * 0.6f), w * 0.6f, n2)
    for (k in 0 until 60) {
        drawCircle(if (k % 6 == 0) Color(0xFF5CC8FF) else Color.White, (0.5f + seed(k, 81) * 1.1f) * density, Offset(w * seed(k, 82), h * seed(k, 83)), alpha = 0.55f * intensity * seed(k, 84))
    }
    val pc = Offset(w * 0.86f, h * 0.07f)
    val pr = w * 0.11f
    drawCircle(Brush.linearGradient(listOf(Color(0xFFFF7AC8), Color(0xFF7A3CFF)), Offset(pc.x - pr, pc.y - pr), Offset(pc.x + pr, pc.y + pr)), pr, pc, alpha = 0.85f * intensity)
    rotate(-18f, pc) {
        drawOval(Color(0xFFF2F0FF), Offset(pc.x - pr * 1.8f, pc.y - pr * 0.36f), Size(pr * 3.6f, pr * 0.72f), alpha = 0.55f * intensity, style = Stroke(1.6f * density))
    }
}

// ---- Jazz Noir ----

/** A smoky club: a spotlight from the top, drifting smoke and a gold record edge in the corner. */
internal fun DrawScope.jazzScene(intensity: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF15100D), Color(0xFF0B0908), Color(0xFF120809))))
    val cone = Path().apply {
        moveTo(w * 0.7f, 0f)
        lineTo(w * 0.82f, 0f)
        lineTo(w * 1.05f, h * 0.45f)
        lineTo(w * 0.35f, h * 0.45f)
        close()
    }
    drawPath(cone, Brush.verticalGradient(listOf(Color(0xFFF1E6CF).copy(alpha = 0.12f * intensity), Color.Transparent), 0f, h * 0.45f))
    for (k in 0 until 4) {
        val c = Offset(w * (0.2f + 0.2f * k), h * (0.55f + 0.1f * seed(k, 91)))
        drawCircle(Brush.radialGradient(listOf(Color(0xFF7A1E2C).copy(alpha = 0.14f * intensity), Color.Transparent), c, w * 0.35f), w * 0.35f, c)
    }
    // A record peeking in from the bottom-right corner.
    val rc = Offset(w * 1.02f, h * 1.0f)
    val rr = w * 0.34f
    drawCircle(Color(0xFF050404), rr, rc, alpha = intensity)
    for (k in 1..5) drawCircle(Color(0xFFD4AF37), rr * (0.45f + 0.1f * k), rc, alpha = 0.12f * intensity, style = Stroke(0.8f * density))
    drawCircle(Color(0xFF7A1E2C), rr * 0.3f, rc, alpha = 0.9f * intensity)
    drawCircle(Color(0xFFD4AF37), rr, rc, alpha = 0.5f * intensity, style = Stroke(1.2f * density))
}

// ---- Ocean ----

/** Deep teal water lit from above, a few rising bubbles and rolling waves along the bottom. */
internal fun DrawScope.oceanScene(intensity: Float) {
    val w = size.width
    val h = size.height
    drawRect(Brush.verticalGradient(listOf(Color(0xFF0B4A5A), Color(0xFF062C38), Color(0xFF04212B))))
    val light = Offset(w * 0.8f, -h * 0.05f)
    drawCircle(Brush.radialGradient(listOf(Color(0xFF7FF0E0).copy(alpha = 0.18f * intensity), Color.Transparent), light, w * 0.8f), w * 0.8f, light)
    for (k in 0 until 14) {
        val x = w * seed(k, 101)
        val y = h * (0.2f + 0.7f * seed(k, 102))
        drawCircle(Color(0xFFEAF8F5), (1.5f + 3f * seed(k, 103)) * density, Offset(x, y), alpha = 0.22f * intensity, style = Stroke(1f * density))
    }
    for (layer in 0 until 3) {
        val base = h * (0.88f + 0.04f * layer)
        val p = Path().apply {
            moveTo(0f, h)
            lineTo(0f, base)
            var x = 0f
            while (x <= w) {
                lineTo(x, base + sin(x / w * 2f * PI.toFloat() * (1.5f + layer * 0.5f) + layer) * h * 0.012f)
                x += w / 40f
            }
            lineTo(w, h)
            close()
        }
        drawPath(p, listOf(Color(0xFF0E6B78), Color(0xFF0A5560), Color(0xFF073F4A))[layer], alpha = 0.7f * intensity)
    }
}

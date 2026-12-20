package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import com.centimusic.player.data.preferences.PulseStyle
import kotlin.math.cos
import kotlin.math.sin

/** Café colours shared by the Lo-fi Café visualizers. */
internal object CafeColors {
    val Espresso = Color(0xFF3A2A21)
    val Caramel = Color(0xFFB8652B)
    val Sage = Color(0xFF6F8F6A)
    val Rose = Color(0xFFD58A7C)
    val Rain = Color(0xFF7C8FA6)
}

/**
 * Lo-fi Café visualizers: soft, warm and a little hand-made. [dotColor] is the espresso ink and
 * [accent] the caramel, so they read on the cream paper.
 */
internal object CafePulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.STEAM_RINGS -> cafeSteam(g, dotColor, accent)
        PulseStyle.LATTE_SWIRL -> cafeLatte(g, dotColor, accent)
        PulseStyle.RAINY_WINDOW -> cafeRain(g, dotColor, accent)
        PulseStyle.BEAN_RING -> cafeBeans(g, dotColor, accent)
        PulseStyle.TAPE_WOBBLE -> cafeTape(g, dotColor, accent)
        else -> cafeBars(g, dotColor, accent)
    }
}

private fun DrawScope.roundRay(color: Color, ang: Float, r1: Float, r2: Float, width: Float, alpha: Float) =
    drawLine(
        color,
        Offset(center.x + cos(ang) * r1, center.y + sin(ang) * r1),
        Offset(center.x + cos(ang) * r2, center.y + sin(ang) * r2),
        strokeWidth = width,
        cap = StrokeCap.Round,
        alpha = alpha.coerceIn(0f, 1f),
    )

/** Lo-fi Bars: chunky rounded bars round the cover, caramel when quiet, deepening to espresso. */
internal fun DrawScope.cafeBars(g: Geometry, ink: Color, caramel: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 40
    for (i in 0 until n) {
        val v = g.band(i, n)
        roundRay(lerp(caramel, ink, v * 0.7f), angle(i, n), g.bandStart + room * 0.06f, g.bandStart + room * (0.1f + 0.72f * v), 5f * px, a * (0.55f + 0.45f * v))
    }
    drawCircle(ink, g.artHalf * 1.04f, center, alpha = 0.25f * a, style = Stroke(1.2f * px))
}

/** Steam Rings: soft wavy rings drift off the cup and fade like steam, faster with the beat. */
internal fun DrawScope.cafeSteam(g: Geometry, ink: Color, caramel: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (k in 0 until 4) {
        val life = frac(g.time * (0.18f + 0.22f * g.drive) + k / 4f)
        val base = g.bandStart + room * life * 0.9f
        val path = polarRing(center.x, center.y, 96) { i, ang ->
            base + room * 0.06f * (0.4f + g.band(i, 96)) * sin(ang * 5f + g.time * 1.4f + k)
        }
        drawPath(path, if (k % 2 == 0) ink else caramel, alpha = (a * (1f - life) * (0.35f + 0.5f * g.level)).coerceIn(0f, 1f), style = Stroke((1f + 3f * (1f - life)) * px))
    }
}

/** Latte Art: a caramel and rose spiral pours out from the cover, swirling with the music. */
internal fun DrawScope.cafeLatte(g: Geometry, ink: Color, caramel: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (arm in 0 until 2) {
        val path = Path()
        val steps = 120
        for (s in 0..steps) {
            val f = s / steps.toFloat()
            val ang = f * TAU * 1.5f + g.time * 0.6f + arm * TAU / 2f
            val r = g.bandStart + room * (0.05f + 0.85f * f) + room * 0.08f * g.bandAt(f) * sin(f * 20f + g.time * 3f)
            val x = center.x + cos(ang) * r
            val y = center.y + sin(ang) * r
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, if (arm == 0) caramel else CafeColors.Rose, alpha = a * (0.5f + 0.5f * g.drive), style = Stroke((2f + 3f * g.level) * px, cap = StrokeCap.Round))
    }
    drawCircle(ink, g.artHalf * 1.04f, center, alpha = 0.2f * a, style = Stroke(1f * px))
}

/** Rainy Window: drops streak down past the cover; each beat lands as a ripple round its edge. */
internal fun DrawScope.cafeRain(g: Geometry, ink: Color, caramel: Color) {
    val a = g.activity
    val px = density
    val n = g.count(70)
    for (k in 0 until n) {
        val x = center.x + (rnd(k, 3) * 2f - 1f) * g.half
        val fall = frac(rnd(k, 5) + g.time * (0.25f + 0.5f * rnd(k, 7)) * (0.6f + g.drive))
        val y = center.y - g.half + fall * g.half * 2f
        val d = kotlin.math.hypot(x - center.x, y - center.y)
        if (d < g.bandStart || d > g.bandEnd) continue
        val len = (6f + 14f * g.treble) * px
        drawLine(CafeColors.Rain, Offset(x, y - len), Offset(x, y), 1.4f * px, StrokeCap.Round, alpha = (a * (0.4f + 0.6f * g.level)).coerceIn(0f, 1f))
    }
    for (k in 0 until 3) {
        val p = frac(g.time * 0.7f + k / 3f)
        drawCircle(caramel, g.bandStart + (g.bandEnd - g.bandStart) * p * 0.5f, center, alpha = a * (1f - p) * (0.2f + 0.6f * g.onset), style = Stroke(1.5f * px))
    }
}

/** Bean Ring: coffee beans round the cover, each pushed out and tipped by its frequency. */
internal fun DrawScope.cafeBeans(g: Geometry, ink: Color, caramel: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 24
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n, g.time * 0.1f)
        val r = g.bandStart + room * (0.18f + 0.6f * v)
        val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        val bw = (9f + 7f * v) * px
        val bh = bw * 0.68f
        rotate(ang * 57.3f + 90f + v * 40f, p) {
            drawOval(lerp(caramel, ink, 0.3f + 0.5f * v), Offset(p.x - bw / 2f, p.y - bh / 2f), Size(bw, bh), alpha = a * (0.6f + 0.4f * v))
            drawLine(Color(0xFFF4EADB), Offset(p.x - bw * 0.32f, p.y), Offset(p.x + bw * 0.32f, p.y), 1.2f * px, StrokeCap.Round, alpha = a * 0.8f)
        }
    }
}

/** Tape Wobble: two rings that warble like a worn cassette, the gap opening with the bass. */
internal fun DrawScope.cafeTape(g: Geometry, ink: Color, caramel: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (k in 0 until 2) {
        val base = g.bandStart + room * (0.2f + 0.18f * k + 0.12f * g.bass * k)
        val path = polarRing(center.x, center.y, 120) { i, ang ->
            base + room * 0.05f * g.drive * sin(ang * 2f + g.time * (1.1f + k * 0.4f)) + room * 0.22f * g.band(i, 120)
        }
        drawPath(path, if (k == 0) ink else caramel, alpha = a * (0.55f + 0.4f * g.level), style = Stroke((2.2f - k * 0.6f) * px))
    }
    // Wow-and-flutter ticks.
    for (i in 0 until 12) {
        val ang = angle(i, 12, g.time * 0.3f)
        roundRay(CafeColors.Sage, ang, g.bandEnd - room * 0.12f, g.bandEnd - room * (0.12f - 0.08f * g.treble), 2f * px, a * 0.7f)
    }
}

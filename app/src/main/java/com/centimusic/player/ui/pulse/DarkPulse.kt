package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import com.centimusic.player.data.preferences.PulseStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dark visualizers: Nothing OS minimalism. Monochrome dots and hairlines in the theme's text
 * colour; red appears only as a small reactive accent on the loudest moments.
 */
internal object DarkPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.HALO -> halo(g, dotColor, accent)
        PulseStyle.MONO_WAVE -> darkMonoWave(g, dotColor, accent)
        else -> darkDots(g, dotColor, accent)
    }
}

internal fun DrawScope.halo(g: Geometry, dotColor: Color, accent: Color) {
    ripples(g, accent, count = 2, period = 2.4f)
    ring(g, accent)
    // A small red dot circles the ring.
    val orbitA = g.time * 0.9f - PI.toFloat() / 2f
    val orbitR = g.artHalf * (1.04f + 0.11f * g.level)
    drawCircle(accent, radius = (2.6f + 1.6f * g.level) * density, center = Offset(center.x + cos(orbitA) * orbitR, center.y + sin(orbitA) * orbitR), alpha = g.activity)
    val n = 72
    val baseR = g.artHalf * 1.18f
    val spacing = (g.bandEnd - baseR) / 2.5f
    val dotR = (spacing * 0.28f).coerceAtMost(2.2f * density)
    val rot = g.time * 3f * (PI / 180.0).toFloat()
    for (i in 0 until n) {
        val a = angle(i, n, rot)
        val lit = g.value(i, n) * 3f
        for (k in 0 until 3) {
            val on = (lit - k).coerceIn(0f, 1f)
            val r = baseR + spacing * k
            drawCircle(dotColor, radius = dotR, center = Offset(center.x + cos(a) * r, center.y + sin(a) * r), alpha = g.activity * (0.10f + 0.80f * on))
        }
    }
}

/** Dot Spectrum: a ring of dot columns lit by frequency, with slow drifting particles. */
internal fun DrawScope.darkDots(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    // Dotted ring hugging the cover.
    val n0 = 120
    for (i in 0 until n0) dotAt(dotColor, angle(i, n0), g.artHalf * 1.04f, 0.8f * px, a * 0.35f)

    val cols = 60
    val rows = 6
    val r0 = g.bandStart + band * 0.06f
    val step = band * 0.1f
    for (i in 0 until cols) {
        val ang = angle(i, cols, t * 0.03f)
        val v = g.band(i, cols)
        val lit = v * rows
        for (k in 0 until rows) {
            val on = (lit - k).coerceIn(0f, 1f)
            val top = on > 0f && lit - k <= 1f
            // Optional red accent: only the very loudest column tips turn red.
            val c = if (top && v > 0.82f) accent else dotColor
            dotAt(c, ang, r0 + step * k, (0.9f + 0.6f * on) * px, a * (0.07f + 0.85f * on * (1f - k * 0.08f)))
        }
    }

    // Small particles drifting out on the beat, grey and white.
    val n = g.count(36)
    for (k in 0 until n) {
        val p = frac(t * (0.12f + 0.18f * rnd(k, 21)) * (0.6f + g.drive) + rnd(k, 22))
        val ang = rnd(k, 23) * TAU + p * 0.4f
        val r = r0 + step * rows + band * 0.3f * p
        dotAt(dotColor, ang, r, (0.6f + 1.2f * g.level * (1f - p)) * px, a * (1f - p) * (0.15f + 0.6f * g.level))
    }
}

/** Mono Wave: one monochrome waveform around the cover, with a faint echo and a dotted rim. */
internal fun DrawScope.darkMonoWave(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val base = g.bandStart + band * 0.32f
    val wave = polarRing(center.x, center.y, 180) { i, ang ->
        base + band * 0.22f * g.band(i, 180) * (0.55f + 0.45f * sin(ang * 8f + t * 1.6f))
    }
    drawPath(wave, dotColor, alpha = (a * 0.9f).coerceIn(0f, 1f), style = Stroke(width = 1.4f * px))
    val echo = polarRing(center.x, center.y, 120) { i, ang ->
        base + band * 0.12f + band * 0.18f * g.value(i, 120) * (0.5f + 0.5f * sin(ang * 5f - t))
    }
    drawPath(echo, dotColor, alpha = a * 0.25f, style = Stroke(width = 1f * px))
    drawCircle(dotColor, radius = g.artHalf * 1.04f, center = center, alpha = a * 0.3f, style = Stroke(width = 1f * px))
    val rim = g.bandEnd - band * 0.06f
    for (i in 0 until 90) dotAt(dotColor, angle(i, 90), rim, 0.8f * px, a * 0.3f)
    dotAt(accent, t * 0.6f, rim, (2f + 1.5f * g.level) * px, a)
}

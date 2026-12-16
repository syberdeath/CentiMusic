package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.centimusic.player.data.preferences.PulseStyle
import kotlin.math.cos
import kotlin.math.sin

/** Japanese minimalist colours: sakura pink, sunset warmth and soft ink greys. */
internal object Zen {
    val Sakura = Color(0xFFE85B68)
    val Blossom = Color(0xFFF4A7B0)
    val Amber = Color(0xFFF2A65A)
    val Gold = Color(0xFFE8C07A)
}

/**
 * Light (Japanese minimalist) visualizers. Thin lines, soft greys in the theme's ink colour and a
 * touch of sakura pink. Every size and brightness follows the measured audio (frequency bands,
 * loudness history, beat onset); motion is slow and calm.
 */
internal object LightPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.SAKURA_PULSE -> zenSakuraPulse(g, dotColor, accent)
        PulseStyle.MINIMAL_SPECTRUM -> zenMinimalSpectrum(g, dotColor, accent)
        PulseStyle.FLOATING_WAVE -> zenFloatingWave(g, dotColor, accent)
        PulseStyle.SUNSET_RING -> zenSunsetRing(g, dotColor, accent)
        PulseStyle.ZEN_REACTOR -> zenReactor(g, dotColor, accent)
        else -> zenDots(g, dotColor, accent)
    }
}

/** Zen Dots: columns of small ink dots round the cover, one per frequency, the top dot pink when loud. */
internal fun DrawScope.zenDots(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    drawCircle(ink, radius = g.artHalf * 1.04f, center = center, alpha = a * 0.14f, style = Stroke(width = 1f * px))
    val cols = 60
    val step = 5f * px
    val max = ((room * 0.8f) / step).toInt().coerceAtLeast(2)
    for (i in 0 until cols) {
        val v = g.band(i, cols)
        val ang = angle(i, cols)
        val n = (1 + v * (max - 1)).toInt()
        for (k in 0 until n) {
            val r = g.bandStart + room * 0.06f + k * step
            val top = k == n - 1 && v > 0.45f
            dotAt(if (top) accent else ink, ang, r, (if (top) 1.7f else 1.2f) * px, a * (if (top) 0.9f else 0.55f - 0.35f * k / max))
        }
    }
}

/** A five-petal blossom. */
internal fun DrawScope.blossom(at: Offset, r: Float, color: Color, alpha: Float, turn: Float) {
    for (p in 0 until 5) {
        val ang = turn + p * TAU / 5f
        drawCircle(color, radius = r * 0.55f, center = Offset(at.x + cos(ang) * r * 0.55f, at.y + sin(ang) * r * 0.55f), alpha = alpha.coerceIn(0f, 1f))
    }
    drawCircle(Zen.Amber, radius = r * 0.22f, center = at, alpha = (alpha * 0.9f).coerceIn(0f, 1f))
}

/** Sakura Pulse: soft pink and grey waves round the cover, with blossoms that open with the bass. */
internal fun DrawScope.zenSakuraPulse(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (layer in 0 until 3) {
        val base = g.bandStart + room * (0.08f + 0.16f * layer)
        val amp = room * (0.12f + 0.06f * layer)
        val path = polarRing(center.x, center.y, 120) { i, ang ->
            base + amp * g.band(i, 120) * (0.8f + 0.2f * sin(ang * 4f + g.time * 0.5f + layer))
        }
        drawPath(path, if (layer == 1) ink else accent, alpha = a * (0.5f - 0.12f * layer) * (0.5f + 0.5f * g.drive), style = Stroke(width = (1.4f - 0.3f * layer) * px))
    }
    val blooms = 6
    for (k in 0 until blooms) {
        val ang = angle(k, blooms, 0.3f)
        val v = g.band(k * 3, 16)
        val r = g.bandStart + room * 0.62f
        blossom(Offset(center.x + cos(ang) * r, center.y + sin(ang) * r), (3f + 6f * v) * px, Zen.Blossom, a * (0.3f + 0.6f * v), g.time * 0.2f + k)
    }
}

/** Minimal Spectrum: fine monochrome bars, thin as a brush hair, with one pink bar for the bass peak. */
internal fun DrawScope.zenMinimalSpectrum(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    drawCircle(ink, radius = g.artHalf * 1.04f, center = center, alpha = a * 0.12f, style = Stroke(width = 1f * px))
    val bars = 96
    for (i in 0 until bars) {
        val v = g.band(i, bars)
        val r1 = g.bandStart + room * 0.06f
        val r2 = r1 + room * (0.04f + 0.62f * v)
        ray(if (i == 0) accent else ink, angle(i, bars), r1, r2, 1.1f * px, a * (0.25f + 0.55f * v))
    }
}

/** Floating Wave: the loudness history as one smooth ink line round the cover, a pink echo floating outside it. */
internal fun DrawScope.zenFloatingWave(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val base = g.bandStart + room * 0.18f
    val main = polarRing(center.x, center.y, 120) { i, ang ->
        base + room * 0.3f * g.value(i, 120) * (0.7f + 0.3f * sin(ang * 3f + g.time * 0.6f))
    }
    val echo = polarRing(center.x, center.y, 120) { i, ang ->
        base + room * 0.12f + room * 0.32f * g.band(i, 120) * (0.7f + 0.3f * sin(ang * 2f - g.time * 0.5f))
    }
    drawPath(echo, accent, alpha = a * 0.35f * g.drive, style = Stroke(width = 1f * px))
    drawPath(main, ink, alpha = a * 0.6f, style = Stroke(width = 1.4f * px))
}

/** Sunset Ring: a thin warm spectrum, pink at the top fading through amber to gold at the bottom. */
internal fun DrawScope.zenSunsetRing(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    drawCircle(Zen.Amber, radius = g.artHalf * (1.04f + 0.03f * g.bass), center = center, alpha = a * (0.25f + 0.5f * g.bass), style = Stroke(width = 1.4f * px))
    val bars = 72
    for (i in 0 until bars) {
        val v = g.band(i, bars)
        val ang = angle(i, bars)
        val d = (if (i <= bars / 2) i else bars - i) / (bars / 2f)
        val c = if (d < 0.5f) lerp(accent, Zen.Amber, d * 2f) else lerp(Zen.Amber, Zen.Gold, (d - 0.5f) * 2f)
        val r1 = g.bandStart + room * 0.08f
        drawLine(
            c,
            Offset(center.x + cos(ang) * r1, center.y + sin(ang) * r1),
            Offset(center.x + cos(ang) * (r1 + room * (0.03f + 0.5f * v)), center.y + sin(ang) * (r1 + room * (0.03f + 0.5f * v))),
            strokeWidth = 2f * px,
            cap = StrokeCap.Round,
            alpha = (a * (0.35f + 0.6f * v)).coerceIn(0f, 1f),
        )
    }
}

/** Zen Reactor: thin concentric circles, each one moved by its own part of the spectrum, a pink ripple on the beat. */
internal fun DrawScope.zenReactor(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val rings = 5
    for (k in 0 until rings) {
        val v = g.bandAt(k / (rings - 1f))
        val r = g.bandStart + room * (0.06f + 0.17f * k + 0.08f * v)
        drawCircle(ink, radius = r, center = center, alpha = a * (0.12f + 0.45f * v) * (1f - 0.1f * k), style = Stroke(width = (0.8f + 1f * v) * px))
    }
    ripples(g, accent, 2, 4f)
    if (g.onset > 0.05f) {
        drawCircle(accent, radius = g.bandStart + room * (0.1f + 0.6f * g.onset), center = center, alpha = a * g.onset * 0.6f, style = Stroke(width = 1.2f * px))
    }
}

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
 * Light visualizers: premium minimalism. Soft greys drawn in the theme's ink colour at low
 * opacity, gentle motion and generous spacing; the accent is used sparingly.
 */
internal object LightPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.ELEGANT_WAVE -> lightElegantWave(g, dotColor, accent)
        PulseStyle.GENTLE_PULSE -> lightGentlePulse(g, dotColor, accent)
        else -> lightSoftSpectrum(g, dotColor, accent)
    }
}

/** Soft Spectrum: fine grey frequency bars with rounded ends and a hairline ring. */
internal fun DrawScope.lightSoftSpectrum(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    drawCircle(ink, radius = g.artHalf * 1.05f, center = center, alpha = a * 0.12f, style = Stroke(width = 1f * px))
    val bars = 96
    val r0 = g.bandStart + band * 0.08f
    var loudest = 0
    var loudV = 0f
    for (i in 0 until bars) {
        val v = g.band(i, bars)
        if (v > loudV) { loudV = v; loudest = i }
        val ang = angle(i, bars, g.time * 0.02f)
        val len = band * (0.04f + 0.5f * v)
        drawLine(
            ink,
            Offset(center.x + cos(ang) * r0, center.y + sin(ang) * r0),
            Offset(center.x + cos(ang) * (r0 + len), center.y + sin(ang) * (r0 + len)),
            strokeWidth = 2.4f * px,
            cap = StrokeCap.Round,
            alpha = (a * (0.18f + 0.5f * v)).coerceIn(0f, 1f),
        )
    }
    // A single accent dot marks the loudest frequency.
    val la = angle(loudest, bars, g.time * 0.02f)
    dotAt(accent, la, r0 + band * (0.08f + 0.5f * loudV), 2.6f * px, a * 0.8f)
    drawCircle(ink, radius = g.bandEnd - band * 0.04f, center = center, alpha = a * 0.08f, style = Stroke(width = 1f * px))
}

/** Elegant Wave: three soft layered waveforms, lightly filled, flowing at different speeds. */
internal fun DrawScope.lightElegantWave(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    for (k in 0 until 3) {
        val base = g.bandStart + band * (0.1f + 0.14f * k)
        val freq = 3f + 2f * k
        val speed = 0.5f + 0.3f * k
        val wave = polarRing(center.x, center.y, 160) { i, ang ->
            base + band * (0.1f + 0.16f * g.band(i, 160)) * (0.5f + 0.5f * sin(ang * freq + t * speed * (if (k == 1) -1f else 1f)))
        }
        drawPath(wave, ink, alpha = a * 0.035f, style = Fill)
        drawPath(wave, if (k == 2) accent else ink, alpha = a * (0.16f + 0.12f * k), style = Stroke(width = (1f + 0.3f * k) * px))
    }
}

/** Gentle Pulse: calm concentric rings that swell with the bass and drift outward. */
internal fun DrawScope.lightGentlePulse(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    // Soft shadow-like halo around the cover.
    drawCircle(
        Brush.radialGradient(listOf(ink.copy(alpha = 0.10f * a), Color.Transparent), center = center, radius = g.artHalf * 1.35f),
        radius = g.artHalf * 1.35f,
        center = center,
    )
    for (k in 0 until 5) {
        val p = frac(g.time * 0.18f + k / 5f)
        val r = g.bandStart + band * p * (0.85f + 0.15f * g.bass)
        drawCircle(ink, radius = r, center = center, alpha = a * (1f - p) * (0.10f + 0.25f * g.level), style = Stroke(width = 1.2f * px))
    }
    drawCircle(ink, radius = g.artHalf * (1.05f + 0.05f * g.bass), center = center, alpha = a * 0.3f, style = Stroke(width = 1.5f * px))
    dotAt(accent, g.time * 0.5f, g.artHalf * (1.05f + 0.05f * g.bass), 2.4f * px, a * 0.7f)
}

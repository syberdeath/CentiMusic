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
        PulseStyle.INK_RIPPLE -> lightInkRipple(g, dotColor, accent)
        PulseStyle.PETAL_BLOOM -> lightPetalBloom(g, dotColor, accent)
        PulseStyle.LINE_SPECTRUM -> lightLineSpectrum(g, dotColor, accent)
        PulseStyle.PEARL_HALO -> lightPearlHalo(g, dotColor, accent)
        PulseStyle.CONSTELLATION -> lightConstellation(g, dotColor, accent)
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

/**
 * Ink Ripple: rings spaced evenly from the cover outward, each one a moment of the loudness history
 * (newest nearest the cover), so loud passages travel outward as darker rings.
 */
internal fun DrawScope.lightInkRipple(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val rings = 14
    for (k in 0 until rings) {
        val v = g.value(k * 3, rings * 3)
        val r = g.bandStart + band * (k + 0.5f) / rings
        drawCircle(ink, radius = r, center = center, alpha = a * (0.04f + 0.4f * v) * (1f - k * 0.05f), style = Stroke(width = (0.8f + 2.4f * v) * px))
    }
    drawCircle(accent, radius = g.artHalf * (1.04f + 0.04f * g.onset), center = center, alpha = a * (0.25f + 0.6f * g.onset), style = Stroke(width = 1.4f * px))
}

/** Petal Bloom: 32 soft petals (16 bands, mirrored) whose length and opacity follow each band. */
internal fun DrawScope.lightPetalBloom(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val n = 32
    val r0 = g.bandStart
    val halfWidth = PI.toFloat() / n * 0.8f
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val tip = r0 + band * (0.08f + 0.8f * v)
        val ctrl = r0 + (tip - r0) * 0.55f
        val path = Path().apply {
            moveTo(center.x + cos(ang) * r0, center.y + sin(ang) * r0)
            quadraticTo(center.x + cos(ang - halfWidth) * ctrl, center.y + sin(ang - halfWidth) * ctrl, center.x + cos(ang) * tip, center.y + sin(ang) * tip)
            quadraticTo(center.x + cos(ang + halfWidth) * ctrl, center.y + sin(ang + halfWidth) * ctrl, center.x + cos(ang) * r0, center.y + sin(ang) * r0)
            close()
        }
        val c = if (v > 0.8f) accent else ink
        drawPath(path, c, alpha = a * (0.05f + 0.18f * v), style = Fill)
        drawPath(path, c, alpha = a * (0.15f + 0.45f * v), style = Stroke(width = 1f * px))
    }
}

/** Line Spectrum: one fine closed line whose distance from the cover is the spectrum, plus a faint inner mirror. */
internal fun DrawScope.lightLineSpectrum(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val base = g.bandStart + band * 0.12f
    val outer = polarRing(center.x, center.y, 192) { i, _ -> base + band * 0.75f * g.band(i, 192) }
    drawPath(outer, ink, alpha = a * 0.04f, style = Fill)
    drawPath(outer, ink, alpha = a * 0.75f, style = Stroke(width = 1.3f * px))
    val inner = polarRing(center.x, center.y, 192) { i, _ -> base - band * 0.08f * g.band(i, 192) }
    drawPath(inner, accent, alpha = a * 0.5f, style = Stroke(width = 1f * px))
}

/** Pearl Halo: 40 pearls on a ring; each pearl's size and shade is the frequency at its place. */
internal fun DrawScope.lightPearlHalo(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val r = g.bandStart + band * 0.4f
    drawCircle(ink, radius = r, center = center, alpha = a * 0.10f, style = Stroke(width = 0.8f * px))
    val n = 40
    for (i in 0 until n) {
        val v = g.band(i, n)
        val size = (1.5f + band * 0.06f / px * v) * px
        val pos = Offset(center.x + cos(angle(i, n)) * r, center.y + sin(angle(i, n)) * r)
        // Soft shadow under each pearl, then the pearl.
        drawCircle(ink, radius = size * 1.4f, center = pos + Offset(0f, size * 0.3f), alpha = a * 0.05f)
        drawCircle(if (v > 0.85f) accent else ink, radius = size, center = pos, alpha = a * (0.2f + 0.6f * v))
        drawCircle(Color.White, radius = size * 0.35f, center = pos - Offset(size * 0.3f, size * 0.3f), alpha = a * 0.6f * v)
    }
}

/**
 * Constellation: 32 stars (16 bands, mirrored) placed at a distance set by each band and joined to
 * their neighbours by hairlines; a glint ring appears on each beat.
 */
internal fun DrawScope.lightConstellation(g: Geometry, ink: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val n = 32
    var prev: Offset? = null
    var first: Offset? = null
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val r = g.bandStart + band * (0.1f + 0.78f * v)
        val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        prev?.let { drawLine(ink, it, p, strokeWidth = 0.8f * px, alpha = a * 0.3f) }
        if (first == null) first = p
        drawCircle(ink, radius = (1f + 2f * v) * px, center = p, alpha = a * (0.3f + 0.7f * v))
        prev = p
    }
    if (prev != null && first != null) drawLine(ink, prev!!, first!!, strokeWidth = 0.8f * px, alpha = a * 0.3f)
    if (g.onset > 0.05f) {
        drawCircle(accent, radius = g.bandStart + band * (0.1f + 0.8f * g.level), center = center, alpha = a * g.onset, style = Stroke(width = 1f * px))
    }
}

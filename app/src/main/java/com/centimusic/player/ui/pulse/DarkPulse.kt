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
        PulseStyle.GLYPH_MATRIX -> darkGlyphMatrix(g, dotColor, accent)
        PulseStyle.GLYPH_STRIPS -> darkGlyphStrips(g, dotColor, accent)
        PulseStyle.RADIAL_SCOPE -> darkRadialScope(g, dotColor, accent)
        PulseStyle.ORBIT_DOTS -> darkOrbitDots(g, dotColor, accent)
        PulseStyle.SEGMENT_ARC -> darkSegmentArc(g, dotColor, accent)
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

/**
 * Glyph Matrix: a square grid of dots filling the space around the cover. Each dot lights when the
 * frequency at its angle reaches its distance from the cover, so the field grows outward like a
 * spectrum drawn on a Glyph display. The loudest dot tips turn red.
 */
internal fun DrawScope.darkGlyphMatrix(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val step = maxOf(6f * px, band / 9f)
    val cells = (g.half * 2f / step).toInt()
    val origin = center.x - cells / 2f * step
    val originY = center.y - cells / 2f * step
    for (yi in 0..cells) for (xi in 0..cells) {
        val x = origin + xi * step
        val y = originY + yi * step
        val dx = x - center.x
        val dy = y - center.y
        val d = kotlin.math.sqrt(dx * dx + dy * dy)
        if (d < g.bandStart || d > g.bandEnd) continue
        // 0 at 12 o'clock, mirrored: bass at the top, treble at the bottom.
        val ang = kotlin.math.atan2(dx, -dy)
        val pos = kotlin.math.abs(ang) / PI.toFloat()
        val v = g.bandAt(pos)
        val depth = (d - g.bandStart) / band
        val on = ((v - depth) * 6f).coerceIn(0f, 1f)
        val tip = on > 0f && v - depth < 0.12f && v > 0.8f
        drawCircle(if (tip) accent else dotColor, radius = (0.8f + 0.7f * on) * px, center = Offset(x, y), alpha = a * (0.08f + 0.85f * on))
    }
}

/**
 * Glyph Strips: four light strips around the cover, like a phone's glyph lights: bass (top), low
 * mids (right), high mids (bottom), treble (left). Each strip's length and brightness is its
 * range; a red dot appears on the bass strip on each beat.
 */
internal fun DrawScope.darkGlyphStrips(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val ranges = floatArrayOf(
        (g.rawBand(0) + g.rawBand(1) + g.rawBand(2) + g.rawBand(3)) / 4f,
        (g.rawBand(4) + g.rawBand(5) + g.rawBand(6) + g.rawBand(7)) / 4f,
        (g.rawBand(8) + g.rawBand(9) + g.rawBand(10) + g.rawBand(11)) / 4f,
        (g.rawBand(12) + g.rawBand(13) + g.rawBand(14) + g.rawBand(15)) / 4f,
    )
    val r = g.bandStart + band * 0.35f
    for (k in 0 until 4) {
        val v = ranges[k]
        val mid = -90f + k * 90f
        arcAt(dotColor, r, mid - 38f, 76f, 6f * px, a * 0.08f, StrokeCap.Round)
        val sweep = 76f * (0.08f + 0.92f * v)
        arcAt(dotColor, r, mid - sweep / 2f, sweep, 6f * px, a * (0.3f + 0.7f * v), StrokeCap.Round)
        arcAt(dotColor, r, mid - sweep / 2f, sweep, 14f * px, a * 0.08f * v, StrokeCap.Round)
    }
    if (g.onset > 0.05f) dotAt(accent, -PI.toFloat() / 2f, r + 14f * px, (2f + 2f * g.onset) * px, a * g.onset * 1.5f)
    val inner = g.artHalf * 1.04f
    for (i in 0 until 96) dotAt(dotColor, angle(i, 96), inner, 0.7f * px, a * 0.25f)
}

/**
 * Radial Scope: a sweep goes round once every few seconds drawing the loudness history as radial
 * lines behind it (newest at the sweep), like an oscilloscope wrapped around the cover.
 */
internal fun DrawScope.darkRadialScope(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val n = 120
    val sweep = g.time * 1.2f - PI.toFloat() / 2f
    val r0 = g.bandStart + band * 0.05f
    for (i in 0 until n) {
        // Slot i is i/n of a turn behind the sweep and shows the loudness that far back.
        val v = g.value(i, n)
        val ang = sweep - TAU * i / n
        val fade = 1f - i / n.toFloat()
        ray(dotColor, ang, r0, r0 + band * (0.05f + 0.75f * v), 1.4f * px, a * (0.12f + 0.75f * fade))
        dotAt(dotColor, ang, r0 + band * (0.05f + 0.75f * v), 1.1f * px, a * fade)
    }
    ray(accent, sweep, r0, g.bandEnd, 1.5f * px, a * (0.5f + 0.5f * g.level))
    drawCircle(dotColor, radius = g.bandEnd, center = center, alpha = a * 0.12f, style = Stroke(width = 1f * px))
}

/**
 * Orbit Dots: three orbits of dots for bass (inner), mids and treble (outer). Each orbit's dots
 * grow and brighten with its range and it turns faster when that range is louder.
 */
internal fun DrawScope.darkOrbitDots(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val drives = floatArrayOf(g.bass, g.mid, g.treble)
    val counts = intArrayOf(24, 36, 48)
    for (k in 0 until 3) {
        val v = drives[k]
        val r = g.bandStart + band * (0.15f + 0.3f * k) + band * 0.05f * v
        val rot = g.time * (0.2f + 0.5f * v) * (if (k == 1) -1f else 1f)
        val n = counts[k]
        drawCircle(dotColor, radius = r, center = center, alpha = a * 0.06f, style = Stroke(width = 1f * px))
        for (i in 0 until n) {
            val local = g.bandAt((k + i / n.toFloat()) / 3f)
            dotAt(dotColor, angle(i, n, rot), r, (0.8f + 2.2f * local) * px, a * (0.15f + 0.8f * local))
        }
    }
    if (g.bass > 0.75f) dotAt(accent, g.time * 0.7f, g.bandStart + band * 0.15f, 2.6f * px, a)
}

/** Segment Arc: sixteen hairline arcs, one per measured band, mirrored; each arc's length is the band. */
internal fun DrawScope.darkSegmentArc(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val bands = 16
    for (b in 0 until bands) {
        val v = g.rawBand(b)
        val r = g.bandStart + band * (0.06f + 0.88f * b / (bands - 1))
        val sweep = 170f * v
        drawCircle(dotColor, radius = r, center = center, alpha = a * 0.04f, style = Stroke(width = 1f * px))
        // Both sides of 12 o'clock, so the figure stays symmetric.
        arcAt(if (v > 0.85f) accent else dotColor, r, -90f - sweep, sweep * 2f, 1.6f * px, a * (0.25f + 0.75f * v), StrokeCap.Round)
    }
}

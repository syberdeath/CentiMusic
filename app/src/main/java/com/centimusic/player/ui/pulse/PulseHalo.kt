package com.centimusic.player.ui.pulse

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import com.centimusic.player.data.preferences.PulseStyle

/**
 * Drawn around circular artwork of diameter [artworkFraction] × this canvas. [timeSec] only
 * advances while music plays; [ArtworkPulse.level] / [ArtworkPulse.history] carry loudness (live
 * when measurable, otherwise the slow decorative breath).
 */
@Composable
fun PulseHalo(
    pulse: ArtworkPulse,
    artworkFraction: Float,
    timeSec: () -> Float,
    modifier: Modifier = Modifier,
    style: PulseStyle = PulseStyle.HALO,
    dotColor: Color = Color.White,
    accent: Color = Color(0xFFFF3030),
    restColor: Color = Color.White,
) {
    Canvas(modifier) {
        drawPulse(style, pulse.activity, pulse.level, pulse.history, pulse.bands, artworkFraction, timeSec(), dotColor, accent, restColor)
    }
}

/** Draws one frame of [style] from raw values (also used by the screenshot tests). */
internal fun DrawScope.drawPulse(
    style: PulseStyle,
    activity: Float,
    level: Float,
    history: FloatArray,
    bands: FloatArray,
    artworkFraction: Float,
    time: Float,
    dotColor: Color,
    accent: Color,
    restColor: Color,
) {
    val g = Geometry(
        activity = activity,
        level = level,
        history = history,
        bands = bands,
        half = size.minDimension / 2f,
        artHalf = size.minDimension / 2f * artworkFraction,
        time = time,
    )
    // Faint outline at rest so the shape is still there while paused.
    drawCircle(restColor, radius = g.artHalf * 1.04f, center = center, alpha = 0.12f * (1f - g.activity), style = Stroke(width = 1f * density))
    if (g.activity <= 0.001f) return
    when (style) {
        PulseStyle.HALO -> halo(g, dotColor, accent)
        PulseStyle.HUD -> hud(g, dotColor, accent)
        PulseStyle.REACTOR -> reactor(g, dotColor, accent)
        PulseStyle.PARTICLES -> particles(g, dotColor, accent)
        PulseStyle.NEON -> neon(g, dotColor, accent)
        PulseStyle.WAVEFORM -> waveform(g, dotColor, accent)
        PulseStyle.GLASS -> glass(g, dotColor, accent)
        PulseStyle.VINYL -> vinyl(g, dotColor, accent)
        PulseStyle.ENERGY -> energy(g, dotColor, accent)
        PulseStyle.SPECTRUM -> spectrum(g, dotColor, accent)
    }
}

private class Geometry(
    val activity: Float,
    val level: Float,
    val history: FloatArray,
    val bands: FloatArray,
    val half: Float,
    val artHalf: Float,
    val time: Float,
) {
    /** Radial room between the artwork and the canvas edge. */
    val bandStart get() = artHalf * 1.06f
    val bandEnd get() = half * 0.99f

    /** Loudness for slot [i] of [n] around the circle, newest at 12 o'clock. */
    fun value(i: Int, n: Int): Float {
        if (history.size < 2) return level
        val idx = history.size - 1 - (i * history.size / n)
        return history[idx.coerceIn(0, history.lastIndex)]
    }

    /**
     * Frequency for slot [i] of [n], mirrored left/right: bass at 12 o'clock, treble at 6, so
     * the ring is symmetric. Interpolated between the measured bands.
     */
    fun band(i: Int, n: Int): Float {
        if (bands.isEmpty()) return level
        val p = ((i % n) + n) % n / n.toFloat()
        val d = (if (p <= 0.5f) p else 1f - p) * 2f
        val x = d * (bands.size - 1)
        val lo = x.toInt().coerceIn(0, bands.size - 1)
        val hi = (lo + 1).coerceAtMost(bands.size - 1)
        val f = x - lo
        return (bands[lo] * (1f - f) + bands[hi] * f).coerceIn(0f, 1f)
    }

    /** Average of the lowest / highest few bands. */
    val bass: Float get() = if (bands.size < 4) level else (bands[0] + bands[1] + bands[2] + bands[3]) / 4f
    val treble: Float get() = if (bands.size < 4) level else (bands[bands.size - 1] + bands[bands.size - 2] + bands[bands.size - 3] + bands[bands.size - 4]) / 4f
}

private fun angle(i: Int, n: Int, offsetRad: Float = 0f) = -PI.toFloat() / 2f + offsetRad + 2f * PI.toFloat() * i / n

private fun DrawScope.ring(g: Geometry, accent: Color) {
    drawCircle(
        accent,
        radius = g.artHalf * (1.04f + 0.11f * g.level),
        center = center,
        alpha = g.activity * (0.45f + 0.5f * g.level),
        style = Stroke(width = (1.5f + 1.5f * g.level) * density),
    )
}

private fun DrawScope.halo(g: Geometry, dotColor: Color, accent: Color) {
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

/** Loudness with a floor, so every style keeps moving during quiet passages. */
private val Geometry.drive get() = 0.25f + 0.75f * level

private fun DrawScope.dotAt(color: Color, angle: Float, r: Float, radius: Float, alpha: Float) =
    drawCircle(color, radius = radius, center = Offset(center.x + cos(angle) * r, center.y + sin(angle) * r), alpha = alpha.coerceIn(0f, 1f))

/** Thin rings that leave the artwork and fade as they spread, one every [period] seconds. */
private fun DrawScope.ripples(g: Geometry, color: Color, count: Int, period: Float) {
    for (k in 0 until count) {
        val p = ((g.time / period) + k.toFloat() / count) % 1f
        val r = g.bandStart + (g.bandEnd - g.bandStart) * p
        drawCircle(color, radius = r, center = center, alpha = g.activity * (1f - p) * (0.15f + 0.35f * g.level), style = Stroke(width = 1.2f * density))
    }
}

// ---- JARVIS-style HUD pulses, in Nothing's dots and thin lines (original artwork) ----

private const val TAU = 2f * PI.toFloat()

/** 0..1 fractional part, also for negative values. */
private fun frac(x: Float) = ((x % 1f) + 1f) % 1f

/** Angle from [from] forward to [to], 0..2π. */
private fun ahead(from: Float, to: Float) = ((to - from) % TAU + TAU) % TAU

private fun DrawScope.ray(color: Color, ang: Float, r1: Float, r2: Float, width: Float, alpha: Float) =
    drawLine(
        color,
        start = Offset(center.x + cos(ang) * r1, center.y + sin(ang) * r1),
        end = Offset(center.x + cos(ang) * r2, center.y + sin(ang) * r2),
        strokeWidth = width,
        alpha = alpha.coerceIn(0f, 1f),
    )

/**
 * Reactor: ten coil blocks charge with the loudness at their angle, a charge wave races around
 * three dotted rings, sparks fly off the coils and six brackets turn the other way.
 */
private fun DrawScope.reactor(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    // Coils, turning slowly; each glows red as it charges.
    val rc = g.bandStart + band * 0.2f
    val coilSpin = t * 14f
    for (i in 0 until 10) {
        val v = g.value(i, 10)
        val start = coilSpin + i * 36f + 4f
        arcAt(dotColor, rc, start, 24f, band * 0.08f, a * 0.12f)
        if (v > 0.2f) arcAt(accent, rc, start, 24f * (0.4f + 0.6f * v), band * 0.08f, a * (0.25f + 0.75f * v))
    }

    // Three dotted rings with a charge wave running around them, offset per ring.
    for (k in 0 until 3) {
        val r = g.bandStart + band * (0.42f + 0.14f * k)
        val n = 48 + k * 12
        val head = t * (2.2f + 1.2f * g.drive) * (if (k == 1) -1f else 1f) + k * 1.3f
        for (i in 0 until n) {
            val ang = angle(i, n)
            val near = cos(ang - head).coerceAtLeast(0f)
            val glow = near * near * near * near
            dotAt(
                if (glow > 0.85f) accent else dotColor,
                ang, r,
                (1f + 1.4f * glow + 0.8f * g.value(i, n)) * px,
                a * (0.12f + 0.88f * glow * g.drive),
            )
        }
    }

    // Sparks: dots thrown outward from the coils, faster when loud.
    for (k in 0 until 8) {
        val p = frac(t * (0.45f + 0.5f * g.drive) + k / 8f)
        val ang = angle(k, 8, k * 0.37f + t * 0.2f)
        val r = rc + (g.bandEnd - rc) * p
        dotAt(if (k % 3 == 0) accent else dotColor, ang, r, (2.2f * (1f - p) + 0.6f) * px, a * (1f - p) * (0.4f + 0.6f * g.level))
    }

    // Six brackets turning against the coils, pushed out by the beat.
    val rb = g.bandStart + band * (0.84f + 0.08f * g.level)
    for (k in 0 until 6) {
        val mid = -t * 22f + k * 60f
        arcAt(dotColor, rb, mid - 10f, 20f, 1.6f * px, a * 0.8f)
        val ma = mid * PI.toFloat() / 180f
        ray(dotColor, ma, rb, rb - band * 0.07f, 1.6f * px, a * 0.8f)
    }
}

// ---- Visualizers added for the JARVIS redesign; all driven by measured loudness and bands ----

/** Deterministic 0..1 noise for particle seeds (no allocation, stable across frames). */
private fun rnd(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/** A line drawn three times, wide and faint to thin and bright, so it reads as glowing neon. */
private fun DrawScope.glowRay(color: Color, ang: Float, r1: Float, r2: Float, width: Float, alpha: Float) {
    ray(color, ang, r1, r2, width * 4f, alpha * 0.10f)
    ray(color, ang, r1, r2, width * 2.2f, alpha * 0.22f)
    ray(color, ang, r1, r2, width, alpha)
}

private fun DrawScope.glowCircle(color: Color, r: Float, width: Float, alpha: Float, core: Color? = null) {
    drawCircle(color, radius = r, center = center, alpha = (alpha * 0.07f).coerceIn(0f, 1f), style = Stroke(width = width * 7f))
    drawCircle(color, radius = r, center = center, alpha = (alpha * 0.16f).coerceIn(0f, 1f), style = Stroke(width = width * 3.5f))
    drawCircle(color, radius = r, center = center, alpha = alpha.coerceIn(0f, 1f), style = Stroke(width = width))
    if (core != null) drawCircle(core, radius = r, center = center, alpha = (alpha * 0.6f).coerceIn(0f, 1f), style = Stroke(width = width * 0.35f))
}

private fun DrawScope.glowPath(color: Color, path: Path, width: Float, alpha: Float, core: Color? = null) {
    drawPath(path, color, alpha = (alpha * 0.08f).coerceIn(0f, 1f), style = Stroke(width = width * 7f, join = StrokeJoin.Round))
    drawPath(path, color, alpha = (alpha * 0.18f).coerceIn(0f, 1f), style = Stroke(width = width * 3.2f, join = StrokeJoin.Round))
    drawPath(path, color, alpha = alpha.coerceIn(0f, 1f), style = Stroke(width = width, join = StrokeJoin.Round))
    if (core != null) drawPath(path, core, alpha = (alpha * 0.7f).coerceIn(0f, 1f), style = Stroke(width = width * 0.35f, join = StrokeJoin.Round))
}

/** Closed ring whose radius at each angle is [radius] (angle in radians, 0 = 12 o'clock). */
private inline fun polarRing(cx: Float, cy: Float, points: Int, radius: (Int, Float) -> Float): Path {
    val path = Path()
    for (i in 0..points) {
        val ang = angle(i % points, points)
        val r = radius(i % points, ang)
        val x = cx + cos(ang) * r
        val y = cy + sin(ang) * r
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/** Particle Spectrum: glowing red frequency bars, with particles thrown off the loud ones. */
private fun DrawScope.particles(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    glowCircle(accent, g.artHalf * 1.04f, 1.4f * px, a * (0.5f + 0.5f * g.level))

    val bars = 72
    val r0 = g.bandStart + band * 0.04f
    for (i in 0 until bars) {
        val v = g.band(i, bars)
        val ang = angle(i, bars, t * 0.05f)
        glowRay(accent, ang, r0, r0 + band * (0.04f + 0.42f * v), 1.6f * px, a * (0.35f + 0.65f * v))
    }

    // Particles: each is born at a bar, flies outward and fades; louder bands throw faster, brighter ones.
    val n = 90
    for (k in 0 until n) {
        val seed = rnd(k, 1)
        val slot = (seed * bars).toInt()
        val v = g.band(slot, bars)
        val p = frac(t * (0.25f + 0.35f * rnd(k, 2)) * (0.6f + 0.9f * g.drive) + rnd(k, 3))
        val ang = angle(slot, bars, t * 0.05f) + (rnd(k, 4) - 0.5f) * 0.12f + p * 0.25f * (rnd(k, 5) - 0.5f)
        val r = r0 + band * (0.12f + 0.88f * p) * (0.5f + 0.5f * v)
        val c = if (k % 4 == 0) dotColor else accent
        dotAt(c, ang, r, (0.7f + 1.8f * v * (1f - p)) * px, a * (1f - p) * (0.25f + 0.75f * v))
    }

    // Two thin rings with travelling markers.
    for (k in 0 until 2) {
        val r = g.bandStart + band * (0.82f + 0.12f * k)
        drawCircle(dotColor, radius = r, center = center, alpha = a * 0.14f, style = Stroke(width = 1f * px))
        dotAt(if (k == 0) accent else dotColor, t * (0.7f - 1.4f * k), r, 2.4f * px, a)
    }
}

/** Red Neon Ring: a glowing ring that bulges with the bass and ripples with the treble. */
private fun DrawScope.neon(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val bass = g.bass
    val base = g.bandStart + band * (0.18f + 0.12f * bass)
    val ring = polarRing(center.x, center.y, 160) { i, ang ->
        val v = g.band(i, 160)
        base + band * 0.16f * v * (0.6f + 0.4f * sin(ang * 6f + t * 2.5f))
    }
    glowPath(accent, ring, (2.2f + 1.6f * g.level) * px, a, core = dotColor)

    // A second, calmer ring outside, rotating the other way with a bright arc.
    val r2 = g.bandStart + band * 0.62f
    glowCircle(accent, r2, 1f * px, a * 0.35f)
    arcAt(accent, r2, -t * 40f, 60f + 80f * g.level, 3f * px, a * 0.9f, StrokeCap.Round)
    arcAt(dotColor, r2, -t * 40f + 180f, 30f, 1.6f * px, a * 0.6f, StrokeCap.Round)

    // Inner hairline and an outer ring of drifting neon dots.
    drawCircle(dotColor, radius = g.artHalf * 1.03f, center = center, alpha = a * 0.4f, style = Stroke(width = 1f * px))
    val n = 48
    for (i in 0 until n) {
        val v = g.band(i, n)
        dotAt(accent, angle(i, n, t * 0.2f), g.bandEnd - band * 0.08f, (1f + 1.8f * v) * px, a * (0.2f + 0.8f * v))
    }
}

/** Dynamic Waveform: circular frequency bars mirrored around a centre ring, rounded caps. */
private fun DrawScope.waveform(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val mid = g.bandStart + band * 0.42f
    drawCircle(dotColor, radius = mid, center = center, alpha = a * 0.18f, style = Stroke(width = 1f * px))
    val bars = 96
    val w = (TAU * mid / bars) * 0.42f
    for (i in 0 until bars) {
        val v = g.band(i, bars)
        val ang = angle(i, bars, -t * 0.03f)
        val len = band * (0.03f + 0.36f * v)
        ray(accent, ang, mid - len * 0.55f, mid + len, w * 2.2f, a * 0.12f * (0.4f + v))
        drawLine(
            if (v > 0.75f) dotColor else accent,
            start = Offset(center.x + cos(ang) * (mid - len * 0.55f), center.y + sin(ang) * (mid - len * 0.55f)),
            end = Offset(center.x + cos(ang) * (mid + len), center.y + sin(ang) * (mid + len)),
            strokeWidth = w,
            cap = StrokeCap.Round,
            alpha = (a * (0.45f + 0.55f * v)).coerceIn(0f, 1f),
        )
    }
    glowCircle(accent, g.artHalf * 1.04f, 1.2f * px, a * (0.4f + 0.6f * g.level))
    // Loudness trace: the recent history as a thin line around the outside.
    val trace = polarRing(center.x, center.y, 120) { i, _ -> g.bandEnd - band * (0.1f - 0.08f * g.value(i, 120)) }
    drawPath(trace, dotColor, alpha = a * 0.35f, style = Stroke(width = 1f * px))
}

/** Glass HUD: frosted glass bands with specular highlights, glass segments and a scan sweep. */
private fun DrawScope.glass(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val deg = 180f / PI.toFloat()

    // Two frosted rings with bright edges, like curved glass.
    for (k in 0 until 2) {
        val inner = g.bandStart + band * (0.04f + 0.46f * k)
        val outer = inner + band * (0.3f - 0.08f * k)
        val midR = (inner + outer) / 2f
        drawCircle(dotColor, radius = midR, center = center, alpha = a * 0.05f, style = Stroke(width = outer - inner))
        drawCircle(dotColor, radius = inner, center = center, alpha = a * 0.22f, style = Stroke(width = 1f * px))
        drawCircle(dotColor, radius = outer, center = center, alpha = a * 0.12f, style = Stroke(width = 1f * px))
        // Specular highlight sliding around the glass.
        val sweep = (if (k == 0) 1f else -1f) * t * 30f + k * 140f
        arcAt(dotColor, midR, sweep, 50f, (outer - inner) * 0.7f, a * 0.08f, StrokeCap.Round)
        arcAt(dotColor, outer - 1.5f * px, sweep + 5f, 40f, 1.5f * px, a * 0.5f, StrokeCap.Round)
    }

    // Level segments embedded in the first glass ring, lit by the bands.
    val segR = g.bandStart + band * 0.19f
    val segs = 36
    for (i in 0 until segs) {
        val v = g.band(i, segs)
        val start = i * 360f / segs - 90f + 1.5f
        arcAt(accent, segR, start, 360f / segs - 3f, band * 0.12f * (0.25f + 0.75f * v), a * (0.15f + 0.85f * v))
    }

    // A radar sweep through the outer glass ring.
    val sweepDeg = (t * 80f) % 360f - 90f
    val sr = g.bandStart + band * 0.64f
    for (k in 0 until 10) arcAt(accent, sr, sweepDeg - k * 4f, 4f, band * 0.22f, a * 0.16f * (1f - k / 10f))
    ray(accent, sweepDeg / deg, g.bandStart + band * 0.5f, g.bandStart + band * 0.78f, 1.6f * px, a)

    // Readout ticks on the rim.
    val rr = g.bandEnd - 2f * px
    for (i in 0 until 90) {
        val major = i % 15 == 0
        ray(dotColor, angle(i, 90), rr, rr - band * (if (major) 0.09f else 0.04f), 1f * px, a * (if (major) 0.7f else 0.25f))
    }
    for (q in 0 until 4) dotAt(accent, angle(q, 4, PI.toFloat() / 4f + t * 0.1f), rr - band * 0.12f, 2.2f * px, a * (0.5f + 0.5f * g.level))
}

/** Rotating Vinyl: record grooves outside the spinning cover, a sheen, and a tonearm on the beat. */
private fun DrawScope.vinyl(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val outer = g.bandStart + band * 0.78f
    // The disc and its grooves; each groove brightens with the loudness of a moment in the history.
    drawCircle(Color.Black, radius = (g.bandStart + outer) / 2f, center = center, alpha = a * 0.55f, style = Stroke(width = outer - g.bandStart))
    var r = g.bandStart + 2f * px
    var k = 0
    while (r < outer) {
        val v = g.value(k * 3, 120)
        drawCircle(dotColor, radius = r, center = center, alpha = a * (0.05f + 0.22f * v), style = Stroke(width = 0.7f * px))
        r += 2.6f * px
        k++
    }
    // Sheen: two opposed highlights turning with the record.
    for (s in 0 until 2) {
        val start = t * 90f + s * 180f
        arcAt(dotColor, (g.bandStart + outer) / 2f, start, 26f, (outer - g.bandStart) * 0.9f, a * 0.07f)
    }
    drawCircle(dotColor, radius = outer, center = center, alpha = a * 0.5f, style = Stroke(width = 1.2f * px))
    glowCircle(accent, g.artHalf * 1.04f, 1.6f * px, a * (0.5f + 0.5f * g.level))

    // Tonearm from the top-right, nudged by the bass; the head glows with the level.
    val pivot = Offset(center.x + g.half * 0.86f, center.y - g.half * 0.86f)
    drawCircle(dotColor, radius = 6f * px, center = pivot, alpha = a * 0.8f, style = Stroke(width = 1.5f * px))
    drawCircle(accent, radius = 2.2f * px, center = pivot, alpha = a)
    val headAng = -PI.toFloat() / 2f + 0.62f + 0.05f * g.bass
    val headR = outer - band * 0.12f
    val head = Offset(center.x + cos(headAng) * headR, center.y + sin(headAng) * headR)
    drawLine(dotColor, pivot, head, strokeWidth = 2f * px, alpha = a * 0.85f, cap = StrokeCap.Round)
    drawCircle(accent, radius = (3f + 3f * g.level) * px, center = head, alpha = a * 0.25f)
    drawCircle(accent, radius = 2.6f * px, center = head, alpha = a)

    // Rim beads spinning fast, like the strobe dots on a turntable platter.
    val n = 60
    for (i in 0 until n) dotAt(if (i % 10 == 0) accent else dotColor, angle(i, n, t * 1.2f), g.bandEnd - band * 0.05f, 1.1f * px, a * 0.45f)
}

/** Energy Pulse: shockwaves on loud hits, a turbulent energy field and crackling arcs. */
private fun DrawScope.energy(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    // Core glow hugging the cover.
    drawCircle(accent, radius = g.artHalf * 1.08f, center = center, alpha = a * (0.06f + 0.2f * g.level), style = Stroke(width = band * 0.22f))
    glowCircle(accent, g.artHalf * 1.04f, 1.6f * px, a * (0.6f + 0.4f * g.level), core = dotColor)

    // Shockwaves: faster and brighter when loud.
    for (k in 0 until 4) {
        val p = frac(t * (0.35f + 0.5f * g.drive) + k / 4f)
        val rr = g.bandStart + band * p
        drawCircle(accent, radius = rr, center = center, alpha = a * (1f - p) * (0.15f + 0.6f * g.level), style = Stroke(width = (1f + 3f * (1f - p) * g.level) * px))
    }

    // Energy field: three turbulent rings.
    for (k in 0 until 3) {
        val base = g.bandStart + band * (0.22f + 0.17f * k)
        val freq = 5f + 3f * k
        val speed = (1.4f - 0.4f * k) * (if (k == 1) -1f else 1f)
        val path = polarRing(center.x, center.y, 120) { i, ang ->
            val v = g.band(i, 120)
            base + band * 0.07f * (0.3f + v) * sin(ang * freq + t * speed * 3f) + band * 0.04f * v
        }
        glowPath(if (k == 2) dotColor else accent, path, (1.2f + 0.8f * g.level) * px, a * (0.35f + 0.5f * g.level - 0.08f * k))
    }

    // Crackling arcs: short zig-zags that flash with the treble.
    val treble = g.treble
    for (k in 0 until 8) {
        val flick = frac(t * 3.1f + rnd(k, 9))
        if (flick > 0.35f + 0.5f * (1f - treble)) continue
        val ang0 = angle(k, 8, rnd(k, 10) + t * 0.15f)
        val path = Path()
        val r0 = g.bandStart + band * 0.15f
        for (s in 0..5) {
            val rr = r0 + band * 0.12f * s
            val jitter = (rnd(k * 31 + s, (t * 12f).toInt()) - 0.5f) * 0.09f
            val x = center.x + cos(ang0 + jitter) * rr
            val y = center.y + sin(ang0 + jitter) * rr
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        glowPath(accent, path, 1.2f * px, a * (0.5f + 0.5f * treble), core = dotColor)
    }
}

/**
 * Advanced Spectrum (the default): a glowing ring, mirrored spectrum bars, peak dots,
 * three concentric counter-rotating rings and orbiting particles.
 */
private fun DrawScope.spectrum(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    glowCircle(accent, g.artHalf * (1.04f + 0.03f * g.bass), (1.6f + 1.4f * g.level) * px, a * (0.55f + 0.45f * g.level), core = dotColor)

    // Spectrum bars with glow, and a white peak dot beyond each loud bar.
    val bars = 120
    val r0 = g.bandStart + band * 0.05f
    val w = (TAU * r0 / bars) * 0.5f
    for (i in 0 until bars) {
        val v = g.band(i, bars)
        val ang = angle(i, bars)
        val end = r0 + band * (0.02f + 0.40f * v)
        ray(accent, ang, r0, end, w * 3f, a * 0.10f * (0.3f + v))
        ray(accent, ang, r0, end, w, a * (0.4f + 0.6f * v))
        if (v > 0.3f) dotAt(dotColor, ang, end + 3f * px, 1.1f * px, a * v)
    }

    // Three concentric rings: dotted, segmented and dashed, counter-rotating, with markers.
    val rA = g.bandStart + band * 0.58f
    val nA = 90
    for (i in 0 until nA) dotAt(dotColor, angle(i, nA, t * 0.12f), rA, 0.9f * px, a * (0.2f + 0.5f * g.value(i, nA)))
    val rB = g.bandStart + band * 0.70f
    for (k in 0 until 4) arcAt(dotColor, rB, -t * 36f + k * 90f, 52f + 20f * g.level, 1.4f * px, a * 0.55f)
    arcAt(accent, rB, -t * 36f + 60f, 18f, 3f * px, a, StrokeCap.Round)
    val rC = g.bandStart + band * 0.84f
    for (i in 0 until 60) arcAt(dotColor, rC, t * 14f + i * 6f, 2.4f, (if (i % 5 == 0) 4f else 2f) * px, a * (if (i % 5 == 0) 0.6f else 0.25f))

    // Orbiting particles between the rings, quicker and larger with the music.
    for (k in 0 until 40) {
        val orbit = g.bandStart + band * (0.5f + 0.45f * rnd(k, 11))
        val speed = (0.15f + 0.5f * rnd(k, 12)) * (if (k % 2 == 0) 1f else -1f) * (0.6f + g.drive)
        val ang = rnd(k, 13) * TAU + t * speed
        val v = g.band((frac(ang / TAU) * 64f).toInt(), 64)
        val twinkle = 0.5f + 0.5f * sin(t * (2f + 3f * rnd(k, 14)) + k)
        dotAt(if (k % 5 == 0) accent else dotColor, ang, orbit, (0.7f + 1.6f * v) * px, a * (0.2f + 0.6f * twinkle) * (0.4f + 0.6f * v))
    }

    // Level gauge on the rim: red arc from 12 o'clock.
    val rim = g.bandEnd - 2f * px
    drawCircle(dotColor, radius = rim, center = center, alpha = a * 0.12f, style = Stroke(width = 1f * px))
    arcAt(accent, rim, -90f, 360f * (0.05f + 0.95f * g.level), 2f * px, a * 0.9f, StrokeCap.Round)
}

/** One arc on a circle of radius [r] around the centre, angles in degrees (0 = 3 o'clock). */
private fun DrawScope.arcAt(color: Color, r: Float, startDeg: Float, sweepDeg: Float, width: Float, alpha: Float, cap: StrokeCap = StrokeCap.Butt) =
    drawArc(
        color = color,
        startAngle = startDeg,
        sweepAngle = sweepDeg,
        useCenter = false,
        topLeft = Offset(center.x - r, center.y - r),
        size = Size(r * 2f, r * 2f),
        alpha = alpha.coerceIn(0f, 1f),
        style = Stroke(width = width, cap = cap),
    )

/**
 * Heads-up display, in the spirit of a sci-fi helmet HUD: counter-rotating segmented arcs, a tick
 * ring that lights with the music, a radar sweep, targeting brackets that breathe with the beat,
 * and a red level gauge.
 */
private fun DrawScope.hud(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val deg = 180f / PI.toFloat()
    val t = g.time
    val px = density

    // 1 · Inner ring hugging the cover, with a red level gauge sweeping clockwise from 12 o'clock.
    val r1 = g.artHalf * 1.05f
    arcAt(dotColor, r1, 0f, 360f, 1f * px, a * 0.35f)
    arcAt(accent, r1, -90f, 360f * (0.08f + 0.92f * g.level), 2.5f * px, a * 0.95f, StrokeCap.Round)

    // 2 · Three thick segments turning clockwise.
    val r2 = g.bandStart + band * 0.16f
    val spin2 = t * 40f
    for (k in 0 until 3) {
        arcAt(dotColor, r2, spin2 + k * 120f, 64f, (2.5f + 2f * g.level) * px, a * 0.8f)
        // Small notch just after each segment.
        arcAt(dotColor, r2, spin2 + k * 120f + 70f, 6f, (2.5f + 2f * g.level) * px, a * 0.4f)
    }

    // 3 · Tick ring turning slowly the other way; ticks light up with the loudness at their angle.
    val r3 = g.bandStart + band * 0.42f
    val ticks = 72
    val spin3 = -t * 0.18f
    for (i in 0 until ticks) {
        val ang = angle(i, ticks, spin3)
        val v = g.value(i, ticks)
        val major = i % 6 == 0
        val len = (if (major) 0.16f else 0.08f) * band * (1f + 0.6f * v)
        val c = cos(ang)
        val s = sin(ang)
        drawLine(
            dotColor,
            start = Offset(center.x + c * r3, center.y + s * r3),
            end = Offset(center.x + c * (r3 + len), center.y + s * (r3 + len)),
            strokeWidth = (if (major) 1.6f else 1f) * px,
            alpha = (a * (0.25f + 0.75f * v) * (if (major) 1f else 0.7f)).coerceIn(0f, 1f),
        )
    }

    // 4 · Radar sweep: a bright leading line with a fading trail.
    val sweepDeg = (t * 90f) % 360f - 90f
    val r4 = g.bandStart + band * 0.66f
    for (k in 0 until 8) {
        arcAt(dotColor, (r2 + r4) / 2f, sweepDeg - k * 6f, 6f, (r4 - r2), a * 0.07f * (1f - k / 8f))
    }
    val sa = sweepDeg / deg
    drawLine(
        dotColor,
        start = Offset(center.x + cos(sa) * r2, center.y + sin(sa) * r2),
        end = Offset(center.x + cos(sa) * r4, center.y + sin(sa) * r4),
        strokeWidth = 1.2f * px,
        alpha = a * 0.6f,
    )

    // 5 · Two long arcs turning anticlockwise, faster, with dot end-caps.
    val r5 = g.bandStart + band * 0.74f
    val spin5 = -t * 65f
    for (k in 0 until 2) {
        val start = spin5 + k * 180f
        val sweep = 100f + 30f * g.level
        arcAt(dotColor, r5, start, sweep, 1.5f * px, a * 0.75f)
        val e1 = start / deg
        val e2 = (start + sweep) / deg
        drawCircle(dotColor, radius = 2.4f * px, center = Offset(center.x + cos(e1) * r5, center.y + sin(e1) * r5), alpha = a)
        drawCircle(if (k == 0) accent else dotColor, radius = 2.4f * px, center = Offset(center.x + cos(e2) * r5, center.y + sin(e2) * r5), alpha = a)
    }

    // 6 · Dashed outer ring, drifting slowly.
    val r6 = g.bandEnd - 2f * px
    val dashes = 48
    val drift = t * 6f
    for (i in 0 until dashes) {
        arcAt(dotColor, r6, drift + i * 360f / dashes, 360f / dashes * 0.45f, 1.2f * px, a * 0.3f)
    }

    // 7 · Targeting brackets at the diagonals, pushed outward by the beat.
    val br = r5 + band * (0.05f + 0.12f * g.level)
    for (k in 0 until 4) {
        val mid = 45f + k * 90f
        arcAt(dotColor, br, mid - 9f, 18f, 2f * px, a * 0.9f)
        val ma = mid / deg
        val inner = br - band * 0.08f
        drawLine(
            dotColor,
            start = Offset(center.x + cos(ma) * inner, center.y + sin(ma) * inner),
            end = Offset(center.x + cos(ma) * br, center.y + sin(ma) * br),
            strokeWidth = 2f * px,
            alpha = a * 0.9f,
        )
    }

    // 8 · A red marker riding the outer ring.
    val ma = (-t * 25f - 90f) / deg
    drawCircle(accent, radius = 3f * px, center = Offset(center.x + cos(ma) * r6, center.y + sin(ma) * r6), alpha = a)
}

/** Lets screenshot tests draw one pulse frame without a live player. */
internal object PulseTestHook {
    fun DrawScope.draw(style: PulseStyle, level: Float, history: FloatArray, time: Float, dot: Color, accent: Color, bands: FloatArray = FloatArray(16) { i -> (level * (1.1f - 0.05f * i) * (0.75f + 0.25f * kotlin.math.sin(i * 1.7f + time))).coerceIn(0f, 1f) }) =
        drawPulse(style, 1f, level, history, bands, 0.76f, time, dot, accent, dot)
}

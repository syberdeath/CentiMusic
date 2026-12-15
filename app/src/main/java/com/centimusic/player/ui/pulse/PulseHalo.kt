package com.centimusic.player.ui.pulse

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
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
        drawPulse(style, pulse.activity, pulse.level, pulse.history, artworkFraction, timeSec(), dotColor, accent, restColor)
    }
}

/** Draws one frame of [style] from raw values (also used by the screenshot tests). */
internal fun DrawScope.drawPulse(
    style: PulseStyle,
    activity: Float,
    level: Float,
    history: FloatArray,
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
        PulseStyle.RADAR -> radar(g, dotColor, accent)
        PulseStyle.SPECTRUM -> spectrum(g, dotColor, accent)
        PulseStyle.LOCK_ON -> lockOn(g, dotColor, accent)
    }
}

private class Geometry(
    val activity: Float,
    val level: Float,
    val history: FloatArray,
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
    ring(g, accent)

    // Coils, turning slowly; each glows red as it charges.
    val rc = g.bandStart + band * 0.2f
    val coilSpin = t * 14f
    for (i in 0 until 10) {
        val v = g.value(i, 10)
        val start = coilSpin + i * 36f + 4f
        arcAt(dotColor, rc, start, 28f, band * 0.13f, a * 0.18f)
        arcAt(accent, rc, start, 28f, band * 0.13f * (0.35f + 0.65f * v), a * (0.35f + 0.65f * v))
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

/**
 * Radar: a sweep with a fading dot trail circles the cover; blips set by the loudness at their
 * bearing flare as the sweep passes and fade until it comes round again.
 */
private fun DrawScope.radar(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    ring(g, accent)

    // Dotted range rings and a crosshair.
    for (k in 0 until 3) {
        val r = g.bandStart + band * (0.25f + 0.3f * k)
        val n = 56 + 16 * k
        for (i in 0 until n) dotAt(dotColor, angle(i, n), r, 0.9f * px, a * 0.18f)
    }
    for (q in 0 until 4) {
        val ang = angle(q, 4)
        var r = g.bandStart + band * 0.08f
        while (r < g.bandEnd) { dotAt(dotColor, ang, r, 0.9f * px, a * 0.22f); r += band * 0.07f }
    }

    // The sweep: leading spoke in red, then a fading trail of dotted spokes.
    val sweep = t * (1.3f + 0.9f * g.drive) - PI.toFloat() / 2f
    for (k in 0 until 16) {
        val ang = sweep - k * 0.05f
        val fade = 1f - k / 16f
        var r = g.bandStart + band * 0.06f
        while (r < g.bandEnd - band * 0.04f) {
            dotAt(if (k == 0) accent else dotColor, ang, r, (if (k == 0) 1.6f else 1.1f) * px, a * fade * fade * (if (k == 0) 1f else 0.5f))
            r += band * 0.055f
        }
    }

    // Blips: one per bearing, placed by loudness, flaring when the sweep passes.
    val n = 18
    for (i in 0 until n) {
        val ang = angle(i, n, 0.17f)
        val v = g.value(i, n)
        val since = ahead(ang, sweep)
        val flare = kotlin.math.exp(-since * 1.1f)
        val r = g.bandStart + band * (0.15f + 0.75f * v)
        val loud = v > 0.6f
        dotAt(if (loud) accent else dotColor, ang, r, (1.6f + 2.6f * flare * (0.4f + 0.6f * v)) * px, a * (0.15f + 0.85f * flare))
        if (loud && flare > 0.5f) {
            drawCircle(accent, radius = (5f + 6f * (1f - flare)) * px, center = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r), alpha = a * flare * 0.6f, style = Stroke(width = 1f * px))
        }
    }

    // Bearing ring: dashes drifting, with a red marker opposite the sweep.
    val r6 = g.bandEnd - 2f * px
    for (i in 0 until 60) {
        val major = i % 5 == 0
        ray(dotColor, angle(i, 60, t * 0.05f), r6, r6 - band * (if (major) 0.06f else 0.03f), 1f * px, a * (if (major) 0.6f else 0.3f))
    }
    dotAt(accent, sweep + PI.toFloat(), r6, 2.6f * px, a)
}

/**
 * Spectrum: a ring of dot columns rises with the loudness at each angle, with a red peak dot on
 * top, a scanner that brightens the columns it passes, and two counter-rotating readout arcs.
 */
private fun DrawScope.spectrum(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    ring(g, accent)

    val cols = 56
    val rows = 5
    val baseR = g.bandStart + band * 0.12f
    val step = band * 0.1f
    val scan = t * 0.9f - PI.toFloat() / 2f
    for (i in 0 until cols) {
        val ang = angle(i, cols, t * 0.04f)
        val v = g.value(i, cols)
        val lit = v * rows
        val near = cos(ang - scan).coerceAtLeast(0f).let { it * it * it * it * it * it }
        for (k in 0 until rows) {
            val on = (lit - k).coerceIn(0f, 1f)
            val top = on > 0f && lit - k <= 1f
            dotAt(
                if (top && v > 0.35f) accent else dotColor,
                ang, baseR + step * k,
                (1.1f + 0.5f * on + 0.6f * near) * px,
                a * (0.1f + 0.8f * on + 0.35f * near),
            )
        }
    }

    // Readout arcs outside the columns, turning in opposite directions with dot end-caps.
    val ro = baseR + step * rows + band * 0.06f
    for (k in 0 until 2) {
        val dir = if (k == 0) 1f else -1f
        val start = t * 50f * dir + k * 90f
        val sweep = 70f + 40f * g.level
        val r = ro + k * band * 0.07f
        arcAt(dotColor, r, start, sweep, 1.3f * px, a * 0.7f)
        arcAt(dotColor, r, start + 180f, sweep * 0.6f, 1.3f * px, a * 0.45f)
        val e = (start + sweep) * PI.toFloat() / 180f
        dotAt(if (k == 0) accent else dotColor, e, r, 2.2f * px, a)
    }

    // The scanner itself: a short red arc on the inner ring.
    arcAt(accent, g.artHalf * 1.05f, scan * 180f / PI.toFloat() - 8f, 16f, 3f * px, a, StrokeCap.Round)
}

/**
 * Lock-on: a targeting reticle. Corner brackets close in on the beat, a segmented ring spins fast,
 * a dotted ring turns the other way, readouts blink and a red lock ring fires on loud hits.
 */
private fun DrawScope.lockOn(g: Geometry, dotColor: Color, accent: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val deg = 180f / PI.toFloat()

    // Inner segmented ring, spinning fast.
    val r1 = g.artHalf * 1.07f
    for (k in 0 until 6) arcAt(dotColor, r1, t * 70f + k * 60f, 42f, 2.2f * px, a * 0.75f)
    arcAt(accent, r1, -90f, 360f * (0.06f + 0.94f * g.level), 1.2f * px, a * 0.9f)

    // Dotted ring turning the other way; every eighth dot red.
    val r2 = g.bandStart + band * 0.4f
    val n2 = 64
    for (i in 0 until n2) {
        val v = g.value(i, n2)
        dotAt(if (i % 8 == 0) accent else dotColor, angle(i, n2, -t * 0.5f), r2, (1f + 1.2f * v) * px, a * (0.3f + 0.6f * v))
    }

    // Corner brackets closing in on the beat, turning slowly.
    val rb = g.bandStart + band * (0.82f - 0.22f * g.level)
    for (k in 0 until 4) {
        val mid = t * 12f + 45f + k * 90f
        arcAt(dotColor, rb, mid - 14f, 28f, 2.4f * px, a)
        ray(dotColor, (mid - 14f) / deg, rb, rb - band * 0.08f, 2.4f * px, a)
        ray(dotColor, (mid + 14f) / deg, rb, rb - band * 0.08f, 2.4f * px, a)
    }

    // Lock ring: a red ring that fires from the brackets and spreads out on loud parts.
    val p = frac(t * (0.7f + 0.8f * g.level))
    drawCircle(accent, radius = rb + (g.bandEnd - rb) * p, center = center, alpha = a * (1f - p) * g.level, style = Stroke(width = 1.4f * px))

    // Blinking readouts at the four cardinal points: three short bars each.
    for (q in 0 until 4) {
        val ang = angle(q, 4, t * 0.03f)
        for (b in 0 until 3) {
            val blink = 0.5f + 0.5f * sin(t * 5f + q * 1.7f + b * 1.1f)
            val off = (b - 1) * 0.045f
            ray(dotColor, ang + off, g.bandEnd - band * 0.12f, g.bandEnd - band * (0.12f - 0.08f * blink), 1.4f * px, a * (0.3f + 0.7f * blink))
        }
    }

    // A chevron of three dots orbiting the outside, with a red tip.
    val ca = t * 0.8f
    val rc = g.bandEnd - band * 0.03f
    dotAt(accent, ca, rc, 2.6f * px, a)
    dotAt(dotColor, ca - 0.06f, rc - band * 0.03f, 1.8f * px, a * 0.8f)
    dotAt(dotColor, ca - 0.06f, rc + band * 0.03f, 1.8f * px, a * 0.8f)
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
    fun DrawScope.draw(style: PulseStyle, level: Float, history: FloatArray, time: Float, dot: Color, accent: Color) =
        drawPulse(style, 1f, level, history, 0.76f, time, dot, accent, dot)
}

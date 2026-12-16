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
 * JARVIS visualizers: a futuristic AI reactor in red and orange neon — rotating concentric rings,
 * scanning lines, energy particles and pulsating shockwaves around the artwork.
 */
internal object JarvisPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.HUD -> hud(g, dotColor, accent)
        PulseStyle.REACTOR -> reactor(g, dotColor, accent)
        PulseStyle.PARTICLES -> particles(g, dotColor, accent)
        PulseStyle.NEON -> neon(g, dotColor, accent)
        PulseStyle.WAVEFORM -> waveform(g, dotColor, accent)
        PulseStyle.GLASS -> glass(g, dotColor, accent)
        PulseStyle.ENERGY -> energy(g, dotColor, accent)
        else -> spectrum(g, dotColor, accent)
    }
}

/**
 * Reactor: ten coil blocks charge with the loudness at their angle, a charge wave races around
 * three dotted rings, sparks fly off the coils and six brackets turn the other way.
 */
internal fun DrawScope.reactor(g: Geometry, dotColor: Color, accent: Color) {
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

/** Particle Spectrum: glowing red frequency bars, with particles thrown off the loud ones. */
internal fun DrawScope.particles(g: Geometry, dotColor: Color, accent: Color) {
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
    val n = g.count(90)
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
internal fun DrawScope.neon(g: Geometry, dotColor: Color, accent: Color) {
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
internal fun DrawScope.waveform(g: Geometry, dotColor: Color, accent: Color) {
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
internal fun DrawScope.glass(g: Geometry, dotColor: Color, accent: Color) {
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


/** Energy Pulse: shockwaves on loud hits, a turbulent energy field and crackling arcs. */
internal fun DrawScope.energy(g: Geometry, dotColor: Color, accent: Color) {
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
        glowPath(g.alt(accent), path, 1.2f * px, a * (0.5f + 0.5f * treble), core = dotColor)
    }
}

/**
 * Advanced Spectrum (the default): a glowing ring, mirrored spectrum bars, peak dots,
 * three concentric counter-rotating rings and orbiting particles.
 */
internal fun DrawScope.spectrum(g: Geometry, dotColor: Color, accent: Color) {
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
    for (k in 0 until g.count(40)) {
        val orbit = g.bandStart + band * (0.5f + 0.45f * rnd(k, 11))
        val speed = (0.15f + 0.5f * rnd(k, 12)) * (if (k % 2 == 0) 1f else -1f) * (0.6f + g.drive)
        val ang = rnd(k, 13) * TAU + t * speed
        val v = g.band((frac(ang / TAU) * 64f).toInt(), 64)
        val twinkle = 0.5f + 0.5f * sin(t * (2f + 3f * rnd(k, 14)) + k)
        dotAt(if (k % 5 == 0) g.alt(accent) else dotColor, ang, orbit, (0.7f + 1.6f * v) * px, a * (0.2f + 0.6f * twinkle) * (0.4f + 0.6f * v))
    }

    // Level gauge on the rim: red arc from 12 o'clock.
    val rim = g.bandEnd - 2f * px
    drawCircle(dotColor, radius = rim, center = center, alpha = a * 0.12f, style = Stroke(width = 1f * px))
    arcAt(accent, rim, -90f, 360f * (0.05f + 0.95f * g.level), 2f * px, a * 0.9f, StrokeCap.Round)
}

/**
 * Heads-up display, in the spirit of a sci-fi helmet HUD: counter-rotating segmented arcs, a tick
 * ring that lights with the music, a radar sweep, targeting brackets that breathe with the beat,
 * and a red level gauge.
 */
internal fun DrawScope.hud(g: Geometry, dotColor: Color, accent: Color) {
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

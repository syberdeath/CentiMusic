package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotateRad
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.centimusic.player.data.preferences.PulseStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Roots colours: red, gold, green, with a warm orange. */
internal object Roots {
    val Red = Color(0xFFFF3030)
    val Gold = Color(0xFFFFD600)
    val Green = Color(0xFF00C853)
    val Orange = Color(0xFFFF9800)
    val tri = listOf(Green, Gold, Red)
}

/**
 * Reggae visualizers: roots, dub and sound-system vinyl. Everything that moves is driven by the
 * measured audio: the 16 frequency bands, bass / mid / treble, the loudness history and the beat
 * onset. Positions are fixed (bass at 12 o'clock, treble at 6, mirrored), so you can read the mix.
 * The only motion on a clock is the record turning, as a record does.
 */
internal object ReggaePulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.REGGAE_REACTOR -> reggaeReactor(g, dotColor)
        PulseStyle.DUB -> reggaeDubWave(g, dotColor)
        PulseStyle.VINYL -> reggaeVinyl(g, dotColor)
        PulseStyle.TROPICAL -> reggaeTropical(g, dotColor)
        PulseStyle.RIDDIM -> reggaeRiddim(g, dotColor)
        PulseStyle.SUNRISE -> reggaeSunrise(g, dotColor)
        PulseStyle.STEPPERS -> reggaeSteppers(g, dotColor)
        else -> reggaeRoots(g, dotColor)
    }
}

/** Segment colour for a meter: green low, gold middle, red at the top, like a sound-system VU. */
private fun meterColor(k: Int, segs: Int): Color = when {
    k < segs / 3 -> Roots.Green
    k < segs * 2 / 3 -> Roots.Gold
    else -> Roots.Red
}

/**
 * Roots Equalizer: a circular segmented spectrum analyzer. Each bar is one point on the spectrum
 * (bass at the top, treble at the bottom), lit segment by segment exactly to its measured level,
 * with a bright cap on the top lit segment. The inner ring thickens with the bass and seeds burst
 * out of the loudest bars on each beat.
 */
internal fun DrawScope.reggaeRoots(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    // Bass ring: thickness and brightness follow the low bands.
    drawCircle(Roots.Gold, radius = g.artHalf * (1.04f + 0.03f * g.bass), center = center, alpha = a * (0.35f + 0.65f * g.bass), style = Stroke(width = (1.5f + 4f * g.bass) * px))
    val bars = 48
    val segs = 8
    val r0 = g.bandStart + band * 0.06f
    val seg = band * 0.68f / segs
    for (i in 0 until bars) {
        val v = g.band(i, bars)
        val ang = angle(i, bars)
        val lit = v * segs
        val top = lit.toInt().coerceAtMost(segs - 1)
        for (k in 0 until segs) {
            val on = (lit - k).coerceIn(0f, 1f)
            val r1 = r0 + seg * k
            val r2 = r1 + seg * 0.72f
            val cap = k == top && lit > 0.35f
            if (on > 0.5f) drawLine(
                meterColor(k, segs),
                Offset(center.x + cos(ang) * r1, center.y + sin(ang) * r1),
                Offset(center.x + cos(ang) * r2, center.y + sin(ang) * r2),
                strokeWidth = 8f * px,
                cap = StrokeCap.Round,
                alpha = (a * 0.14f * on).coerceIn(0f, 1f),
            )
            drawLine(
                meterColor(k, segs),
                Offset(center.x + cos(ang) * r1, center.y + sin(ang) * r1),
                Offset(center.x + cos(ang) * r2, center.y + sin(ang) * r2),
                strokeWidth = (if (cap) 4.2f else 3.2f) * px,
                cap = StrokeCap.Round,
                alpha = (a * if (on > 0f) 0.35f + 0.65f * on else 0.07f).coerceIn(0f, 1f),
            )
        }
    }
    // Seeds fly out of the bars on a beat: each one belongs to a bar and only shows when that
    // bar is loud and a hit just landed.
    val n = g.count(36)
    for (k in 0 until n) {
        val slot = (rnd(k, 31) * bars).toInt()
        val v = g.band(slot, bars)
        val hit = g.onset * v
        if (hit < 0.04f) continue
        val p = frac(g.time * 0.9f + rnd(k, 32))
        val r = r0 + seg * segs + band * 0.25f * p
        dotAt(meterColor((v * segs).toInt().coerceIn(0, segs - 1), segs), angle(slot, bars), r, (1.2f + 2f * hit) * px, a * (1f - p) * hit * 2f)
    }
}

/**
 * Dub Wave: three horizontal waves (red above, yellow through the middle, green below) drawn
 * across the visualizer. Along each wave the height is the spectrum (bass in the middle, treble at
 * the edges), the swing grows with the bass, and two fading dub echoes trail behind it using the
 * loudness from a moment earlier.
 */
internal fun DrawScope.reggaeDubWave(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val w = size.width
    val rows = floatArrayOf(center.y - g.artHalf - band * 0.45f, center.y, center.y + g.artHalf + band * 0.45f)
    val colours = listOf(Roots.Red, Roots.Gold, Roots.Green)
    val points = 96
    for (k in 0 until 3) {
        for (echo in 2 downTo 0) {
            val delayed = if (echo == 0) 1f else (g.value(echo * 5, maxOf(1, g.history.size)) / maxOf(0.05f, g.level)).coerceIn(0f, 1.3f)
            val path = androidx.compose.ui.graphics.Path()
            for (i in 0..points) {
                val x01 = i / points.toFloat()
                // Mirrored: bass in the middle, treble at both edges.
                val v = g.bandAt(kotlin.math.abs(x01 - 0.5f) * 2f)
                val amp = band * (0.10f + 0.32f * g.bass) * v * delayed
                val y = rows[k] + sin(x01 * 6f * PI.toFloat() + g.time * 2.2f + k * 1.3f + echo * 0.6f) * amp
                val x = x01 * w
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            val alpha = a * (if (echo == 0) 0.9f else 0.3f / echo) * (0.35f + 0.65f * g.level)
            if (echo == 0) drawPath(path, colours[k], alpha = (alpha * 0.25f).coerceIn(0f, 1f), style = Stroke(width = (6f + 6f * g.bass) * px))
            drawPath(path, colours[k], alpha = alpha.coerceIn(0f, 1f), style = Stroke(width = (1.6f + 1.4f * g.bass) * px, cap = StrokeCap.Round))
        }
    }
    drawCircle(Roots.Gold, radius = g.artHalf * 1.04f, center = center, alpha = a * (0.3f + 0.6f * g.bass), style = Stroke(width = (1.5f + 2.5f * g.bass) * px))
}

/**
 * Sound System Vinyl: grooves whose brightness is the loudness history (newest at the label), a
 * label ring split into bass / mid / treble arcs whose thickness follows each range, a tonearm that
 * kicks with the bass, and rim beads that are a mirrored spectrum.
 */
internal fun DrawScope.reggaeVinyl(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val outer = g.bandStart + band * 0.8f
    drawCircle(Color(0xFF0B0805), radius = (g.bandStart + outer) / 2f, center = center, alpha = a * 0.9f, style = Stroke(width = outer - g.bandStart))
    var r = g.bandStart + 2f * px
    var k = 0
    val grooves = ((outer - g.bandStart) / (2.6f * px)).toInt().coerceAtLeast(1)
    while (r < outer) {
        val v = g.value(k, grooves)
        drawCircle(cream, radius = r, center = center, alpha = a * (0.03f + 0.25f * v), style = Stroke(width = 0.7f * px))
        r += 2.6f * px
        k++
    }
    // Light sheen turning with the record (the one clock-driven motion).
    for (s in 0 until 2) arcAt(cream, (g.bandStart + outer) / 2f, t * 70f + s * 180f, 24f, (outer - g.bandStart) * 0.9f, a * 0.05f)
    val drives = floatArrayOf(g.bass, g.mid, g.treble)
    for (i in 0 until 3) arcAt(Roots.tri[i], g.artHalf * 1.05f, t * 33f + i * 120f, 112f, (1.5f + 6f * drives[i]) * px, a * (0.4f + 0.6f * drives[i]), StrokeCap.Round)
    drawCircle(Roots.Gold, radius = outer, center = center, alpha = a * 0.6f, style = Stroke(width = 1.4f * px))
    // Circular spectrum round the record: one continuous line per colour, turning with it.
    val n = 120
    for (k in 0 until 3) {
        val spin = t * 0.58f
        val wave = polarRing(center.x, center.y, n) { i, _ -> outer + band * 0.04f + band * (0.06f + 0.1f * k) * g.band((i + k * 13) % n, n) }
        val path = wave
        rotateRad(spin) {
            drawPath(path, Roots.tri[2 - k], alpha = a * 0.22f, style = Stroke(width = 6f * px))
            drawPath(path, Roots.tri[2 - k], alpha = a * (0.6f + 0.4f * g.level), style = Stroke(width = 1.6f * px))
        }
    }
}

/**
 * Riddim Rings: red = bass, gold = mids, green = treble. Each ring's radius, width and glow follow
 * its range and flash on beats. Particles sit at a point on the spectrum and grow with it.
 */
internal fun DrawScope.reggaeRiddim(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val drives = floatArrayOf(g.bass, g.mid, g.treble)
    val colours = listOf(Roots.Red, Roots.Gold, Roots.Green)
    for (k in 0 until 3) {
        val v = drives[k]
        val hit = if (k == 0) g.onset else 0f
        val r = g.bandStart + band * (0.14f + 0.24f * k) + band * 0.07f * v
        drawCircle(colours[k], radius = r, center = center, alpha = a * (0.08f + 0.25f * v + 0.2f * hit), style = Stroke(width = (8f + 16f * v) * px))
        drawCircle(colours[k], radius = r, center = center, alpha = a * (0.45f + 0.55f * v), style = Stroke(width = (1.5f + 2.5f * v) * px))
    }
    val n = g.count(40)
    for (k in 0 until n) {
        val x = rnd(k, 44)
        val v = g.bandAt(x)
        // Low frequencies sit near the bass ring, highs near the treble ring.
        val orbit = g.bandStart + band * (0.12f + 0.7f * x) + band * 0.05f * v
        val ang = rnd(k, 42) * TAU + t * 0.15f * (if (k % 2 == 0) 1f else -1f)
        dotAt(colours[(x * 2.99f).toInt()], ang, orbit, (0.8f + 3f * v) * px, a * (0.15f + 0.8f * v))
    }
    drawCircle(Roots.Orange, radius = g.artHalf * 1.04f, center = center, alpha = a * (0.4f + 0.6f * g.level), style = Stroke(width = 1.6f * px))
}

/**
 * Reggae Reactor: three concentric glowing rings round the cover, red for the bass, yellow for
 * the mids, green for the treble; each ring's glow, width and reach follow its range. Particles
 * fly out of the rings from their point on the spectrum, more and faster on each beat.
 */
internal fun DrawScope.reggaeReactor(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val drives = floatArrayOf(g.bass, g.mid, g.treble)
    val colours = listOf(Roots.Red, Roots.Gold, Roots.Green)
    for (k in 0 until 3) {
        val v = drives[k]
        val r = g.bandStart + band * (0.08f + 0.17f * k) + band * 0.05f * v
        drawCircle(colours[k], radius = r, center = center, alpha = a * (0.06f + 0.22f * v), style = Stroke(width = (10f + 18f * v) * px))
        drawCircle(colours[k], radius = r, center = center, alpha = a * (0.14f + 0.3f * v), style = Stroke(width = (4f + 6f * v) * px))
        drawCircle(colours[k], radius = r, center = center, alpha = a * (0.6f + 0.4f * v), style = Stroke(width = (1.4f + 1.6f * v) * px))
    }
    // Particles: each belongs to a point on the spectrum and only flies while that point is loud.
    val n = g.count(72)
    for (k in 0 until n) {
        val slot = (rnd(k, 51) * 48).toInt()
        val v = g.band(slot, 48)
        if (v < 0.12f) continue
        val ring = (rnd(k, 52) * 2.99f).toInt()
        val speed = 0.35f + 0.5f * v + 0.6f * g.onset
        val p = frac(g.time * speed + rnd(k, 53))
        val r0 = g.bandStart + band * (0.08f + 0.17f * ring)
        val r = r0 + band * 0.5f * p
        dotAt(colours[ring], angle(slot, 48), r, (0.8f + 2.4f * v) * px * (1f - p * 0.5f), a * v * (1f - p))
    }
}

/** Sunrise Rays: 36 rays (mirrored spectrum) whose length is each frequency, coloured green → gold → red by height. */
internal fun DrawScope.reggaeSunrise(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val n = 36
    val r0 = g.bandStart + band * 0.04f
    drawCircle(Roots.Gold, radius = g.artHalf * 1.05f, center = center, alpha = a * (0.3f + 0.7f * g.bass), style = Stroke(width = (1.5f + 3f * g.bass) * px))
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val len = band * (0.06f + 0.86f * v)
        // Three stacked parts so a ray only turns gold and red when it's long.
        val parts = floatArrayOf(0.33f, 0.66f, 1f)
        var from = r0
        for (k in 0 until 3) {
            val to = r0 + band * 0.92f * parts[k]
            val end = minOf(to, r0 + len)
            if (end <= from) break
            ray(Roots.tri[k], ang, from, end, 4f * px, a * (0.5f + 0.5f * v))
            from = to
        }
    }
}

/**
 * Tropical Energy: three organic, flowing shapes (green, yellow, red) that swell with the spectrum
 * round the cover, and pulse rings that travel outward carrying the loudness of the last moments.
 */
internal fun DrawScope.reggaeTropical(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val drives = floatArrayOf(g.bass, g.mid, g.treble)
    // Pulse rings: ring j shows the loudness from j*4 slices ago, so beats ripple outward.
    for (j in 0 until 6) {
        val v = g.value(j * 4, maxOf(1, g.history.size))
        val r = g.artHalf * 1.04f + band * 0.15f * j
        drawCircle(Roots.tri[j % 3], radius = r, center = center, alpha = a * v * (1f - j / 7f) * 0.55f, style = Stroke(width = (1f + 3f * v) * px))
    }
    val points = 120
    for (k in 2 downTo 0) {
        val base = g.bandStart + band * (0.06f + 0.16f * k)
        val wobble = band * 0.035f * g.level
        val shape = polarRing(center.x, center.y, points) { i, ang ->
            base + band * 0.22f * g.band((i + k * 17) % points, points) * (0.45f + 0.55f * drives[k]) +
                sin(ang * 3f + g.time * (0.7f + 0.2f * k) + k * 2f) * wobble
        }
        val c = Roots.tri[2 - k]
        drawPath(shape, Brush.radialGradient(listOf(Color.Transparent, c.copy(alpha = 0.22f * a)), center = center, radius = base + band * 0.3f))
        drawPath(shape, c, alpha = a * (0.25f), style = Stroke(width = 6f * px))
        drawPath(shape, c, alpha = a * (0.55f + 0.45f * drives[k]), style = Stroke(width = 1.8f * px))
    }
}

/**
 * Steppers Drum: four pads round the cover: kick (top, bass + beat onset), snare (right, mids on a
 * hit), hi-hat (bottom, treble) and rim (left, overall level). Each fires a ripple when it hits.
 */
internal fun DrawScope.reggaeSteppers(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val kick = (g.bass * 0.5f + g.onset * g.bass).coerceIn(0f, 1f)
    val snare = (g.mid * g.onset * 1.6f + g.mid * 0.3f).coerceIn(0f, 1f)
    val hat = g.treble
    val rim = g.level
    val pads = floatArrayOf(kick, snare, hat, rim)
    val colours = listOf(Roots.Red, Roots.Gold, Roots.Green, Roots.Orange)
    val r = g.bandStart + band * 0.5f
    drawCircle(cream, radius = r, center = center, alpha = a * 0.1f, style = Stroke(width = 1f * px))
    for (k in 0 until 4) {
        val v = pads[k]
        val ang = -PI.toFloat() / 2f + k * PI.toFloat() / 2f
        val pc = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        val size = band * 0.16f
        drawCircle(Color(0xFF2B2016), radius = size, center = pc, alpha = a)
        drawCircle(colours[k], radius = size * (0.35f + 0.6f * v), center = pc, alpha = a * (0.35f + 0.65f * v))
        drawCircle(colours[k], radius = size * (1.1f + 0.8f * v), center = pc, alpha = a * 0.6f * v, style = Stroke(width = 1.5f * px))
    }
    // The kick pushes a ring out from the cover.
    drawCircle(Roots.Red, radius = g.artHalf * (1.04f + 0.12f * kick), center = center, alpha = a * kick, style = Stroke(width = 2.5f * px))
}

package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.centimusic.player.data.preferences.PulseStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Roots colours: red, gold, green, with a warm orange. */
internal object Roots {
    val Red = Color(0xFFE31B23)
    val Gold = Color(0xFFFCD116)
    val Green = Color(0xFF009B3A)
    val Orange = Color(0xFFF7941D)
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
        PulseStyle.DUB -> reggaeDub(g, dotColor)
        PulseStyle.VINYL -> reggaeVinyl(g, dotColor)
        PulseStyle.RIDDIM -> reggaeRiddim(g, dotColor)
        PulseStyle.SPEAKER -> reggaeSpeaker(g, dotColor)
        PulseStyle.SUNRISE -> reggaeSunrise(g, dotColor)
        PulseStyle.BASSLINE -> reggaeBassline(g, dotColor)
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
 * Dub Echo: the current spectrum drawn as a ring, then repeated outward as fading echoes, each
 * scaled by how loud the song was a moment earlier (like a tape delay). Eight skank lamps flash
 * only on real offbeat hits (beat onset weighted by the mids and treble).
 */
internal fun DrawScope.reggaeDub(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val echoes = 4
    val points = 120
    for (e in echoes - 1 downTo 0) {
        // Echo e is the spectrum shape at the loudness from e*6 slices ago.
        val delayed = if (e == 0) 1f else (g.value(e * 6, maxOf(1, g.history.size)) / maxOf(0.05f, g.level)).coerceIn(0f, 1.4f)
        val base = g.bandStart + band * (0.08f + 0.2f * e)
        val c = Roots.tri[e % 3]
        val wave = polarRing(center.x, center.y, points) { i, _ ->
            base + band * 0.16f * g.band(i, points) * delayed
        }
        val alpha = a * (1f - e * 0.22f) * (0.35f + 0.65f * g.level)
        drawPath(wave, c, alpha = (alpha * 0.22f).coerceIn(0f, 1f), style = Stroke(width = 6f * px))
        drawPath(wave, c, alpha = alpha.coerceIn(0f, 1f), style = Stroke(width = 1.8f * px))
    }
    val skank = (g.onset * (0.4f + 0.6f * maxOf(g.mid, g.treble))).coerceIn(0f, 1f)
    for (k in 0 until 8) {
        dotAt(Roots.Gold, angle(k, 8, PI.toFloat() / 8f), g.bandEnd - band * 0.05f, (1.6f + 3f * skank) * px, a * (0.2f + 0.8f * skank))
    }
    drawCircle(cream, radius = g.artHalf * 1.04f, center = center, alpha = a * (0.25f + 0.5f * g.bass), style = Stroke(width = (1f + 2f * g.bass) * px))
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
    val pivot = Offset(center.x + g.half * 0.86f, center.y - g.half * 0.86f)
    drawCircle(Roots.Gold, radius = 7f * px, center = pivot, alpha = a, style = Stroke(width = 2f * px))
    val headAng = -PI.toFloat() / 2f + 0.62f + 0.08f * g.bass + 0.04f * g.onset
    val headR = outer - band * 0.12f
    val head = Offset(center.x + cos(headAng) * headR, center.y + sin(headAng) * headR)
    drawLine(cream, pivot, head, strokeWidth = 2.4f * px, alpha = a * 0.85f, cap = StrokeCap.Round)
    drawCircle(Roots.Red, radius = (2.5f + 2f * g.bass) * px, center = head, alpha = a)
    val n = 48
    for (i in 0 until n) {
        val v = g.band(i, n)
        dotAt(meterColor((v * 6).toInt().coerceIn(0, 5), 6), angle(i, n), g.bandEnd - band * 0.05f, (0.8f + 2.2f * v) * px, a * (0.2f + 0.8f * v))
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
 * Speaker Stack: the cover sits in a sound-system speaker. The cone rings are pushed outward by the
 * bass (excursion), the surround brightens with the mids, and four tweeters at the corners light
 * with the treble.
 */
internal fun DrawScope.reggaeSpeaker(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val push = g.bass
    // Cabinet ring and surround.
    drawCircle(Color(0xFF1A130B), radius = g.bandStart + band * 0.55f, center = center, alpha = a * 0.9f, style = Stroke(width = band * 0.5f))
    drawCircle(Roots.Gold, radius = g.bandStart + band * 0.78f, center = center, alpha = a * (0.3f + 0.6f * g.mid), style = Stroke(width = (2f + 4f * g.mid) * px))
    // Cone rings, spaced further apart as the cone pushes out.
    for (k in 0 until 6) {
        val r = g.bandStart + band * (0.06f + 0.1f * k) * (1f + 0.25f * push)
        drawCircle(cream, radius = r, center = center, alpha = a * (0.10f + 0.25f * push) * (1f - k * 0.1f), style = Stroke(width = 1f * px))
    }
    drawCircle(Roots.Orange, radius = g.artHalf * (1.04f + 0.06f * push), center = center, alpha = a * (0.5f + 0.5f * push), style = Stroke(width = (2f + 3f * push) * px))
    // Corner tweeters: one per treble band.
    for (k in 0 until 4) {
        val v = g.rawBand(12 + k)
        val ang = -PI.toFloat() * 3f / 4f + k * PI.toFloat() / 2f
        val r = g.bandEnd - band * 0.1f
        dotAt(Color(0xFF2B2016), ang, r, band * 0.09f, a)
        dotAt(Roots.tri[k % 3], ang, r, band * 0.09f * (0.3f + 0.6f * v), a * (0.3f + 0.7f * v))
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
 * Bassline Waves: the loudness history wrapped around the cover three times, offset in time, in
 * green, gold and red, each scaled by bass, mids and treble.
 */
internal fun DrawScope.reggaeBassline(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val drives = floatArrayOf(g.bass, g.mid, g.treble)
    val points = 144
    for (k in 2 downTo 0) {
        val base = g.bandStart + band * (0.12f + 0.26f * k)
        val wave = polarRing(center.x, center.y, points) { i, _ ->
            base + band * 0.2f * g.value(i + k * 8, points) * (0.4f + 0.6f * drives[k])
        }
        val c = Roots.tri[k]
        drawPath(wave, c, alpha = a * 0.2f, style = Stroke(width = 6f * px))
        drawPath(wave, c, alpha = a * (0.5f + 0.5f * drives[k]), style = Stroke(width = 1.8f * px))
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

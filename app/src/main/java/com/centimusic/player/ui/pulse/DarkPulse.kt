package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.centimusic.player.data.preferences.PulseStyle
import kotlin.math.sin

/** Emo colours: neon red, blood red and white. */
internal object Emo {
    val Red = Color(0xFFFF1744)
    val Blood = Color(0xFF8B0000)
    val White = Color.White
}

/**
 * Dark (Emo / Gothic) visualizers. Every length, brightness and particle count follows the
 * measured audio: the 16 frequency bands (bass at 12 o'clock, treble at 6, mirrored), the
 * loudness history and the beat onset. Time only moves particles along their paths, and it only
 * advances while music plays.
 */
internal object DarkPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.BLOOD_MOON -> emoBloodMoon(g, dotColor)
        PulseStyle.GOTHIC_SPECTRUM -> emoGothicSpectrum(g, dotColor)
        PulseStyle.DARK_WAVE -> emoDarkWave(g, dotColor)
        PulseStyle.FALLING_PETALS -> emoFallingPetals(g, dotColor)
        PulseStyle.RED_ENERGY -> emoRedEnergy(g, dotColor)
        else -> emoReactor(g, dotColor)
    }
}

/**
 * Emo Reactor: a dense ring of dotted rays round the cover, each as long as its frequency, red
 * near the cover fading to white at the tips, with sparks thrown off the loudest rays.
 */
internal fun DrawScope.emoReactor(g: Geometry, white: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    glowCircle(Emo.Red, g.artHalf * (1.03f + 0.02f * g.bass), (1.6f + 2f * g.bass) * px, a * (0.55f + 0.45f * g.bass))
    val rays = 90
    val step = 3.2f * px
    for (i in 0 until rays) {
        val v = g.band(i, rays)
        val ang = angle(i, rays)
        val len = room * (0.08f + 0.78f * v)
        val dots = (len / step).toInt()
        for (k in 0 until dots) {
            val t = k / (room * 0.86f / step)
            val r = g.bandStart + room * 0.04f + k * step
            val color = if (t < 0.45f) Emo.Red else white
            dotAt(color, ang, r, (1.05f - 0.4f * t) * px, a * (0.95f - 0.6f * t))
        }
        // A spark beyond the loud rays, further out on a beat.
        if (v > 0.55f) {
            val r = g.bandStart + room * 0.04f + len + room * (0.05f + 0.12f * g.onset)
            dotAt(if (i % 3 == 0) white else Emo.Red, ang, r, 1.4f * px, a * (v - 0.4f))
        }
    }
    // Drifting particles: count and brightness follow the treble.
    val n = g.count(26)
    for (k in 0 until n) {
        val p = frac(rnd(k, 3) + g.time * (0.05f + 0.12f * rnd(k, 5)))
        val ang = angle(0, 1, rnd(k, 7) * TAU)
        val r = g.bandStart + room * (0.2f + 0.8f * p)
        dotAt(if (k % 2 == 0) white else Emo.Red, ang, r, (0.8f + 1.2f * rnd(k, 9)) * px, a * g.treble * (1f - p) * 1.4f)
    }
}

/**
 * Blood Moon: three glowing red rings for bass, mids and treble round a dark red moon glow, with
 * embers rising off the rings as loudness climbs.
 */
internal fun DrawScope.emoBloodMoon(g: Geometry, white: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    drawCircle(
        Brush.radialGradient(listOf(Emo.Red.copy(alpha = 0.35f * a * g.drive), Emo.Blood.copy(alpha = 0.18f * a), Color.Transparent), center = center, radius = g.bandEnd),
        radius = g.bandEnd,
        center = center,
    )
    val parts = listOf(g.bass, g.mid, g.treble)
    for ((k, v) in parts.withIndex()) {
        val r = g.bandStart + room * (0.08f + 0.22f * k + 0.12f * v)
        glowCircle(if (k == 1) Emo.Blood else Emo.Red, r, (1.2f + 2.2f * v) * px, a * (0.35f + 0.65f * v), core = if (k == 0) white else null)
    }
    // Embers: rise outward and fade, brighter on the beat.
    val n = g.count(40)
    for (k in 0 until n) {
        val speed = 0.06f + 0.1f * rnd(k, 11)
        val p = frac(rnd(k, 12) + g.time * speed * (0.6f + g.level))
        val ang = rnd(k, 13) * TAU + sin(g.time * 0.7f + k) * 0.05f
        val r = g.bandStart + room * (0.1f + 0.9f * p)
        dotAt(if (k % 5 == 0) white else Emo.Red, ang, r, (0.7f + 1.5f * rnd(k, 14)) * px, a * (1f - p) * (0.25f + 0.75f * g.level + 0.4f * g.onset))
    }
}

/**
 * Gothic Spectrum: sharp white bars like a gothic crown, each as long as its frequency, with a
 * red tip that flares on a beat.
 */
internal fun DrawScope.emoGothicSpectrum(g: Geometry, white: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    drawCircle(white, radius = g.artHalf * 1.03f, center = center, alpha = a * 0.25f, style = Stroke(width = 1f * px))
    val bars = 64
    for (i in 0 until bars) {
        val v = g.band(i, bars)
        val ang = angle(i, bars)
        val r1 = g.bandStart + room * 0.03f
        val len = room * (0.05f + 0.7f * v)
        val r2 = r1 + len
        // Long bars on every fourth: the spires of the crown.
        val spire = i % 4 == 0
        ray(white, ang, r1, r2, (if (spire) 2.4f else 1.6f) * px, a * (0.45f + 0.5f * v))
        val tip = len * 0.22f
        glowRay(Emo.Red, ang, r2 - tip, r2 + (if (spire) 4f * px * (1f + g.onset) else 0f), 1.8f * px, a * (0.4f + 0.6f * v))
    }
}

/**
 * Dark Wave: the loudness history drawn as a closed white waveform round the cover, newest at
 * 12 o'clock, with a red glow tracing the loud parts and a faint inner echo.
 */
internal fun DrawScope.emoDarkWave(g: Geometry, white: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val points = 120
    val base = g.bandStart + room * 0.2f
    val wave = polarRing(center.x, center.y, points) { i, _ ->
        val v = g.value(i, points)
        base + room * 0.5f * v * (0.6f + 0.4f * sin(i * 0.9f))
    }
    val echo = polarRing(center.x, center.y, points) { i, _ ->
        base - room * 0.12f * g.value(i, points)
    }
    drawPath(echo, white, alpha = a * 0.18f, style = Stroke(width = 1f * px))
    drawPath(wave, white, alpha = a * 0.75f, style = Stroke(width = 1.4f * px))
    // Red highlights where the music is loud.
    for (i in 0 until points) {
        val v = g.value(i, points)
        if (v < 0.5f) continue
        val r = base + room * 0.5f * v * (0.6f + 0.4f * sin(i * 0.9f))
        dotAt(Emo.Red, angle(i, points), r, (1.2f + 1.8f * v) * px, a * (v - 0.3f) * 1.3f)
    }
    glowCircle(Emo.Red, g.artHalf * 1.03f, 1.2f * px, a * (0.3f + 0.7f * g.bass))
}

/** One petal: a narrow oval turned to [deg]. */
internal fun DrawScope.petal(color: Color, at: Offset, len: Float, deg: Float, alpha: Float) {
    rotate(deg, at) {
        drawOval(color, topLeft = Offset(at.x - len / 2f, at.y - len * 0.28f), size = Size(len, len * 0.56f), alpha = alpha.coerceIn(0f, 1f))
    }
}

/**
 * Falling Petals: red petals drift down across the halo, more of them and faster when the music
 * is loud; each petal's size follows its own frequency band. A thin red ring breathes with the bass.
 */
internal fun DrawScope.emoFallingPetals(g: Geometry, white: Color) {
    val a = g.activity
    val px = density
    glowCircle(Emo.Red, g.artHalf * (1.04f + 0.04f * g.bass), 1.2f * px, a * (0.3f + 0.6f * g.bass))
    val n = g.count(34)
    val w = size.width
    val h = size.height
    val shown = (n * (0.35f + 0.65f * g.drive)).toInt()
    for (k in 0 until shown) {
        val band = g.rawBand(k % 16)
        val speed = 0.05f + 0.08f * rnd(k, 21)
        val p = frac(rnd(k, 22) + g.time * speed * (0.5f + g.level))
        val x = w * rnd(k, 23) + sin(g.time * 0.9f + k) * 10f * px
        val y = -12f * px + (h + 24f * px) * p
        // Keep the cover clear.
        val dx = x - center.x
        val dy = y - center.y
        if (dx * dx + dy * dy < g.artHalf * g.artHalf * 1.1f) continue
        val len = (5f + 7f * band + 3f * rnd(k, 24)) * px
        val deg = g.time * (40f + 60f * rnd(k, 25)) + k * 37f
        petal(if (k % 7 == 0) white else Emo.Red, Offset(x, y), len, deg, a * (0.35f + 0.6f * band))
    }
}

/**
 * Red Energy: three layers of red energy bent by the spectrum, the outer one reaching further on
 * loud hits, and a shock ring that leaves the cover on every beat.
 */
internal fun DrawScope.emoRedEnergy(g: Geometry, white: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (layer in 0 until 3) {
        val amp = room * (0.18f + 0.16f * layer)
        val base = g.bandStart + room * (0.05f + 0.12f * layer)
        val wobble = layer * 1.7f
        val path = polarRing(center.x, center.y, 96) { i, ang ->
            val v = g.band(i, 96)
            base + amp * v * (0.75f + 0.25f * sin(ang * (3 + layer) + g.time * (1f + layer * 0.6f) + wobble))
        }
        glowPath(if (layer == 1) Emo.Blood else Emo.Red, path, (1.1f + 0.4f * (2 - layer)) * px, a * (0.35f + 0.55f * g.level) * (1f - 0.22f * layer), core = if (layer == 0) white else null)
    }
    // Shock ring on the beat.
    if (g.onset > 0.05f) {
        val r = g.bandStart + room * (0.2f + 0.7f * g.onset)
        drawCircle(Emo.Red, radius = r, center = center, alpha = a * g.onset * 0.7f, style = Stroke(width = (1f + 3f * g.onset) * px))
    }
    // Sparks around the outer edge follow the treble.
    val n = g.count(18)
    for (k in 0 until n) {
        val ang = (k.toFloat() / n) * TAU + g.time * 0.4f
        dotAt(white, ang, g.bandEnd * (0.9f + 0.08f * rnd(k, 31)), 1.1f * px, a * g.treble * rnd(k, 32))
    }
}

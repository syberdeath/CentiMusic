package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import com.centimusic.player.data.preferences.PulseStyle
import kotlin.math.cos
import kotlin.math.sin

/** Synthwave colours for the Neon visualizers. */
internal object NeonColors {
    val Magenta = Color(0xFFFF2BD6)
    val Cyan = Color(0xFF21E6FF)
    val Violet = Color(0xFF8A5CFF)
    val Gold = Color(0xFFFFC94A)
}

/**
 * Neon visualizers: glowing tubes in magenta, violet and cyan. [accent] is the magenta and the
 * geometry's second accent the cyan, so the theme can retint them.
 */
internal object NeonPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.LASER_RINGS -> neonLaserRings(g, accent, g.alt(accent))
        PulseStyle.NEON_WAVE -> neonWave(g, accent, g.alt(accent))
        PulseStyle.RETRO_GRID -> neonRetroGrid(g, accent, g.alt(accent))
        PulseStyle.LASER_BEAMS -> neonLaserBeams(g, accent, g.alt(accent))
        PulseStyle.STARFIELD -> neonStarfield(g, accent, g.alt(accent))
        else -> neonSpectrum(g, accent, g.alt(accent))
    }
}

/** Neon Spectrum: glowing bars round the cover, magenta at the bass fading to cyan at the treble. */
internal fun DrawScope.neonSpectrum(g: Geometry, magenta: Color, cyan: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 64
    glowCircle(NeonColors.Violet, g.artHalf * 1.05f, 1.2f * px, a * (0.4f + 0.5f * g.level))
    for (i in 0 until n) {
        val p = ((i % n).toFloat() / n).let { if (it <= 0.5f) it * 2f else (1f - it) * 2f }
        val v = g.band(i, n)
        val c = lerp(magenta, cyan, p)
        glowRay(c, angle(i, n), g.bandStart + room * 0.04f, g.bandStart + room * (0.08f + 0.82f * v), 2f * px, a * (0.45f + 0.55f * v))
    }
}

/** Laser Rings: three glowing rings, bass in magenta, mids in violet and treble in cyan, bending with their band. */
internal fun DrawScope.neonLaserRings(g: Geometry, magenta: Color, cyan: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val cols = listOf(magenta, NeonColors.Violet, cyan)
    val parts = floatArrayOf(g.bass, g.mid, g.treble)
    for (k in 0 until 3) {
        val v = parts[k]
        val base = g.bandStart + room * (0.14f + 0.26f * k)
        val path = polarRing(center.x, center.y, 120) { i, ang ->
            base + room * 0.1f * v * sin(ang * (3f + k * 2f) + g.time * (1.2f + k * 0.6f) * (if (k % 2 == 0) 1f else -1f))
        }
        glowPath(cols[k], path, (1.4f + 1.2f * v) * px, a * (0.5f + 0.5f * v), core = Color.White)
    }
}

/** Neon Wave: two glowing waves, magenta and cyan, wrapped round the cover and mirroring each other. */
internal fun DrawScope.neonWave(g: Geometry, magenta: Color, cyan: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (k in 0 until 2) {
        val base = g.bandStart + room * 0.35f
        val sign = if (k == 0) 1f else -1f
        val path = polarRing(center.x, center.y, 160) { i, ang ->
            base + sign * room * 0.32f * g.band(i, 160) * sin(ang * 6f + g.time * 2f * sign)
        }
        glowPath(if (k == 0) magenta else cyan, path, 1.6f * px, a * (0.6f + 0.4f * g.drive), core = Color.White)
    }
}

/** Retro Grid: a polar synthwave grid of spokes and rings; the rings scroll outward and warp with the bass. */
internal fun DrawScope.neonRetroGrid(g: Geometry, magenta: Color, cyan: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val spokes = 24
    for (i in 0 until spokes) {
        val v = g.band(i, spokes)
        ray(cyan, angle(i, spokes, g.time * 0.05f), g.bandStart, g.bandStart + room * (0.5f + 0.5f * v), 1f * px, a * (0.25f + 0.6f * v))
    }
    val rings = 5
    for (k in 0 until rings) {
        val z = frac(k.toFloat() / rings + g.time * 0.25f)
        val base = g.bandStart + room * z * z
        val path = polarRing(center.x, center.y, 96) { i, _ -> base + room * 0.06f * g.bass * sin(i * 0.5f + g.time * 3f) }
        glowPath(magenta, path, (0.8f + 1.4f * z) * px, a * (0.2f + 0.7f * z) * (0.5f + 0.5f * g.drive))
    }
}

/** Laser Beams: beams sweeping round the cover; each beam's length follows its frequency. */
internal fun DrawScope.neonLaserBeams(g: Geometry, magenta: Color, cyan: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val beams = 12
    for (i in 0 until beams) {
        val v = g.band(i * 2, beams * 2)
        val ang = angle(i, beams, g.time * (0.25f + 0.5f * g.bass))
        val c = if (i % 2 == 0) magenta else cyan
        glowRay(c, ang, g.bandStart, g.bandStart + room * (0.2f + 0.8f * v), (1.4f + 1.2f * v) * px, a * (0.5f + 0.5f * v))
        dotAt(Color.White, ang, g.bandStart + room * (0.2f + 0.8f * v), 1.8f * px, a * v)
    }
    glowCircle(magenta, g.artHalf * (1.05f + 0.04f * g.onset), 1.2f * px, a * (0.4f + 0.6f * g.onset))
}

/** Starfield: neon stars stream out from the cover, faster and brighter on every beat. */
internal fun DrawScope.neonStarfield(g: Geometry, magenta: Color, cyan: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = g.count(90)
    val speed = 0.25f + 0.6f * g.drive
    for (k in 0 until n) {
        val ang = rnd(k, 7) * TAU
        val life = frac(rnd(k, 3) + g.time * speed * (0.5f + rnd(k, 5)))
        val r1 = g.bandStart + room * life * life
        val len = room * (0.02f + 0.12f * life * (0.4f + g.onset))
        val c = when (k % 3) { 0 -> magenta; 1 -> cyan; else -> NeonColors.Gold }
        val start = Offset(center.x + cos(ang) * r1, center.y + sin(ang) * r1)
        val end = Offset(center.x + cos(ang) * (r1 + len), center.y + sin(ang) * (r1 + len))
        drawLine(c, start, end, (0.8f + 1.6f * life) * px, alpha = (a * life * (0.5f + 0.5f * g.level)).coerceIn(0f, 1f))
    }
    glowCircle(cyan, g.artHalf * 1.05f, 1.2f * px, a * (0.3f + 0.6f * g.level))
}

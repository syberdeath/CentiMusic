package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import com.centimusic.player.data.preferences.PulseStyle
import kotlin.math.cos
import kotlin.math.sin

/** Space colours for the Galaxy visualizers. */
internal object GalaxyColors {
    val Nebula = Color(0xFFB65CFF)
    val Star = Color(0xFF5CC8FF)
    val Pink = Color(0xFFFF7AC8)
    val Gold = Color(0xFFFFD27A)
}

/** Galaxy visualizers: orbits, nebulae and stars. [accent] is the nebula purple, the second accent star blue. */
internal object GalaxyPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.NEBULA_CLOUD -> galaxyNebula(g, accent, g.alt(accent))
        PulseStyle.STAR_SPECTRUM -> galaxyStars(g, accent, g.alt(accent))
        PulseStyle.COSMIC_WAVE -> galaxyWave(g, accent, g.alt(accent))
        PulseStyle.SUPERNOVA -> galaxyNova(g, accent, g.alt(accent))
        PulseStyle.STAR_LINKS -> galaxyLinks(g, accent, g.alt(accent))
        else -> galaxyOrbits(g, accent, g.alt(accent))
    }
}

/** A four-point sparkle. */
internal fun DrawScope.sparkle(color: Color, c: Offset, r: Float, alpha: Float) {
    val al = alpha.coerceIn(0f, 1f)
    drawLine(color, Offset(c.x - r, c.y), Offset(c.x + r, c.y), r * 0.28f, StrokeCap.Round, alpha = al)
    drawLine(color, Offset(c.x, c.y - r), Offset(c.x, c.y + r), r * 0.28f, StrokeCap.Round, alpha = al)
    drawCircle(color, r * 0.3f, c, alpha = al)
}

/** Planet Orbits: three orbit rings with a moon each; bass, mids and treble set each moon's size and pace. */
internal fun DrawScope.galaxyOrbits(g: Geometry, purple: Color, blue: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val parts = floatArrayOf(g.bass, g.mid, g.treble)
    val cols = listOf(purple, blue, GalaxyColors.Pink)
    for (k in 0 until 3) {
        val v = parts[k]
        val r = g.bandStart + room * (0.18f + 0.3f * k)
        drawCircle(Color.White, r, center, alpha = a * 0.14f, style = Stroke(1f * px))
        val ang = g.time * (0.5f - 0.13f * k) * (if (k == 1) -1f else 1f) + k * 2.1f
        val m = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        val mr = (3f + 7f * v) * px
        drawCircle(Brush.radialGradient(listOf(cols[k].copy(alpha = 0.5f * a), Color.Transparent), m, mr * 3f), mr * 3f, m)
        drawCircle(cols[k], mr, m, alpha = a)
        // A short trail behind each moon.
        for (t in 1..6) {
            val ta = ang - t * 0.06f * (if (k == 1) -1f else 1f)
            drawCircle(cols[k], mr * (1f - t / 7f) * 0.6f, Offset(center.x + cos(ta) * r, center.y + sin(ta) * r), alpha = a * 0.4f * (1f - t / 7f))
        }
    }
    glowCircle(purple, g.artHalf * 1.05f, 1.2f * px, a * (0.3f + 0.6f * g.level))
}

/** Nebula Cloud: soft purple, blue and pink clouds billow round the cover with their frequency. */
internal fun DrawScope.galaxyNebula(g: Geometry, purple: Color, blue: Color) {
    val a = g.activity
    val room = g.bandEnd - g.bandStart
    val n = 14
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n, g.time * 0.08f)
        val r = g.bandStart + room * (0.25f + 0.2f * v)
        val c = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
        val rad = room * (0.25f + 0.45f * v)
        val col = when (i % 3) { 0 -> purple; 1 -> blue; else -> GalaxyColors.Pink }
        drawCircle(Brush.radialGradient(listOf(col.copy(alpha = (0.35f * a * (0.4f + 0.6f * v)).coerceIn(0f, 1f)), Color.Transparent), c, rad), rad, c)
    }
    for (k in 0 until g.count(30)) {
        val ang = rnd(k, 11) * TAU + g.time * 0.05f
        val r = g.bandStart + room * rnd(k, 13)
        val tw = 0.5f + 0.5f * sin(g.time * 3f + k)
        drawCircle(Color.White, (0.8f + 1.2f * rnd(k, 17)) * density, Offset(center.x + cos(ang) * r, center.y + sin(ang) * r), alpha = a * tw * (0.4f + 0.6f * g.treble))
    }
}

/** Star Spectrum: fine rays round the cover, each tipped with a sparkle that grows with its frequency. */
internal fun DrawScope.galaxyStars(g: Geometry, purple: Color, blue: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 36
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val end = g.bandStart + room * (0.12f + 0.7f * v)
        val col = lerp(purple, blue, ((i % n) / n.toFloat()).let { if (it < 0.5f) it * 2f else (1f - it) * 2f })
        ray(col, ang, g.bandStart + room * 0.04f, end, 1.6f * px, a * (0.4f + 0.5f * v))
        sparkle(Color.White, Offset(center.x + cos(ang) * end, center.y + sin(ang) * end), (2.5f + 6f * v) * px, a * (0.3f + 0.7f * v))
    }
}

/** Cosmic Wave: a purple and a blue wave twist round the cover in opposite directions. */
internal fun DrawScope.galaxyWave(g: Geometry, purple: Color, blue: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (k in 0 until 3) {
        val dir = if (k % 2 == 0) 1f else -1f
        val path = polarRing(center.x, center.y, 150) { i, ang ->
            g.bandStart + room * (0.3f + 0.08f * k) + room * 0.25f * g.band(i, 150) * sin(ang * (4f + k) + g.time * 1.5f * dir)
        }
        glowPath(listOf(purple, blue, GalaxyColors.Pink)[k], path, 1.4f * px, a * (0.5f + 0.5f * g.drive), core = Color.White)
    }
}

/** Supernova: every beat throws a shockwave and a spray of star dust out from the cover. */
internal fun DrawScope.galaxyNova(g: Geometry, purple: Color, blue: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (k in 0 until 3) {
        val p = frac(g.time * (0.35f + 0.3f * g.drive) + k / 3f)
        glowCircle(if (k == 0) GalaxyColors.Gold else purple, g.bandStart + room * p, (1f + 2f * (1f - p)) * px, a * (1f - p) * (0.3f + 0.7f * g.level))
    }
    val n = g.count(80)
    for (k in 0 until n) {
        val ang = rnd(k, 21) * TAU
        val life = frac(rnd(k, 23) + g.time * (0.4f + 0.4f * rnd(k, 29)))
        val r = g.bandStart + room * life
        drawCircle(if (k % 3 == 0) blue else Color.White, (0.8f + 1.8f * (1f - life)) * px, Offset(center.x + cos(ang) * r, center.y + sin(ang) * r), alpha = (a * (1f - life) * (0.3f + 0.7f * g.onset + 0.3f * g.level)).coerceIn(0f, 1f))
    }
}

/** Constellation: sixteen stars that move out with their frequency, joined into a glowing figure. */
internal fun DrawScope.galaxyLinks(g: Geometry, purple: Color, blue: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 16
    val pts = Array(n) { i ->
        val v = g.band(i, n)
        val ang = angle(i, n, g.time * 0.06f)
        val r = g.bandStart + room * (0.2f + 0.65f * v * (if (i % 2 == 0) 1f else 0.7f))
        Offset(center.x + cos(ang) * r, center.y + sin(ang) * r)
    }
    val path = Path()
    pts.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
    path.close()
    glowPath(blue, path, 1f * px, a * (0.4f + 0.5f * g.level))
    pts.forEachIndexed { i, p ->
        val v = g.band(i, n)
        drawCircle(Brush.radialGradient(listOf(purple.copy(alpha = 0.6f * a), Color.Transparent), p, (6f + 10f * v) * px), (6f + 10f * v) * px, p)
        sparkle(Color.White, p, (2f + 4f * v) * px, a)
    }
}

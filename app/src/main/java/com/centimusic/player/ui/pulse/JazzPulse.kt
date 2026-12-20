package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import com.centimusic.player.data.preferences.PulseStyle
import kotlin.math.cos
import kotlin.math.sin

/** Club colours for the Jazz Noir visualizers. */
internal object JazzColors {
    val Gold = Color(0xFFD4AF37)
    val Cream = Color(0xFFF1E6CF)
    val Wine = Color(0xFF9B2638)
    val Brass = Color(0xFFB8893A)
}

/** Jazz Noir visualizers: gold deco, spotlights, notes and smoke. [accent] is the gold, the second accent wine. */
internal object JazzPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.SPOTLIGHT -> jazzSpotlight(g, accent, g.alt(accent))
        PulseStyle.FLOATING_NOTES -> jazzNotes(g, accent, g.alt(accent))
        PulseStyle.GOLD_GROOVE -> jazzGroove(g, accent, g.alt(accent))
        PulseStyle.PIANO_KEYS -> jazzKeys(g, accent, g.alt(accent))
        PulseStyle.SMOKE_RINGS -> jazzSmoke(g, accent, g.alt(accent))
        else -> jazzDeco(g, accent, g.alt(accent))
    }
}

/** Art Deco: a gold sunburst of long and short rays, each stretching with its frequency. */
internal fun DrawScope.jazzDeco(g: Geometry, gold: Color, wine: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    drawCircle(gold, g.artHalf * 1.05f, center, alpha = a * 0.8f, style = Stroke(1.6f * px))
    drawCircle(gold, g.artHalf * 1.1f, center, alpha = a * 0.35f, style = Stroke(0.8f * px))
    val n = 48
    for (i in 0 until n) {
        val v = g.band(i, n)
        val long = i % 2 == 0
        val len = room * (if (long) 0.2f + 0.7f * v else 0.1f + 0.35f * v)
        val ang = angle(i, n)
        ray(if (long) gold else JazzColors.Brass, ang, g.bandStart + room * 0.08f, g.bandStart + room * 0.08f + len, (if (long) 2.2f else 1.2f) * px, a * (0.5f + 0.5f * v))
        if (long && v > 0.55f) dotAt(JazzColors.Cream, ang, g.bandStart + room * 0.08f + len + 3f * px, 1.8f * px, a * v)
    }
}

/** Spotlight: two warm beams sweep round the cover; gold dust floats in the light. */
internal fun DrawScope.jazzSpotlight(g: Geometry, gold: Color, wine: Color) {
    val a = g.activity
    val room = g.bandEnd - g.bandStart
    for (k in 0 until 2) {
        val mid = g.time * (0.35f + 0.2f * g.bass) + k * kotlin.math.PI.toFloat()
        val spread = 0.22f + 0.12f * g.level
        val r = g.bandEnd
        val beam = Path().apply {
            moveTo(center.x + cos(mid - spread * 0.4f) * g.bandStart, center.y + sin(mid - spread * 0.4f) * g.bandStart)
            lineTo(center.x + cos(mid - spread) * r, center.y + sin(mid - spread) * r)
            lineTo(center.x + cos(mid + spread) * r, center.y + sin(mid + spread) * r)
            lineTo(center.x + cos(mid + spread * 0.4f) * g.bandStart, center.y + sin(mid + spread * 0.4f) * g.bandStart)
            close()
        }
        drawPath(beam, Brush.radialGradient(listOf(JazzColors.Cream.copy(alpha = (0.42f * a * (0.5f + 0.5f * g.drive)).coerceIn(0f, 1f)), Color.Transparent), center, r))
    }
    for (k in 0 until g.count(40)) {
        val ang = rnd(k, 31) * TAU + g.time * 0.1f * (rnd(k, 33) - 0.5f)
        val r = g.bandStart + room * frac(rnd(k, 35) + g.time * 0.05f)
        drawCircle(gold, (0.8f + 1.4f * rnd(k, 37)) * density, Offset(center.x + cos(ang) * r, center.y + sin(ang) * r), alpha = a * (0.3f + 0.6f * g.treble) * (0.5f + 0.5f * sin(g.time * 2f + k)))
    }
    drawCircle(gold, g.artHalf * 1.05f, center, alpha = a * 0.6f, style = Stroke(1.2f * density))
}

/** A music note: an oval head with a stem and a flag. */
internal fun DrawScope.musicNote(color: Color, c: Offset, s: Float, alpha: Float) {
    val al = alpha.coerceIn(0f, 1f)
    rotate(-20f, c) { drawOval(color, Offset(c.x - s * 0.5f, c.y - s * 0.34f), Size(s, s * 0.68f), alpha = al) }
    drawLine(color, Offset(c.x + s * 0.44f, c.y), Offset(c.x + s * 0.44f, c.y - s * 2f), s * 0.16f, alpha = al)
    drawLine(color, Offset(c.x + s * 0.44f, c.y - s * 2f), Offset(c.x + s * 1.0f, c.y - s * 1.5f), s * 0.16f, StrokeCap.Round, alpha = al)
}

/** Floating Notes: gold and cream notes drift up and away from the cover, more of them when it swings. */
internal fun DrawScope.jazzNotes(g: Geometry, gold: Color, wine: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = g.count(18)
    for (k in 0 until n) {
        val life = frac(rnd(k, 41) + g.time * (0.12f + 0.1f * rnd(k, 43)) * (0.6f + g.drive))
        val ang = angle(k, n) + sin(g.time * 0.8f + k) * 0.15f
        val r = g.bandStart + room * life
        val p = Offset(center.x + cos(ang) * r, center.y + sin(ang) * r - life * room * 0.2f)
        val v = g.band(k, n)
        musicNote(if (k % 3 == 0) JazzColors.Cream else gold, p, (5f + 5f * v) * px, a * (1f - life) * (0.5f + 0.5f * v) * 1.4f)
    }
    drawCircle(wine, g.artHalf * 1.06f, center, alpha = a * (0.4f + 0.5f * g.bass), style = Stroke((2f + 3f * g.bass) * px))
}

/** Gold Groove: record grooves ripple out from the cover, with a highlight turning like light on vinyl. */
internal fun DrawScope.jazzGroove(g: Geometry, gold: Color, wine: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 9
    for (k in 0 until n) {
        val v = g.bandAt(k / (n - 1f))
        val r = g.bandStart + room * (0.06f + 0.1f * k) + room * 0.03f * v
        drawCircle(gold, r, center, alpha = a * (0.15f + 0.6f * v), style = Stroke((0.8f + 1.6f * v) * px))
    }
    val sweep = 40f + 40f * g.level
    val start = g.time * 60f
    for (k in 0 until 2) arcAt(JazzColors.Cream, g.bandStart + room * 0.45f, start + k * 180f, sweep, room * 0.8f, a * 0.08f)
    drawCircle(wine, g.artHalf * 1.04f, center, alpha = a, style = Stroke(3f * px))
}

/** Piano Keys: a ring of keys round the cover; each key sinks and lights gold with its note. */
internal fun DrawScope.jazzKeys(g: Geometry, gold: Color, wine: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 42
    val pattern = booleanArrayOf(false, true, false, true, false, false, true, false, true, false, true, false)
    for (i in 0 until n) {
        val v = g.band(i, n)
        val black = pattern[i % 12]
        val ang = angle(i, n)
        val inner = g.bandStart + room * 0.08f
        val outer = inner + room * (if (black) 0.28f else 0.42f) + room * 0.25f * v
        val col = if (v > 0.5f) gold else if (black) Color(0xFF221A14) else JazzColors.Cream
        ray(col, ang, inner, outer, (if (black) 4f else 5.5f) * px, a * (0.55f + 0.45f * v))
    }
    drawCircle(gold, g.artHalf * 1.05f, center, alpha = a * 0.7f, style = Stroke(1.4f * px))
}

/** Smoke Rings: wide, soft rings of smoke roll outward and curl, tinted wine. */
internal fun DrawScope.jazzSmoke(g: Geometry, gold: Color, wine: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (k in 0 until 4) {
        val life = frac(g.time * (0.12f + 0.15f * g.drive) + k / 4f)
        val base = g.bandStart + room * life
        val path = polarRing(center.x, center.y, 80) { i, ang ->
            base + room * 0.08f * sin(ang * 3f + g.time + k * 1.7f) * (0.5f + g.band(i, 80))
        }
        drawPath(path, if (k % 2 == 0) JazzColors.Cream else wine, alpha = (a * (1f - life) * 0.22f * (0.5f + g.level)).coerceIn(0f, 1f), style = Stroke(room * 0.16f * (1f - life * 0.5f)))
        drawPath(path, if (k % 2 == 0) JazzColors.Cream else wine, alpha = (a * (1f - life) * 0.5f).coerceIn(0f, 1f), style = Stroke(1f * px))
    }
    drawCircle(gold, g.artHalf * 1.05f, center, alpha = a * 0.5f, style = Stroke(1f * px))
}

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

/** Sea colours for the Ocean visualizers. */
internal object OceanColors {
    val Teal = Color(0xFF2EC4B6)
    val Foam = Color(0xFFEAF8F5)
    val Sand = Color(0xFFF2D6A2)
    val Coral = Color(0xFFFF8A6B)
    val Deep = Color(0xFF0B5C66)
}

/** Ocean visualizers: waves, bubbles, coral and whale song. [accent] is the teal, the second accent sand. */
internal object OceanPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.BUBBLES -> oceanBubbles(g, accent, g.alt(accent))
        PulseStyle.TIDE_SPECTRUM -> oceanTide(g, accent, g.alt(accent))
        PulseStyle.WHALE_SONG -> oceanWhaleSong(g, accent, g.alt(accent))
        PulseStyle.CORAL_BLOOM -> oceanCoral(g, accent, g.alt(accent))
        PulseStyle.JELLYFISH -> oceanJelly(g, accent, g.alt(accent))
        else -> oceanWaves(g, accent, g.alt(accent))
    }
}

/** Rolling Waves: three swelling sea rings for bass, mids and treble, rolling round the cover. */
internal fun DrawScope.oceanWaves(g: Geometry, teal: Color, sand: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val parts = floatArrayOf(g.bass, g.mid, g.treble)
    val cols = listOf(teal, OceanColors.Foam, sand)
    for (k in 0 until 3) {
        val v = parts[k]
        val base = g.bandStart + room * (0.14f + 0.27f * k)
        val path = polarRing(center.x, center.y, 140) { i, ang ->
            base + room * (0.05f + 0.12f * v) * sin(ang * (6f + 2f * k) - g.time * (1f + 0.5f * k)) + room * 0.08f * g.band(i, 140)
        }
        drawPath(path, cols[k], alpha = a * (0.45f + 0.5f * v), style = Stroke((1.6f + 1.6f * v) * px, cap = StrokeCap.Round))
    }
}

/** Bubbles: bubbles rise past the cover and wobble up and away; louder music blows more of them. */
internal fun DrawScope.oceanBubbles(g: Geometry, teal: Color, sand: Color) {
    val a = g.activity
    val px = density
    val n = g.count(46)
    for (k in 0 until n) {
        val life = frac(rnd(k, 51) + g.time * (0.12f + 0.2f * rnd(k, 53)) * (0.6f + g.drive))
        val x0 = center.x + (rnd(k, 55) * 2f - 1f) * g.half * 0.95f
        val x = x0 + sin(g.time * 2f + k) * 6f * px
        val y = center.y + g.half - life * g.half * 2f
        val d = kotlin.math.hypot(x - center.x, y - center.y)
        if (d < g.bandStart || d > g.bandEnd) continue
        val r = (2f + 6f * rnd(k, 57) * (0.5f + g.treble)) * px
        drawCircle(OceanColors.Foam, r, Offset(x, y), alpha = (a * (0.35f + 0.5f * g.level)).coerceIn(0f, 1f), style = Stroke(1.2f * px))
        drawCircle(Color.White, r * 0.25f, Offset(x - r * 0.35f, y - r * 0.35f), alpha = a * 0.7f)
    }
    drawCircle(teal, g.artHalf * 1.05f, center, alpha = a * (0.4f + 0.5f * g.bass), style = Stroke((1.5f + 2f * g.bass) * px))
}

/** Tide Spectrum: water columns round the cover, each capped with a dot of foam. */
internal fun DrawScope.oceanTide(g: Geometry, teal: Color, sand: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 44
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val end = g.bandStart + room * (0.1f + 0.7f * v)
        drawLine(
            Brush.linearGradient(listOf(OceanColors.Deep, teal), Offset(center.x + cos(ang) * g.bandStart, center.y + sin(ang) * g.bandStart), Offset(center.x + cos(ang) * end, center.y + sin(ang) * end)),
            Offset(center.x + cos(ang) * (g.bandStart + room * 0.04f), center.y + sin(ang) * (g.bandStart + room * 0.04f)),
            Offset(center.x + cos(ang) * end, center.y + sin(ang) * end),
            strokeWidth = 3.4f * px,
            cap = StrokeCap.Round,
            alpha = a * (0.6f + 0.4f * v),
        )
        dotAt(OceanColors.Foam, ang, end + 3.5f * px, (1.4f + 1.4f * v) * px, a * (0.5f + 0.5f * v))
    }
}

/** Whale Song: long, slow ripples leave the cover; each one warbles with the melody. */
internal fun DrawScope.oceanWhaleSong(g: Geometry, teal: Color, sand: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (k in 0 until 5) {
        val life = frac(g.time * (0.15f + 0.15f * g.drive) + k / 5f)
        val base = g.bandStart + room * life
        val path = polarRing(center.x, center.y, 110) { i, ang -> base + room * 0.04f * g.mid * sin(ang * 8f + g.time * 2f + k) }
        drawPath(path, lerp(teal, sand, life), alpha = (a * (1f - life) * (0.4f + 0.6f * g.level)).coerceIn(0f, 1f), style = Stroke((1f + 2.5f * (1f - life)) * px))
    }
}

/** Coral Bloom: coral branches grow out from the cover and fork, each reaching with its frequency. */
internal fun DrawScope.oceanCoral(g: Geometry, teal: Color, sand: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 18
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n) + sin(g.time * 0.9f + i) * 0.04f
        val mid = g.bandStart + room * (0.1f + 0.35f * v)
        val col = if (i % 3 == 0) OceanColors.Coral else if (i % 3 == 1) sand else OceanColors.Coral.copy(red = 0.95f, green = 0.65f)
        ray(col, ang, g.bandStart + room * 0.03f, mid, 3f * px, a * (0.6f + 0.4f * v))
        val branch = room * (0.08f + 0.35f * v)
        for (s in listOf(-0.22f, 0.22f)) {
            val b = ang + s
            val start = Offset(center.x + cos(ang) * mid, center.y + sin(ang) * mid)
            drawLine(col, start, Offset(start.x + cos(b) * branch, start.y + sin(b) * branch), 2.2f * px, StrokeCap.Round, alpha = (a * (0.5f + 0.5f * v)).coerceIn(0f, 1f))
        }
    }
    drawCircle(teal, g.artHalf * 1.05f, center, alpha = a * 0.6f, style = Stroke(1.4f * px))
}

/** Jellyfish: a glowing bell round the cover with tentacles that sway and stretch with the music. */
internal fun DrawScope.oceanJelly(g: Geometry, teal: Color, sand: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    glowCircle(teal, g.artHalf * (1.06f + 0.04f * g.bass), 2f * px, a * (0.5f + 0.5f * g.level), core = OceanColors.Foam)
    val n = 16
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val len = room * (0.25f + 0.6f * v)
        val path = Path()
        val steps = 14
        for (s in 0..steps) {
            val f = s / steps.toFloat()
            val r = g.bandStart + len * f
            val sway = sin(f * 6f - g.time * 2.5f + i) * 0.08f * f
            val x = center.x + cos(ang + sway) * r
            val y = center.y + sin(ang + sway) * r
            if (s == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        drawPath(path, if (i % 2 == 0) teal else Color(0xFFB98CFF), alpha = (a * (0.45f + 0.5f * v)).coerceIn(0f, 1f), style = Stroke((1.2f + 1.2f * v) * px, cap = StrokeCap.Round))
    }
}

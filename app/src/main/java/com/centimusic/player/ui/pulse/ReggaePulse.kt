package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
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
 * Reggae visualizers: roots, dub and sound-system vinyl. Red, gold and green equalizers,
 * echoing dub waves, colour rings and organic particles, all leaning on the bass.
 */
internal object ReggaePulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, dotColor: Color, accent: Color) = when (style) {
        PulseStyle.DUB -> reggaeDub(g, dotColor)
        PulseStyle.VINYL -> reggaeVinyl(g, dotColor)
        PulseStyle.RIDDIM -> reggaeRiddim(g, dotColor)
        else -> reggaeRoots(g, dotColor)
    }
}

/** Roots Equalizer: circular bars that climb green → gold → red, with a bass ring. */
internal fun DrawScope.reggaeRoots(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    drawCircle(Roots.Gold, radius = g.artHalf * (1.04f + 0.04f * g.bass), center = center, alpha = a * (0.5f + 0.5f * g.bass), style = Stroke(width = (2f + 3f * g.bass) * px))
    val bars = 54
    val r0 = g.bandStart + band * 0.08f
    val seg = band * 0.1f
    val segs = 6
    for (i in 0 until bars) {
        val v = g.band(i, bars)
        val ang = angle(i, bars, t * 0.04f)
        val lit = v * segs
        for (k in 0 until segs) {
            val on = (lit - k).coerceIn(0f, 1f)
            val c = when { k < 2 -> Roots.Green; k < 4 -> Roots.Gold; else -> Roots.Red }
            val r1 = r0 + seg * k
            val r2 = r1 + seg * 0.7f
            drawLine(
                c,
                Offset(center.x + cos(ang) * r1, center.y + sin(ang) * r1),
                Offset(center.x + cos(ang) * r2, center.y + sin(ang) * r2),
                strokeWidth = 3.2f * px,
                cap = StrokeCap.Round,
                alpha = (a * (0.08f + 0.92f * on)).coerceIn(0f, 1f),
            )
        }
    }
    // Organic particles: little seeds rising on the offbeat.
    val n = g.count(30)
    for (k in 0 until n) {
        val p = frac(t * (0.15f + 0.2f * rnd(k, 31)) + rnd(k, 32))
        val ang = rnd(k, 33) * TAU + sin(t * 0.8f + k) * 0.08f
        val r = r0 + seg * segs + band * 0.25f * p
        dotAt(Roots.tri[k % 3], ang, r, (1f + 1.5f * g.level) * px, a * (1f - p) * (0.3f + 0.7f * g.level))
    }
}

/** Dub Echo: a rhythmic wave that repeats outward in fading red, gold and green echoes. */
internal fun DrawScope.reggaeDub(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val echoes = 4
    for (e in echoes - 1 downTo 0) {
        // Each echo is the wave from a little earlier in the loudness history, further out.
        val delay = e * 6
        val base = g.bandStart + band * (0.12f + 0.2f * e)
        val c = Roots.tri[e % 3]
        val wave = polarRing(center.x, center.y, 140) { i, ang ->
            val hist = g.value(i + delay, 140)
            base + band * 0.12f * (0.4f * hist + 0.6f * g.band(i, 140)) * (0.6f + 0.4f * sin(ang * 6f + t * 1.2f - e * 0.9f))
        }
        val alpha = a * (1f - e * 0.2f) * (0.4f + 0.6f * g.level)
        drawPath(wave, c, alpha = (alpha * 0.25f).coerceIn(0f, 1f), style = Stroke(width = 6f * px))
        drawPath(wave, c, alpha = alpha.coerceIn(0f, 1f), style = Stroke(width = 1.8f * px))
    }
    // Skank: eight dots that flash on the offbeat, brighter with the mids.
    val beat = frac(t * 1.1f)
    val flash = if (beat > 0.5f) (1f - (beat - 0.5f) * 2f) else 0f
    for (k in 0 until 8) dotAt(Roots.Gold, angle(k, 8, PI.toFloat() / 8f), g.bandEnd - band * 0.05f, (2f + 2f * flash) * px, a * (0.3f + 0.7f * flash * (0.4f + 0.6f * g.mid)))
    drawCircle(cream, radius = g.artHalf * 1.04f, center = center, alpha = a * 0.35f, style = Stroke(width = 1.2f * px))
}

/** Sound System Vinyl: dark grooves, a turning red-gold-green label ring and a bass tonearm. */
internal fun DrawScope.reggaeVinyl(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val outer = g.bandStart + band * 0.8f
    drawCircle(Color(0xFF0B0805), radius = (g.bandStart + outer) / 2f, center = center, alpha = a * 0.9f, style = Stroke(width = outer - g.bandStart))
    var r = g.bandStart + 2f * px
    var k = 0
    while (r < outer) {
        val v = g.value(k * 3, 120)
        drawCircle(cream, radius = r, center = center, alpha = a * (0.04f + 0.2f * v), style = Stroke(width = 0.7f * px))
        r += 2.6f * px
        k++
    }
    for (s in 0 until 2) arcAt(cream, (g.bandStart + outer) / 2f, t * 70f + s * 180f, 24f, (outer - g.bandStart) * 0.9f, a * 0.06f)
    // Tri-colour label ring turning with the record.
    for (i in 0 until 3) arcAt(Roots.tri[i], g.artHalf * 1.05f, t * 33f + i * 120f, 116f, (3f + 3f * g.bass) * px, a, StrokeCap.Round)
    drawCircle(Roots.Gold, radius = outer, center = center, alpha = a * 0.6f, style = Stroke(width = 1.4f * px))
    // Tonearm wobbling with the bass.
    val pivot = Offset(center.x + g.half * 0.86f, center.y - g.half * 0.86f)
    drawCircle(Roots.Gold, radius = 7f * px, center = pivot, alpha = a, style = Stroke(width = 2f * px))
    val headAng = -PI.toFloat() / 2f + 0.62f + 0.06f * g.bass + 0.01f * sin(t * 6f)
    val headR = outer - band * 0.12f
    val head = Offset(center.x + cos(headAng) * headR, center.y + sin(headAng) * headR)
    drawLine(cream, pivot, head, strokeWidth = 2.4f * px, alpha = a * 0.85f, cap = StrokeCap.Round)
    drawCircle(Roots.Red, radius = 3f * px, center = head, alpha = a)
    // Rim beads in the three colours.
    val n = 48
    for (i in 0 until n) dotAt(Roots.tri[i % 3], angle(i, n, t * 0.9f), g.bandEnd - band * 0.05f, (1f + 1.2f * g.rawBand(i % 16)) * px, a * 0.7f)
}

/** Riddim Rings: three colour rings driven by bass, mids and treble, with organic particles. */
internal fun DrawScope.reggaeRiddim(g: Geometry, cream: Color) {
    val a = g.activity
    val band = g.bandEnd - g.bandStart
    val px = density
    val t = g.time
    val drives = floatArrayOf(g.bass, g.mid, g.treble)
    for (k in 0 until 3) {
        val v = drives[k]
        val r = g.bandStart + band * (0.14f + 0.24f * k) + band * 0.06f * v
        val c = listOf(Roots.Red, Roots.Gold, Roots.Green)[k]
        drawCircle(c, radius = r, center = center, alpha = a * (0.12f + 0.2f * v), style = Stroke(width = (10f + 14f * v) * px))
        drawCircle(c, radius = r, center = center, alpha = a * (0.6f + 0.4f * v), style = Stroke(width = (2f + 2f * v) * px))
    }
    // Organic particles: soft blobs wandering between the rings.
    val n = g.count(40)
    for (k in 0 until n) {
        val orbit = g.bandStart + band * (0.1f + 0.85f * rnd(k, 41))
        val ang = rnd(k, 42) * TAU + t * (0.1f + 0.25f * rnd(k, 43)) * (if (k % 2 == 0) 1f else -1f) + 0.15f * sin(t * 1.3f + k)
        val v = g.bandAt(rnd(k, 44))
        dotAt(Roots.tri[k % 3], ang, orbit + band * 0.04f * sin(t * 2f + k), (1.2f + 2.4f * v) * px, a * (0.25f + 0.6f * v))
    }
    drawCircle(Roots.Orange, radius = g.artHalf * 1.04f, center = center, alpha = a * 0.7f, style = Stroke(width = 1.6f * px))
}

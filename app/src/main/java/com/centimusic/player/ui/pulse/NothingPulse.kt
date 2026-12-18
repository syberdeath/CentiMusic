package com.centimusic.player.ui.pulse

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.centimusic.player.data.preferences.PulseStyle
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Nothing Dark visualizers: dot-matrix, white dots on black with a single red light. Everything
 * snaps to dots or rounded strips, and follows the measured audio.
 */
internal object NothingDarkPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, ink: Color, red: Color) = when (style) {
        PulseStyle.LIGHT_STRIPS -> ndLightStrips(g, ink, red)
        PulseStyle.DOT_WAVE -> ndDotWave(g, ink, red)
        PulseStyle.RED_DOT -> ndRedDot(g, ink, red)
        PulseStyle.SEGMENT_METER -> ndSegmentMeter(g, ink, red)
        PulseStyle.SCANLINE -> ndScanline(g, ink, red)
        else -> ndDotMatrix(g, ink, red)
    }
}

/** Nothing Light visualizers: the same language in ink on white paper. */
internal object NothingLightPulse {
    fun DrawScope.draw(style: PulseStyle, g: Geometry, ink: Color, red: Color) = when (style) {
        PulseStyle.PAPER_DOTS -> nlPaperDots(g, ink, red)
        PulseStyle.LEVEL_ARCS -> nlLevelArcs(g, ink, red)
        PulseStyle.INK_BARS -> nlInkBars(g, ink, red)
        PulseStyle.DOT_ORBIT -> nlDotOrbit(g, ink, red)
        PulseStyle.TICK_DIAL -> nlTickDial(g, ink, red)
        else -> nlHalftone(g, ink, red)
    }
}

/**
 * Dots on a square grid inside the ring between the cover and the canvas edge. Positions, their
 * distance from the centre and their angle slot only change with the canvas size, so they are
 * worked out once and reused every frame; the lists handed to drawPoints are reused too.
 */
private class RingGrid {
    private var key = Float.NaN
    var count = 0
    var pos = arrayOfNulls<Offset>(0)
    var dist = FloatArray(0)
    var slot = IntArray(0)
    val a = ArrayList<Offset>()
    val b = ArrayList<Offset>()
    val c = ArrayList<Offset>()

    fun prepare(cx: Float, cy: Float, half: Float, inner: Float, outer: Float, step: Float, slots: Int) {
        val k = cx * 31f + cy * 17f + half * 7f + inner * 3f + outer + step * 0.5f
        if (k == key) return
        key = k
        val p = ArrayList<Offset>()
        val d = ArrayList<Float>()
        val sl = ArrayList<Int>()
        var y = cy - half + step / 2f
        while (y < cy + half) {
            var x = cx - half + step / 2f
            while (x < cx + half) {
                val r = hypot(x - cx, y - cy)
                if (r > inner && r < outer) {
                    p.add(Offset(x, y))
                    d.add(r)
                    val f = frac((atan2(y - cy, x - cx) + Math.PI.toFloat() / 2f) / TAU)
                    sl.add((f * slots).toInt())
                }
                x += step
            }
            y += step
        }
        count = p.size
        pos = p.toTypedArray()
        dist = d.toFloatArray()
        slot = sl.toIntArray()
    }
}

private val matrixGrid = RingGrid()
private val halftoneGrid = RingGrid()

/** Dot Matrix: a square grid of dots round the cover; each lights up to its angle's frequency. */
internal fun DrawScope.ndDotMatrix(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val step = 7f * density
    val dot = step * 0.2f
    val room = g.bandEnd - g.bandStart
    val grid = matrixGrid
    grid.prepare(center.x, center.y, g.half, g.bandStart, g.bandEnd, step, 96)
    // One band value per angle slot, not per dot.
    val levels = FloatArray(96) { g.band(it, 96) }
    val dim = grid.a.apply { clear() }
    val lit = grid.b.apply { clear() }
    val hot = grid.c.apply { clear() }
    for (i in 0 until grid.count) {
        val v = levels[grid.slot[i]]
        val d = grid.dist[i]
        val reach = g.bandStart + room * (0.12f + 0.88f * v)
        val p = grid.pos[i]!!
        when {
            d > reach -> dim.add(p)
            d > reach - step * 1.2f && v > 0.55f -> hot.add(p)
            else -> lit.add(p)
        }
    }
    drawPoints(dim, PointMode.Points, ink, strokeWidth = dot * 2f, cap = StrokeCap.Round, alpha = a * 0.12f)
    drawPoints(lit, PointMode.Points, ink, strokeWidth = dot * 2.6f, cap = StrokeCap.Round, alpha = a * 0.9f)
    drawPoints(hot, PointMode.Points, red, strokeWidth = dot * 3f, cap = StrokeCap.Round, alpha = a)
}

/** Light Strips: rounded strips round the cover, each one glowing with its part of the spectrum. */
internal fun DrawScope.ndLightStrips(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val px = density
    val strips = 12
    val gap = 6f
    val sweep = 360f / strips - gap
    for (layer in 0 until 2) {
        val r = g.bandStart + (g.bandEnd - g.bandStart) * (0.22f + 0.36f * layer)
        for (k in 0 until strips) {
            val v = g.band(k * 2 + layer, strips * 2)
            val start = -90f + k * (sweep + gap) + gap / 2f + (if (layer == 1) (sweep + gap) / 2f else 0f)
            arcAt(ink, r, start, sweep, (3f + 3f * v) * px, a * 0.10f, StrokeCap.Round)
            arcAt(if (v > 0.8f && k % 4 == 0) red else ink, r, start, sweep, (2.2f + 2.6f * v) * px, a * (0.15f + 0.85f * v), StrokeCap.Round)
        }
    }
}

/** Dot Wave: the loudness history drawn as a ring of dots, rippling outward with the music. */
internal fun DrawScope.ndDotWave(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 90
    for (row in 0 until 3) {
        for (i in 0 until n) {
            val v = g.value(i, n)
            val ang = angle(i, n, g.time * 0.08f)
            val r = g.bandStart + room * (0.1f + 0.22f * row) + room * 0.25f * v * sin(i * 0.35f + g.time * 2f + row)
            val c = if (row == 0 && v > 0.75f) red else ink
            dotAt(c, ang, r, (1.6f - 0.3f * row) * px, a * (0.85f - 0.25f * row))
        }
    }
}

/** Red Dot: dotted rings open on each beat while one red dot orbits, faster with the bass. */
internal fun DrawScope.ndRedDot(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (ring in 0 until 4) {
        val r = g.bandStart + room * (0.12f + 0.2f * ring) + room * 0.08f * g.onset
        val n = 48 + ring * 12
        val v = when (ring) { 0 -> g.bass; 1 -> g.mid; 2 -> g.treble; else -> g.level }
        for (i in 0 until n) dotAt(ink, angle(i, n), r, 1.3f * px, a * (0.15f + 0.75f * v))
    }
    val orbit = g.bandStart + room * (0.32f + 0.2f * g.bass)
    val ang = g.time * (1.2f + 2f * g.bass)
    dotAt(red, ang, orbit, (6f + 6f * g.onset) * px, a * 0.25f)
    dotAt(red, ang, orbit, (3.5f + 2f * g.level) * px, a)
}

/** Segment Meter: radial meters built from dots, the top dot red when the band peaks. */
internal fun DrawScope.ndSegmentMeter(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val px = density
    val cols = 40
    val step = 6f * px
    val max = ((g.bandEnd - g.bandStart) * 0.9f / step).toInt().coerceAtLeast(3)
    for (i in 0 until cols) {
        val v = g.band(i, cols)
        val ang = angle(i, cols)
        val n = (v * max).toInt().coerceAtLeast(1)
        for (k in 0 until max) {
            val r = g.bandStart + step * (k + 0.8f)
            val on = k < n
            val peak = on && k == n - 1 && v > 0.6f
            dotAt(if (peak) red else ink, ang, r, (if (on) 1.9f else 1.2f) * px, a * if (on) 0.95f else 0.12f)
        }
    }
}

/** Scanline: a dotted dial swept by a red scan line; dots light up as the scan passes over loud bands. */
internal fun DrawScope.ndScanline(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val scan = g.time * 1.4f
    val n = 72
    for (i in 0 until n) {
        val ang = angle(i, n)
        val behind = ahead(ang, scan + -Math.PI.toFloat() / 2f) / TAU
        val fade = (1f - behind).coerceIn(0f, 1f)
        val v = g.band(i, n)
        for (k in 0 until 4) {
            val r = g.bandStart + room * (0.12f + 0.2f * k)
            val on = v > k / 4f
            dotAt(ink, ang, r, 1.5f * px, a * (0.12f + if (on) 0.8f * fade * fade + 0.15f else 0f))
        }
    }
    val sa = scan - Math.PI.toFloat() / 2f
    ray(red, sa, g.bandStart, g.bandStart + room * 0.8f, 2f * px, a * (0.6f + 0.4f * g.level))
    dotAt(red, sa, g.bandStart + room * 0.8f, 3f * px, a)
}

/** Halftone: printed halftone dots on a grid; their size follows the frequency at their angle. */
internal fun DrawScope.nlHalftone(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val step = 8f * density
    val room = g.bandEnd - g.bandStart
    val grid = halftoneGrid
    grid.prepare(center.x, center.y, g.half, g.bandStart, g.bandEnd, step, 96)
    val levels = FloatArray(96) { g.band(it, 96) }
    for (i in 0 until grid.count) {
        val v = levels[grid.slot[i]]
        val fall = 1f - (grid.dist[i] - g.bandStart) / room
        val r = step * 0.48f * (v * (0.35f + 0.65f * fall)).coerceIn(0.08f, 1f)
        drawCircle(if (v > 0.8f && fall > 0.7f) red else ink, r, grid.pos[i]!!, alpha = a * 0.85f)
    }
}

/** Paper Dots: three dotted circles, one each for bass, mids and treble, swelling with their band. */
internal fun DrawScope.nlPaperDots(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val parts = floatArrayOf(g.bass, g.mid, g.treble)
    for (ring in 0 until 3) {
        val v = parts[ring]
        val r = g.bandStart + room * (0.15f + 0.27f * ring) + room * 0.07f * v
        val n = 40 + ring * 16
        for (i in 0 until n) {
            val wob = 0.5f + 0.5f * sin(i * 0.9f + g.time * (1f + ring))
            dotAt(if (ring == 0 && i % 10 == 0) red else ink, angle(i, n, g.time * 0.05f * (ring + 1)), r, (0.8f + 2.2f * v * wob) * px, a * (0.35f + 0.6f * v))
        }
    }
}

/** Level Arcs: two rounded arcs either side of the cover fill like meters, left for bass, right for treble. */
internal fun DrawScope.nlLevelArcs(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    for (layer in 0 until 3) {
        val r = g.bandStart + room * (0.2f + 0.25f * layer)
        val w = (5f - layer) * px
        val left = when (layer) { 0 -> g.bass; 1 -> g.mid; else -> g.level }
        val right = when (layer) { 0 -> g.treble; 1 -> g.mid; else -> g.level }
        // Tracks.
        arcAt(ink, r, 100f, 160f, w, a * 0.1f, StrokeCap.Round)
        arcAt(ink, r, -80f, 160f, w, a * 0.1f, StrokeCap.Round)
        // Fills grow upward from 6 o'clock.
        arcAt(if (layer == 0 && left > 0.8f) red else ink, r, 100f, 160f * left, w, a * 0.9f, StrokeCap.Round)
        arcAt(if (layer == 0 && right > 0.8f) red else ink, r, 80f, -160f * right, w, a * 0.9f, StrokeCap.Round)
    }
}

/** Ink Bars: fine bars round the cover with round ends; the loudest few are red. */
internal fun DrawScope.nlInkBars(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 80
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val r1 = g.bandStart + room * 0.06f
        val r2 = r1 + room * (0.06f + 0.8f * v)
        ray(if (v > 0.85f) red else ink, ang, r1, r2, 1.8f * px, a * (0.35f + 0.6f * v))
    }
}

/** Dot Orbit: dots orbiting at three radii; bass, mids and treble set each orbit's speed and size. */
internal fun DrawScope.nlDotOrbit(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val parts = floatArrayOf(g.bass, g.mid, g.treble)
    for (ring in 0 until 3) {
        val v = parts[ring]
        val r = g.bandStart + room * (0.18f + 0.26f * ring)
        drawCircle(ink, r, center, alpha = a * 0.08f, style = Stroke(1f * px))
        val count = 3 + ring * 2
        val spin = g.time * (0.6f + 0.4f * ring) * (if (ring % 2 == 0) 1f else -1f) * (0.5f + v)
        for (k in 0 until count) {
            val ang = spin + k * TAU / count
            dotAt(if (ring == 0 && k == 0) red else ink, ang, r, (2.2f + 3f * v) * px, a * (0.5f + 0.5f * v))
            // Short trail of fading dots.
            for (tail in 1..3) dotAt(ink, ang - tail * 0.08f * (if (ring % 2 == 0) 1f else -1f), r, (1.6f + 1.2f * v) * px, a * (0.4f - tail * 0.1f) * v)
        }
    }
}

/** Tick Dial: sixty clock ticks that stretch with the music, and a red hand sweeping round. */
internal fun DrawScope.nlTickDial(g: Geometry, ink: Color, red: Color) {
    val a = g.activity
    val px = density
    val room = g.bandEnd - g.bandStart
    val n = 60
    for (i in 0 until n) {
        val v = g.band(i, n)
        val ang = angle(i, n)
        val major = i % 5 == 0
        val len = room * ((if (major) 0.16f else 0.08f) + 0.55f * v)
        ray(ink, ang, g.bandStart + room * 0.08f, g.bandStart + room * 0.08f + len, (if (major) 2.2f else 1.2f) * px, a * (0.4f + 0.55f * v))
    }
    val hand = angle(0, 1, g.time * 0.9f)
    ray(red, hand, g.bandStart + room * 0.02f, g.bandStart + room * (0.6f + 0.3f * g.level), 2f * px, a)
    dotAt(red, hand, g.bandStart + room * (0.6f + 0.3f * g.level), 3f * px, a)
}

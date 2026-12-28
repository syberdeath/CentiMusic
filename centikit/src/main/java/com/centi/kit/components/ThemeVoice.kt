package com.centi.kit.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.centi.kit.theme.NmColors
import com.centi.kit.theme.Scene
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/**
 * The little "line is live" meter under the call timer, drawn the way each theme would: one colour,
 * made for a strip about 128×20dp. It is an animation, not a reading of the sound. [phase] runs
 * from 0 to 2π and wraps, so everything here moves in whole multiples of it.
 */
fun DrawScope.themeVoice(colors: NmColors, phase: Float) {
    val ink = if (colors.scene == Scene.NOTHING) colors.textPrimary else colors.accent
    val w = size.width
    val h = size.height
    val mid = h / 2f
    val px = h / 20f

    fun level(b: Int) = ((sin(phase * 2f + b * 0.8f) + sin(phase * 3f + b * 1.9f) + 2f) / 4f).coerceIn(0f, 1f)
    /** Fades the ends of a strip, so it sits in the page without a hard stop. */
    fun taper(f: Float) = sin(f * PI.toFloat()).coerceAtLeast(0f)

    fun bars(n: Int, width: Float, round: Float, centred: Boolean, floor: Float = 0.14f, alpha: (Int) -> Float = { 1f }) {
        val step = w / n
        for (b in 0 until n) {
            val tall = h * (floor + (1f - floor) * level(b))
            val top = if (centred) mid - tall / 2f else h - tall
            drawRoundRect(ink, Offset(step * (b + 0.5f) - width * px / 2f, top), Size(width * px, tall), CornerRadius(round * px), alpha = alpha(b))
        }
    }

    fun curve(width: Float, alpha: Float, steps: Int = 64, y: (Float) -> Float) {
        val path = Path()
        for (i in 0..steps) {
            val f = i / steps.toFloat()
            if (i == 0) path.moveTo(0f, y(f)) else path.lineTo(w * f, y(f))
        }
        drawPath(path, ink, alpha, Stroke(width * px, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }

    fun cells(cols: Int, rows: Int, square: Boolean, r: Float, off: Float) {
        val sx = w / cols
        val sy = h / rows
        for (b in 0 until cols) {
            val lit = 1 + (level(b) * (rows - 1) + 0.5f).toInt()
            for (row in 0 until rows) {
                val at = Offset(sx * (b + 0.5f), h - sy * (row + 0.5f))
                val a = if (row < lit) 1f else off
                if (square) drawRect(ink, Offset(at.x - r * px, at.y - r * px), Size(2 * r * px, 2 * r * px), a) else drawCircle(ink, r * px, at, a)
            }
        }
    }

    when (colors.scene) {
        // The dot matrix, in reactor red.
        Scene.SUITE -> cells(16, 4, square = false, r = 1.5f, off = 0.15f)
        // A heart monitor: the beat runs along the line.
        Scene.EMO -> {
            val head = phase / (2 * PI.toFloat())
            curve(1.6f, 1f, 128) { f ->
                val x = ((f - head + 1f) % 1f) * 2f % 1f
                mid - mid * 0.95f * (exp(-((x - 0.42f) / 0.035f).let { it * it }) - 0.7f * exp(-((x - 0.52f) / 0.035f).let { it * it }))
            }
        }
        // One brush line, barely moving.
        Scene.ZEN -> {
            curve(1.4f, 0.9f) { f -> mid + mid * 0.62f * taper(f) * sin(f * 11f - phase) }
            curve(0.8f, 0.4f) { f -> mid + mid * 0.62f * taper(f) * sin(f * 11f - phase - 0.9f) }
        }
        // Chunky equalizer blocks.
        Scene.REGGAE -> cells(12, 4, square = true, r = 1.9f, off = 0.12f)
        Scene.NOTHING -> if (colors.isDark) {
            // A single row of dots that swell in turn, one of them red.
            for (b in 0 until 15) {
                val v = level(b)
                drawCircle(if (b == 7) colors.accent else ink, (1.1f + 3.0f * v) * px, Offset(w * (b + 0.5f) / 15, mid), 0.35f + 0.65f * v)
            }
        } else {
            // Thin upright strokes, one of them red.
            val n = 25
            for (b in 0 until n) {
                val tall = h * (0.15f + 0.85f * level(b))
                val x = w * (b + 0.5f) / n
                drawLine(if (b == 12) colors.accent else ink, Offset(x, mid - tall / 2), Offset(x, mid + tall / 2), 1.2f * px)
            }
        }
        // A glowing tube.
        Scene.NEON -> for ((width, alpha) in listOf(7f to 0.16f, 4f to 0.30f, 1.5f to 1f)) {
            curve(width, alpha) { f -> mid + mid * 0.68f * taper(f) * sin(f * 19f - phase * 2f) * (0.55f + 0.45f * sin(phase + f * 5f)) }
        }
        // Rounded beans, soft and slow.
        Scene.CAFE -> bars(13, 5.0f, 2.5f, centred = true, floor = 0.28f) { b -> 0.55f + 0.45f * level(b) }
        // Twinkling stars on a faint path.
        Scene.GALAXY -> for (b in 0 until 24) {
            val v = 0.5f + 0.5f * sin(phase * (1 + b % 3) + b * 1.3f)
            drawCircle(ink, (0.7f + 1.5f * v) * px, Offset(w * (b + 0.5f) / 24, mid + mid * 0.72f * sin(b * 2.4f)), 0.25f + 0.75f * v)
        }
        // Fine and heavy strokes, like bass strings plucked in turn.
        Scene.JAZZ -> bars(19, 1.6f, 0f, centred = true) { b -> if (b % 3 == 0) 1f else 0.5f }
        // Two swells, filled below.
        Scene.OCEAN -> for (k in 0 until 2) {
            val path = Path().apply { moveTo(0f, h) }
            for (i in 0..64) {
                val f = i / 64f
                path.lineTo(w * f, h - h * taper(f) * (0.52f - 0.12f * k + 0.24f * sin(f * 15f + (if (k == 0) -phase else phase) + k * 2f)))
            }
            path.lineTo(w, h); path.close()
            drawPath(path, ink, if (k == 0) 0.40f else 0.80f)
        }
        // Big pixels.
        Scene.ARCADE -> cells(16, 5, square = true, r = 1.45f, off = 0f)
        // Slatted bars, cut like the sunset.
        Scene.SYNTH -> {
            val n = 14
            for (b in 0 until n) {
                val lit = 1 + (level(b) * 5f + 0.5f).toInt()
                for (row in 0 until lit) drawRect(ink, Offset(w * (b + 0.5f) / n - 3f * px, h - (row + 1) * h / 6f), Size(6f * px, (2.5f - 0.3f * row) * px), 1f - row * 0.11f)
            }
        }
        // Leaves along a stem.
        Scene.FOREST -> {
            curve(1.1f, 0.7f, 2) { mid }
            for (b in 0 until 13) {
                val x = w * (b + 0.5f) / 13
                val up = if (b % 2 == 0) -1f else 1f
                val len = mid * (0.35f + 0.6f * level(b))
                val leaf = Path().apply {
                    moveTo(x, mid)
                    quadraticTo(x - 1.5f * px, mid + up * len * 0.7f, x + 4f * px, mid + up * len)
                    quadraticTo(x + 5.5f * px, mid + up * len * 0.3f, x, mid)
                    close()
                }
                drawPath(leaf, ink)
            }
        }
        // Small flakes, growing and shrinking.
        Scene.WINTER -> for (b in 0 until 9) {
            val r = (2.2f + 5.4f * level(b)) * px
            val at = Offset(w * (b + 0.5f) / 9, mid)
            for (k in 0 until 3) {
                val a = k * PI.toFloat() / 3f + PI.toFloat() / 6f
                val v = Offset(cos(a) * r, sin(a) * r)
                drawLine(ink, at - v, at + v, 1.2f * px, StrokeCap.Round)
            }
        }
        // A level strip that fills to a needle.
        Scene.CASSETTE -> {
            val n = 28
            val reach = 0.30f + 0.62f * level(3)
            for (b in 0 until n) {
                val f = (b + 0.5f) / n
                val tall = if (b % 4 == 0) h * 0.8f else h * 0.5f
                drawRect(ink, Offset(w * f - 1.1f * px, mid - tall / 2), Size(2.2f * px, tall), if (f < reach) 1f else 0.22f)
            }
        }
        // A distorted guitar signal.
        Scene.ROCK -> curve(1.5f, 1f, 40) { f ->
            val i = (f * 40f + 0.5f).toInt()
            mid + (if (i % 2 == 0) -1f else 1f) * mid * 0.95f * taper(f) * (0.15f + 0.85f * level(i))
        }
        // Spray-can strokes that lean and drip.
        Scene.GRAFFITI -> for (b in 0 until 13) {
            val v = level(b)
            val x = w * (b + 0.5f) / 13
            drawLine(ink, Offset(x - 1.6f * px, mid + mid * 0.72f * v), Offset(x + 1.6f * px, mid - mid * 0.72f * v), 3.6f * px, StrokeCap.Round)
            if (b % 4 == 1) drawCircle(ink, 1.1f * px, Offset(x - 2f * px, h - 1.2f * px), v)
        }
        // Hearts that bounce.
        Scene.KAWAII -> for (b in 0 until 9) {
            val v = level(b)
            val s = (3.0f + 2.0f * v) * px
            val x = w * (b + 0.5f) / 9
            val y = mid + (2f - 5f * v) * px
            val heart = Path().apply {
                moveTo(x, y + s * 0.95f)
                cubicTo(x - s * 1.6f, y - s * 0.1f, x - s * 0.7f, y - s * 1.15f, x, y - s * 0.35f)
                cubicTo(x + s * 0.7f, y - s * 1.15f, x + s * 1.6f, y - s * 0.1f, x, y + s * 0.95f)
                close()
            }
            drawPath(heart, ink, 0.5f + 0.5f * v)
        }
        // A twisted rope being shaken.
        Scene.WESTERN -> for (b in 0 until 22) {
            val f = (b + 0.5f) / 22
            val y = mid + mid * 0.55f * taper(f) * sin(f * 13f - phase * 2f)
            drawLine(ink, Offset(w * f - 2.2f * px, y + 2.2f * px), Offset(w * f + 2.2f * px, y - 2.2f * px), 2.3f * px, StrokeCap.Round)
        }
        // Four strings trembling.
        Scene.CLASSICAL -> for (k in 0 until 4) curve(1f, 1f - k * 0.17f) { f ->
            h * (0.17f + k * 0.22f) + 2.4f * px * taper(f) * sin(f * (18f + 3 * k)) * abs(sin(phase * 2f + k * 0.9f))
        }
        // A thick rolling squiggle with a dot riding it.
        Scene.WALLPAPER -> {
            fun y(f: Float) = mid + mid * 0.6f * taper(f) * sin(f * 26f - phase * 2f) * (0.6f + 0.4f * sin(phase + f * 4f))
            curve(2.8f, 0.9f, 128) { f -> y(f) }
            val at = 0.5f + 0.42f * sin(phase)
            drawCircle(ink, 4.2f * px, Offset(w * at, y(at)))
        }
        // A row of clovers opening and closing on one stem.
        Scene.CLOVER -> {
            drawLine(ink, Offset(w * 0.02f, mid), Offset(w * 0.98f, mid), 1f * px, alpha = 0.35f)
            for (b in 0 until 9) {
                val v = level(b)
                clover(Offset(w * (b + 0.5f) / 9, mid), (3.4f + 5.2f * v) * px, ink, 0.55f + 0.45f * v, rotDeg = 12f * sin(phase + b))
            }
        }
    }
}

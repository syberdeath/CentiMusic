package com.centi.kit.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PointMode
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalInspectionMode
import com.centi.kit.theme.NmColors
import com.centi.kit.theme.Scene
import com.centi.kit.theme.WallpaperColors
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Time between redraws of the scenery: about 30 a second, half of what most screens can do. */
private const val STEP_MS = 32L

/**
 * Seconds for the moving scenery, or null when it should hold still: in still pictures, and when
 * the phone's animations are off. It stops by itself while the app is not on screen.
 */
@Composable
internal fun rememberMotionTime(): MutableFloatState? {
    if (!LocalArcMotion.current || LocalInspectionMode.current) return null
    val time = remember { mutableFloatStateOf(6f) }
    LaunchedEffect(Unit) {
        if (currentCoroutineContext()[MotionDurationScale]?.scaleFactor == 0f) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            delay(STEP_MS)
            withFrameNanos { now ->
                time.floatValue += ((now - last) / 1_000_000_000f).coerceIn(0f, 0.1f)
                last = now
            }
        }
    }
    return time
}

/** One drifting thing: where it is, how visible (0 to 1), and its own random numbers. */
private class Drift(val i: Int, val x: Float, val y: Float, val fade: Float, val size: Float, val turn: Float)

/** [n] things crossing the screen; [up] or down, at about [speed] screens a second, swaying [sway] dp. */
private inline fun DrawScope.drift(n: Int, t: Float, speed: Float, up: Boolean, sway: Float = 12f, draw: DrawScope.(Drift) -> Unit) {
    for (i in 0 until n) {
        val life = part(spread(i, 1) + t * speed * (0.6f + 0.8f * spread(i, 2)))
        val x = size.width * spread(i, 3) + sin(t * (0.4f + 0.7f * spread(i, 4)) + i) * sway * density
        val y = size.height * (if (up) 1.02f - 1.04f * life else -0.02f + 1.04f * life)
        val fade = (sin(life * PI.toFloat()) * 2f).coerceIn(0f, 1f)
        draw(Drift(i, x, y, fade, spread(i, 5), t * (0.4f + spread(i, 6)) * (if (i % 2 == 0) 1f else -1f) + i))
    }
}

/** A point of light with a soft halo. */
private fun DrawScope.glint(color: Color, at: Offset, r: Float, alpha: Float) {
    drawCircle(color, r * 4.6f, at, 0.10f * alpha)
    drawCircle(color, r * 2.9f, at, 0.16f * alpha)
    drawCircle(color, r * 1.5f, at, alpha)
}

/** A four-pointed twinkle. */
private fun DrawScope.spark(color: Color, at: Offset, r: Float, alpha: Float) {
    val p = Path().apply {
        moveTo(at.x, at.y - r)
        quadraticTo(at.x, at.y, at.x + r, at.y); quadraticTo(at.x, at.y, at.x, at.y + r)
        quadraticTo(at.x, at.y, at.x - r, at.y); quadraticTo(at.x, at.y, at.x, at.y - r)
        close()
    }
    drawPath(p, color, alpha)
}

/** Fixed stars over the upper part of the screen, brightening one after another. */
private fun DrawScope.twinkles(n: Int, t: Float, color: (Int) -> Color, k: Float, bottom: Float = 0.6f) {
    for (i in 0 until n) {
        val glow = sin(t * (0.6f + spread(i, 2)) + i * 2.4f).coerceAtLeast(0f)
        spark(color(i), Offset(size.width * spread(i, 7), size.height * bottom * spread(i, 8)), (5f + 7f * spread(i, 5)) * density * (0.5f + 0.5f * glow), glow * k)
    }
}

/** A streak from [from] towards [to], bright at its head; [p] is how far along the head is. */
private fun DrawScope.streak(color: Color, from: Offset, to: Offset, p: Float, tail: Float, width: Float, alpha: Float) {
    val head = from + (to - from) * p
    val end = from + (to - from) * (p - tail)
    drawLine(Brush.linearGradient(listOf(Color.Transparent, color), end, head), end, head, width * density, StrokeCap.Round, alpha = alpha)
}

/**
 * The small moving parts over each theme's scenery, all worked out from the time [t]. They keep
 * low and slow: it is a background to read in front of.
 */
internal fun DrawScope.sceneMotion(c: NmColors, t: Float, intensity: Float) {
    val k = intensity.coerceIn(0f, 1f)
    val d = density
    when (c.scene) {
        // Light runs along the seams, and a few embers rise.
        Scene.SUITE -> if (c.isDark) {
            suiteSeams().forEachIndexed { n, seam -> runner(seam, part(t * 0.16f + n * 0.37f), c.accent, k) }
            drift(12, t, 0.04f, up = true) { glint(c.accent, Offset(it.x, it.y), (0.8f + it.size) * d, 0.7f * k * it.fade) }
        }
        Scene.EMO -> drift(16, t, 0.05f, up = true) { glint(if (it.i % 3 == 0) Color(0xFFFF6A5A) else c.accent, Offset(it.x, it.y), (0.8f + 1.2f * it.size) * d, 0.75f * k * it.fade * (0.6f + 0.4f * sin(t * 3f + it.i))) }
        Scene.ZEN -> drift(14, t, 0.05f, up = false, sway = 26f) { petal(Offset(it.x, it.y), (6f + 5f * it.size) * d, it.turn, if (it.i % 3 == 0) Color(0xFFF7A8B8) else Color(0xFFF4C2CC), 0.8f * k * it.fade) }
        Scene.REGGAE -> drift(18, t, 0.035f, up = true, sway = 20f) { glint(TRICOLOR[it.i % 3], Offset(it.x, it.y), (1.2f + 1.4f * it.size) * d, 0.8f * k * it.fade * (0.55f + 0.45f * sin(t * 2f + it.i * 1.7f))) }
        // The red dot swings along the dotted ring, and a slow ripple runs out through the dot grid.
        Scene.NOTHING -> {
            val at = Offset(size.width * 0.92f, size.height * 0.06f)
            val r = size.width * 0.26f
            dotRipple(at, t, c.textPrimary, k)
            val turn = 2.45f + 0.75f * sin(t * 0.6f)
            for (i in -7..7) {
                val a = turn + i * TAU / 56f
                drawCircle(c.textPrimary, 2.2f * d, Offset(at.x + cos(a) * r, at.y + sin(a) * r), 0.8f * k * (1f - abs(i) / 8f))
            }
            drawCircle(c.accent, (5f + 0.8f * sin(t * 3f)) * d, Offset(at.x + cos(turn) * r, at.y + sin(turn) * r), k)
        }
        Scene.NEON -> for (i in 0 until 9) {
            val life = part(spread(i, 1) + t * (0.10f + 0.08f * spread(i, 2)))
            val x = size.width * (0.1f + 1.1f * spread(i, 3))
            streak(if (i % 2 == 0) Color(0xFFFF2BD6) else Color(0xFF21E6FF), Offset(x, -0.1f * size.height), Offset(x - size.width * 0.35f, size.height * 1.1f), life * 1.2f, 0.14f, 2.4f, 0.75f * k)
        }
        // Rain down the café window.
        Scene.CAFE -> drift(26, t, 0.10f, up = false, sway = 1.5f) {
            val len = (8f + 14f * it.size) * d
            drawLine(Brush.verticalGradient(listOf(Color.Transparent, Color(0xFFA9784A)), it.y - len, it.y), Offset(it.x, it.y - len), Offset(it.x, it.y), 2f * d, StrokeCap.Round, alpha = 0.42f * k * it.fade)
        }
        Scene.GALAXY -> {
            twinkles(22, t, { if (it % 3 == 0) Color(0xFFFF9ADB) else if (it % 3 == 1) Color(0xFF8AD6FF) else Color.White }, 0.85f * k, bottom = 0.9f)
            shootingStar(t, Color.White, k)
        }
        Scene.JAZZ -> {
            drift(14, t, 0.035f, up = true, sway = 22f) { glint(Color(0xFFD4AF37), Offset(it.x, it.y), (0.8f + 1.2f * it.size) * d, 0.7f * k * it.fade) }
            beam(Offset(size.width * 0.2f, 0f), 0.35f * sin(t * 0.3f), Color(0xFFD4AF37), 0.10f * k)
        }
        Scene.OCEAN -> drift(16, t, 0.06f, up = true, sway = 16f) {
            val r = (3f + 8f * it.size) * d
            drawCircle(Color(0xFFBFF3F2), r, Offset(it.x, it.y), 0.45f * k * it.fade, Stroke(1.4f * d))
            drawCircle(Color.White, r * 0.22f, Offset(it.x - r * 0.35f, it.y - r * 0.35f), 0.7f * k * it.fade)
        }
        // Pixels fall in steps, like a score counting up.
        Scene.ARCADE -> drift(14, t, 0.05f, up = false, sway = 0f) {
            val px = 6f * d
            val at = Offset((it.x / px).toInt() * px, (it.y / (px * 2f)).toInt() * px * 2f)
            drawRect(PIXELS[it.i % 4], at, Size(px, px), 0.75f * k * it.fade)
            drawRect(PIXELS[it.i % 4], at - Offset(0f, px * 2f), Size(px, px), 0.3f * k * it.fade)
        }
        Scene.SYNTH -> {
            twinkles(14, t, { if (it % 2 == 0) Color(0xFFFF8AC4) else Color(0xFF6CF2FF) }, 0.8f * k)
            // Lines of the grid come towards you.
            val top = size.height * 0.9f
            for (i in 0 until 4) {
                val z = part(i / 4f + t * 0.14f)
                drawLine(Color(0xFFFF5FA2), Offset(0f, top + (size.height - top) * z * z), Offset(size.width, top + (size.height - top) * z * z), 1.4f * d, alpha = 0.55f * k * z)
            }
        }
        Scene.FOREST -> for (i in 0 until 14) {
            val at = Offset(
                size.width * (spread(i, 3) + 0.08f * sin(t * (0.25f + 0.2f * spread(i, 1)) + i)),
                size.height * (spread(i, 4) + 0.05f * cos(t * (0.2f + 0.2f * spread(i, 2)) + i * 2f)),
            )
            val glow = (0.5f + 0.5f * sin(t * (0.9f + spread(i, 5)) + i * 1.9f)).let { it * it }
            glint(Color(0xFFF4E285), at, (1.4f + 1.2f * spread(i, 6)) * d, 0.9f * k * glow)
        }
        Scene.WINTER -> drift(26, t, 0.05f, up = false, sway = 18f) {
            val r = (2f + 3.6f * it.size) * d
            if (it.i % 5 == 0) for (s in 0 until 3) {
                val a = s * PI.toFloat() / 3f + it.turn * 0.5f
                val v = Offset(cos(a), sin(a)) * (r * 1.8f)
                drawLine(Color(0xFF7FBCE0), Offset(it.x, it.y) - v, Offset(it.x, it.y) + v, 1.2f * d, StrokeCap.Round, alpha = 0.75f * k * it.fade)
            } else drawCircle(Color(0xFF9ED3F0), r, Offset(it.x, it.y), 0.7f * k * it.fade)
        }
        // A length of tape rolling along the top, and the reel turning in its corner.
        Scene.CASSETTE -> {
            val reel = Offset(size.width * 0.02f, size.height * 0.95f)
            val r = size.width * 0.16f
            for (s in 0 until 6) {
                val a = s * TAU / 6f + t * 0.8f
                val v = Offset(cos(a), sin(a))
                drawLine(Color(0xFF2B2622), reel + v * (r * 0.14f), reel + v * (r * 0.32f), 3f * d, StrokeCap.Round, alpha = 0.35f * k)
            }
            for ((n, color) in listOf(Color(0xFFE0A82E), Color(0xFFE8601C), Color(0xFF2F5F9E)).withIndex()) {
                val line = Path()
                for (s in 0..40) {
                    val x = size.width * s / 40f
                    val y = size.height * 0.16f + n * 8f * d + sin(s * 0.22f + t * 0.8f) * 12f * d + sin(s * 0.09f - t * 0.5f) * 10f * d
                    if (s == 0) line.moveTo(x, y) else line.lineTo(x, y)
                }
                drawPath(line, color, 0.45f * k, Stroke(4f * d, cap = StrokeCap.Round))
            }
        }
        Scene.ROCK -> {
            for (n in 0 until 2) beam(Offset(size.width * (0.25f + 0.5f * n), 0f), 0.45f * sin(t * 0.5f + n * 2.4f), if (n == 0) Color(0xFFE3262E) else Color(0xFFF5B83D), 0.14f * k)
            drift(16, t, 0.10f, up = true, sway = 8f) { glint(if (it.i % 2 == 0) Color(0xFFF5B83D) else Color(0xFFE3262E), Offset(it.x, it.y), (0.7f + it.size) * d, 0.75f * k * it.fade) }
        }
        // Puffs of paint appear, spread and fade.
        Scene.GRAFFITI -> for (i in 0 until 7) {
            val clock = spread(i, 1) + t * 0.09f
            val life = part(clock)
            val seat = i + 7 * (clock - life).toInt()
            val at = Offset(size.width * spread(seat, 3), size.height * spread(seat, 4))
            val fade = (life / 0.08f).coerceAtMost(1f) * (1f - life)
            val color = PAINTS[seat % 3]
            for (s in 0 until 16) {
                val a = s * 2.399f
                val far = (0.3f + spread(s, 5)) * 34f * d * (0.4f + 0.6f * life.coerceAtMost(0.3f) / 0.3f)
                drawCircle(color, (1.5f + 3f * spread(s, 6)) * d, at + Offset(cos(a), sin(a)) * far, 0.6f * k * fade)
            }
            drawCircle(color, 14f * d, at, 0.5f * k * fade)
        }
        Scene.KAWAII -> drift(14, t, 0.04f, up = true, sway = 18f) {
            val color = CANDY[it.i % 4]
            val r = (7f + 7f * it.size) * d
            if (it.i % 2 == 0) heart(Offset(it.x, it.y), r, 0.3f * sin(it.turn), color, 0.75f * k * it.fade) else spark(color, Offset(it.x, it.y), r, 0.9f * k * it.fade)
        }
        // Dust on the wind, and stars coming out.
        Scene.WESTERN -> {
            twinkles(12, t, { Color(0xFFF2C14E) }, 0.8f * k, bottom = 0.4f)
            for (i in 0 until 12) {
                val x = size.width * (1.15f * part(spread(i, 1) + t * (0.05f + 0.06f * spread(i, 2))) - 0.07f)
                val y = size.height * (0.55f + 0.42f * spread(i, 3)) + sin(t + i) * 8f * d
                drawLine(Color(0xFFE5B070), Offset(x - (6f + 14f * spread(i, 5)) * d, y), Offset(x, y), 1.4f * d, StrokeCap.Round, alpha = 0.45f * k)
            }
            tumbleweed(t, k)
        }
        Scene.CLASSICAL -> {
            twinkles(12, t, { Color(0xFFF7DE8E) }, 0.8f * k, bottom = 0.45f)
            drift(12, t, 0.03f, up = false, sway = 16f) { glint(Color(0xFFD9B45A), Offset(it.x, it.y), (0.7f + it.size) * d, 0.65f * k * it.fade) }
        }
        Scene.CLOVER -> drift(12, t, 0.04f, up = false, sway = 24f) {
            clover(Offset(it.x, it.y), (8f + 9f * it.size) * d, if (it.i % 2 == 0) Clover.Sage else Clover.Leaf, 0.55f * k * it.fade, it.turn * 40f, line = if (it.i % 3 == 0) 1.2f * d else null)
        }
        // The two corner shapes melt from form to form, and small ones float up.
        Scene.WALLPAPER -> {
            val p = WallpaperColors.palette
            val m = size.minDimension
            val one = Offset(size.width * (0.97f + 0.03f * sin(t * 0.3f)), size.height * (0.10f + 0.015f * cos(t * 0.37f)))
            val two = Offset(size.width * (0.02f + 0.03f * cos(t * 0.27f)), size.height * (0.86f + 0.015f * sin(t * 0.33f)))
            drawPath(morph(one, m * 0.37f, t * 0.16f, t * 0.12f), p.soft, 0.55f * k)
            drawPath(morph(one, m * 0.21f, t * 0.16f + 2f, -t * 0.18f), p.accent, 0.16f * k)
            drawPath(morph(two, m * 0.42f, t * 0.14f + 1.5f, -t * 0.10f), p.soft2, 0.48f * k)
            wallFloaters(p.accent, p.accent2, Rect(0f, 0f, size.width, size.height), 16, t, 0.6f, 0.42f * k)
        }
    }
}

private const val TAU = 2f * PI.toFloat()
private val TRICOLOR = listOf(Color(0xFFFF3030), Color(0xFFFFD600), Color(0xFF00C853))
private val PIXELS = listOf(Color(0xFFFFE14D), Color(0xFF39FF88), Color(0xFFFF4D8D), Color(0xFF3DD6FF))
private val PAINTS = listOf(Color(0xFFFF3EA5), Color(0xFF2EE6A6), Color(0xFFFFD23F))
private val CANDY = listOf(Color(0xFFFF8FB4), Color(0xFFFFC94D), Color(0xFFFF9EC8), Color(0xFFB59CFF))

/** A bright point travelling along [line]. */
private fun DrawScope.runner(line: List<Offset>, p: Float, color: Color, k: Float) {
    val lengths = line.zipWithNext { a, b -> (b - a).getDistance() }
    val total = lengths.sum()
    fun at(share: Float): Offset {
        var left = share.coerceIn(0f, 1f) * total
        for (i in lengths.indices) {
            if (left <= lengths[i] || i == lengths.lastIndex) return line[i] + (line[i + 1] - line[i]) * (left / lengths[i]).coerceAtMost(1f)
            left -= lengths[i]
        }
        return line.last()
    }
    val fade = (sin(p * PI.toFloat()) * 2f).coerceAtMost(1f) * k
    for (s in 0 until 9) drawCircle(lerpWhite(color, 0.7f - 0.08f * s), (2.4f - 0.2f * s) * density, at(p - s * 0.018f), fade * (1f - s / 9f))
    drawCircle(color, 9f * density, at(p), 0.20f * fade)
}

private fun lerpWhite(c: Color, f: Float) = androidx.compose.ui.graphics.lerp(c, Color.White, f.coerceIn(0f, 1f))

private fun DrawScope.petal(at: Offset, r: Float, turn: Float, color: Color, alpha: Float) = rotate(turn * 40f, at) {
    // Seen edge-on as it tumbles.
    val wide = r * (0.35f + 0.65f * abs(cos(turn)))
    drawOval(color, Offset(at.x - wide / 2f, at.y - r), Size(wide, r * 2f), alpha)
}

private fun DrawScope.heart(at: Offset, r: Float, turn: Float, color: Color, alpha: Float) = rotate(turn * 57.3f, at) {
    val p = Path().apply {
        moveTo(at.x, at.y + r)
        cubicTo(at.x - r * 1.7f, at.y - r * 0.1f, at.x - r * 0.8f, at.y - r * 1.3f, at.x, at.y - r * 0.4f)
        cubicTo(at.x + r * 0.8f, at.y - r * 1.3f, at.x + r * 1.7f, at.y - r * 0.1f, at.x, at.y + r)
        close()
    }
    drawPath(p, color, alpha)
}

/** A ring of brighter dots growing out from [at] over the Nothing theme's dot grid. */
private fun DrawScope.dotRipple(at: Offset, t: Float, ink: Color, k: Float) {
    val step = 18f * density
    val far = size.height * 1.05f
    val wave = far * part(t * 0.07f)
    val band = 70f * density
    val bright = ArrayList<Offset>()
    val dim = ArrayList<Offset>()
    var y = step / 2f
    while (y < size.height) {
        var x = (size.width % step) / 2f + step / 2f
        while (x < size.width) {
            val off = abs(hypot(x - at.x, y - at.y) - wave)
            if (off < band * 0.45f) bright.add(Offset(x, y)) else if (off < band) dim.add(Offset(x, y))
            x += step
        }
        y += step
    }
    val fade = (1f - wave / far) * k
    drawPoints(dim, PointMode.Points, ink, 2.4f * density, StrokeCap.Round, alpha = 0.22f * fade)
    drawPoints(bright, PointMode.Points, ink, 3.2f * density, StrokeCap.Round, alpha = 0.55f * fade)
}

/** A tumbleweed bouncing past along the ground. */
private fun DrawScope.tumbleweed(t: Float, k: Float) {
    val p = part(t / 14f)
    val r = 15f * density
    val at = Offset(-r * 2f + (size.width + r * 4f) * p, size.height * 0.955f - r - abs(sin(t * 2.6f)) * 14f * density)
    rotate(t * 150f, at) {
        for (i in 0 until 7) rotate(i * 26f, at) {
            val wide = r * (0.45f + 0.55f * spread(i, 1))
            drawOval(Color(0xFFD9A05B), Offset(at.x - wide, at.y - r), Size(wide * 2f, r * 2f), 0.65f * k, Stroke(1.3f * density))
        }
    }
}

/** A spotlight from [from], swung [lean] radians from straight down. */
private fun DrawScope.beam(from: Offset, lean: Float, color: Color, alpha: Float) = rotate(-lean * 57.3f, from) {
    val len = size.height * 0.5f
    val p = Path().apply { moveTo(from.x - 3f * density, from.y); lineTo(from.x + 3f * density, from.y); lineTo(from.x + len * 0.2f, from.y + len); lineTo(from.x - len * 0.2f, from.y + len); close() }
    drawPath(p, Brush.verticalGradient(listOf(color, Color.Transparent), from.y, from.y + len), alpha)
}

/** One crosses the sky about every nine seconds. */
private fun DrawScope.shootingStar(t: Float, color: Color, k: Float) {
    val clock = t / 9f
    val p = part(clock) / 0.12f
    if (p > 1f) return
    val n = clock.toInt()
    val from = Offset(size.width * (0.35f + 0.6f * spread(n, 1)), size.height * (0.02f + 0.18f * spread(n, 2)))
    streak(color, from, from + Offset(-size.width * 0.5f, size.width * 0.32f), p, 0.35f * sin(p * PI.toFloat()).coerceAtLeast(0.05f), 2f, sin(p * PI.toFloat()).coerceAtLeast(0f) * k)
}

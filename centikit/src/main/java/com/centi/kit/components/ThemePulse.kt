package com.centi.kit.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import com.centi.kit.theme.NmColors
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Scene
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin

/** The round picture's share of the whole piece; the pulse uses the rest. */
private const val PICTURE = 0.58f

/**
 * A person in a plain circle with the theme's pulse spreading from its edge. [time] is in seconds
 * and [energy] runs from 0 (calm) to 1 (ringing); both are read while drawing, so nothing
 * recomposes as it moves.
 */
@Composable
fun ThemePortrait(photo: ImageBitmap?, size: Dp, time: () -> Float, energy: () -> Float, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) { themePulse(colors, time(), energy()) }
        Box(
            Modifier
                .size(size * PICTURE)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(colors.surfaceHigh, colors.surface))),
        ) {
            if (photo != null) Image(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
            else Canvas(Modifier.fillMaxSize()) { person(colors.textSecondary) }
        }
    }
}

/** A plain head and shoulders, for people without a photo. */
private fun DrawScope.person(color: Color) {
    val s = size.minDimension
    drawCircle(color, s * 0.17f, Offset(center.x, center.y - s * 0.12f))
    drawOval(color, Offset(center.x - s * 0.32f, center.y + s * 0.12f), Size(s * 0.64f, s * 0.70f))
}

/**
 * One pulse per theme: a single colour and nothing behind it. Themes differ in rhythm, line and
 * edge. The turning arcs and ticks stay with JARVIS.
 */
fun DrawScope.themePulse(colors: NmColors, t: Float, energy: Float) {
    val ink = if (colors.scene == Scene.NOTHING) colors.textPrimary else colors.accent
    Pulse(this, ink, colors.isDark, t, energy.coerceIn(0f, 1f)).draw(colors.scene)
}

private class Pulse(private val d: DrawScope, private val ink: Color, private val dark: Boolean, private val t: Float, private val e: Float) {
    private val c = d.center
    private val u = d.size.minDimension / 2f
    private val strength = 0.55f + 0.45f * e

    private fun alpha(a: Float) = (a * strength).coerceIn(0f, 1f)
    private fun fill(r: Float, a: Float) = d.drawCircle(ink, r * u, c, alpha(a))
    private fun line(r: Float, w: Float, a: Float) = d.drawCircle(ink, r * u, c, alpha(a), Stroke(w * u))

    /** [count] waves leaving the picture one after another. */
    private inline fun waves(count: Int, speed: Float, wave: (k: Int, r: Float, a: Float) -> Unit) {
        for (k in 0 until count) {
            val f = (t * speed + k / count.toFloat()) % 1f
            wave(k, PICTURE + (0.97f - PICTURE) * f, (1f - f) * (f / 0.12f).coerceAtMost(1f))
        }
    }

    /** A closed line round the picture whose radius changes with the angle. */
    private fun edge(steps: Int, w: Float, a: Float, filled: Boolean = false, radius: (Float) -> Float) {
        val path = Path()
        for (i in 0 until steps) {
            val at = i * TAU / steps
            val r = radius(at).coerceAtMost(0.985f) * u
            val x = c.x + cos(at) * r
            val y = c.y + sin(at) * r
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        if (filled) d.drawPath(path, ink, alpha(a)) else d.drawPath(path, ink, alpha(a), Stroke(w * u, join = StrokeJoin.Round))
    }

    private inline fun around(n: Int, turn: Float, r: Float, mark: (Int, Offset) -> Unit) {
        for (i in 0 until n) {
            val at = i * TAU / n + turn
            mark(i, Offset(c.x + cos(at) * r * u, c.y + sin(at) * r * u))
        }
    }

    fun draw(scene: Scene) {
        when (scene) {
            Scene.SUITE -> waves(3, 0.4f) { _, r, a -> line(r, 0.012f, a) }

            // Lub-dub: two soft thumps, then a rest.
            Scene.EMO -> {
                val beat = (t * 0.9f) % 1f
                val lub = exp(-beat * 7f)
                val dub = if (beat > 0.26f) exp(-(beat - 0.26f) * 7f) else 0f
                fill(PICTURE + 0.10f + 0.26f * lub, 0.12f + 0.16f * lub)
                fill(PICTURE + 0.05f + 0.18f * dub, 0.14f + 0.22f * dub)
                line(PICTURE + 0.02f, 0.014f, 0.9f)
            }
            // Slow, thin ripples on still water.
            Scene.ZEN -> waves(4, 0.16f) { _, r, a -> line(r, 0.010f, a * 0.9f) }
            // Broad bands with a bounce on the off-beat.
            Scene.REGGAE -> {
                val skank = abs(sin(t * 3.6f))
                for (k in 0 until 3) line(PICTURE + 0.055f + k * (0.085f + 0.035f * skank), 0.045f, 0.9f - k * 0.28f)
            }
            Scene.NOTHING -> if (dark) {
                // Circles of dots that light up from the inside out.
                for (k in 0 until 5) {
                    val lit = 0.5f + 0.5f * sin(t * 4f - k * 1.15f)
                    around(36, k * TAU / 72f, PICTURE + 0.055f + k * 0.082f) { _, o -> d.drawCircle(ink, (0.007f + 0.011f * lit) * u, o, alpha((0.15f + 0.85f * lit) * (1f - k * 0.13f))) }
                }
            } else {
                // One crisp hairline at a time over a faint disc.
                fill(0.80f + 0.03f * sin(t * 2f), 0.05f)
                waves(1, 0.55f) { _, r, a -> line(r, 0.016f, a) }
            }
            // A tube of light with its own glow.
            Scene.NEON -> waves(2, 0.45f) { _, r, a -> line(r, 0.085f, a * 0.16f); line(r, 0.045f, a * 0.30f); line(r, 0.014f, a) }
            // Warm, wide swells without a hard line.
            Scene.CAFE -> for (k in 0 until 3) fill(PICTURE + 0.10f + k * 0.11f + 0.035f * sin(t * 1.6f - k * 0.9f), 0.20f - k * 0.045f)
            // Specks drifting outward.
            Scene.GALAXY -> for (k in 0 until 72) {
                val f = (t * (0.14f + 0.05f * (k % 4)) + k * 0.7549f) % 1f
                val at = k * 3.5803f
                val r = (PICTURE + 0.40f * f) * u
                d.drawCircle(ink, (0.008f + 0.005f * (k % 3)) * u, Offset(c.x + cos(at) * r, c.y + sin(at) * r), alpha(sin(f * PI.toFloat())))
            }
            // Swung time: long, short.
            Scene.JAZZ -> for (k in 0 until 4) {
                val f = (t * 0.32f + k / 2 * 0.5f + if (k % 2 == 1) 0.14f else 0f) % 1f
                line(PICTURE + 0.39f * f, if (k % 2 == 0) 0.024f else 0.009f, (1f - f) * (f / 0.1f).coerceAtMost(1f))
            }
            // Swell: the edge rolls like the sea.
            Scene.OCEAN -> for (k in 0 until 3) edge(120, 0f, 0.26f - k * 0.05f, filled = true) { a -> PICTURE + 0.10f + k * 0.10f + 0.026f * sin(a * (5 + k) + t * (1.6f - 0.4f * k)) + 0.014f * sin(a * 3 - t) }
            // Pixel steps, moving in jumps.
            Scene.ARCADE -> for (k in 0 until 4) {
                val on = ((t * 5f).toInt() + 4 - k) % 4
                val s = 0.046f * u
                around(28 + k * 5, 0f, PICTURE + 0.07f + k * 0.095f) { _, o ->
                    d.drawRect(ink, Offset(o.x - s / 2, o.y - s / 2), Size(s, s), alpha(if (on == 0) 1f else if (on == 1) 0.45f else 0.14f))
                }
            }
            // Bands that thin out as they travel.
            Scene.SYNTH -> waves(5, 0.28f) { _, r, a -> line(r, 0.052f * (1f - (r - PICTURE) / 0.42f) + 0.004f, a) }
            // Slow breathing with a soft, leafy edge.
            Scene.FOREST -> for (k in 0 until 3) edge(140, 0.012f, 0.9f - k * 0.25f) { a -> PICTURE + 0.06f + k * 0.11f + 0.035f * sin(t * 1.1f - k * 0.7f) + 0.026f * abs(sin(a * 4f + k * 0.4f)) }
            // Six-sided frost spreading outward.
            Scene.WINTER -> waves(3, 0.26f) { _, r, a -> edge(120, 0.012f, a) { x -> r + 0.030f * cos(x * 6f) }; around(6, 0f, r + 0.030f) { _, o -> d.drawCircle(ink, 0.016f * u, o, alpha(a)) } }
            // Push and pull: one goes out while the other comes in.
            Scene.CASSETTE -> {
                val s = 0.5f + 0.5f * sin(t * 2.4f)
                line(PICTURE + 0.06f + 0.30f * s, 0.030f, 0.9f - 0.4f * s)
                line(PICTURE + 0.36f - 0.30f * s, 0.012f, 0.5f + 0.4f * s)
            }
            // A jagged shock on every hit.
            Scene.ROCK -> waves(2, 0.8f) { k, r, a ->
                var i = 0
                edge(64, 0.020f, a) { r + (if (i++ % 2 == 0) 0.032f else -0.022f) * (0.5f + 0.5f * abs(sin(i * 2.3f + k))) }
            }
            // A fine spray, dense at the edge of the picture.
            Scene.GRAFFITI -> for (k in 0 until 190) {
                val spread = ((k * 0.7549f) % 1f).let { it * it }
                val at = k * 3.5803f
                val r = (PICTURE + 0.03f + spread * (0.24f + 0.12f * (0.5f + 0.5f * sin(t * 3f)))) * u
                d.drawCircle(ink, (0.007f + 0.004f * (k % 4)) * u, Offset(c.x + cos(at) * r, c.y + sin(at) * r), alpha(1f - 0.75f * spread))
            }
            // Bouncy scalloped clouds.
            Scene.KAWAII -> for (k in 0 until 2) edge(168, 0f, 0.36f - k * 0.16f, filled = true) { a -> PICTURE + 0.07f + k * 0.14f + 0.03f * abs(sin(t * 3.2f - k * 0.6f)) + 0.05f * abs(sin(a * 6f)) }
            // Short rope stitches opening like a lasso.
            Scene.WESTERN -> waves(2, 0.30f) { _, r, a ->
                around(30, 0f, r) { i, o ->
                    val at = i * TAU / 30 + 1.05f
                    val v = Offset(cos(at), sin(at)) * (0.030f * u)
                    d.drawLine(ink, o - v, o + v, 0.020f * u, StrokeCap.Round, alpha = alpha(a))
                }
            }
            // Five fine strings, each trembling a little.
            Scene.CLASSICAL -> for (k in 0 until 5) edge(180, 0.007f, 0.95f - k * 0.13f) { a -> PICTURE + 0.06f + k * 0.07f + 0.014f * sin(a * 8f + k) * sin(t * 5f - k * 0.9f) }
            // Two scalloped rings swelling in turn, over a soft fill.
            Scene.WALLPAPER -> for (k in 0 until 3) edge(168, if (k == 1) 0.022f else 0.014f, if (k == 0) 0.20f else 1.1f - k * 0.3f, filled = k == 0) { a ->
                PICTURE + 0.10f + maxOf(0, k - 1) * 0.13f + 0.035f * sin(t * 3f - k * 0.9f) + 0.026f * cos(a * 12f + (if (k == 2) -1f else 1f) * t * 0.9f)
            }
            // Soft four-lobed rings, turning slowly like a clover in the wind.
            Scene.CLOVER -> for (k in 0 until 3) edge(160, 0.010f, 0.95f - k * 0.27f) { a -> PICTURE + 0.05f + k * 0.10f + 0.045f * abs(sin(a * 2f + t * 0.35f)) + 0.018f * sin(t * 1.6f - k * 0.8f) }
        }
    }

    private companion object { const val TAU = (2 * PI).toFloat() }
}

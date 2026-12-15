package com.centimusic.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import com.centimusic.player.ui.pulse.rememberIsVisible
import com.centimusic.player.ui.pulse.rememberMotionEnabled
import com.centimusic.player.ui.theme.NmTheme
import kotlin.math.pow

/** Clock for the hero's emitted rings: one unit = one ring travelling from the disc to the edge. */
@Stable
class EmissionClock {
    var phase by mutableFloatStateOf(0f)
        internal set
}

/**
 * Advances only while Home is visible and system animations are on. Rings drift out slowly when
 * idle and faster while music plays.
 */
@Composable
fun rememberEmissionClock(playing: Boolean): EmissionClock {
    val clock = remember { EmissionClock() }
    val visible = rememberIsVisible()
    val motion = rememberMotionEnabled()
    val speed by rememberUpdatedState(if (playing) PLAYING_RINGS_PER_SEC else IDLE_RINGS_PER_SEC)
    LaunchedEffect(visible, motion) {
        if (!visible || !motion) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                clock.phase += ((now - last) / 1_000_000_000f).coerceAtMost(0.1f) * speed
                last = now
            }
        }
    }
    return clock
}

private const val IDLE_RINGS_PER_SEC = 0.10f
private const val PLAYING_RINGS_PER_SEC = 0.26f
private const val WAVES = 6

/**
 * The home screen's HUD reactor, partially off the right edge: a metal core with a red glow, coils,
 * counter-rotating tick and segment rings, a scanning sweep and red signal waves leaving it.
 * Everything turns with [clock] (slow when idle, faster while music plays) and [level] (0..1, read
 * during draw) brightens the glow. Original artwork in the CentiSuite style.
 */
@Composable
fun HeroOrb(
    modifier: Modifier = Modifier,
    clock: EmissionClock? = null,
    level: () -> Float = { 0f },
) {
    val colors = NmTheme.colors
    val grain = Grain.brush()
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        // Set to the right so the greeting on the left stays readable.
        val center = Offset(w * 0.94f, h * 0.40f)
        val radius = minOf(w * 0.56f, h * 0.58f)
        val red = colors.accent
        val line = colors.textPrimary
        val dark = colors.isDark
        val phase = clock?.phase ?: 0f
        val loud = level().coerceIn(0f, 1f)
        val spin = phase * 60f // degrees: ~6°/s idle, ~16°/s playing

        // Signal waves: thin red rings leaving the reactor, brighter when the music is loud.
        for (i in 0 until WAVES) {
            val t = ((phase + i.toFloat() / WAVES) % 1f + 1f) % 1f
            val fade = (1f - t).pow(1.6f)
            drawCircle(
                if (i % 2 == 0) red else line,
                radius = radius * (1.04f + 0.9f * t),
                center = center,
                alpha = fade * ((if (dark) 0.12f else 0.14f) + 0.3f * loud),
                style = Stroke(width = (0.8f + 1.4f * (1f - t)) * density * 0.8f),
            )
        }

        // Red bloom behind everything.
        drawCircle(
            Brush.radialGradient(listOf(red.copy(alpha = 0.22f + 0.25f * loud), Color.Transparent), center = center, radius = radius * 1.25f),
            radius = radius * 1.25f,
            center = center,
        )

        // Armoured housing: a dark metal disc with a lit edge.
        val r = radius * (1f + 0.01f * loud)
        val (lit, shade) = if (dark) Color(0xFF2C2C2C) to Color(0xFF0A0A0A) else Color(0xFFFFFFFF) to Color(0xFFD2D2CD)
        drawCircle(
            Brush.radialGradient(listOf(lit, shade), center = Offset(center.x - r * 0.45f, center.y - r * 0.35f), radius = r * 1.5f),
            radius = r,
            center = center,
        )
        drawCircle(grain, radius = r, center = center, alpha = if (dark) 0.3f else 0.2f)
        drawCircle(red, radius = r, center = center, alpha = 0.55f, style = Stroke(width = 1.4f * density))

        // Outer bracket arcs, turning clockwise.
        rotate(spin, center) {
            for (k in 0 until 3) {
                drawArc(
                    red, startAngle = k * 120f + 8f, sweepAngle = 84f, useCenter = false,
                    topLeft = Offset(center.x - r * 0.93f, center.y - r * 0.93f), size = Size(r * 1.86f, r * 1.86f),
                    alpha = 0.85f, style = Stroke(width = 3f * density, cap = StrokeCap.Round),
                )
            }
        }

        // Tick ring, turning the other way: 72 ticks, every sixth one long.
        rotate(-spin * 0.6f, center) {
            for (k in 0 until 72) {
                val a = Math.toRadians(k * 5.0).toFloat()
                val long = k % 6 == 0
                val r1 = r * (if (long) 0.76f else 0.79f)
                val r2 = r * 0.83f
                drawLine(
                    if (long) red else line,
                    Offset(center.x + r1 * cos(a), center.y + r1 * sin(a)),
                    Offset(center.x + r2 * cos(a), center.y + r2 * sin(a)),
                    strokeWidth = (if (long) 1.6f else 1f) * density,
                    alpha = if (long) 0.9f else 0.35f,
                )
            }
        }

        // Scanning sweep: a red wedge fading behind its leading edge.
        rotate(spin * 2.2f, center) {
            drawArc(
                Brush.sweepGradient(
                    0f to Color.Transparent, 0.12f to red.copy(alpha = 0.28f + 0.2f * loud), 0.125f to Color.Transparent,
                    center = center,
                ),
                startAngle = 0f, sweepAngle = 45f, useCenter = true,
                topLeft = Offset(center.x - r * 0.74f, center.y - r * 0.74f), size = Size(r * 1.48f, r * 1.48f),
            )
        }

        // Dashed segment ring.
        rotate(spin * 1.4f, center) {
            for (k in 0 until 24) {
                drawArc(
                    line, startAngle = k * 15f, sweepAngle = 9f, useCenter = false,
                    topLeft = Offset(center.x - r * 0.64f, center.y - r * 0.64f), size = Size(r * 1.28f, r * 1.28f),
                    alpha = 0.28f, style = Stroke(width = 2f * density),
                )
            }
        }

        // Reactor coils: ten lit blocks around the core.
        rotate(-spin * 0.35f, center) {
            for (k in 0 until 10) {
                drawArc(
                    red, startAngle = k * 36f + 4f, sweepAngle = 28f, useCenter = false,
                    topLeft = Offset(center.x - r * 0.45f, center.y - r * 0.45f), size = Size(r * 0.9f, r * 0.9f),
                    alpha = 0.55f + 0.4f * loud, style = Stroke(width = r * 0.075f),
                )
            }
        }
        drawCircle(line, radius = r * 0.36f, center = center, alpha = 0.18f, style = Stroke(width = 1f * density))

        // The core: white-hot centre fading to red, breathing with the music.
        val core = r * (0.22f + 0.025f * loud)
        drawCircle(
            Brush.radialGradient(
                listOf(Color.White, red.copy(alpha = 0.95f), red.copy(alpha = 0f)),
                center = center, radius = core * 1.9f,
            ),
            radius = core * 1.9f,
            center = center,
            alpha = 0.75f + 0.25f * loud,
        )
        drawCircle(Color.White, radius = core * 0.38f, center = center, alpha = 0.9f)

        // A soft shade from the left edge, behind the greeting.
        drawRect(
            Brush.horizontalGradient(
                0f to colors.background.copy(alpha = 0.85f),
                0.45f to colors.background.copy(alpha = 0.35f),
                0.7f to Color.Transparent,
            ),
        )
    }
}

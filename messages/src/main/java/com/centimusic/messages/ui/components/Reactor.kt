package com.centimusic.messages.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Scene
import kotlin.math.cos
import kotlin.math.sin

/** A looping 0→1 value, or [still] when animations are off (screenshot tests). */
@Composable
fun loop(millis: Int, still: Float = 0f, reverse: Boolean = false): State<Float> {
    if (!LocalMotion.current) return remember { mutableFloatStateOf(still) }
    return rememberInfiniteTransition(label = "loop").animateFloat(
        0f, 1f,
        infiniteRepeatable(
            tween(millis, easing = if (reverse) FastOutSlowInEasing else LinearEasing),
            if (reverse) RepeatMode.Reverse else RepeatMode.Restart,
        ),
        label = "loop",
    )
}

/**
 * The app's emblem and loading indicator: a ring of segments around a glowing core with a triangle,
 * like a small power cell. [charge] (0–1) lights the segments one by one; when [spinning] the outer
 * ring turns and the core breathes.
 */
@Composable
fun Reactor(
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    charge: Float = 1f,
    spinning: Boolean = true,
    color: Color = NmTheme.colors.accent,
) {
    val c = NmTheme.colors
    val turn by loop(6_000)
    val breath by loop(1_400, still = 1f, reverse = true)
    val spin = if (spinning) turn * 360f else 0f
    val pulse = if (spinning) 0.55f + 0.45f * breath else 1f

    val scene = c.scene
    Canvas(modifier.size(size)) {
        // CentiMusic's Dark, Light and Reggae themes get their own emblem instead of the power cell.
        when (scene) {
            Scene.EMO -> { emoEmblem(color, charge, pulse, spin); return@Canvas }
            Scene.ZEN -> { zenEmblem(color, charge, pulse, spin); return@Canvas }
            Scene.REGGAE -> { reggaeEmblem(charge, pulse, spin); return@Canvas }
            Scene.NOTHING -> { nothingEmblem(c.textPrimary, color, charge, pulse, spin); return@Canvas }
            Scene.NEON -> { neonEmblem(charge, pulse, spin); return@Canvas }
            Scene.CAFE -> { cafeEmblem(charge, pulse, spin); return@Canvas }
            Scene.GALAXY -> { galaxyEmblem(charge, pulse, spin); return@Canvas }
            Scene.JAZZ -> { jazzEmblem(charge, pulse, spin); return@Canvas }
            Scene.OCEAN -> { oceanEmblem(charge, pulse, spin); return@Canvas }
            Scene.ARCADE, Scene.SYNTH, Scene.FOREST, Scene.WINTER, Scene.CASSETTE, Scene.ROCK, Scene.GRAFFITI, Scene.KAWAII, Scene.WESTERN, Scene.CLASSICAL, Scene.CLOVER, Scene.WALLPAPER -> { moreEmblem(c, charge, pulse, spin); return@Canvas }
            Scene.SUITE -> Unit
        }
        val r = this.size.minDimension / 2
        val center = Offset(this.size.width / 2, this.size.height / 2)
        val w = r * 0.07f

        // Soft glow behind the core.
        drawCircle(
            Brush.radialGradient(listOf(color.copy(alpha = 0.35f * pulse * charge), Color.Transparent), center, r),
            r, center,
        )
        // Outer ring: 12 segments that light up with the charge, slowly turning.
        val segments = 12
        rotate(spin, center) {
            for (i in 0 until segments) {
                val lit = i < (charge * segments).toInt() || charge >= 1f
                drawArc(
                    color = if (lit) color else c.divider,
                    startAngle = i * 30f + 4f,
                    sweepAngle = 22f,
                    useCenter = false,
                    topLeft = Offset(center.x - r * 0.86f, center.y - r * 0.86f),
                    size = androidx.compose.ui.geometry.Size(r * 1.72f, r * 1.72f),
                    style = Stroke(w, cap = StrokeCap.Butt),
                )
            }
        }
        // Thin gold mechanical ring with notches.
        drawCircle(c.gold.copy(alpha = 0.55f), r * 0.66f, center, style = Stroke(r * 0.02f))
        for (i in 0 until 3) {
            val a = Math.toRadians((i * 120 - 90 - spin / 2).toDouble())
            val p = Offset(center.x + cos(a).toFloat() * r * 0.66f, center.y + sin(a).toFloat() * r * 0.66f)
            drawCircle(c.gold, r * 0.04f, p)
        }
        // Core: a triangle inside a bright ring.
        drawCircle(color.copy(alpha = pulse * charge), r * 0.44f, center, style = Stroke(w * 0.9f))
        val tri = Path().apply {
            for (i in 0 until 3) {
                val a = Math.toRadians((i * 120 + 90).toDouble())
                val x = center.x + cos(a).toFloat() * r * 0.3f
                val y = center.y + sin(a).toFloat() * r * 0.3f
                if (i == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        drawPath(tri, color.copy(alpha = (0.4f + 0.6f * pulse) * charge), style = Stroke(w * 0.8f))
        drawCircle(Color.White.copy(alpha = 0.85f * pulse * charge), r * 0.07f, center)
    }
}

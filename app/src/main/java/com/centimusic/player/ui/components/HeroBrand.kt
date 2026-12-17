package com.centimusic.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.ui.pulse.rememberIsVisible
import com.centimusic.player.ui.pulse.rememberMotionEnabled
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/** Seconds since the header appeared; it stands still when motion is off or it's off screen. */
@Composable
private fun rememberBrandTime(speed: Float): () -> Float {
    val t = remember { mutableFloatStateOf(0f) }
    val visible = rememberIsVisible()
    val motion = rememberMotionEnabled()
    val rate by rememberUpdatedState(speed)
    LaunchedEffect(visible, motion) {
        if (!visible || !motion) return@LaunchedEffect
        var last = withFrameNanos { it }
        while (true) {
            withFrameNanos { now ->
                t.floatValue += ((now - last) / 1_000_000_000f).coerceAtMost(0.1f) * rate
                last = now
            }
        }
    }
    return { t.floatValue }
}

/**
 * The home header's app name, larger, with a wave of light running through its letters: each
 * letter lifts a little and takes the [accent] as the wave passes. [brush] colours the lit letters
 * instead (Reggae's red, gold and green).
 */
@Composable
fun HeroBrand(
    text: String,
    base: Color,
    accent: Color,
    style: TextStyle,
    modifier: Modifier = Modifier,
    fontSize: Float = 26f,
    accents: List<Color>? = null,
) {
    val time = rememberBrandTime(1f)
    val styled = style.copy(fontSize = fontSize.sp, lineHeight = (fontSize * 1.15f).sp)
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        text.forEachIndexed { i, ch ->
            // A crest travels left to right every 2.6 s, then rests a moment.
            val glow = {
                val pos = (time() / 2.6f) % 1.4f * (text.length + 4) - 2f
                (1f - abs(i - pos) / 2.2f).coerceIn(0f, 1f)
            }
            val g = glow()
            val tint = accents?.get(i % accents.size) ?: accent
            Text(
                ch.toString(),
                style = styled,
                color = lerp(base, tint, g),
                modifier = Modifier.graphicsLayer {
                    val gg = glow()
                    translationY = -4.dp.toPx() * gg
                    scaleX = 1f + 0.08f * gg
                    scaleY = 1f + 0.08f * gg
                },
            )
        }
    }
}

/** How the robot is coloured in each theme. */
data class RobotColors(
    val body: Color,
    val panel: Color,
    val outline: Color,
    val eye: Color,
    val light: Color,
)

/**
 * A small dancing robot for the home header: it bobs, steps side to side, swings its arms and
 * blinks, and dances faster while music plays. Original design.
 */
@Composable
fun DancingRobot(colors: RobotColors, modifier: Modifier = Modifier, size: Dp = 44.dp) {
    val playing by LocalAppContainer.current.player.state.collectAsStateWithLifecycle()
    val time = rememberBrandTime(if (playing.isPlaying) 1.6f else 1f)
    Canvas(modifier.size(size)) { drawRobot(time(), colors) }
}

private fun DrawScope.drawRobot(t: Float, c: RobotColors) {
    val w = size.width
    val h = size.height
    val beat = t * 2f * PI.toFloat() * 1.1f // about one step a second
    val bounce = abs(sin(beat)) * h * 0.05f
    val sway = sin(beat) * w * 0.04f
    val tilt = sin(beat) * 8f
    val stroke = (w * 0.035f).coerceAtLeast(1f)
    val cx = w / 2f + sway

    // Shadow on the floor, smaller as it hops.
    drawOval(Color.Black.copy(alpha = 0.25f), topLeft = Offset(w * 0.28f, h * 0.93f), size = Size(w * 0.44f * (1f - bounce / h), h * 0.05f))

    // Legs: alternate steps.
    val hipY = h * 0.70f - bounce
    for (side in listOf(-1f, 1f)) {
        val lift = ((sin(beat + if (side < 0) 0f else PI.toFloat()) + 1f) / 2f) * h * 0.06f
        val hip = Offset(cx + side * w * 0.09f, hipY)
        val foot = Offset(cx + side * w * 0.12f, h * 0.92f - lift)
        drawLine(c.outline, hip, foot, stroke * 2.2f, StrokeCap.Round)
        drawRoundRect(c.body, topLeft = Offset(foot.x - w * 0.07f, foot.y - h * 0.02f), size = Size(w * 0.14f, h * 0.05f), cornerRadius = CornerRadius(w * 0.03f))
    }

    rotate(tilt * 0.4f, Offset(cx, hipY)) {
        // Arms: one up while the other swings down, like a disco point.
        val shoulderY = h * 0.47f - bounce
        for (side in listOf(-1f, 1f)) {
            val swing = sin(beat + if (side < 0) 0f else PI.toFloat())
            val shoulder = Offset(cx + side * w * 0.17f, shoulderY)
            val elbow = Offset(shoulder.x + side * w * 0.12f, shoulder.y + h * 0.04f - swing * h * 0.10f)
            val hand = Offset(elbow.x + side * w * 0.04f, elbow.y - h * 0.02f - swing * h * 0.12f)
            drawLine(c.outline, shoulder, elbow, stroke * 2f, StrokeCap.Round)
            drawLine(c.outline, elbow, hand, stroke * 2f, StrokeCap.Round)
            drawCircle(c.light, w * 0.035f, hand)
        }
        // Torso with a chest light that pulses on the beat.
        val torsoTop = h * 0.42f - bounce
        drawRoundRect(c.body, topLeft = Offset(cx - w * 0.17f, torsoTop), size = Size(w * 0.34f, h * 0.30f), cornerRadius = CornerRadius(w * 0.07f))
        drawRoundRect(c.outline, topLeft = Offset(cx - w * 0.17f, torsoTop), size = Size(w * 0.34f, h * 0.30f), cornerRadius = CornerRadius(w * 0.07f), style = Stroke(stroke))
        val chest = Offset(cx, torsoTop + h * 0.14f)
        val pulse = 0.5f + 0.5f * abs(sin(beat))
        drawCircle(Brush.radialGradient(listOf(c.light.copy(alpha = 0.6f * pulse), Color.Transparent), chest, w * 0.12f), w * 0.12f, chest)
        drawCircle(c.light, w * 0.045f, chest)

        // Head, tilting the other way, with antenna and blinking eyes.
        val headC = Offset(cx, h * 0.27f - bounce)
        rotate(-tilt, headC) {
            val hw = w * 0.40f
            val hh = h * 0.24f
            drawLine(c.outline, Offset(headC.x, headC.y - hh / 2f), Offset(headC.x, headC.y - hh / 2f - h * 0.08f), stroke, StrokeCap.Round)
            drawCircle(c.light, w * 0.04f * (0.8f + 0.4f * pulse), Offset(headC.x, headC.y - hh / 2f - h * 0.09f))
            drawRoundRect(c.body, topLeft = Offset(headC.x - hw / 2f, headC.y - hh / 2f), size = Size(hw, hh), cornerRadius = CornerRadius(w * 0.08f))
            drawRoundRect(c.outline, topLeft = Offset(headC.x - hw / 2f, headC.y - hh / 2f), size = Size(hw, hh), cornerRadius = CornerRadius(w * 0.08f), style = Stroke(stroke))
            // Visor.
            drawRoundRect(c.panel, topLeft = Offset(headC.x - hw * 0.38f, headC.y - hh * 0.26f), size = Size(hw * 0.76f, hh * 0.52f), cornerRadius = CornerRadius(w * 0.05f))
            // Eyes blink every few seconds.
            val blink = if ((t % 3.2f) < 0.12f) 0.15f else 1f
            for (side in listOf(-1f, 1f)) {
                val e = Offset(headC.x + side * hw * 0.18f, headC.y)
                drawRoundRect(c.eye, topLeft = Offset(e.x - w * 0.035f, e.y - h * 0.035f * blink), size = Size(w * 0.07f, h * 0.07f * blink), cornerRadius = CornerRadius(w * 0.03f))
            }
        }
    }
}

package com.centimusic.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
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

/** The home header: an animated mascot in place of the app icon, then the title. */
@Composable
fun HeroTitle(mascot: @Composable () -> Unit, title: @Composable () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        // The mascots leave a little air inside their box; shift it so its drawing starts on the
        // screen gutter, in line with the greeting below.
        Box(Modifier.offset(x = (-6).dp)) { mascot() }
        Spacer(Modifier.width(2.dp))
        title()
    }
}

/** A canvas mascot driven by the header clock; it moves faster while music plays. */
@Composable
fun Mascot(modifier: Modifier = Modifier, size: Dp = 48.dp, reactive: Boolean = true, draw: DrawScope.(t: Float) -> Unit) {
    MascotMood(modifier.size(size), reactive) { t -> draw(t) }
}

/**
 * Mascot moods: while music plays the mascot dances, bouncing on the real beat; when it's paused
 * it slows, nods off and lets little Z's drift up. [reactive] = false (splash, About) keeps the
 * plain always-dancing mascot.
 */
@Composable
private fun MascotMood(modifier: Modifier, reactive: Boolean, draw: DrawScope.(t: Float) -> Unit) {
    val playback by LocalAppContainer.current.player.state.collectAsStateWithLifecycle()
    val playing = playback.isPlaying
    val asleep = reactive && !playing
    val time = rememberBrandTime(if (playing) 1.6f else if (asleep) 0.35f else 1f)
    val sleep by androidx.compose.animation.core.animateFloatAsState(
        if (asleep) 1f else 0f,
        androidx.compose.animation.core.tween(900),
        label = "mascotSleep",
    )
    // The beat comes from the same audio measurement as the visualizer (only runs while playing).
    val pulse = com.centimusic.player.ui.pulse.rememberArtworkPulse(reactive && playing, playback.current?.id)
    val zColor = com.centimusic.player.ui.theme.NmTheme.colors.accent
    Box(modifier) {
        Canvas(
            Modifier
                .matchParentSize()
                .graphicsLayer { alpha = 1f - 0.3f * sleep },
        ) {
            val beat = if (reactive) pulse.level else 0f
            val w = size.width
            val h = size.height
            val lift = beat * h * 0.09f
            val s = 1f + 0.07f * beat
            val pivot = Offset(w / 2f, h)
            translate(top = -lift + sleep * h * 0.05f) {
                rotate(-9f * sleep, pivot) {
                    scale(s, s, pivot) { draw(time()) }
                }
            }
        }
        if (sleep > 0.01f) {
            Canvas(Modifier.matchParentSize()) { drawSleepyZs(time(), sleep, zColor) }
        }
    }
}

/** Three little Z's drifting up and fading from the mascot's top-right. */
private fun DrawScope.drawSleepyZs(t: Float, sleep: Float, color: Color) {
    val w = size.width
    val h = size.height
    for (k in 0 until 3) {
        val phase = ((t * 0.9f + k / 3f) % 1f)
        val zs = w * (0.09f + 0.07f * phase)
        val x = w * (0.66f + 0.18f * phase)
        val y = h * (0.34f - 0.34f * phase)
        val a = sleep * sin(PI.toFloat() * phase)
        if (a <= 0.02f) continue
        val sw = (w * 0.03f).coerceAtLeast(1f)
        val path = Path().apply {
            moveTo(x, y)
            lineTo(x + zs, y)
            lineTo(x, y + zs)
            lineTo(x + zs, y + zs)
        }
        drawPath(path, color, alpha = a, style = Stroke(sw, cap = StrokeCap.Round, join = androidx.compose.ui.graphics.StrokeJoin.Round))
    }
}

/** Dark (Emo): a crow hovering on beating wings, its red eye glinting, a petal falling past. */
fun DrawScope.emoCrowMascot(t: Float, red: Color) {
    val w = size.width
    val h = size.height
    val flap = sin(t * 2f * PI.toFloat() * 1.6f)
    val bob = sin(t * 2f * PI.toFloat() * 0.8f) * h * 0.06f
    val c = Offset(w / 2f, h * 0.5f + bob)
    val ink = Color(0xFF050505)
    // Soft red glow behind it.
    drawCircle(Brush.radialGradient(listOf(red.copy(alpha = 0.28f), Color.Transparent), c, w * 0.5f), w * 0.5f, c)
    // Wings: tips swing up and down.
    for (side in listOf(-1f, 1f)) {
        val tip = Offset(c.x + side * w * 0.46f, c.y - h * 0.26f * flap)
        val mid = Offset(c.x + side * w * 0.22f, c.y - h * 0.18f * flap - h * 0.06f)
        val wing = Path().apply {
            moveTo(c.x + side * w * 0.04f, c.y - h * 0.04f)
            quadraticTo(mid.x, mid.y, tip.x, tip.y)
            quadraticTo(c.x + side * w * 0.26f, c.y + h * 0.02f - h * 0.08f * flap, c.x + side * w * 0.05f, c.y + h * 0.08f)
            close()
        }
        drawPath(wing, ink)
        // Feather tips.
        for (k in 0 until 3) {
            val f = Offset(tip.x - side * w * 0.05f * k, tip.y + h * 0.04f * k + h * 0.02f)
            drawLine(ink, f, Offset(f.x + side * w * 0.04f, f.y + h * 0.06f), w * 0.03f, StrokeCap.Round)
        }
    }
    // Body, head, beak, tail.
    drawOval(ink, topLeft = Offset(c.x - w * 0.09f, c.y - h * 0.1f), size = Size(w * 0.18f, h * 0.28f))
    val head = Offset(c.x, c.y - h * 0.14f)
    drawCircle(ink, w * 0.09f, head)
    val beak = Path().apply {
        moveTo(head.x + w * 0.06f, head.y - h * 0.02f)
        lineTo(head.x + w * 0.2f, head.y + h * 0.01f)
        lineTo(head.x + w * 0.06f, head.y + h * 0.04f)
        close()
    }
    drawPath(beak, Color(0xFF2A2A2A))
    drawCircle(red, w * 0.025f, Offset(head.x + w * 0.03f, head.y - h * 0.01f))
    val tail = Path().apply {
        moveTo(c.x - w * 0.05f, c.y + h * 0.15f)
        lineTo(c.x, c.y + h * 0.32f)
        lineTo(c.x + w * 0.05f, c.y + h * 0.15f)
        close()
    }
    drawPath(tail, ink)
    // A petal drifting down beside it.
    val py = (t * 0.35f % 1f) * h
    rotate(t * 120f, Offset(w * 0.86f, py)) {
        drawOval(red, topLeft = Offset(w * 0.86f - w * 0.05f, py - h * 0.02f), size = Size(w * 0.1f, h * 0.045f), alpha = 0.8f)
    }
}

/** Light (Zen): a round daruma doll rocking side to side, a cherry petal circling it. */
fun DrawScope.zenDarumaMascot(t: Float, red: Color, ink: Color) {
    val w = size.width
    val h = size.height
    val rock = sin(t * 2f * PI.toFloat() * 0.9f) * 14f
    val base = Offset(w / 2f, h * 0.92f)
    drawOval(Color.Black.copy(alpha = 0.10f), topLeft = Offset(w * 0.28f, h * 0.9f), size = Size(w * 0.44f, h * 0.06f))
    rotate(rock, base) {
        val c = Offset(w / 2f, h * 0.56f)
        val r = w * 0.34f
        // Body: red, a little egg-shaped.
        drawOval(red, topLeft = Offset(c.x - r, c.y - r * 1.05f), size = Size(r * 2f, r * 2.1f))
        drawOval(Color.White.copy(alpha = 0.18f), topLeft = Offset(c.x - r * 0.75f, c.y - r * 0.9f), size = Size(r * 0.5f, r * 0.8f))
        // Face.
        val f = Offset(c.x, c.y - r * 0.2f)
        drawOval(Color(0xFFFFF8F0), topLeft = Offset(f.x - r * 0.55f, f.y - r * 0.45f), size = Size(r * 1.1f, r * 0.9f))
        // Brows and eyes; it blinks now and then.
        val blink = if ((t % 3.4f) < 0.14f) 0.2f else 1f
        for (side in listOf(-1f, 1f)) {
            // Happy arched brows.
            drawArc(ink, 200f, 140f, false, Offset(f.x + side * r * 0.26f - r * 0.16f, f.y - r * 0.36f), Size(r * 0.32f, r * 0.2f), style = Stroke(r * 0.07f, cap = StrokeCap.Round))
            drawOval(ink, topLeft = Offset(f.x + side * r * 0.26f - r * 0.09f, f.y - r * 0.08f * blink), size = Size(r * 0.18f, r * 0.18f * blink))
        }
        // Moustache and a small smile.
        drawArc(ink, 20f, 140f, false, Offset(f.x - r * 0.22f, f.y + r * 0.0f), Size(r * 0.44f, r * 0.3f), style = Stroke(r * 0.06f, cap = StrokeCap.Round))
        // Rosy cheeks.
        for (side in listOf(-1f, 1f)) drawCircle(Color(0xFFF4A7B0), r * 0.08f, Offset(f.x + side * r * 0.38f, f.y + r * 0.12f), alpha = 0.8f)
        // Gold mark on the belly.
        drawCircle(Color(0xFFE2B04A), r * 0.12f, Offset(c.x, c.y + r * 0.6f))
    }
    // A petal circling.
    val a = t * 2f * PI.toFloat() * 0.4f
    val p = Offset(w / 2f + kotlin.math.cos(a) * w * 0.44f, h * 0.5f + sin(a) * h * 0.18f)
    rotate(t * 90f, p) {
        drawOval(Color(0xFFF4A7B0), topLeft = Offset(p.x - w * 0.05f, p.y - h * 0.025f), size = Size(w * 0.1f, h * 0.05f))
    }
}

/** Reggae: two bongo drums, sticks hitting in turn, notes in red, gold and green rising. */
fun DrawScope.reggaeDrumMascot(t: Float, tri: List<Color>) {
    val w = size.width
    val h = size.height
    val beat = t * 2f * PI.toFloat() * 1.4f
    val dark = Color(0xFF16261A)
    val skin = Color(0xFFF3E3C3)
    val drums = listOf(Triple(w * 0.32f, w * 0.17f, h * 0.36f), Triple(w * 0.68f, w * 0.15f, h * 0.30f))
    for ((i, d) in drums.withIndex()) {
        val (cx, r, dh) = d
        val top = h * 0.98f - dh
        val hit = ((sin(beat + i * PI.toFloat()) + 1f) / 2f)
        // Shell with tricolor bands.
        drawRoundRect(dark, topLeft = Offset(cx - r, top), size = Size(r * 2f, dh), cornerRadius = CornerRadius(r * 0.3f))
        for ((k, col) in tri.withIndex()) {
            drawRect(col, topLeft = Offset(cx - r, top + dh * (0.3f + 0.16f * k)), size = Size(r * 2f, dh * 0.1f))
        }
        // Drum head flexes on the hit.
        drawOval(skin, topLeft = Offset(cx - r, top - h * 0.04f + h * 0.01f * (1f - hit)), size = Size(r * 2f, h * 0.08f))
        // Stick: lifts and drops.
        val tip = Offset(cx + r * 0.2f, top - h * 0.02f - h * 0.2f * hit)
        drawLine(Color(0xFFB98A4E), Offset(cx + r * 1.1f, tip.y - h * 0.18f), tip, w * 0.035f, StrokeCap.Round)
        drawCircle(Color(0xFFB98A4E), w * 0.03f, tip)
    }
    // Notes rising from the drums.
    for (k in 0 until 3) {
        val life = ((t * 0.6f + k / 3f) % 1f)
        val x = w * (0.2f + 0.3f * k) + sin(life * 6f + k) * w * 0.05f
        val y = h * 0.55f - life * h * 0.55f
        val col = tri[k % tri.size]
        val a = (1f - life).coerceIn(0f, 1f)
        drawOval(col, topLeft = Offset(x - w * 0.045f, y - h * 0.03f), size = Size(w * 0.09f, h * 0.06f), alpha = a)
        drawLine(col, Offset(x + w * 0.04f, y), Offset(x + w * 0.04f, y - h * 0.14f), w * 0.022f, alpha = a)
        drawLine(col, Offset(x + w * 0.04f, y - h * 0.14f), Offset(x + w * 0.1f, y - h * 0.1f), w * 0.022f, alpha = a)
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
fun DancingRobot(colors: RobotColors, modifier: Modifier = Modifier, size: Dp = 48.dp, reactive: Boolean = true) {
    MascotMood(modifier.size(size), reactive) { t -> drawRobot(t, colors) }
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

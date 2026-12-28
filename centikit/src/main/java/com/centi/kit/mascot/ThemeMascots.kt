package com.centi.kit.mascot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centi.kit.components.cloverMascot
import com.centi.kit.components.wallpaperMascot
import com.centi.kit.look.ThemeMode
import com.centi.kit.theme.WallpaperColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * CentiMusic's theme mascots, for the other Centi apps (CentiKeys' theme picker). The drawings are
 * the same as CentiMusic's own; CentiMusic keeps its copies, which also react to the music.
 */

/** Draws [theme]'s mascot, filling the canvas; [t] is time in seconds. */
fun DrawScope.themeMascot(theme: ThemeMode, t: Float) {
    when (theme) {
        ThemeMode.EMO -> emoCrowMascot(t, Color(0xFFFF1744))
        ThemeMode.ZEN -> zenDarumaMascot(t, Color(0xFFE85B68), Color(0xFF171717))
        ThemeMode.IRON_MAN -> drawRobot(t, RobotColors(body = Color(0xFF2A2A2E), panel = Color.Black, outline = Color(0xFF999999), eye = Color(0xFFFF1725), light = Color(0xFFFF1725)))
        ThemeMode.REGGAE -> reggaeDrumMascot(t, listOf(Color(0xFFFF3030), Color(0xFFFFD600), Color(0xFF00C853)))
        ThemeMode.NOTHING_DARK, ThemeMode.SYSTEM -> nothingMascot(t, Color.White, Color(0xFFE8222F), Color(0xFF111111))
        ThemeMode.NOTHING_LIGHT -> nothingMascot(t, Color(0xFF0D0D0D), Color(0xFFD71921), Color.White)
        ThemeMode.NEON -> neonCassetteMascot(t)
        ThemeMode.CAFE -> cafeMugMascot(t)
        ThemeMode.GALAXY -> galaxyAstronautMascot(t)
        ThemeMode.JAZZ -> jazzCatMascot(t)
        ThemeMode.OCEAN -> oceanWhaleMascot(t)
        ThemeMode.ARCADE -> arcadeSlimeMascot(t)
        ThemeMode.SYNTH -> synthPalmMascot(t)
        ThemeMode.FOREST -> {
            val bob = kotlin.math.abs(sin(t * TAU_F * 0.8f))
            forestMushroom(Offset(size.width * 0.5f, size.height * 0.92f - bob * size.height * 0.06f), size.width * 0.34f, face = true, squash = 0.92f + 0.08f * bob)
            drawCircle(Fo.Glow, size.width * 0.04f, Offset(size.width * (0.15f + 0.05f * sin(t * 3f)), size.height * 0.2f), alpha = 0.5f + 0.5f * sin(t * 5f))
        }
        ThemeMode.WINTER -> winterPenguinMascot(t)
        ThemeMode.CASSETTE -> cassetteHeadphonesMascot(t)
        ThemeMode.ROCK -> rockSkullMascot(t)
        ThemeMode.GRAFFITI -> graffitiCanMascot(t)
        ThemeMode.KAWAII -> {
            val bob = kotlin.math.abs(sin(t * TAU_F * 0.8f))
            val blink = ((t * 0.5f) % 1f) > 0.92f
            kawaiiCloud(Offset(size.width * 0.5f, size.height * (0.8f - 0.06f * bob)), size.width * 0.9f, face = true, blink = blink)
            twinkle(Offset(size.width * 0.86f, size.height * 0.18f), size.width * 0.08f * (0.7f + 0.3f * bob), Kw.Lemon)
        }
        ThemeMode.WESTERN -> westernCactusMascot(t)
        ThemeMode.CLASSICAL -> classicalOwlMascot(t)
        ThemeMode.CLOVER -> cloverMascot(t)
        ThemeMode.WALLPAPER -> wallpaperMascot(t, WallpaperColors.palette)
    }
}

/** [theme]'s mascot, dancing; [animate] = false holds a still pose (screenshots, reduced motion). */
@Composable
fun ThemeMascot(theme: ThemeMode, modifier: Modifier = Modifier, size: Dp = 48.dp, animate: Boolean = true) {
    val time = remember { mutableFloatStateOf(0.6f) }
    if (animate) {
        LaunchedEffect(Unit) {
            var last = withFrameNanos { it }
            while (true) {
                withFrameNanos { now ->
                    time.floatValue += ((now - last) / 1_000_000_000f).coerceAtMost(0.1f)
                    last = now
                }
            }
        }
    }
    Canvas(modifier.size(size)) { themeMascot(theme, time.floatValue) }
}

/** How the robot is coloured in each theme. */
private data class RobotColors(
    val body: Color,
    val panel: Color,
    val outline: Color,
    val eye: Color,
    val light: Color,
)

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

/** Dark (Emo): a crow hovering on beating wings, its red eye glinting, a petal falling past. */
private fun DrawScope.emoCrowMascot(t: Float, red: Color) {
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
private fun DrawScope.zenDarumaMascot(t: Float, red: Color, ink: Color) {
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
private fun DrawScope.reggaeDrumMascot(t: Float, tri: List<Color>) {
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

/**
 * Nothing mascot, "Pip": a round little head in headphones, drawn in clean ink lines. Its pill
 * eyes glance about and blink, its feet tap and a red light blinks on the right earcup.
 */
private fun DrawScope.nothingMascot(t: Float, ink: Color, red: Color, face: Color) {
    val w = size.width
    val h = size.height
    val tau = 2f * PI.toFloat()
    val sway = sin(t * tau * 0.7f) * 5f
    val bob = abs(sin(t * tau * 0.7f)) * h * 0.04f
    val line = (w * 0.04f).coerceAtLeast(1f)
    rotate(sway, Offset(w / 2f, h * 0.92f)) {
        val c = Offset(w / 2f, h * 0.5f - bob)
        val r = w * 0.3f
        // Feet, tapping in turn.
        for (side in listOf(-1f, 1f)) {
            val lift = ((sin(t * tau * 1.4f + if (side < 0) 0f else PI.toFloat()) + 1f) / 2f) * h * 0.04f
            val x = c.x + side * r * 0.42f
            drawLine(ink, Offset(x, c.y + r * 0.95f), Offset(x + side * w * 0.03f, h * 0.93f - lift), line, StrokeCap.Round)
        }
        // Head.
        drawCircle(face, r, c)
        drawCircle(ink, r, c, style = Stroke(line))
        // Headphone band and earcups.
        drawArc(ink, 200f, 140f, false, Offset(c.x - r * 1.18f, c.y - r * 1.18f), Size(r * 2.36f, r * 2.36f), style = Stroke(line, cap = StrokeCap.Round))
        for (side in listOf(-1f, 1f)) {
            val cup = Size(w * 0.11f, h * 0.2f)
            drawRoundRect(ink, Offset(c.x + side * r * 1.05f - cup.width / 2f, c.y - cup.height * 0.55f), cup, CornerRadius(cup.width / 2f))
        }
        val blink = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * 5f))
        drawCircle(red, w * 0.03f, Offset(c.x + r * 1.05f, c.y - h * 0.15f), alpha = blink)
        // Eyes: two upright pills that glance and blink.
        val look = when ((t / 1.6f).toInt() % 4) { 1 -> -1f; 3 -> 1f; else -> 0f } * r * 0.12f
        val closed = (t % 3.3f) < 0.14f
        val eh = if (closed) line else r * 0.36f
        for (side in listOf(-1f, 1f)) {
            val ex = c.x + side * r * 0.32f + look
            drawLine(ink, Offset(ex, c.y - eh / 2f), Offset(ex, c.y + eh / 2f), strokeWidth = line * 1.7f, cap = StrokeCap.Round)
        }
        // A small smile.
        drawArc(ink, 20f, 140f, false, Offset(c.x - r * 0.22f + look * 0.5f, c.y + r * 0.18f), Size(r * 0.44f, r * 0.3f), style = Stroke(line * 0.9f, cap = StrokeCap.Round))
    }
}

/**
 * Neon mascot: a cassette tape outlined in glowing magenta, its reels spinning, bouncing to the
 * beat while cyan sparks fly off it.
 */
private fun DrawScope.neonCassetteMascot(t: Float) {
    val w = size.width
    val h = size.height
    val bounce = abs(sin(t * 2f * PI.toFloat() * 0.9f)) * h * 0.07f
    val tilt = sin(t * 2f * PI.toFloat() * 0.45f) * 8f
    rotate(tilt, Offset(w / 2f, h * 0.6f)) {
        val bw = w * 0.86f
        val bh = h * 0.56f
        val left = (w - bw) / 2f
        val top = h * 0.3f - bounce
        val px = density
        // Body.
        drawRoundRect(Nn.Card, Offset(left, top), Size(bw, bh), CornerRadius(bw * 0.09f))
        val body = Path().apply {
            addRoundRect(androidx.compose.ui.geometry.RoundRect(left, top, left + bw, top + bh, CornerRadius(bw * 0.09f)))
        }
        neonPath(Nn.Magenta, body, 1.6f * px)
        // Label strip.
        drawRoundRect(Brush.horizontalGradient(listOf(Nn.Magenta, Nn.Violet, Nn.Cyan)), Offset(left + bw * 0.1f, top + bh * 0.1f), Size(bw * 0.8f, bh * 0.16f), CornerRadius(bh * 0.05f), alpha = 0.9f)
        // Window with two spinning reels.
        val win = Offset(left + bw * 0.2f, top + bh * 0.36f)
        drawRoundRect(Color(0xFF05020B), win, Size(bw * 0.6f, bh * 0.34f), CornerRadius(bh * 0.17f))
        val r = bh * 0.13f
        for (k in 0 until 2) {
            val c = Offset(left + bw * (0.33f + 0.34f * k), top + bh * 0.53f)
            drawCircle(Nn.Cyan, r, c, style = Stroke(1.4f * px))
            drawCircle(Nn.Cyan, r * 1.6f, c, alpha = 0.18f)
            rotate(t * 240f, c) {
                for (s in 0 until 3) {
                    val a = s * 2f * PI.toFloat() / 3f
                    drawLine(Nn.Cyan, c, Offset(c.x + cos(a) * r * 0.85f, c.y + sin(a) * r * 0.85f), 1.4f * px, StrokeCap.Round)
                }
            }
        }
        // Tape between the reels.
        drawLine(Nn.Faint, Offset(left + bw * 0.33f, top + bh * 0.53f + r), Offset(left + bw * 0.67f, top + bh * 0.53f + r), 1f * px)
        // Bottom trapezoid with screw holes.
        val trap = Path().apply {
            moveTo(left + bw * 0.22f, top + bh)
            lineTo(left + bw * 0.28f, top + bh * 0.8f)
            lineTo(left + bw * 0.72f, top + bh * 0.8f)
            lineTo(left + bw * 0.78f, top + bh)
        }
        neonPath(Nn.Magenta, trap, 1.1f * px, 0.8f)
    }
    // Sparks.
    for (k in 0 until 4) {
        val life = (t * 0.7f + k / 4f) % 1f
        val a = -PI.toFloat() / 2f + (k - 1.5f) * 0.55f
        val d = w * (0.3f + 0.25f * life)
        val p = Offset(w / 2f + cos(a) * d, h * 0.42f + sin(a) * d * 0.7f)
        val col = if (k % 2 == 0) Nn.Cyan else Nn.Gold
        drawCircle(col, (1.6f - life) * density * 1.2f, p, alpha = (1f - life).coerceIn(0f, 1f))
    }
}

private fun DrawScope.neonPath(color: Color, path: Path, width: Float, alpha: Float = 1f) {
    drawPath(path, color, alpha = alpha * 0.10f, style = Stroke(width * 5f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawPath(path, color, alpha = alpha * 0.25f, style = Stroke(width * 2.4f, join = StrokeJoin.Round, cap = StrokeCap.Round))
    drawPath(path, color, alpha = alpha, style = Stroke(width, join = StrokeJoin.Round, cap = StrokeCap.Round))
}

/** Neon: synthwave nights. Deep violet-black, hot magenta, electric cyan and a sunset gold. */
private object Nn {
    val Night = Color(0xFF07040F)
    val Dusk = Color(0xFF1A0B33)
    val Card = Color(0xFF120A22)
    val Raised = Color(0xFF1D1033)
    val White = Color(0xFFFFFFFF)
    val Muted = Color(0xFFB8AAD8)
    val Faint = Color(0xFF8E80B4)
    val Line = Color(0xFF2C1C4A)
    val Magenta = Color(0xFFFF2BD6)
    val Cyan = Color(0xFF21E6FF)
    val Violet = Color(0xFF8A5CFF)
    val Gold = Color(0xFFFFC94A)
    val glow = listOf(Magenta, Violet, Cyan)
}

/**
 * Lo-fi Café mascot: a cream mug with a caramel band and a sleepy smile, swaying to the beat while
 * steam curls up from it.
 */
private fun DrawScope.cafeMugMascot(t: Float) {
    val w = size.width
    val h = size.height
    val px = density
    val bounce = abs(sin(t * 2f * PI.toFloat() * 0.8f)) * h * 0.05f
    val tilt = sin(t * 2f * PI.toFloat() * 0.4f) * 6f
    // Steam.
    for (k in 0 until 3) {
        val life = (t * 0.5f + k / 3f) % 1f
        val x0 = w * (0.36f + 0.12f * k)
        val y0 = h * 0.34f - bounce
        val p = Path().apply {
            moveTo(x0, y0)
            cubicTo(x0 - w * 0.07f, y0 - h * 0.08f, x0 + w * 0.07f, y0 - h * 0.14f, x0 + sin(t * 3f + k) * w * 0.03f, y0 - h * 0.24f)
        }
        drawPath(p, Cf.Muted, alpha = (0.75f - 0.6f * life), style = Stroke(2f * px, cap = StrokeCap.Round))
    }
    rotate(tilt, Offset(w / 2f, h * 0.9f)) {
        val left = w * 0.2f
        val top = h * 0.36f - bounce
        val mw = w * 0.5f
        val mh = h * 0.5f
        // Handle.
        drawArc(Cf.Ink, -90f, 180f, false, Offset(left + mw - w * 0.1f, top + mh * 0.18f), Size(w * 0.22f, mh * 0.5f), style = Stroke(3.2f * px))
        // Body.
        drawRoundRect(Cf.Cream, Offset(left, top), Size(mw, mh), CornerRadius(mw * 0.12f, mw * 0.2f))
        drawRoundRect(Cf.Caramel, Offset(left, top + mh * 0.62f), Size(mw, mh * 0.14f))
        drawRoundRect(Cf.Ink, Offset(left, top), Size(mw, mh), CornerRadius(mw * 0.12f, mw * 0.2f), style = Stroke(2.4f * px))
        // Coffee at the rim.
        drawOval(Color(0xFF6B4532), Offset(left + mw * 0.06f, top - mh * 0.04f), Size(mw * 0.88f, mh * 0.12f))
        drawOval(Cf.Ink, Offset(left, top - mh * 0.06f), Size(mw, mh * 0.16f), style = Stroke(2.4f * px))
        // Face: closed happy eyes, blush and a little smile.
        val ey = top + mh * 0.36f
        for (s in listOf(-1f, 1f)) {
            val ex = left + mw / 2f + s * mw * 0.18f
            drawArc(Cf.Ink, 200f, 140f, false, Offset(ex - mw * 0.07f, ey - mh * 0.04f), Size(mw * 0.14f, mh * 0.1f), style = Stroke(2f * px, cap = StrokeCap.Round))
            drawCircle(Cf.Rose, mw * 0.06f, Offset(ex + s * mw * 0.04f, ey + mh * 0.1f), alpha = 0.7f)
        }
        drawArc(Cf.Ink, 20f, 140f, false, Offset(left + mw * 0.42f, ey + mh * 0.04f), Size(mw * 0.16f, mh * 0.1f), style = Stroke(2f * px, cap = StrokeCap.Round))
    }
}

/** Lo-fi Café: latte cream, espresso ink, caramel, sage and a rainy-window blue. */
private object Cf {
    val Paper = Color(0xFFF4EADB)
    val Cream = Color(0xFFFBF4EA)
    val Latte = Color(0xFFEBDDC9)
    val Ink = Color(0xFF3A2A21)
    val Muted = Color(0xFF6E5A4C)
    val Faint = Color(0xFF7D6A5C)
    val Line = Color(0xFFE2D3BF)
    val Caramel = Color(0xFFB8652B)
    val Sage = Color(0xFF6F8F6A)
    val Rose = Color(0xFFD58A7C)
    val Rain = Color(0xFF7C8FA6)
    val Wood = Color(0xFF8A6A52)
    val Lamp = Color(0xFFF2B872)
    val Night = Color(0xFF4A5874)
}

/**
 * Galaxy mascot: a little astronaut drifting in zero-g, waving, with a glowing visor and a star
 * on its antenna.
 */
private fun DrawScope.galaxyAstronautMascot(t: Float) {
    val w = size.width
    val h = size.height
    val px = density
    val float = sin(t * 2f * PI.toFloat() * 0.5f) * h * 0.05f
    val tilt = sin(t * 2f * PI.toFloat() * 0.35f) * 10f
    val wave = sin(t * 2f * PI.toFloat() * 1.2f) * 30f
    val c = Offset(w / 2f, h * 0.55f + float)
    rotate(tilt, c) {
        // Backpack.
        drawRoundRect(Color(0xFFB9B8D9), Offset(c.x - w * 0.24f, c.y - h * 0.08f), Size(w * 0.48f, h * 0.3f), CornerRadius(w * 0.08f))
        // Body.
        drawRoundRect(Color.White, Offset(c.x - w * 0.18f, c.y), Size(w * 0.36f, h * 0.3f), CornerRadius(w * 0.12f))
        drawCircle(Gx.Pink, w * 0.035f, Offset(c.x - w * 0.06f, c.y + h * 0.12f))
        drawCircle(Gx.Star, w * 0.035f, Offset(c.x + w * 0.05f, c.y + h * 0.12f))
        // Arms: one waving.
        drawLine(Color.White, Offset(c.x - w * 0.16f, c.y + h * 0.06f), Offset(c.x - w * 0.32f, c.y + h * 0.18f), w * 0.1f, StrokeCap.Round)
        rotate(-wave, Offset(c.x + w * 0.16f, c.y + h * 0.06f)) {
            drawLine(Color.White, Offset(c.x + w * 0.16f, c.y + h * 0.06f), Offset(c.x + w * 0.34f, c.y - h * 0.08f), w * 0.1f, StrokeCap.Round)
        }
        // Helmet and visor.
        val hc = Offset(c.x, c.y - h * 0.1f)
        val hr = w * 0.24f
        drawCircle(Color.White, hr, hc)
        drawRoundRect(
            Brush.linearGradient(listOf(Gx.Star, Gx.Nebula, Color(0xFF231A5C)), Offset(hc.x - hr, hc.y - hr), Offset(hc.x + hr, hc.y + hr)),
            Offset(hc.x - hr * 0.72f, hc.y - hr * 0.5f), Size(hr * 1.44f, hr * 0.95f), CornerRadius(hr * 0.45f),
        )
        drawRoundRect(Color.White, Offset(hc.x - hr * 0.5f, hc.y - hr * 0.35f), Size(hr * 0.3f, hr * 0.14f), CornerRadius(hr * 0.07f), alpha = 0.7f)
        // Antenna with a star.
        drawLine(Color(0xFFB9B8D9), Offset(hc.x + hr * 0.5f, hc.y - hr * 0.8f), Offset(hc.x + hr * 0.75f, hc.y - hr * 1.35f), 1.6f * px, StrokeCap.Round)
        val star = Offset(hc.x + hr * 0.75f, hc.y - hr * 1.35f)
        val sr = hr * (0.2f + 0.05f * sin(t * 6f))
        drawLine(Gx.Gold, Offset(star.x - sr, star.y), Offset(star.x + sr, star.y), sr * 0.45f, StrokeCap.Round)
        drawLine(Gx.Gold, Offset(star.x, star.y - sr), Offset(star.x, star.y + sr), sr * 0.45f, StrokeCap.Round)
    }
    // Twinkles around.
    for (k in 0 until 3) {
        val life = (t * 0.6f + k / 3f) % 1f
        val p = Offset(w * (0.12f + 0.38f * k), h * (0.2f + 0.25f * ((k * 7) % 3) / 2f))
        drawCircle(Color.White, (1.8f * (1f - life)) * px, p, alpha = 1f - life)
    }
}

/** Galaxy: deep space navy, nebula purple, star blue, a little pink and gold. */
private object Gx {
    val Space = Color(0xFF070818)
    val Deep = Color(0xFF12123A)
    val Card = Color(0xFF111433)
    val Raised = Color(0xFF1A1E48)
    val White = Color(0xFFF2F0FF)
    val Muted = Color(0xFFA9A8D6)
    val Faint = Color(0xFF8584B8)
    val Line = Color(0xFF262A5C)
    val Nebula = Color(0xFFB65CFF)
    val Star = Color(0xFF5CC8FF)
    val Pink = Color(0xFFFF7AC8)
    val Gold = Color(0xFFFFD27A)
}

/**
 * Jazz Noir mascot: a black cat with gold eyes playing a brass saxophone, tail swishing and notes
 * floating out of the bell.
 */
private fun DrawScope.jazzCatMascot(t: Float) {
    val w = size.width
    val h = size.height
    val px = density
    val bob = abs(sin(t * 2f * PI.toFloat() * 0.7f)) * h * 0.04f
    val sway = sin(t * 2f * PI.toFloat() * 0.35f) * 7f
    val fur = Color(0xFF2A221C)
    val rim = Jz.Cream.copy(alpha = 0.85f)
    rotate(sway, Offset(w * 0.45f, h * 0.92f)) {
        // Tail.
        val tail = Path().apply {
            moveTo(w * 0.3f, h * 0.86f - bob)
            cubicTo(w * 0.05f, h * 0.85f, w * 0.06f + sin(t * 4f) * w * 0.06f, h * 0.55f, w * 0.14f, h * 0.48f)
        }
        drawPath(tail, fur, style = Stroke(w * 0.07f, cap = StrokeCap.Round))
        drawPath(tail, rim, style = Stroke(1f * px, cap = StrokeCap.Round))
        // Body.
        drawOval(fur, Offset(w * 0.24f, h * 0.5f - bob), Size(w * 0.4f, h * 0.42f))
        drawOval(rim, Offset(w * 0.24f, h * 0.5f - bob), Size(w * 0.4f, h * 0.42f), style = Stroke(1f * px))
        // Head with ears.
        val hc = Offset(w * 0.44f, h * 0.38f - bob)
        val hr = w * 0.17f
        for (s in listOf(-1f, 1f)) {
            val ear = Path().apply {
                moveTo(hc.x + s * hr * 0.85f, hc.y - hr * 0.2f)
                lineTo(hc.x + s * hr * 0.75f, hc.y - hr * 1.25f)
                lineTo(hc.x + s * hr * 0.15f, hc.y - hr * 0.75f)
                close()
            }
            drawPath(ear, fur)
            drawPath(ear, rim, style = Stroke(1f * px, join = StrokeJoin.Round))
        }
        drawCircle(fur, hr, hc)
        drawCircle(rim, hr, hc, style = Stroke(1f * px))
        // Gold eyes, half closed in the groove.
        for (s in listOf(-1f, 1f)) {
            drawArc(Jz.Gold, 0f, 180f, true, Offset(hc.x + s * hr * 0.42f - hr * 0.2f, hc.y - hr * 0.2f), Size(hr * 0.4f, hr * 0.32f))
        }
        drawCircle(Jz.Wine, hr * 0.08f, Offset(hc.x, hc.y + hr * 0.25f))
        // Saxophone: a brass J with a bell, held across the body.
        val sax = Path().apply {
            moveTo(hc.x + hr * 0.2f, hc.y + hr * 0.45f)
            lineTo(w * 0.58f, h * 0.62f - bob)
            cubicTo(w * 0.62f, h * 0.84f - bob, w * 0.78f, h * 0.86f - bob, w * 0.78f, h * 0.66f - bob)
        }
        drawPath(sax, Jz.Gold, style = Stroke(w * 0.065f, cap = StrokeCap.Round))
        drawPath(sax, Color(0xFFFFE9A8), alpha = 0.5f, style = Stroke(w * 0.015f, cap = StrokeCap.Round))
        val bell = Path().apply {
            moveTo(w * 0.72f, h * 0.66f - bob)
            lineTo(w * 0.84f, h * 0.66f - bob)
            lineTo(w * 0.88f, h * 0.56f - bob)
            lineTo(w * 0.68f, h * 0.56f - bob)
            close()
        }
        drawPath(bell, Jz.Gold)
        for (k in 0 until 3) drawCircle(Jz.Black, w * 0.012f, Offset(w * (0.6f + 0.02f * k), h * (0.66f + 0.05f * k) - bob))
        // Paw on the keys.
        drawCircle(fur, w * 0.05f, Offset(w * 0.6f, h * 0.7f - bob))
    }
    // Notes from the bell.
    for (k in 0 until 2) {
        val life = (t * 0.45f + k / 2f) % 1f
        jazzNote(Offset(w * (0.8f + 0.1f * life), h * (0.5f - 0.38f * life)), w * 0.07f, 1f - life)
    }
}

/** A gold note drifting up from a point, for the club scenery. */
private fun DrawScope.jazzNote(c: Offset, s: Float, alpha: Float, color: Color = Jz.Gold) {
    val al = alpha.coerceIn(0f, 1f)
    rotate(-20f, c) { drawOval(color, Offset(c.x - s * 0.5f, c.y - s * 0.34f), Size(s, s * 0.68f), alpha = al) }
    drawLine(color, Offset(c.x + s * 0.44f, c.y), Offset(c.x + s * 0.44f, c.y - s * 2f), s * 0.16f, alpha = al)
    drawLine(color, Offset(c.x + s * 0.44f, c.y - s * 2f), Offset(c.x + s * 1f, c.y - s * 1.5f), s * 0.16f, StrokeCap.Round, alpha = al)
}

/** Jazz Noir: smoky black, brass gold, cream and deep wine. */
private object Jz {
    val Black = Color(0xFF0B0908)
    val Smoke = Color(0xFF17120F)
    val Card = Color(0xFF17120F)
    val Raised = Color(0xFF231B15)
    val Cream = Color(0xFFF1E6CF)
    val Muted = Color(0xFFB5A68A)
    val Faint = Color(0xFF948670)
    val Line = Color(0xFF2E251C)
    val Gold = Color(0xFFD4AF37)
    val Brass = Color(0xFFB8893A)
    val Wine = Color(0xFF7A1E2C)
    val WineHi = Color(0xFF9B2638)
}

/**
 * Ocean mascot: a round blue whale bobbing on the swell, flicking its tail, with a spout that
 * puffs up in time.
 */
private fun DrawScope.oceanWhaleMascot(t: Float) {
    val w = size.width
    val h = size.height
    val px = density
    val bob = sin(t * 2f * PI.toFloat() * 0.6f) * h * 0.04f
    val tilt = sin(t * 2f * PI.toFloat() * 0.3f) * 6f
    val c = Offset(w * 0.46f, h * 0.62f + bob)
    // Spout.
    val puff = (0.5f + 0.5f * sin(t * 2f * PI.toFloat() * 0.8f))
    val top = Offset(c.x + w * 0.04f, c.y - h * 0.22f)
    for (k in -2..2) {
        val a = (-90f + k * 22f) * PI.toFloat() / 180f
        val len = h * (0.12f + 0.08f * puff)
        val end = Offset(top.x + kotlin.math.cos(a) * len, top.y + sin(a) * len)
        drawLine(Oc.Foam, top, end, 2f * px, StrokeCap.Round, alpha = 0.8f)
        drawCircle(Oc.Foam, 2f * px, end, alpha = 0.9f)
    }
    rotate(tilt, c) {
        // Tail.
        rotate(sin(t * 2f * PI.toFloat() * 0.9f) * 18f, Offset(c.x - w * 0.28f, c.y)) {
            val tail = Path().apply {
                moveTo(c.x - w * 0.26f, c.y)
                lineTo(c.x - w * 0.44f, c.y - h * 0.16f)
                cubicTo(c.x - w * 0.36f, c.y - h * 0.04f,c.x - w * 0.36f, c.y - h * 0.04f, c.x - w * 0.46f, c.y + h * 0.04f)
                close()
            }
            drawPath(tail, Oc.Whale)
        }
        // Body and belly.
        drawOval(Oc.Whale, Offset(c.x - w * 0.32f, c.y - h * 0.22f), Size(w * 0.68f, h * 0.4f))
        drawArc(Oc.Sand, 10f, 160f, false, Offset(c.x - w * 0.26f, c.y - h * 0.12f), Size(w * 0.56f, h * 0.3f), style = Stroke(h * 0.06f, cap = StrokeCap.Round))
        drawArc(Color.White, 200f, 60f, false, Offset(c.x - w * 0.26f, c.y - h * 0.19f), Size(w * 0.5f, h * 0.3f), alpha = 0.35f, style = Stroke(2f * px, cap = StrokeCap.Round))
        // Eye, blush, smile.
        val eye = Offset(c.x + w * 0.18f, c.y - h * 0.05f)
        drawCircle(Oc.Abyss, w * 0.035f, eye)
        drawCircle(Color.White, w * 0.012f, Offset(eye.x + w * 0.01f, eye.y - w * 0.012f))
        drawCircle(Oc.Coral, w * 0.035f, Offset(eye.x + w * 0.02f, eye.y + h * 0.07f), alpha = 0.6f)
        drawArc(Oc.Abyss, 20f, 120f, false, Offset(c.x + w * 0.12f, c.y + h * 0.0f), Size(w * 0.14f, h * 0.08f), style = Stroke(1.6f * px, cap = StrokeCap.Round))
        // Flipper.
        drawOval(Color(0xFF2C7AA0), Offset(c.x - w * 0.02f, c.y + h * 0.06f), Size(w * 0.16f, h * 0.08f))
    }
    // A wave line under it.
    val wave = Path().apply {
        moveTo(0f, h * 0.84f)
        var x = 0f
        while (x <= w) { lineTo(x, h * 0.84f + sin(x / w * 4f * PI.toFloat() + t * 3f) * h * 0.02f); x += w / 20f }
    }
    drawPath(wave, Oc.Teal, style = Stroke(2.2f * px, cap = StrokeCap.Round))
}

/** Ocean: deep teal water, sea-foam, sand, coral and a warm low sun. */
private object Oc {
    val Abyss = Color(0xFF04212B)
    val Deep = Color(0xFF073B4C)
    val Card = Color(0xFF0A3240)
    val Raised = Color(0xFF0F4253)
    val Foam = Color(0xFFEAF8F5)
    val Muted = Color(0xFF9CC8C6)
    val Faint = Color(0xFF7FB0B0)
    val Line = Color(0xFF165263)
    val Teal = Color(0xFF2EC4B6)
    val Sand = Color(0xFFF2D6A2)
    val Coral = Color(0xFFFF8A6B)
    val Sun = Color(0xFFFFE3A3)
    val Whale = Color(0xFF3A8FB7)
}

/** A pixel slime with an antenna: the Arcade mascot. */
private fun DrawScope.arcadeSlimeMascot(t: Float) {
    val px = size.minDimension / 11f
    val hop = abs(sin(t * TAU_F * 0.9f))
    val squash = 1f - 0.12f * (1f - hop)
    val ox = (size.width - 8 * px) / 2f
    val oy = size.height - px * 1.6f - 7 * px * squash - hop * px * 1.4f
    // Antenna with a blinking tip.
    drawRect(Ar.Green, Offset(ox + 3.5f * px, oy - 1.6f * px), Size(px, px * 1.6f))
    drawRect(if (sin(t * TAU_F * 1.5f) > 0f) Ar.Yellow else Ar.Pink, Offset(ox + 3.25f * px, oy - 2.6f * px), Size(px * 1.5f, px * 1.1f))
    val rows = Slime.map { it }
    rows.forEachIndexed { y, row ->
        row.forEachIndexed { x, ch ->
            val col = when (ch) {
                '#' -> Ar.Green
                'w' -> Color.White
                'k' -> Ar.Night
                else -> null
            } ?: return@forEachIndexed
            drawRect(col, Offset(ox + x * px, oy + y * px * squash), Size(px + 0.5f, px * squash + 0.5f))
        }
    }
    // Pixel shadow.
    drawRect(Color.Black, Offset(ox + px, size.height - px * 1.2f), Size(px * 6f * (0.7f + 0.3f * (1f - hop)), px * 0.6f), alpha = 0.3f)
}

private val Slime = listOf(
    "...##...",
    "..####..",
    ".######.",
    "##w##w##",
    "##k##k##",
    "########",
    "##.##.##",
)

/** Retro Arcade: an 8-bit night of pixels, CRT glow and coin-op colours. */
private object Ar {
    val Night = Color(0xFF0F0B24)
    val Card = Color(0xFF1A1438)
    val Raised = Color(0xFF251D4D)
    val Ink = Color(0xFFF4F1FF)
    val Muted = Color(0xFFB3ACD9)
    val Faint = Color(0xFF8E87B8)
    val Line = Color(0xFF2E2660)
    val Yellow = Color(0xFFFFE14D)
    val Green = Color(0xFF39FF88)
    val Pink = Color(0xFFFF4D8D)
    val Cyan = Color(0xFF3DD6FF)
}

/** A palm tree in sunglasses: the Synthwave mascot. */
private fun DrawScope.synthPalmMascot(t: Float) {
    val w = size.width
    val h = size.height
    val sway = sin(t * TAU_F * 0.7f)
    drawCircle(Brush.verticalGradient(listOf(Sy.Sun, Sy.Pink)), w * 0.3f, Offset(w * 0.5f, h * 0.62f), alpha = 0.9f)
    rotate(sway * 6f, Offset(w * 0.5f, h * 0.95f)) {
        synthPalm(Offset(w * 0.46f, h * 0.95f), h * 0.78f, Color(0xFF2E1748), sway)
        // Shades on the trunk top.
        val gy = h * 0.34f
        val gx = w * 0.53f
        drawRoundRect(Color.Black, Offset(gx - w * 0.17f, gy), Size(w * 0.15f, h * 0.08f), androidx.compose.ui.geometry.CornerRadius(h * 0.03f))
        drawRoundRect(Color.Black, Offset(gx + w * 0.02f, gy), Size(w * 0.15f, h * 0.08f), androidx.compose.ui.geometry.CornerRadius(h * 0.03f))
        drawLine(Color.Black, Offset(gx - w * 0.02f, gy + h * 0.02f), Offset(gx + w * 0.02f, gy + h * 0.02f), 2f * density)
        drawLine(Sy.Cyan, Offset(gx - w * 0.14f, gy + h * 0.025f), Offset(gx - w * 0.08f, gy + h * 0.025f), 1.5f * density, StrokeCap.Round)
        drawLine(Sy.Cyan, Offset(gx + w * 0.05f, gy + h * 0.025f), Offset(gx + w * 0.11f, gy + h * 0.025f), 1.5f * density, StrokeCap.Round)
        drawArc(Sy.Pink, 20f, 140f, false, Offset(gx - w * 0.08f, gy + h * 0.08f), Size(w * 0.14f, h * 0.08f), style = Stroke(2f * density, cap = StrokeCap.Round))
    }
}

/** A palm silhouette rooted at [base]. */
private fun DrawScope.synthPalm(base: Offset, h: Float, color: Color, sway: Float) {
    val top = Offset(base.x + h * 0.12f + sway * h * 0.04f, base.y - h)
    val trunk = Path().apply {
        moveTo(base.x - h * 0.025f, base.y)
        cubicTo(base.x + h * 0.02f, base.y - h * 0.4f, top.x - h * 0.06f, top.y + h * 0.3f, top.x - h * 0.012f, top.y)
        lineTo(top.x + h * 0.012f, top.y)
        cubicTo(top.x - h * 0.03f, top.y + h * 0.3f, base.x + h * 0.06f, base.y - h * 0.4f, base.x + h * 0.025f, base.y)
        close()
    }
    drawPath(trunk, color)
    for (k in 0 until 6) {
        val ang = -170f + k * 34f + sway * 6f
        rotate(ang, top) {
            val f = Path().apply {
                moveTo(top.x, top.y)
                cubicTo(top.x + h * 0.15f, top.y - h * 0.1f, top.x + h * 0.32f, top.y - h * 0.02f, top.x + h * 0.4f, top.y + h * 0.1f)
                cubicTo(top.x + h * 0.28f, top.y + h * 0.02f, top.x + h * 0.14f, top.y + h * 0.0f, top.x, top.y + h * 0.03f)
                close()
            }
            drawPath(f, color)
        }
    }
}

/** Synthwave Sunset: an 80s dusk in plum, hot pink and orange, with chrome and palms. */
private object Sy {
    val Night = Color(0xFF140626)
    val Card = Color(0xFF221038)
    val Raised = Color(0xFF2E1748)
    val Ink = Color(0xFFFFF1F8)
    val Muted = Color(0xFFD7B8DA)
    val Faint = Color(0xFFAE8DB6)
    val Line = Color(0xFF3A1F55)
    val Pink = Color(0xFFFF5FA2)
    val Orange = Color(0xFFFFA24C)
    val Sun = Color(0xFFFFD36B)
    val Cyan = Color(0xFF6CF2FF)
    val Purple = Color(0xFF7A3CC8)
}

/** A spotted mushroom on [base]; [face] adds eyes and a smile. */
private fun DrawScope.forestMushroom(base: Offset, r: Float, face: Boolean = false, squash: Float = 1f) {
    drawRoundRect(Color(0xFFF4EBDC), Offset(base.x - r * 0.38f, base.y - r * 1.1f * squash), Size(r * 0.76f, r * 1.1f * squash), androidx.compose.ui.geometry.CornerRadius(r * 0.3f))
    val capY = base.y - r * 1.0f * squash
    drawArc(Fo.Cap, 180f, 180f, true, Offset(base.x - r, capY - r * 0.8f), Size(r * 2f, r * 1.6f))
    drawCircle(Color.White, r * 0.16f, Offset(base.x - r * 0.45f, capY - r * 0.3f))
    drawCircle(Color.White, r * 0.12f, Offset(base.x + r * 0.15f, capY - r * 0.6f))
    drawCircle(Color.White, r * 0.14f, Offset(base.x + r * 0.55f, capY - r * 0.22f))
    if (face) {
        drawCircle(Fo.Night, r * 0.08f, Offset(base.x - r * 0.16f, base.y - r * 0.6f * squash))
        drawCircle(Fo.Night, r * 0.08f, Offset(base.x + r * 0.16f, base.y - r * 0.6f * squash))
        drawArc(Fo.Night, 20f, 140f, false, Offset(base.x - r * 0.14f, base.y - r * 0.52f * squash), Size(r * 0.28f, r * 0.18f), style = Stroke(r * 0.06f, cap = StrokeCap.Round))
        drawCircle(Fo.Cap, r * 0.07f, Offset(base.x - r * 0.28f, base.y - r * 0.46f * squash), alpha = 0.5f)
        drawCircle(Fo.Cap, r * 0.07f, Offset(base.x + r * 0.28f, base.y - r * 0.46f * squash), alpha = 0.5f)
    }
}

/** Enchanted Forest: moss, pine shadows, glowing fireflies and red-capped mushrooms. */
private object Fo {
    val Night = Color(0xFF0B1A14)
    val Card = Color(0xFF13261D)
    val Raised = Color(0xFF1B3327)
    val Ink = Color(0xFFEAF3E2)
    val Muted = Color(0xFFADC7A8)
    val Faint = Color(0xFF8AA887)
    val Line = Color(0xFF22402F)
    val Moss = Color(0xFF8CCF6E)
    val Glow = Color(0xFFF4E285)
    val Cap = Color(0xFFE5604D)
    val Bark = Color(0xFF5B3F2B)
    val Pine = Color(0xFF173A2A)
}

/** A fluffy cloud with an optional sleepy face. */
private fun DrawScope.kawaiiCloud(c: Offset, w: Float, face: Boolean = false, color: Color = Color.White, blink: Boolean = false) {
    drawPath(cloudPath(c, w), Kw.Lilac, alpha = 0.2f, style = Stroke(w * 0.05f))
    drawPath(cloudPath(c, w), color)
    if (face) {
        val ey = c.y - w * 0.14f
        if (blink) {
            drawLine(Kw.Ink, Offset(c.x - w * 0.12f, ey), Offset(c.x - w * 0.06f, ey), w * 0.025f, StrokeCap.Round)
            drawLine(Kw.Ink, Offset(c.x + w * 0.06f, ey), Offset(c.x + w * 0.12f, ey), w * 0.025f, StrokeCap.Round)
        } else {
            drawCircle(Kw.Ink, w * 0.03f, Offset(c.x - w * 0.09f, ey))
            drawCircle(Kw.Ink, w * 0.03f, Offset(c.x + w * 0.09f, ey))
            drawCircle(Color.White, w * 0.01f, Offset(c.x - w * 0.08f, ey - w * 0.012f))
            drawCircle(Color.White, w * 0.01f, Offset(c.x + w * 0.1f, ey - w * 0.012f))
        }
        drawArc(Kw.Ink, 20f, 140f, false, Offset(c.x - w * 0.04f, ey + w * 0.02f), Size(w * 0.08f, w * 0.05f), style = Stroke(w * 0.02f, cap = StrokeCap.Round))
        drawCircle(Kw.Pink, w * 0.035f, Offset(c.x - w * 0.17f, ey + w * 0.05f), alpha = 0.55f)
        drawCircle(Kw.Pink, w * 0.035f, Offset(c.x + w * 0.17f, ey + w * 0.05f), alpha = 0.55f)
    }
}

/** A rounded cloud along a baseline at [c], [w] wide. */
private fun cloudPath(c: Offset, w: Float): Path = Path().apply {
    val h = w * 0.32f
    moveTo(c.x - w / 2f, c.y)
    cubicTo(c.x - w * 0.56f, c.y - h * 0.9f, c.x - w * 0.24f, c.y - h * 1.1f, c.x - w * 0.16f, c.y - h * 0.8f)
    cubicTo(c.x - w * 0.1f, c.y - h * 1.6f, c.x + w * 0.2f, c.y - h * 1.6f, c.x + w * 0.22f, c.y - h * 0.9f)
    cubicTo(c.x + w * 0.4f, c.y - h * 1.2f, c.x + w * 0.6f, c.y - h * 0.6f, c.x + w / 2f, c.y)
    close()
}

/** A four-point twinkle. */
private fun DrawScope.twinkle(c: Offset, r: Float, color: Color, alpha: Float = 1f) {
    drawPath(starPath(c, r, r * 0.28f, 4, -90f), color, alpha = alpha)
}

/** Kawaii Pastel: candy pink, mint and lavender, clouds, rainbows and sparkles. */
private object Kw {
    val Blush = Color(0xFFFFF1F6)
    val Card = Color(0xFFFFFFFF)
    val Raised = Color(0xFFFFE3EE)
    val Ink = Color(0xFF4A3A5C)
    val Muted = Color(0xFF7C6A8C)
    val Faint = Color(0xFF8C7C9A)
    val Line = Color(0xFFF6D6E3)
    val Pink = Color(0xFFFF6FAE)
    val Mint = Color(0xFF6FD6B8)
    val Lilac = Color(0xFFB49CFF)
    val Lemon = Color(0xFFFFE07A)
    val Sky = Color(0xFF9FD8FF)
}

/** A penguin in a red scarf: the Winter mascot. */
private fun DrawScope.winterPenguinMascot(t: Float) {
    val w = size.width
    val h = size.height
    val waddle = sin(t * TAU_F * 0.9f) * 8f
    val c = Offset(w * 0.5f, h * 0.56f)
    rotate(waddle, Offset(c.x, h * 0.95f)) {
        drawOval(Wn.Night, Offset(c.x - w * 0.27f, c.y - h * 0.36f), Size(w * 0.54f, h * 0.74f))
        drawOval(Color.White, Offset(c.x - w * 0.18f, c.y - h * 0.18f), Size(w * 0.36f, h * 0.54f))
        drawOval(Color.White, Offset(c.x - w * 0.15f, c.y - h * 0.3f), Size(w * 0.3f, h * 0.2f))
        drawCircle(Wn.Night, w * 0.035f, Offset(c.x - w * 0.07f, c.y - h * 0.2f))
        drawCircle(Wn.Night, w * 0.035f, Offset(c.x + w * 0.07f, c.y - h * 0.2f))
        val beak = Path().apply { moveTo(c.x - w * 0.05f, c.y - h * 0.14f); lineTo(c.x + w * 0.05f, c.y - h * 0.14f); lineTo(c.x, c.y - h * 0.08f); close() }
        drawPath(beak, Color(0xFFFFA43A))
        drawCircle(Color(0xFFFF8FA0), w * 0.03f, Offset(c.x - w * 0.12f, c.y - h * 0.12f), alpha = 0.7f)
        drawCircle(Color(0xFFFF8FA0), w * 0.03f, Offset(c.x + w * 0.12f, c.y - h * 0.12f), alpha = 0.7f)
        // Scarf.
        drawRoundRect(Wn.Berry, Offset(c.x - w * 0.22f, c.y - h * 0.05f), Size(w * 0.44f, h * 0.08f), CornerRadius(h * 0.04f))
        drawRoundRect(Wn.Berry, Offset(c.x + w * 0.08f, c.y - h * 0.02f), Size(w * 0.09f, h * 0.2f), CornerRadius(h * 0.03f))
        drawLine(Color.White, Offset(c.x + w * 0.1f, c.y + h * 0.1f), Offset(c.x + w * 0.15f, c.y + h * 0.1f), 1.5f * density, alpha = 0.8f)
        // Feet and flippers.
        drawOval(Color(0xFFFFA43A), Offset(c.x - w * 0.18f, c.y + h * 0.34f), Size(w * 0.14f, h * 0.06f))
        drawOval(Color(0xFFFFA43A), Offset(c.x + w * 0.04f, c.y + h * 0.34f), Size(w * 0.14f, h * 0.06f))
        rotate(20f + waddle, Offset(c.x - w * 0.25f, c.y)) { drawOval(Wn.Night, Offset(c.x - w * 0.3f, c.y - h * 0.04f), Size(w * 0.1f, h * 0.28f)) }
        rotate(-20f - waddle, Offset(c.x + w * 0.25f, c.y)) { drawOval(Wn.Night, Offset(c.x + w * 0.2f, c.y - h * 0.04f), Size(w * 0.1f, h * 0.28f)) }
    }
}

/** Winter Wonderland: icy blue and snow white, warm red scarves and soft falling snow. */
private object Wn {
    val Snow = Color(0xFFEFF6FC)
    val Card = Color(0xFFFFFFFF)
    val Raised = Color(0xFFE1EDF7)
    val Ink = Color(0xFF1C3550)
    val Muted = Color(0xFF557089)
    val Faint = Color(0xFF6C8399)
    val Line = Color(0xFFD3E2EE)
    val Ice = Color(0xFF2F7FCF)
    val Frost = Color(0xFF9ED3F0)
    val Berry = Color(0xFFD9414F)
    val Pine = Color(0xFF2E6B5A)
    val Night = Color(0xFF1B3A5C)
}

/** A pair of headphones with a happy face: the Cassette mascot. */
private fun DrawScope.cassetteHeadphonesMascot(t: Float) {
    val w = size.width
    val h = size.height
    val nod = sin(t * TAU_F * 0.9f) * 7f
    val c = Offset(w * 0.5f, h * 0.55f)
    rotate(nod, Offset(c.x, h * 0.9f)) {
        drawArc(Cs.Ink, 180f, 180f, false, Offset(c.x - w * 0.32f, c.y - h * 0.36f), Size(w * 0.64f, h * 0.62f), style = Stroke(w * 0.08f, cap = StrokeCap.Round))
        drawArc(Cs.Orange, 200f, 140f, false, Offset(c.x - w * 0.32f, c.y - h * 0.36f), Size(w * 0.64f, h * 0.62f), style = Stroke(w * 0.035f, cap = StrokeCap.Round))
        for (s in listOf(-1f, 1f)) {
            val cup = Offset(c.x + s * w * 0.32f, c.y + h * 0.06f)
            drawRoundRect(Cs.Ink, Offset(cup.x - w * 0.11f, cup.y - h * 0.16f), Size(w * 0.22f, h * 0.32f), CornerRadius(w * 0.08f))
            drawRoundRect(Cs.Orange, Offset(cup.x - w * 0.07f, cup.y - h * 0.12f), Size(w * 0.14f, h * 0.24f), CornerRadius(w * 0.06f))
        }
        // Face between the cups.
        drawCircle(Cs.Ink, w * 0.03f, Offset(c.x - w * 0.08f, c.y))
        drawCircle(Cs.Ink, w * 0.03f, Offset(c.x + w * 0.08f, c.y))
        drawArc(Cs.Ink, 20f, 140f, false, Offset(c.x - w * 0.08f, c.y + h * 0.02f), Size(w * 0.16f, h * 0.1f), style = Stroke(2f * density, cap = StrokeCap.Round))
    }
    // Notes popping out.
    val life = (t * 0.8f) % 1f
    noteMark(Offset(w * (0.78f + 0.05f * life), h * (0.35f - 0.2f * life)), w * 0.07f, Cs.Blue, 1f - life)
}

/** Cassette Walkman: 90s beige plastic, orange keys, a blue stripe and label-maker type. */
private object Cs {
    val Beige = Color(0xFFE9E1D3)
    val Card = Color(0xFFF5F0E6)
    val Raised = Color(0xFFDDD3C2)
    val Ink = Color(0xFF2B2622)
    val Muted = Color(0xFF6B6259)
    val Faint = Color(0xFF7D746A)
    val Line = Color(0xFFD2C7B5)
    val Orange = Color(0xFFE8601C)
    val Blue = Color(0xFF2F5F9E)
    val Mustard = Color(0xFFE0A82E)
    val Shell = Color(0xFF3A3632)
    val Tape = Color(0xFF4A2E1E)
}

/** An eighth note. */
private fun DrawScope.noteMark(c: Offset, s: Float, color: Color, alpha: Float = 1f) {
    rotate(-20f, c) { drawOval(color, Offset(c.x - s * 0.5f, c.y - s * 0.34f), Size(s, s * 0.68f), alpha = alpha) }
    drawLine(color, Offset(c.x + s * 0.42f, c.y), Offset(c.x + s * 0.42f, c.y - s * 1.9f), s * 0.16f, alpha = alpha)
    drawLine(color, Offset(c.x + s * 0.42f, c.y - s * 1.9f), Offset(c.x + s * 0.95f, c.y - s * 1.35f), s * 0.16f, StrokeCap.Round, alpha = alpha)
}

/** A grinning skull in headphones: the Rock mascot (friendly, cartoon). */
private fun DrawScope.rockSkullMascot(t: Float) {
    val w = size.width
    val h = size.height
    val bang = abs(sin(t * TAU_F * 1.1f))
    val c = Offset(w * 0.5f, h * 0.5f + bang * h * 0.05f)
    rotate(-8f + 16f * bang, Offset(c.x, h * 0.95f)) {
        drawCircle(Color(0xFFF1ECE4), w * 0.27f, Offset(c.x, c.y - h * 0.04f))
        drawRoundRect(Color(0xFFF1ECE4), Offset(c.x - w * 0.16f, c.y + h * 0.1f), Size(w * 0.32f, h * 0.16f), CornerRadius(w * 0.05f))
        // Eyes and nose.
        drawOval(Rk.Black, Offset(c.x - w * 0.17f, c.y - h * 0.08f), Size(w * 0.13f, h * 0.14f))
        drawOval(Rk.Black, Offset(c.x + w * 0.04f, c.y - h * 0.08f), Size(w * 0.13f, h * 0.14f))
        drawCircle(Rk.Red, w * 0.025f, Offset(c.x - w * 0.1f, c.y - h * 0.02f), alpha = 0.6f + 0.4f * bang)
        drawCircle(Rk.Red, w * 0.025f, Offset(c.x + w * 0.1f, c.y - h * 0.02f), alpha = 0.6f + 0.4f * bang)
        val nose = Path().apply { moveTo(c.x, c.y + h * 0.05f); lineTo(c.x - w * 0.03f, c.y + h * 0.1f); lineTo(c.x + w * 0.03f, c.y + h * 0.1f); close() }
        drawPath(nose, Rk.Black)
        for (k in 0 until 4) drawLine(Rk.Black, Offset(c.x - w * 0.09f + k * w * 0.06f, c.y + h * 0.15f), Offset(c.x - w * 0.09f + k * w * 0.06f, c.y + h * 0.24f), 1.5f * density)
        // Headphones.
        drawArc(Rk.Red, 190f, 160f, false, Offset(c.x - w * 0.33f, c.y - h * 0.38f), Size(w * 0.66f, h * 0.6f), style = Stroke(w * 0.06f, cap = StrokeCap.Round))
        drawRoundRect(Rk.Red, Offset(c.x - w * 0.37f, c.y - h * 0.1f), Size(w * 0.12f, h * 0.22f), CornerRadius(w * 0.04f))
        drawRoundRect(Rk.Red, Offset(c.x + w * 0.25f, c.y - h * 0.1f), Size(w * 0.12f, h * 0.22f), CornerRadius(w * 0.04f))
    }
}

/** Rock Stage: black and blood red, amber stage lights, amp grilles and lightning. */
private object Rk {
    val Black = Color(0xFF0A0909)
    val Card = Color(0xFF161414)
    val Raised = Color(0xFF221E1E)
    val Ink = Color(0xFFF3EFEA)
    val Muted = Color(0xFFB0A8A2)
    val Faint = Color(0xFF8E8680)
    val Line = Color(0xFF2E2828)
    val Red = Color(0xFFE3262E)
    val Amber = Color(0xFFF5B83D)
    val Steel = Color(0xFFBFC3C7)
}

/** A spray can with a face: the Graffiti mascot. */
private fun DrawScope.graffitiCanMascot(t: Float) {
    val w = size.width
    val h = size.height
    val shake = sin(t * TAU_F * 2f) * 9f
    val c = Offset(w * 0.48f, h * 0.58f)
    // A puff of paint.
    val puff = (t * 1.2f) % 1f
    splat(Offset(w * (0.78f + 0.08f * puff), h * (0.2f - 0.05f * puff)), w * 0.08f * (0.6f + puff), Gf.Pink, 4, 1f - puff)
    rotate(shake, Offset(c.x, h * 0.95f)) {
        drawRoundRect(Gf.Mint, Offset(c.x - w * 0.18f, c.y - h * 0.26f), Size(w * 0.36f, h * 0.6f), CornerRadius(w * 0.08f))
        drawRect(Gf.Pink, Offset(c.x - w * 0.18f, c.y + h * 0.12f), Size(w * 0.36f, h * 0.08f))
        drawRoundRect(Color(0xFFDADADA), Offset(c.x - w * 0.13f, c.y - h * 0.36f), Size(w * 0.26f, h * 0.12f), CornerRadius(w * 0.05f))
        drawRect(Color(0xFF555555), Offset(c.x - w * 0.04f, c.y - h * 0.42f), Size(w * 0.08f, h * 0.07f))
        drawCircle(Color(0xFF111111), w * 0.03f, Offset(c.x - w * 0.07f, c.y - h * 0.08f))
        drawCircle(Color(0xFF111111), w * 0.03f, Offset(c.x + w * 0.07f, c.y - h * 0.08f))
        drawArc(Color(0xFF111111), 20f, 140f, false, Offset(c.x - w * 0.07f, c.y - h * 0.05f), Size(w * 0.14f, h * 0.08f), style = Stroke(2f * density, cap = StrokeCap.Round))
        drawLine(Color.White, Offset(c.x - w * 0.12f, c.y - h * 0.2f), Offset(c.x - w * 0.12f, c.y + h * 0.05f), 2f * density, StrokeCap.Round, alpha = 0.6f)
    }
}

/** A paint splat: a blob with a few droplets round it. */
private fun DrawScope.splat(c: Offset, r: Float, color: Color, seed: Int, alpha: Float = 1f) {
    val p = Path()
    val n = 14
    for (i in 0..n) {
        val a = i * TAU_F / n
        val rr = r * (0.75f + 0.45f * srnd(seed, i))
        val pt = Offset(c.x + cos(a) * rr, c.y + sin(a) * rr)
        if (i == 0) p.moveTo(pt.x, pt.y) else p.lineTo(pt.x, pt.y)
    }
    p.close()
    drawPath(p, color, alpha = alpha)
    for (k in 0 until 4) {
        val a = srnd(seed, 30 + k) * TAU_F
        val d = r * (1.3f + 0.5f * srnd(seed, 40 + k))
        drawCircle(color, r * (0.1f + 0.12f * srnd(seed, 50 + k)), Offset(c.x + cos(a) * d, c.y + sin(a) * d), alpha = alpha)
    }
}

/** Street Graffiti: a dark brick wall, spray-paint pink, mint and yellow, drips and stickers. */
private object Gf {
    val Wall = Color(0xFF1E1A1A)
    val Card = Color(0xFF2A2423)
    val Raised = Color(0xFF362E2C)
    val Ink = Color(0xFFF7F3EE)
    val Muted = Color(0xFFBDB3AC)
    val Faint = Color(0xFF9A908A)
    val Line = Color(0xFF3B3230)
    val Pink = Color(0xFFFF3EA5)
    val Mint = Color(0xFF2EE6A6)
    val Yellow = Color(0xFFFFD23F)
    val Blue = Color(0xFF3FA9FF)
    val Brick = Color(0xFF3A2A26)
}

/** A cactus in a cowboy hat: the Western mascot. */
private fun DrawScope.westernCactusMascot(t: Float) {
    val w = size.width
    val h = size.height
    val sway = sin(t * TAU_F * 0.8f) * 6f
    rotate(sway, Offset(w * 0.5f, h * 0.95f)) {
        westernCactus(Offset(w * 0.5f, h * 0.95f), h * 0.7f, Ws.Cactus)
        // Face.
        drawCircle(Ws.Dusk, w * 0.025f, Offset(w * 0.47f, h * 0.45f))
        drawCircle(Ws.Dusk, w * 0.025f, Offset(w * 0.53f, h * 0.45f))
        drawArc(Ws.Dusk, 20f, 140f, false, Offset(w * 0.46f, h * 0.47f), Size(w * 0.08f, h * 0.05f), style = Stroke(1.6f * density, cap = StrokeCap.Round))
        // Hat.
        drawOval(Color(0xFF8A5A33), Offset(w * 0.3f, h * 0.24f), Size(w * 0.4f, h * 0.08f))
        drawRoundRect(Color(0xFF8A5A33), Offset(w * 0.39f, h * 0.12f), Size(w * 0.22f, h * 0.15f), CornerRadius(w * 0.05f))
        drawRect(Ws.Gold, Offset(w * 0.39f, h * 0.22f), Size(w * 0.22f, h * 0.03f))
    }
}

/** A saguaro on [base]. */
private fun DrawScope.westernCactus(base: Offset, h: Float, color: Color) {
    val tw = h * 0.16f
    drawRoundRect(color, Offset(base.x - tw / 2f, base.y - h), Size(tw, h), CornerRadius(tw / 2f))
    drawRoundRect(color, Offset(base.x - tw * 1.9f, base.y - h * 0.62f), Size(tw * 0.9f, h * 0.3f), CornerRadius(tw / 2f))
    drawRoundRect(color, Offset(base.x - tw * 1.9f, base.y - h * 0.4f), Size(tw * 1.6f, tw * 0.8f), CornerRadius(tw / 2f))
    drawRoundRect(color, Offset(base.x + tw * 1.0f, base.y - h * 0.78f), Size(tw * 0.9f, h * 0.36f), CornerRadius(tw / 2f))
    drawRoundRect(color, Offset(base.x + tw * 0.3f, base.y - h * 0.48f), Size(tw * 1.6f, tw * 0.8f), CornerRadius(tw / 2f))
}

/** Desert Western: dusk over red mesas, saguaros, old wood and wanted-poster paper. */
private object Ws {
    val Dusk = Color(0xFF24150F)
    val Card = Color(0xFF331F16)
    val Raised = Color(0xFF42291D)
    val Ink = Color(0xFFF6E7C8)
    val Muted = Color(0xFFCDB592)
    val Faint = Color(0xFFAE9675)
    val Line = Color(0xFF4A3022)
    val Orange = Color(0xFFE5803A)
    val Gold = Color(0xFFF2C14E)
    val Cactus = Color(0xFF6E9B53)
    val Paper = Color(0xFFEAD7AE)
    val Mesa = Color(0xFF8E3B24)
}

/** An owl conductor waving a baton: the Classical mascot. */
private fun DrawScope.classicalOwlMascot(t: Float) {
    val w = size.width
    val h = size.height
    val wave = sin(t * TAU_F * 0.9f)
    val c = Offset(w * 0.46f, h * 0.58f)
    // Body.
    drawOval(Color(0xFF7A5A3E), Offset(c.x - w * 0.26f, c.y - h * 0.3f), Size(w * 0.52f, h * 0.66f))
    drawOval(Color(0xFFE8D3B0), Offset(c.x - w * 0.16f, c.y - h * 0.02f), Size(w * 0.32f, h * 0.34f))
    for (k in 0 until 3) drawArc(Color(0xFFB89A74), 20f, 140f, false, Offset(c.x - w * 0.07f - k * w * 0.0f, c.y + h * (0.04f + 0.08f * k)), Size(w * 0.14f, h * 0.06f), style = Stroke(1.2f * density))
    // Ear tufts.
    for (s in listOf(-1f, 1f)) {
        val tuft = Path().apply { moveTo(c.x + s * w * 0.2f, c.y - h * 0.24f); lineTo(c.x + s * w * 0.27f, c.y - h * 0.38f); lineTo(c.x + s * w * 0.1f, c.y - h * 0.28f); close() }
        drawPath(tuft, Color(0xFF7A5A3E))
    }
    // Eyes (round glasses).
    for (s in listOf(-1f, 1f)) {
        val e = Offset(c.x + s * w * 0.1f, c.y - h * 0.14f)
        drawCircle(Cl.Ivory, w * 0.09f, e)
        drawCircle(Cl.Gold, w * 0.09f, e, style = Stroke(1.6f * density))
        drawCircle(Color(0xFF2A1A10), w * 0.04f, e)
        drawCircle(Color.White, w * 0.012f, Offset(e.x + w * 0.012f, e.y - w * 0.012f))
    }
    val beak = Path().apply { moveTo(c.x - w * 0.03f, c.y - h * 0.06f); lineTo(c.x + w * 0.03f, c.y - h * 0.06f); lineTo(c.x, c.y + h * 0.0f); close() }
    drawPath(beak, Cl.Gold)
    // Bow tie.
    val bt = Offset(c.x, c.y + h * 0.04f)
    drawPath(Path().apply { moveTo(bt.x, bt.y); lineTo(bt.x - w * 0.07f, bt.y - h * 0.035f); lineTo(bt.x - w * 0.07f, bt.y + h * 0.035f); close() }, Cl.Red)
    drawPath(Path().apply { moveTo(bt.x, bt.y); lineTo(bt.x + w * 0.07f, bt.y - h * 0.035f); lineTo(bt.x + w * 0.07f, bt.y + h * 0.035f); close() }, Cl.Red)
    // Wing with a baton.
    val shoulder = Offset(c.x + w * 0.22f, c.y - h * 0.02f)
    rotate(-30f + 35f * wave, shoulder) {
        drawOval(Color(0xFF5E4430), Offset(shoulder.x - w * 0.04f, shoulder.y - h * 0.04f), Size(w * 0.2f, h * 0.1f))
        drawLine(Cl.Ivory, Offset(shoulder.x + w * 0.14f, shoulder.y), Offset(shoulder.x + w * 0.34f, shoulder.y - h * 0.08f), 2f * density, StrokeCap.Round)
    }
}

/** Classical Concert Hall: deep velvet, ivory and gilt, a chandelier and an owl conductor. */
private object Cl {
    val Velvet = Color(0xFF1C0A0E)
    val Card = Color(0xFF2A1217)
    val Raised = Color(0xFF381A20)
    val Ivory = Color(0xFFF5EBDD)
    val Muted = Color(0xFFCDBBA8)
    val Faint = Color(0xFFAE9A88)
    val Line = Color(0xFF452128)
    val Gold = Color(0xFFD9B45A)
    val Red = Color(0xFF9E2235)
    val Pale = Color(0xFFF2DFA6)
}

/** A steady pseudo-random 0..1 for item [k] (so scenery doesn't jump between frames). */
private fun srnd(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

private const val TAU_F = (2.0 * PI).toFloat()

/** Plain stroke helper. */
private fun stroke(w: Float, round: Boolean = true) = Stroke(w, cap = if (round) StrokeCap.Round else StrokeCap.Butt)

/** A [points]-pointed star. */
private fun starPath(c: Offset, outer: Float, inner: Float, points: Int = 5, rotDeg: Float = -90f): Path = Path().apply {
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else inner
        val a = (rotDeg + i * 180f / points) * PI.toFloat() / 180f
        val p = Offset(c.x + cos(a) * r, c.y + sin(a) * r)
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

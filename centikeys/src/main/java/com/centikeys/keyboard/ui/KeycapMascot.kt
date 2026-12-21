package com.centikeys.keyboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centikeys.keyboard.KeyboardPalette
import kotlin.math.abs
import kotlin.math.sin

/**
 * CentiKeys' mascot, for the keyboard's own themes: a hopping keycap with dot eyes and the theme's
 * accent light on its corner, drawn in that theme's colours. Original art.
 */
@Composable
fun KeycapMascot(palette: KeyboardPalette, modifier: Modifier = Modifier, size: Dp = 48.dp, animate: Boolean = true) {
    val time = remember { mutableFloatStateOf(0.4f) }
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
    Canvas(modifier.size(size)) { keycapMascot(time.floatValue, palette) }
}

fun DrawScope.keycapMascot(t: Float, palette: KeyboardPalette) {
    val w = size.width
    val h = size.height
    val key = Color(palette.key).copy(alpha = 1f)
    val ink = Color(palette.keyText).copy(alpha = 1f)
    val accent = Color(palette.accent).copy(alpha = 1f)
    val edge = Color(palette.border).copy(alpha = 1f)
    val hop = abs(sin(t * 3.2f))
    val lift = hop * h * 0.1f
    // Shadow shrinks as it hops.
    drawOval(Color.Black.copy(alpha = 0.22f), Offset(w * (0.26f + 0.06f * hop), h * 0.86f), Size(w * (0.48f - 0.12f * hop), h * 0.07f))
    rotate(sin(t * 1.6f) * 6f, Offset(w / 2f, h * 0.8f)) {
        val top = h * 0.2f - lift
        val bodyH = h * 0.58f * (1f - 0.05f * (1f - hop))
        val left = w * 0.2f
        val bw = w * 0.6f
        // Keycap skirt, then the lighter top face.
        drawRoundRect(lerpTo(key, Color.Black, 0.25f), Offset(left, top + bodyH * 0.08f), Size(bw, bodyH), CornerRadius(w * 0.14f))
        drawRoundRect(key, Offset(left + bw * 0.06f, top), Size(bw * 0.88f, bodyH * 0.86f), CornerRadius(w * 0.12f))
        drawRoundRect(edge, Offset(left + bw * 0.06f, top), Size(bw * 0.88f, bodyH * 0.86f), CornerRadius(w * 0.12f), style = Stroke(w * 0.025f))
        // Dot eyes that blink now and then, and a small smile.
        val blink = ((t * 0.45f) % 1f) > 0.93f
        val eyeY = top + bodyH * 0.38f
        for (s in listOf(-1f, 1f)) {
            val c = Offset(w / 2f + s * bw * 0.17f, eyeY)
            if (blink) drawLine(ink, Offset(c.x - w * 0.035f, c.y), Offset(c.x + w * 0.035f, c.y), w * 0.03f, StrokeCap.Round)
            else drawCircle(ink, w * 0.045f, c)
        }
        drawArc(
            ink, 20f, 140f, false,
            Offset(w / 2f - bw * 0.13f, eyeY + bodyH * 0.06f), Size(bw * 0.26f, bodyH * 0.2f),
            style = Stroke(w * 0.028f, cap = StrokeCap.Round),
        )
        // The accent light on the corner, breathing.
        val glow = 0.6f + 0.4f * sin(t * 4f)
        val dot = Offset(left + bw * 0.8f, top + bodyH * 0.16f)
        drawCircle(accent.copy(alpha = 0.3f * glow), w * 0.08f, dot)
        drawCircle(accent, w * 0.04f, dot)
    }
}

private fun lerpTo(a: Color, b: Color, f: Float) = androidx.compose.ui.graphics.lerp(a, b, f)

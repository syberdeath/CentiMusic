package com.centimusic.messages.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centimusic.messages.ui.theme.NmTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * Heads-up-display details layered over the Nothing base: thin rings with tick marks, corner
 * brackets, a soft accent glow and a live status line. Used sparingly so text stays the focus.
 */

/** Four L-shaped corner marks, like a targeting frame. */
fun Modifier.hudBrackets(color: Color, length: Dp = 12.dp, stroke: Dp = 1.5.dp, inset: Dp = 0.dp): Modifier = drawWithContent {
    drawContent()
    val l = length.toPx()
    val w = stroke.toPx()
    val i = inset.toPx() + w / 2
    val r = size.width - i
    val b = size.height - i
    fun line(a: Offset, z: Offset) = drawLine(color, a, z, w, StrokeCap.Round)
    line(Offset(i, i), Offset(i + l, i)); line(Offset(i, i), Offset(i, i + l))
    line(Offset(r, i), Offset(r - l, i)); line(Offset(r, i), Offset(r, i + l))
    line(Offset(i, b), Offset(i + l, b)); line(Offset(i, b), Offset(i, b - l))
    line(Offset(r, b), Offset(r - l, b)); line(Offset(r, b), Offset(r, b - l))
}

/** A faint accent glow falling from the top of the screen. */
fun Modifier.hudGlow(color: Color, strength: Float = 0.14f): Modifier = drawBehind {
    drawRect(
        Brush.radialGradient(
            listOf(color.copy(alpha = strength), Color.Transparent),
            center = Offset(size.width * 0.5f, 0f),
            radius = size.width * 0.95f,
        ),
    )
}

/**
 * Avatar as a dial: tick marks around a ring, initials in dot-matrix in the middle. An active
 * conversation (unread) gets a glowing accent arc.
 */
@Composable
fun RingAvatar(name: String, modifier: Modifier = Modifier, size: Dp = 52.dp, active: Boolean = false) {
    val c = NmTheme.colors
    val words = name.split(' ', '-', '_').filter { w -> w.firstOrNull()?.isLetter() == true }
    val initials = if (words.isEmpty()) "#" else words.take(2).joinToString("") { it.first().uppercase() }
    // A per-person rotation, so rings don't all look identical.
    val start = (name.hashCode().mod(12)) * 30f

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val outer = this.size.minDimension / 2
            val center = Offset(this.size.width / 2, this.size.height / 2)
            // Ticks.
            val ticks = 36
            for (k in 0 until ticks) {
                val a = (k * 360f / ticks) * PI.toFloat() / 180f
                val long = k % 9 == 0
                val r1 = outer - (if (long) 4.dp.toPx() else 2.5.dp.toPx())
                drawLine(
                    c.textTertiary.copy(alpha = if (long) 0.7f else 0.35f),
                    Offset(center.x + cos(a) * r1, center.y + sin(a) * r1),
                    Offset(center.x + cos(a) * outer, center.y + sin(a) * outer),
                    strokeWidth = 1.dp.toPx(),
                )
            }
            // Inner disc and ring.
            val inner = outer - 6.dp.toPx()
            drawCircle(c.surfaceHigh, inner, center)
            drawCircle(c.divider, inner, center, style = Stroke(1.dp.toPx()))
            if (active) {
                val arcR = outer - 1.5.dp.toPx()
                val topLeft = Offset(center.x - arcR, center.y - arcR)
                val arcSize = Size(arcR * 2, arcR * 2)
                drawArc(c.accent.copy(alpha = 0.25f), start, 250f, false, topLeft, arcSize, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
                drawArc(c.accent, start, 250f, false, topLeft, arcSize, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round))
            }
        }
        val fs = (size.value * 0.3f).sp
        Text(initials, style = NmTheme.type.avatar.copy(fontSize = fs, lineHeight = fs), color = c.textPrimary)
    }
}

/** False in screenshot tests: a looping animation never lets the UI settle for a capture. */
val LocalHudMotion = staticCompositionLocalOf { true }

/** A dot that slowly breathes: "live". */
@Composable
fun PulseDot(modifier: Modifier = Modifier, size: Dp = 7.dp, color: Color = NmTheme.colors.accent) {
    if (!LocalHudMotion.current) {
        Canvas(modifier.size(size * 2)) {
            drawCircle(color.copy(alpha = 0.22f), this.size.minDimension / 2)
            drawCircle(color, size.toPx() / 2)
        }
        return
    }
    val a by rememberInfiniteTransition(label = "pulse").animateFloat(
        initialValue = 1f, targetValue = 0.25f,
        animationSpec = infiniteRepeatable(tween(1_400, easing = LinearEasing), RepeatMode.Reverse),
        label = "alpha",
    )
    Canvas(modifier.size(size * 2)) {
        drawCircle(color.copy(alpha = 0.22f * a), this.size.minDimension / 2)
        drawCircle(color.copy(alpha = 0.5f + 0.5f * a), size.toPx() / 2)
    }
}

/** Mono status readout: "● ONLINE · 3 UNREAD". */
@Composable
fun StatusLine(text: String, modifier: Modifier = Modifier, live: Boolean = true) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        if (live) PulseDot() else SignalDot(color = NmTheme.colors.textTertiary)
        Spacer(Modifier.width(6.dp))
        Text(text, style = NmTheme.type.mono, color = NmTheme.colors.textSecondary)
    }
}

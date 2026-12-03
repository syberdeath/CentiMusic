package com.centimusic.messages.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.sin

/** Three dots lighting up in turn, like a dot-matrix "…". */
@Composable
fun TypingDots(color: Color, modifier: Modifier = Modifier, dot: Dp = 6.dp) {
    val t by rememberInfiniteTransition(label = "typing").animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_100, easing = LinearEasing), RepeatMode.Restart),
        label = "phase",
    )
    Canvas(modifier.size(width = dot * 5, height = dot * 1.6f)) {
        val r = dot.toPx() / 2
        val gap = dot.toPx() * 2
        for (i in 0..2) {
            val wave = sin(((t - i * 0.18f) * 2 * PI).toFloat()).coerceAtLeast(0f)
            drawCircle(
                color.copy(alpha = 0.25f + 0.75f * wave),
                radius = r,
                center = Offset(r + i * gap, size.height / 2 - wave * r * 0.5f),
            )
        }
    }
}

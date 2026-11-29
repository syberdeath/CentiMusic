package com.centikeys.settings

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.sin

/**
 * "CentiKeys" typed out letter by letter (once per screen), then a band of [accent] light sweeping
 * across the letters on a loop.
 */
@Composable
fun AnimatedWordmark(text: String, style: TextStyle, color: Color, accent: Color, modifier: Modifier = Modifier) {
    var shown by rememberSaveable { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (shown < text.length) {
            delay(75)
            shown++
        }
    }
    val transition = rememberInfiniteTransition(label = "wordmark")
    val sweep by transition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(tween(2800, delayMillis = 600, easing = LinearEasing)),
        label = "sweep",
    )
    val cursor by transition.animateFloat(
        initialValue = 1f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(450, easing = LinearEasing), RepeatMode.Reverse),
        label = "cursor",
    )
    val typing = shown < text.length
    Row(modifier.semantics { contentDescription = text }, verticalAlignment = Alignment.CenterVertically) {
        Text(
            text.take(shown),
            style = style,
            color = color,
            maxLines = 1,
            modifier = Modifier
                // Offscreen so the light only lands on the letters' dots.
                .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                .drawWithContent {
                    drawContent()
                    if (!typing) {
                        val x = sweep * size.width
                        val band = size.width * 0.28f
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color.Transparent, accent, Color.Transparent),
                                start = Offset(x - band, 0f),
                                end = Offset(x + band, size.height * 0.4f),
                            ),
                            blendMode = BlendMode.SrcAtop,
                        )
                    }
                },
        )
        if (typing) {
            Spacer(Modifier.width(3.dp))
            Box(
                Modifier
                    .width(3.dp)
                    .height(22.dp)
                    .graphicsLayer { alpha = cursor }
                    .background(accent),
            )
        }
    }
}

/** The dotted "C" mark with its dots lighting up in turn around the letter, and the red dot breathing. */
@Composable
fun AnimatedDotLogo(dot: Color, accent: Color, modifier: Modifier = Modifier) {
    val pattern = listOf(".###.", "#...#", "#....", "#....", "#....", "#...#", ".###.")
    // Dots in drawing order around the C: top right, across the top, down the side, along the bottom.
    val path = listOf(1 to 4, 0 to 3, 0 to 2, 0 to 1, 1 to 0, 2 to 0, 3 to 0, 4 to 0, 5 to 0, 6 to 1, 6 to 2, 6 to 3, 5 to 4)
    val transition = rememberInfiniteTransition(label = "logo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing)),
        label = "phase",
    )
    Canvas(modifier) {
        val step = size.height / pattern.size
        val r = step * 0.36f
        val left = (size.width - step * 5.6f) / 2
        path.forEachIndexed { i, (row, col) ->
            // A bright head travels around the letter with a fading tail.
            var d = phase - i.toFloat() / path.size
            if (d < 0) d += 1f
            val glow = (1f - d * 2.2f).coerceIn(0f, 1f)
            drawCircle(dot.copy(alpha = 0.35f + 0.65f * glow), r * (1f + 0.25f * glow), Offset(left + step * (col + 0.5f), step * (row + 0.5f)))
        }
        val breathe = 0.6f + 0.4f * ((sin(phase * 2 * PI * 2) + 1) / 2).toFloat()
        drawCircle(accent.copy(alpha = breathe), r * 1.15f * (0.9f + 0.2f * breathe), Offset(left + step * 5.3f, step * 0.5f))
    }
}

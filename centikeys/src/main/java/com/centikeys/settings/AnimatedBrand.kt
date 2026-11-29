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
import com.centikeys.keyboard.ui.KeyboardMark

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

/**
 * The CentiKeys keyboard mark, alive: a light runs around the dotted outline, keys light up one
 * after another as if being typed, and the red key breathes.
 */
@Composable
fun AnimatedDotLogo(dot: Color, accent: Color, modifier: Modifier = Modifier) {
    val outline = KeyboardMark.outline
    val keys = KeyboardMark.cells('k')
    val space = KeyboardMark.cells('s')
    val red = KeyboardMark.cells('R')
    // Order the keys are "typed" in; a fixed shuffle so it looks like real typing.
    val typing = listOf(0, 4, 2, 5, 1, 3)
    val transition = rememberInfiniteTransition(label = "logo")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = LinearEasing)),
        label = "phase",
    )
    Canvas(modifier) {
        val step = minOf(size.width / KeyboardMark.columns, size.height / KeyboardMark.rows.size)
        val r = step * 0.34f
        val left = (size.width - step * KeyboardMark.columns) / 2
        val top = (size.height - step * KeyboardMark.rows.size) / 2
        fun center(cell: Pair<Int, Int>) = Offset(left + step * (cell.second + 0.5f), top + step * (cell.first + 0.5f))

        // Outline: a bright head with a fading tail circling the frame.
        outline.forEachIndexed { i, cell ->
            var d = phase - i.toFloat() / outline.size
            if (d < 0) d += 1f
            val glow = (1f - d * 4f).coerceIn(0f, 1f)
            drawCircle(dot.copy(alpha = 0.4f + 0.6f * glow), r * (1f + 0.2f * glow), center(cell))
        }
        // Keys: each one flashes in turn, like a key press.
        keys.forEachIndexed { i, cell ->
            val slot = typing.indexOf(i).coerceAtLeast(0)
            var d = phase * keys.size - slot
            if (d < 0) d += keys.size
            val press = (1f - d * 1.5f).coerceIn(0f, 1f)
            drawCircle(dot.copy(alpha = 0.45f + 0.55f * press), r * (1f + 0.35f * press), center(cell))
        }
        // Space bar: lights after the last key.
        val spaceGlow = (1f - kotlin.math.abs(phase - 0.97f) * 8f).coerceIn(0f, 1f)
        space.forEach { drawCircle(dot.copy(alpha = 0.45f + 0.55f * spaceGlow), r, center(it)) }
        // The red key breathes.
        val breathe = 0.6f + 0.4f * ((sin(phase * 2 * PI * 2) + 1) / 2).toFloat()
        red.forEach { drawCircle(accent.copy(alpha = breathe), r * 1.2f * (0.9f + 0.2f * breathe), center(it)) }
    }
}

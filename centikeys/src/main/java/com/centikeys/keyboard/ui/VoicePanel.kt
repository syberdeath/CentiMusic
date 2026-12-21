package com.centikeys.keyboard.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centikeys.keyboard.ToolbarAction
import com.centikeys.ui.theme.DotFamily
import com.centikeys.ui.theme.NmIcons
import com.centikeys.ui.theme.SansFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** What the voice panel shows. [level] is the voice loudness, 0..1. */
data class VoiceUi(
    val listening: Boolean = false,
    val level: Float = 0f,
    val partial: String = "",
    val status: String = "STARTING",
    val error: String? = null,
)

/**
 * Voice typing, HUD style: a glowing core with rotating arc segments, a ring of dots that
 * answers the voice level, and a slow tick ring, with the words appearing as they're heard.
 */
@Composable
internal fun VoicePanel(
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    voice: VoiceUi,
    onToolbar: (ToolbarAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = colors.accent
    val spinner = rememberInfiniteTransition(label = "voice")
    val angle by spinner.animateFloat(0f, 360f, infiniteRepeatable(tween(7_000, easing = LinearEasing)), label = "angle")
    val blink by spinner.animateFloat(0.25f, 1f, infiniteRepeatable(tween(520), RepeatMode.Reverse), label = "blink")
    val level by animateFloatAsState(if (voice.listening) voice.level else 0f, tween(110), label = "level")

    Column(modifier.fillMaxWidth()) {
        PressableBox(
            onClick = { if (!voice.listening) onToolbar(ToolbarAction.VoiceRetry) },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            label = if (voice.listening) "Listening" else "Tap to talk",
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val c = center
                val core = size.minDimension * 0.13f
                val live = if (voice.listening) 1f else 0.35f
                // Outer pulse with the voice.
                drawCircle(
                    Brush.radialGradient(
                        listOf(accent.copy(alpha = 0.28f * live * (0.4f + level)), Color.Transparent),
                        center = c,
                        radius = core * (2.4f + level * 1.6f),
                    ),
                    radius = core * (2.4f + level * 1.6f),
                    center = c,
                )
                // Tick ring, turning slowly the other way.
                rotate(-angle * 0.5f, c) {
                    val r = core * 3.1f
                    for (i in 0 until 72) {
                        val a = i * (2 * PI / 72)
                        val long = i % 6 == 0
                        val inner = r - if (long) core * 0.28f else core * 0.12f
                        drawLine(
                            accent.copy(alpha = (if (long) 0.6f else 0.25f) * live),
                            Offset(c.x + cos(a).toFloat() * inner, c.y + sin(a).toFloat() * inner),
                            Offset(c.x + cos(a).toFloat() * r, c.y + sin(a).toFloat() * r),
                            1.dp.toPx(),
                        )
                    }
                }
                // Dot ring that lights with the voice, in a travelling wave.
                val dotR = core * 2.35f
                val rad = angle * (PI / 180)
                for (i in 0 until 40) {
                    val a = i * (2 * PI / 40)
                    val wave = ((sin(i * 0.9 + rad * 4) + 1) / 2).toFloat()
                    val lit = (0.18f + 0.82f * level * wave) * live
                    drawCircle(
                        if (lit > 0.55f) accent else colors.text.copy(alpha = 0.25f + lit * 0.5f),
                        radius = 1.6.dp.toPx() + level * wave * 1.6.dp.toPx(),
                        center = Offset(c.x + cos(a).toFloat() * dotR, c.y + sin(a).toFloat() * dotR),
                    )
                }
                // Three arc segments around the core.
                rotate(angle, c) {
                    val r = core * 1.65f
                    for (k in 0 until 3) {
                        drawArc(
                            accent.copy(alpha = 0.85f * live),
                            startAngle = k * 120f,
                            sweepAngle = 70f + level * 30f,
                            useCenter = false,
                            topLeft = Offset(c.x - r, c.y - r),
                            size = Size(r * 2, r * 2),
                            style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }
                }
                // The core.
                drawCircle(accent.copy(alpha = 0.25f * live), core * (1.15f + level * 0.25f), c)
                drawCircle(accent.copy(alpha = if (voice.listening) 0.95f else 0.5f), core, c)
                drawCircle(Color.Black.copy(alpha = 0.25f), core * 0.62f, c, style = Stroke(1.dp.toPx()))
            }
            Icon(
                NmIcons.Mic,
                contentDescription = null,
                tint = colors.onAccent,
                modifier = Modifier.size(metrics.keyHeight * 0.5f),
            )
        }
        // Status, then the words as they're heard.
        val status = voice.error ?: if (voice.listening) voice.status else "TAP TO TALK"
        Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(6.dp)
                    .graphicsLayer { alpha = if (voice.listening) blink else 0.4f }
                    .background(if (voice.error != null) colors.text else accent, RoundedCornerShape(50)),
            )
            Text(
                "  $status",
                style = TextStyle(fontFamily = DotFamily, fontSize = 13.sp, letterSpacing = 0.12.sp),
                color = if (voice.error != null) colors.text.copy(alpha = 0.8f) else accent,
                maxLines = 1,
            )
        }
        Text(
            voice.partial.ifEmpty { "Say “new line”, “delete that” or “send”" },
            style = TextStyle(fontFamily = SansFamily, fontSize = 15.sp, textAlign = TextAlign.Center),
            color = if (voice.partial.isEmpty()) colors.text.copy(alpha = 0.45f) else colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.fillMaxWidth().height(44.dp).padding(horizontal = 16.dp, vertical = 4.dp),
        )
        Row(
            Modifier.fillMaxWidth().height(metrics.keyHeight),
            horizontalArrangement = Arrangement.spacedBy(metrics.keyGap),
        ) {
            VoiceButton("ABC", colors, Modifier.weight(1f)) { onToolbar(ToolbarAction.VoiceStop) }
            VoiceButton(if (voice.listening) "STOP" else "TALK", colors, Modifier.weight(2f), accentFill = true) {
                onToolbar(if (voice.listening) ToolbarAction.VoiceStop else ToolbarAction.VoiceRetry)
            }
        }
    }
}

@Composable
private fun VoiceButton(label: String, colors: KeyboardColors, modifier: Modifier, accentFill: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(12.dp)
    PressableBox(
        onClick = onClick,
        modifier = modifier
            .fillMaxHeight()
            .clip(shape)
            .background(if (accentFill) colors.accent else colors.functionKey, shape)
            .border(1.dp, colors.border.copy(alpha = 0.5f), shape),
        label = label,
    ) {
        Text(
            label,
            style = TextStyle(fontFamily = DotFamily, fontSize = 15.sp, letterSpacing = 0.1.sp),
            color = if (accentFill) colors.onAccent else colors.text,
        )
    }
}

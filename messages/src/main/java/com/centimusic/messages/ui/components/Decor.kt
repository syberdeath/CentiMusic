package com.centimusic.messages.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Scene

/** Clickable that shrinks a little while pressed: the app's button feel. */
fun Modifier.pressable(enabled: Boolean = true, label: String? = null, onClick: () -> Unit): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.94f else 1f, spring(dampingRatio = 0.5f, stiffness = 900f), label = "press")
    this
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .clickable(source, indication = androidx.compose.material3.ripple(), enabled = enabled, onClickLabel = label, onClick = onClick)
}

/** A plain icon button, as in the reference's top bars. */
@Composable
fun TopIcon(icon: ImageVector, description: String, onClick: () -> Unit, modifier: Modifier = Modifier, tint: Color = NmTheme.colors.textPrimary) {
    Box(
        modifier
            .size(44.dp)
            .clip(CircleShape)
            .pressable(onClick = onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(24.dp))
    }
}

/** Red LED count badge. It pulses gently when [live]. */
@Composable
fun LedBadge(count: Int, modifier: Modifier = Modifier, live: Boolean = true) {
    val c = NmTheme.colors
    val glow by loop(1_600, still = 0.5f, reverse = true)
    val g = if (live) glow else 0.5f
    val led = c.accent
    Box(
        modifier
            .sizeIn(minWidth = 20.dp, minHeight = 20.dp)
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(listOf(led.copy(alpha = 0.45f * g), Color.Transparent)),
                    radius = size.minDimension * (0.75f + 0.25f * g),
                )
            }
            .clip(CircleShape)
            .background(led)
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            if (count > 99) "99+" else count.toString(),
            color = c.onAccent,
            fontSize = 11.sp,
            lineHeight = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

/**
 * The thin mechanical lines along the bottom edge of each screen: red at the corners, a gold
 * bracket in the middle.
 */
@Composable
fun TechLines(modifier: Modifier = Modifier, height: Dp = 10.dp) {
    val c = NmTheme.colors
    Canvas(modifier.fillMaxWidth().height(height)) {
        val w = size.width
        val h = size.height
        val stroke = 1.6.dp.toPx()
        val y = h - stroke
        // CentiMusic's other themes: a plain rule in their own colours, no HUD brackets.
        when (c.scene) {
            Scene.EMO -> {
                drawLine(Brush.horizontalGradient(listOf(Color.Transparent, c.accent.copy(alpha = 0.7f), Color.Transparent)), Offset(0f, y), Offset(w, y), 1.dp.toPx())
                return@Canvas
            }
            Scene.ZEN -> {
                drawLine(c.divider, Offset(w * 0.1f, y), Offset(w * 0.9f, y), 1.dp.toPx())
                drawCircle(c.accent.copy(alpha = 0.7f), 2.dp.toPx(), Offset(w / 2f, y))
                return@Canvas
            }
            Scene.REGGAE -> {
                drawLine(Brush.horizontalGradient(listOf(RgRed, RgGold, RgGreen)), Offset(0f, y), Offset(w, y), stroke, alpha = 0.8f)
                return@Canvas
            }
            Scene.NOTHING -> {
                // A dotted rule with one red dot.
                var x = 0f
                val step = 6.dp.toPx()
                while (x <= w) {
                    drawCircle(c.textPrimary.copy(alpha = 0.35f), 1.dp.toPx(), Offset(x, y))
                    x += step
                }
                drawCircle(c.accent, 2.5.dp.toPx(), Offset(w / 2f, y))
                return@Canvas
            }
            Scene.NEON -> {
                val b = Brush.horizontalGradient(listOf(Color(0xFFFF2BD6), Color(0xFF8A5CFF), Color(0xFF21E6FF)))
                drawLine(b, Offset(0f, y), Offset(w, y), stroke * 3f, alpha = 0.2f)
                drawLine(b, Offset(0f, y), Offset(w, y), stroke)
                return@Canvas
            }
            Scene.CAFE -> {
                // A row of coffee beans along a soft rule.
                drawLine(c.divider, Offset(w * 0.08f, y), Offset(w * 0.92f, y), 1.dp.toPx())
                for (k in -1..1) {
                    val bx = w / 2f + k * 12.dp.toPx()
                    drawOval(c.accent.copy(alpha = 0.8f), Offset(bx - 3.dp.toPx(), y - 2.dp.toPx()), androidx.compose.ui.geometry.Size(6.dp.toPx(), 4.dp.toPx()))
                }
                return@Canvas
            }
            Scene.GALAXY -> {
                val b = Brush.horizontalGradient(listOf(Color.Transparent, Color(0xFFB65CFF), Color(0xFF5CC8FF), Color.Transparent))
                drawLine(b, Offset(0f, y), Offset(w, y), stroke)
                drawCircle(Color.White, 2.dp.toPx(), Offset(w / 2f, y))
                return@Canvas
            }
            Scene.JAZZ -> {
                // Art-deco: a gold double rule with a diamond in the middle.
                drawLine(c.accent.copy(alpha = 0.7f), Offset(w * 0.1f, y), Offset(w * 0.9f, y), 1.dp.toPx())
                drawLine(c.accent.copy(alpha = 0.35f), Offset(w * 0.2f, y - 3.dp.toPx()), Offset(w * 0.8f, y - 3.dp.toPx()), 1.dp.toPx())
                val d = 3.dp.toPx()
                drawPath(Path().apply { moveTo(w / 2f, y - d * 2f); lineTo(w / 2f + d, y - d); lineTo(w / 2f, y); lineTo(w / 2f - d, y - d); close() }, c.accent)
                return@Canvas
            }
            Scene.OCEAN -> {
                // A gentle wave.
                val p = Path()
                var x = 0f
                p.moveTo(0f, y - 2.dp.toPx())
                while (x <= w) { p.lineTo(x, y - 2.dp.toPx() + kotlin.math.sin(x / w * 12f * kotlin.math.PI.toFloat()) * 2.dp.toPx()); x += 4f }
                drawPath(p, c.accent.copy(alpha = 0.75f), style = androidx.compose.ui.graphics.drawscope.Stroke(1.4.dp.toPx()))
                return@Canvas
            }
            Scene.ARCADE, Scene.SYNTH, Scene.FOREST, Scene.WINTER, Scene.CASSETTE, Scene.ROCK, Scene.GRAFFITI, Scene.KAWAII, Scene.WESTERN, Scene.CLASSICAL, Scene.CLOVER, Scene.WALLPAPER -> {
                // The theme's accent fading into its second colour, with a dot in the middle.
                drawLine(Brush.horizontalGradient(listOf(Color.Transparent, c.accent, c.gold, Color.Transparent)), Offset(0f, y), Offset(w, y), 1.4.dp.toPx())
                drawCircle(c.accent, 2.5.dp.toPx(), Offset(w / 2f, y))
                return@Canvas
            }
            Scene.SUITE -> Unit
        }
        // Red corner runs, each with a slanted end.
        drawLine(c.accent.copy(alpha = 0.8f), Offset(0f, y), Offset(w * 0.16f, y), stroke)
        drawLine(c.accent.copy(alpha = 0.8f), Offset(w * 0.16f, y), Offset(w * 0.19f, h * 0.35f), stroke)
        drawLine(c.accent.copy(alpha = 0.8f), Offset(w, y), Offset(w * 0.84f, y), stroke)
        drawLine(c.accent.copy(alpha = 0.8f), Offset(w * 0.84f, y), Offset(w * 0.81f, h * 0.35f), stroke)
        // Gold bracket in the middle.
        val p = Path().apply {
            moveTo(w * 0.3f, y)
            lineTo(w * 0.33f, h * 0.3f)
            lineTo(w * 0.67f, h * 0.3f)
            lineTo(w * 0.7f, y)
        }
        drawPath(p, c.gold.copy(alpha = 0.7f), style = androidx.compose.ui.graphics.drawscope.Stroke(stroke))
    }
}

/** A short gold accent: a line with a dot, used beside section headings. */
@Composable
fun GoldTick(modifier: Modifier = Modifier) {
    val gold = NmTheme.colors.gold
    Canvas(modifier.size(width = 22.dp, height = 6.dp)) {
        val y = size.height / 2
        drawLine(gold, Offset(0f, y), Offset(size.width * 0.7f, y), 1.4.dp.toPx())
        drawCircle(gold, 1.8.dp.toPx(), Offset(size.width * 0.92f, y))
    }
}

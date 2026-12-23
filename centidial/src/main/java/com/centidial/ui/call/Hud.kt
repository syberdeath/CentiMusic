package com.centidial.ui.call

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Scene
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlinx.coroutines.delay
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** HUD corner brackets drawn in dots around whatever this modifies. */
fun Modifier.hudBrackets(color: Color, arm: Dp = 18.dp, alpha: Float = 0.6f): Modifier = drawBehind {
    val step = 4.dp.toPx()
    val r = 1.dp.toPx()
    val armPx = arm.toPx()
    val w = size.width
    val h = size.height
    fun line(x0: Float, y0: Float, dx: Float, dy: Float) {
        var d = 0f
        while (d <= armPx) {
            drawCircle(color, radius = r, center = Offset(x0 + dx * d, y0 + dy * d), alpha = alpha)
            d += step
        }
    }
    line(r, r, 1f, 0f); line(r, r, 0f, 1f)
    line(w - r, r, -1f, 0f); line(w - r, r, 0f, 1f)
    line(r, h - r, 1f, 0f); line(r, h - r, 0f, -1f)
    line(w - r, h - r, -1f, 0f); line(w - r, h - r, 0f, -1f)
}

/**
 * The connecting readout: a bracketed bar of dots with a scanner sweeping across it (red at its
 * head), "ESTABLISHING LINK" with a blinking cursor, and a sync counter.
 */
@Composable
fun HudLoader(label: String) {
    val colors = NmTheme.colors
    val transition = rememberInfiniteTransition(label = "loader")
    val scan by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "scan",
    )
    // Brackets, cursor and counter belong to JARVIS; the other themes show a plain line of dots.
    val jarvis = colors.scene == Scene.SUITE
    val pct by transition.animateFloat(
        initialValue = 0f, targetValue = 99f,
        animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing)),
        label = "pct",
    )
    val blink by transition.animateFloat(
        initialValue = 1f, targetValue = 0f,
        animationSpec = infiniteRepeatable(tween(450), RepeatMode.Reverse),
        label = "blink",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Canvas(
            Modifier
                .width(228.dp)
                .height(24.dp)
                .then(if (jarvis) Modifier.hudBrackets(colors.gold, arm = 7.dp, alpha = 0.8f) else Modifier),
        ) {
            val n = 22
            val pad = 12.dp.toPx()
            val span = size.width - 2 * pad
            for (i in 0 until n) {
                val f = i / (n - 1f)
                val d = abs(f - scan)
                val glow = (1f - d * 6f).coerceIn(0f, 1f)
                val head = d < 0.025f
                drawCircle(
                    if (head) colors.accent else colors.textPrimary,
                    radius = 1.6.dp.toPx() * (0.75f + 0.6f * glow),
                    center = Offset(pad + span * f, size.height / 2f),
                    alpha = if (head) 1f else 0.14f + 0.86f * glow,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label.uppercase(), style = NmTheme.type.dotCaption, color = colors.textSecondary)
            if (jarvis) Box(
                Modifier
                    .padding(start = 3.dp)
                    .size(width = 6.dp, height = 11.dp)
                    .alpha(blink)
                    .background(colors.accent),
            )
            if (jarvis) Spacer(Modifier.width(10.dp))
            if (jarvis) Text("%02d%%".format(pct.toInt()), style = NmTheme.type.dotCaption, color = colors.textPrimary)
        }
    }
}

/** Bracketed readout for the timer and states: "● 02:15", with a dot equalizer while [live]. */
@Composable
fun HudReadout(text: String, live: Boolean, alert: Boolean = false) {
    val colors = NmTheme.colors
    val transition = rememberInfiniteTransition(label = "readout")
    val blink by transition.animateFloat(
        initialValue = 1f, targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
        label = "blink",
    )
    val phase by transition.animateFloat(
        initialValue = 0f, targetValue = 2f * PI.toFloat(),
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearEasing)),
        label = "phase",
    )
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier
                .then(if (colors.scene == Scene.SUITE) Modifier.hudBrackets(if (alert) colors.accent else colors.gold, arm = 7.dp, alpha = 0.85f) else Modifier)
                .padding(horizontal = 18.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (live) {
                Box(
                    Modifier
                        .size(7.dp)
                        .alpha(blink)
                        .clip(CircleShape)
                        .background(colors.accent),
                )
                Spacer(Modifier.width(9.dp))
            }
            Text(
                text,
                style = NmTheme.type.label.copy(fontSize = 18.sp, lineHeight = 20.sp),
                color = if (alert) colors.accent else colors.textPrimary,
                maxLines = 1,
            )
        }
        if (live) {
            Spacer(Modifier.height(8.dp))
            Canvas(Modifier.size(width = 96.dp, height = 14.dp)) {
                val bars = 16
                val rows = 4
                val sx = size.width / bars
                val sy = size.height / rows
                for (b in 0 until bars) {
                    val level = 1 + ((sin(phase * 2f + b * 0.8f) + sin(phase * 3f + b * 1.9f) + 2f) / 4f * (rows - 1)).toInt()
                    for (r in 0 until rows) {
                        drawCircle(
                            colors.textPrimary,
                            radius = 1.1.dp.toPx(),
                            center = Offset(sx * (b + 0.5f), size.height - sy * (r + 0.5f)),
                            alpha = if (r < level) 0.8f else 0.1f,
                        )
                    }
                }
            }
        }
    }
}

/** A ticking HH:MM:SS clock readout. */
@Composable
fun HudClock(color: Color) {
    var now by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalTime.now()
            delay(1000L - System.currentTimeMillis() % 1000L)
        }
    }
    Text(
        now.format(DateTimeFormatter.ofPattern("HH:mm:ss")),
        style = NmTheme.type.dotCaption,
        color = color,
    )
}

/** A dotted ring with four ticks, the frame of each HUD button. Turns slowly when [spin]. */
@Composable
fun HudRing(size: Dp, color: Color, alpha: Float, spin: Boolean, modifier: Modifier = Modifier) {
    val turn by rememberInfiniteTransition(label = "ring").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "turn",
    )
    Canvas(modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f - 2.dp.toPx()
        val rot = if (spin) turn else 0f
        val count = 44
        for (k in 0 until count) {
            val deg = k * 360f / count + rot
            // Small gaps either side of each tick.
            val gap = (deg % 90f + 90f) % 90f
            if (gap < 4f || gap > 86f) continue
            val a = deg * PI.toFloat() / 180f
            drawCircle(color, radius = 0.9.dp.toPx(), center = Offset(c.x + r * cos(a), c.y + r * sin(a)), alpha = alpha)
        }
        for (k in 0 until 4) {
            val a = (k * 90f + rot) * PI.toFloat() / 180f
            for (j in 0 until 2) {
                val rr = r - j * 3.dp.toPx()
                drawCircle(color, radius = 1.2.dp.toPx(), center = Offset(c.x + rr * cos(a), c.y + rr * sin(a)), alpha = (alpha + 0.3f).coerceAtMost(1f))
            }
        }
    }
}

/** Three arcs of dots turning around the hang-up button in JARVIS; a ring spreading off it elsewhere. */
@Composable
fun HudHangRing(size: Dp, color: Color, modifier: Modifier = Modifier) {
    val jarvis = NmTheme.colors.scene == Scene.SUITE
    val turn by rememberInfiniteTransition(label = "hang").animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(5000, easing = LinearEasing)),
        label = "turn",
    )
    Canvas(modifier.size(size)) {
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        val r = this.size.minDimension / 2f - 2.dp.toPx()
        if (!jarvis) {
            for (k in 0 until 2) {
                val p = (turn / 180f + k * 0.5f) % 1f
                drawCircle(color, r * (0.80f + 0.20f * p), c, alpha = (1f - p) * 0.7f, style = Stroke(1.5.dp.toPx()))
            }
            return@Canvas
        }
        for (s in 0 until 3) {
            for (k in 0 until 14) {
                val deg = turn + s * 120f + k * 6f
                val a = deg * PI.toFloat() / 180f
                drawCircle(
                    color,
                    radius = 1.3.dp.toPx(),
                    center = Offset(c.x + r * cos(a), c.y + r * sin(a)),
                    alpha = 0.25f + 0.65f * (k / 13f),
                )
            }
        }
    }
}

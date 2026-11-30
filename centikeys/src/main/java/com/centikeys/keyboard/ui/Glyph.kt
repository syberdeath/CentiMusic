package com.centikeys.keyboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.flow.first
import com.centikeys.keyboard.GlyphStyle
import kotlin.math.exp

/** How lit one dot is (0..1) for a pulse of [age] (0..1) at [x]. */
private fun intensity(style: GlyphStyle, fx: Float, index: Int, p: GlyphState.Pulse, age: Float): Float {
    val fade = 1f - age
    return when (style) {
        // The light spreads outwards as it fades.
        GlyphStyle.RIPPLE -> {
            val d = (fx - p.x) / (0.05f + 0.12f * age)
            exp(-d * d) * fade
        }
        // Two bright heads race from the key to both edges.
        GlyphStyle.SWEEP -> {
            val travel = age * 1.1f
            val a = (fx - (p.x - travel)) / 0.035f
            val b = (fx - (p.x + travel)) / 0.035f
            val origin = (fx - p.x) / 0.04f
            maxOf(exp(-a * a), exp(-b * b), exp(-origin * origin) * 0.6f) * fade
        }
        // A scatter of dots near the key twinkles on and off.
        GlyphStyle.SPARKLE -> {
            val near = kotlin.math.abs(fx - p.x) < 0.22f
            val seed = ((index * 73856093) xor (p.startNs / 1_000_000L).toInt() * 19349663) and 0x7fffffff
            if (!near || seed % 100 > 34) 0f else {
                val phase = (seed % 17) / 17f
                val twinkle = kotlin.math.sin(((age * 2.5f + phase) * kotlin.math.PI).toFloat()).coerceAtLeast(0f)
                twinkle * fade
            }
        }
        // The whole bar flashes, brightest at the key.
        GlyphStyle.PULSE -> {
            val d = (fx - p.x) / 0.3f
            (0.35f + 0.65f * exp(-d * d)) * fade * fade
        }
    }
}

/** Lets a key report "pressed at x" (0..1 across the keyboard) to the Glyph light; null when off. */
internal val LocalGlyphPulse = staticCompositionLocalOf<((Float) -> Unit)?> { null }

private const val LIFE_NS = 650_000_000L

internal class GlyphState {
    class Pulse(val x: Float, val startNs: Long)

    val pulses = mutableStateListOf<Pulse>()

    fun pulse(x: Float) {
        pulses.add(Pulse(x, System.nanoTime()))
        if (pulses.size > 8) pulses.removeAt(0)
    }
}

/**
 * A row of dots that lights up around each key press and fades, like the Glyph lights on Nothing
 * phones. Only animates while a pulse is alive.
 */
@Composable
internal fun GlyphBar(state: GlyphState, style: GlyphStyle, lit: Color, idle: Color, modifier: Modifier = Modifier) {
    var now by remember { mutableLongStateOf(System.nanoTime()) }
    LaunchedEffect(state) {
        while (true) {
            snapshotFlow { state.pulses.size }.first { it > 0 }
            while (state.pulses.isNotEmpty()) {
                withFrameNanos { now = it }
                state.pulses.removeAll { now - it.startNs > LIFE_NS }
            }
        }
    }
    Canvas(modifier) {
        val spacing = 7.dp.toPx()
        val count = (size.width / spacing).toInt().coerceAtLeast(1)
        val start = (size.width - (count - 1) * spacing) / 2
        val y = size.height / 2
        val r = 1.3.dp.toPx()
        val pulses = state.pulses.toList()
        val t = now
        for (i in 0 until count) {
            val x = start + i * spacing
            val fx = x / size.width
            var glow = 0f
            for (p in pulses) {
                val age = ((t - p.startNs).coerceAtLeast(0L)).toFloat() / LIFE_NS
                if (age >= 1f) continue
                glow = maxOf(glow, intensity(style, fx, i, p, age))
            }
            drawCircle(
                lerp(idle.copy(alpha = 0.10f), lit, glow.coerceIn(0f, 1f)),
                radius = r * (1f + 0.35f * glow),
                center = Offset(x, y),
            )
        }
    }
}

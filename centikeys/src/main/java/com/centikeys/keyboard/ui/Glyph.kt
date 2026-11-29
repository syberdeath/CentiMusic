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
import kotlin.math.exp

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
internal fun GlyphBar(state: GlyphState, lit: Color, idle: Color, modifier: Modifier = Modifier) {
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
                // The light spreads outwards as it fades.
                val width = 0.05f + 0.12f * age
                val d = (fx - p.x) / width
                glow = maxOf(glow, exp(-d * d) * (1f - age))
            }
            drawCircle(
                lerp(idle.copy(alpha = 0.10f), lit, glow.coerceIn(0f, 1f)),
                radius = r * (1f + 0.35f * glow),
                center = Offset(x, y),
            )
        }
    }
}

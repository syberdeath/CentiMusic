package com.centimusic.player.ui.pulse

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.Stroke
import com.centimusic.player.data.preferences.PulseStyle
import com.centimusic.player.ui.player.rememberArtworkMotion
import com.centimusic.player.ui.theme.NmColors
import com.centimusic.player.ui.themes.themeUi
import kotlin.math.sin

/**
 * A live preview of [style] in its own theme's palette. While music plays it is driven by the real
 * audio [pulse]; otherwise it runs a gentle synthetic beat so every preview still moves. The
 * intensity, sensitivity and battery values let the visualizer settings screen preview changes.
 */
@Composable
fun PulsePreview(
    style: PulseStyle,
    pulse: ArtworkPulse?,
    modifier: Modifier = Modifier,
    palette: NmColors = themeUi(style.family).colors,
    artworkFraction: Float = 0.5f,
    enabled: Boolean = true,
    intensity: Float = 1f,
    sensitivity: Float = 1f,
    batterySaver: Boolean = false,
    drawBackground: Boolean = true,
    center: @Composable BoxScope.() -> Unit = {},
) {
    val clock = rememberArtworkMotion(playing = true)
    val history = remember { FloatArray(48) }
    val demoBands = remember { FloatArray(16) }
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            if (drawBackground) drawCircle(palette.background, radius = size.minDimension / 2f)
            if (!enabled) {
                drawCircle(palette.textPrimary, radius = size.minDimension / 2f * artworkFraction * 1.04f, alpha = 0.15f, style = Stroke(width = 1f * density))
                return@Canvas
            }
            val t = clock.phase
            val live = pulse != null && pulse.activity > 0.05f
            if (live) {
                drawPulse(
                    style, pulse!!.activity, pulse.level, pulse.history, pulse.bands, artworkFraction, t * intensity,
                    palette.textPrimary, palette.accent, palette.textPrimary, palette.accent2, sensitivity, if (batterySaver) 0.5f else 1f,
                )
            } else {
                // A synthetic kick-and-hat groove at ~96 bpm.
                val beat = (t * 1.6f) % 1f
                val kick = (1f - beat).let { it * it * it }
                val level = (0.28f + 0.55f * kick + 0.08f * sin(t * 7.3f)).coerceIn(0f, 1f)
                for (i in history.indices) {
                    val tt = t - (history.size - 1 - i) * 0.05f
                    val b = (tt * 1.6f) % 1f
                    history[i] = (0.28f + 0.55f * (1f - b) * (1f - b) * (1f - b)).coerceIn(0f, 1f)
                }
                for (i in demoBands.indices) {
                    val tilt = if (i < 4) kick else 0.5f + 0.5f * sin(t * (3f + i * 0.7f) + i)
                    demoBands[i] = (level * (1.05f - 0.035f * i) * (0.55f + 0.45f * tilt)).coerceIn(0f, 1f)
                }
                drawPulse(
                    style, 1f, level, history, demoBands, artworkFraction, t * intensity,
                    palette.textPrimary, palette.accent, palette.textPrimary, palette.accent2, sensitivity, if (batterySaver) 0.5f else 1f,
                )
            }
        }
        center()
    }
}

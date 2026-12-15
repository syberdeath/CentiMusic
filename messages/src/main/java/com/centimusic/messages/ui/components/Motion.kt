package com.centimusic.messages.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** False in screenshot tests: looping animations never let the UI settle for a capture. */
val LocalMotion = staticCompositionLocalOf { true }

/** Rows fade and slide up into place one after another when a list first appears. */
fun Modifier.entrance(index: Int): Modifier = composed {
    val motion = LocalMotion.current
    val progress = remember { Animatable(if (motion && index < 12) 0f else 1f) }
    if (motion && index < 12) {
        LaunchedEffect(Unit) {
            delay(index * 40L)
            progress.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        }
    }
    val shift = with(LocalDensity.current) { 28.dp.toPx() }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * shift
    }
}

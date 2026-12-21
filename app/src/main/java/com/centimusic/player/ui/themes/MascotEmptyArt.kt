package com.centimusic.player.ui.themes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.ui.components.Mascot
import com.centimusic.player.ui.theme.NmTheme

/** True for the themes whose empty states show their mascot (Lo-fi Café, Galaxy, Jazz Noir, Ocean). */
fun ThemeMode.hasMascotEmptyArt(): Boolean =
    this == ThemeMode.CAFE || this == ThemeMode.GALAXY || this == ThemeMode.JAZZ || this == ThemeMode.OCEAN || sceneTheme(this) != null

/** Empty-state art: the theme's mascot in a soft halo of its accent. */
@Composable
fun MascotEmptyArt(mode: ThemeMode, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    Box(modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.44f
            drawCircle(Brush.radialGradient(listOf(colors.accent.copy(alpha = 0.22f), Color.Transparent)), r * 1.12f)
            drawCircle(colors.surfaceHigh, r * 0.86f, alpha = 0.7f)
            drawCircle(colors.accent, r * 0.86f, alpha = 0.6f, style = Stroke(1.5f * density))
        }
        val st = sceneTheme(mode)
        Mascot(size = 92.dp, reactive = false) {
            if (st != null) { with(st) { mascot(it) }; return@Mascot }
            when (mode) {
                ThemeMode.GALAXY -> galaxyAstronautMascot(it)
                ThemeMode.JAZZ -> jazzCatMascot(it)
                ThemeMode.OCEAN -> oceanWhaleMascot(it)
                else -> cafeMugMascot(it)
            }
        }
    }
}

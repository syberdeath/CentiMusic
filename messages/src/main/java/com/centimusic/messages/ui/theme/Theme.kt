package com.centimusic.messages.ui.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.centimusic.messages.data.Accent
import com.centimusic.messages.data.BubbleStyle

object NmTheme {
    val colors: NmColors
        @Composable get() = LocalNmColors.current
    val type: NmType
        @Composable get() = LocalNmType.current
    val bubbleStyle: BubbleStyle
        @Composable get() = LocalBubbleStyle.current
}

val LocalBubbleStyle = staticCompositionLocalOf { BubbleStyle.HOLO }

/** 4dp spacing scale. */
object Spacing {
    val xs = 4.dp
    val s = 8.dp
    val m = 12.dp
    val l = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val gutter = 16.dp
    val touchTarget = 48.dp
    val card = 22.dp
}

/** Every colour slides to its new value, so switching themes is a smooth cross-fade. */
@Composable
private fun animated(target: NmColors): NmColors {
    val spec = tween<Color>(450)
    @Composable fun a(c: Color) = animateColorAsState(c, spec, label = "theme").value
    return NmColors(
        isDark = target.isDark,
        background = a(target.background),
        surface = a(target.surface),
        surfaceHigh = a(target.surfaceHigh),
        textPrimary = a(target.textPrimary),
        textSecondary = a(target.textSecondary),
        textTertiary = a(target.textTertiary),
        accent = a(target.accent),
        onAccent = a(target.onAccent),
        divider = a(target.divider),
        gold = a(target.gold),
        inverse = a(target.inverse),
        onInverse = a(target.onInverse),
        positive = a(target.positive),
    )
}

@Composable
fun CentiMessagesTheme(
    palette: Palette = Palette.IRON_MAN,
    accent: Accent = Accent.RED,
    pureBlack: Boolean = false,
    bubbles: BubbleStyle = BubbleStyle.HOLO,
    textScale: Float = 1f,
    content: @Composable () -> Unit,
) {
    val colors = animated(nmColors(palette, pureBlack, accent))
    val dark = colors.isDark

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            window.decorView.setBackgroundColor(colors.background.toArgb())
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    // Material pieces (menus, sheets, text selection) pick up the same palette.
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
        primary = colors.accent, onPrimary = colors.onAccent,
        secondary = colors.textPrimary, onSecondary = colors.background,
        background = colors.background, onBackground = colors.textPrimary,
        surface = colors.surface, onSurface = colors.textPrimary,
        surfaceVariant = colors.surfaceHigh, onSurfaceVariant = colors.textSecondary,
        surfaceContainer = colors.surface, surfaceContainerHigh = colors.surface,
        surfaceContainerHighest = colors.surfaceHigh, surfaceContainerLow = colors.surface,
        outline = colors.divider, outlineVariant = colors.divider,
        error = colors.accent,
    )

    // The in-app text size setting multiplies the system font scale.
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalNmColors provides colors,
        LocalNmType provides DefaultNmType,
        LocalBubbleStyle provides bubbles,
        LocalDensity provides Density(density.density, density.fontScale * textScale),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

package com.centimusic.player.ui.theme

import android.app.Activity
import androidx.compose.ui.graphics.toArgb
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.centi.kit.components.LocalSuiteApp
import com.centi.kit.components.SuiteApp
import com.centi.kit.look.Look
import com.centi.kit.theme.CentiFont
import com.centi.kit.theme.CentiTheme
import com.centimusic.player.data.preferences.ThemeMode

object NmTheme {
    val colors: NmColors
        @Composable get() = LocalNmColors.current
    val type: NmType
        @Composable get() = LocalNmType.current
    /** The active personality: Dark, Light, JARVIS or Reggae. */
    val mode: ThemeMode
        @Composable get() = LocalThemeMode.current
}

@Composable
fun CentiMusicTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val ui = com.centimusic.player.ui.themes.themeUi(mode)
    val colors = ui.colors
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

    // Material components (dialogs, sliders, text fields, sheets) pick up the same palette.
    val base = if (dark) darkColorScheme() else lightColorScheme()
    val scheme = base.copy(
        primary = colors.accent, onPrimary = colors.onAccent,
        secondary = colors.textPrimary, onSecondary = colors.background,
        background = colors.background, onBackground = colors.textPrimary,
        surface = colors.background, onSurface = colors.textPrimary,
        surfaceVariant = colors.surface, onSurfaceVariant = colors.textSecondary,
        surfaceContainer = colors.surface, surfaceContainerHigh = colors.surface,
        surfaceContainerHighest = colors.surfaceHigh, surfaceContainerLow = colors.surface,
        outline = colors.divider, outlineVariant = colors.divider,
        error = colors.accent,
    )

    val look = Look(theme = ui.kitTheme, pureBlack = dark && mode in PureBlackThemes, font = CentiFont.choice)
    CentiTheme(look) {
        CompositionLocalProvider(
            LocalNmColors provides colors,
            LocalNmType provides ui.type,
            LocalThemeMode provides mode,
            LocalThemeUi provides ui,
            // The theme's own pulse until the app root applies the user's Pulse settings on top.
            com.centimusic.player.ui.pulse.LocalPulseSettings provides com.centimusic.player.ui.pulse.PulseSettings(
                style = com.centimusic.player.data.preferences.PulseStyle.defaultFor(mode),
            ),
            LocalSuiteApp provides SuiteApp.MUSIC,
        ) {
            MaterialTheme(colorScheme = scheme, content = content)
        }
    }
}

/** Dark themes that sit on true black; the others keep their own tinted night colours. */
private val PureBlackThemes = setOf(ThemeMode.NOTHING_DARK, ThemeMode.DARK, ThemeMode.JARVIS)

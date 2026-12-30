package com.centikeys.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

object NmTheme {
    val colors: NmColors
        @Composable get() = LocalNmColors.current
    val type: NmType
        @Composable get() = LocalNmType.current
}

/**
 * CentiKeys app theme: [override] colours (the keyboard theme in use) when given, otherwise the
 * system light/dark setting.
 */
@Composable
fun CentiKeysTheme(override: NmColors? = null, content: @Composable () -> Unit) {
    val dark = override?.isDark ?: isSystemInDarkTheme()
    val colors = override ?: if (dark) DarkNmColors else LightNmColors

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }

    val scheme = if (dark) {
        darkColorScheme(
            primary = colors.accent, onPrimary = colors.onAccent,
            background = colors.background, onBackground = colors.textPrimary,
            surface = colors.surface, onSurface = colors.textPrimary,
            surfaceContainerHigh = colors.surface, outline = colors.divider,
        )
    } else {
        lightColorScheme(
            primary = colors.accent, onPrimary = colors.onAccent,
            background = colors.background, onBackground = colors.textPrimary,
            surface = colors.surface, onSurface = colors.textPrimary,
            surfaceContainerHigh = colors.surface, outline = colors.divider,
        )
    }

    CompositionLocalProvider(LocalNmColors provides colors, LocalNmType provides DefaultNmType.inFont(com.centi.kit.theme.CentiFont.choice)) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

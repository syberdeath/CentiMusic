package com.centi.kit.theme

import android.app.Activity
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.centi.kit.look.Look
import com.centi.kit.look.palette

object NmTheme {
    val colors: NmColors
        @Composable get() = LocalNmColors.current
    val type: NmType
        @Composable get() = LocalNmType.current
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
        inverse = a(target.inverse),
        onInverse = a(target.onInverse),
        gold = a(target.gold),
        cardBorder = a(target.cardBorder),
        hud = a(target.hud),
        positive = a(target.positive),
        accentDeep = a(target.accentDeep),
        scene = target.scene,
    )
}

/**
 * The Centi theme, shared by CentiDial, CentiContact and CentiMessage.
 *
 * @param look theme, accent and pure black; see [com.centi.kit.look.rememberSharedLook].
 * @param textScale multiplies the system font scale (CentiMessage' text size setting).
 */
@Composable
fun CentiTheme(look: Look, textScale: Float = 1f, content: @Composable () -> Unit) {
    val colors = animated(nmColors(look.theme.palette(isSystemInDarkTheme()), look.accent, look.pureBlack))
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

    // Material pieces (dialogs, menus, text selection) pick up the same palette.
    val scheme = (if (dark) darkColorScheme() else lightColorScheme()).copy(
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

    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalNmColors provides colors,
        LocalNmType provides remember(look.font) { DefaultNmType.inFont(look.font) },
        LocalDensity provides Density(density.density, density.fontScale * textScale),
    ) {
        MaterialTheme(colorScheme = scheme, content = content)
    }
}

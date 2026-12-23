package com.centikeys.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.centi.kit.components.SuiteBackdrop
import com.centikeys.keyboard.KeyboardPalette
import com.centikeys.keyboard.KeyboardThemeId
import com.centikeys.keyboard.SuiteKeys
import com.centikeys.ui.theme.NmColors
import com.centi.kit.theme.LocalNmColors as KitLocalNmColors
import com.centi.kit.theme.NmColors as KitColors

/**
 * The settings screen wears the keyboard theme in use: a CentiMusic theme brings its own colours
 * and scenery; the keyboard's own themes (and custom colours) tint the screen from their palette.
 */
object SettingsLook {
    /** The suite colours behind a CentiMusic theme; null for the keyboard's own themes. */
    fun suiteColors(theme: KeyboardThemeId): KitColors? =
        theme.suite?.let { SuiteKeys.colorsOf(it) } ?: SuiteKeys.colors.takeIf { theme == KeyboardThemeId.CENTIMUSIC }

    /** Settings colours for [theme]. */
    fun colors(theme: KeyboardThemeId, custom: KeyboardPalette): NmColors =
        suiteColors(theme)?.let(::fromSuite) ?: fromPalette(theme.palette(custom))

    private fun fromSuite(c: KitColors) = NmColors(
        isDark = c.isDark,
        background = c.background,
        surface = c.surface,
        surfaceHigh = c.surfaceHigh,
        textPrimary = c.textPrimary,
        textSecondary = c.textSecondary,
        textTertiary = c.textTertiary,
        accent = c.accent,
        onAccent = c.onAccent,
        divider = c.divider,
        inverse = c.inverse,
        onInverse = c.onInverse,
    )

    /** A full settings palette from the keyboard's five colours. */
    fun fromPalette(p: KeyboardPalette): NmColors {
        val bg = Color(p.background).copy(alpha = 1f)
        val ink = Color(p.keyText).copy(alpha = 1f)
        val accent = Color(p.accent).copy(alpha = 1f)
        return NmColors(
            isDark = !p.isLight,
            background = bg,
            surface = lerp(bg, ink, 0.06f),
            surfaceHigh = lerp(bg, ink, 0.12f),
            textPrimary = ink,
            textSecondary = lerp(bg, ink, 0.68f),
            textTertiary = lerp(bg, ink, 0.55f),
            accent = accent,
            onAccent = Color(KeyboardPalette.contentOn(p.accent)),
            divider = lerp(bg, ink, 0.15f),
            inverse = ink,
            onInverse = bg,
        )
    }
}

/** The CentiMusic theme's scenery behind the whole settings screen, under a veil so text stays easy to read. */
@Composable
fun SettingsScene(theme: KeyboardThemeId, modifier: Modifier = Modifier) {
    val c = SettingsLook.suiteColors(theme) ?: return
    Box(modifier.fillMaxSize()) {
        CompositionLocalProvider(KitLocalNmColors provides c) { SuiteBackdrop(intensity = 0.8f, quiet = false) }
        // Lets the scenery show at the top, behind the title, and quietens it behind the cards.
        Box(
            Modifier.fillMaxSize().drawBehind {
                drawRect(Brush.verticalGradient(0f to c.background.copy(alpha = 0.35f), 0.3f to c.background.copy(alpha = 0.72f), 1f to c.background.copy(alpha = 0.8f)))
            },
        )
    }
}

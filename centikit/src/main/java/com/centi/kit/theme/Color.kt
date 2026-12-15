package com.centi.kit.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.centi.kit.look.Accent
import com.centi.kit.look.Palette

@Immutable
data class NmColors(
    val isDark: Boolean,
    /** Page behind everything. */
    val background: Color,
    /** Slightly raised surfaces: cards, sheets, the dock, the search field. */
    val surface: Color,
    /** Icon circles, placeholders, incoming bubbles, pressed states. */
    val surfaceHigh: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    /** Active buttons, unread, missed, the call button. */
    val accent: Color,
    val onAccent: Color,
    val divider: Color,
    /** Strong fill for selected controls: white on dark, black on light, gold in Iron Man. */
    val inverse: Color,
    val onInverse: Color,
    /** Metallic detail: kickers, HUD ticks, brackets. Neutral grey in the Nothing themes. */
    val gold: Color,
    /** Thin mechanical border around cards; transparent where the theme has none. */
    val cardBorder: Color,
    /** The ink of HUD rings (the call screen). */
    val hud: Color,
    /** Green, only for "on" signals. */
    val positive: Color,
)

/** Iron Man: black, red and metallic gold. */
val IronManNmColors = NmColors(
    isDark = true,
    background = Color(0xFF080808),
    surface = Color(0xFF151515),
    surfaceHigh = Color(0xFF202020),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF929292),
    textTertiary = Color(0xFF7A7A7A),
    accent = Color(0xFFFF2028),
    onAccent = Color.White,
    divider = Color(0xFF2A2622),
    inverse = Color(0xFFD6A343),
    onInverse = Color(0xFF080808),
    gold = Color(0xFFD6A343),
    cardBorder = Color(0x55D6A343),
    hud = Color(0xFFFF2028),
    positive = Color(0xFF2BD46F),
)

/** Nothing Dark: black, white and grey, one red accent. */
val DarkNmColors = NmColors(
    isDark = true,
    background = Color(0xFF080808),
    surface = Color(0xFF121212),
    surfaceHigh = Color(0xFF1B1B1B),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA0A0A0),
    textTertiary = Color(0xFF7E7E7E), // ≥4.5:1 on the dark background
    accent = Color(0xFFFF3030),
    onAccent = Color.White,
    divider = Color(0xFF252525),
    inverse = Color(0xFFFFFFFF),
    onInverse = Color(0xFF080808),
    gold = Color(0xFF8A8A8A),
    cardBorder = Color.Transparent,
    hud = Color(0xFFFFFFFF),
    positive = Color(0xFF2BD46F),
)

/** Nothing Light: white, grey and red. */
val LightNmColors = NmColors(
    isDark = false,
    background = Color(0xFFFAFAF8),
    surface = Color(0xFFF1F1EE),
    surfaceHigh = Color(0xFFE9E9E5),
    textPrimary = Color(0xFF111111),
    textSecondary = Color(0xFF686868),
    textTertiary = Color(0xFF72726E), // ≥4.5:1 on the light background
    accent = Color(0xFFE81C24),
    onAccent = Color.White,
    divider = Color(0xFFE5E5E2),
    inverse = Color(0xFF111111),
    onInverse = Color(0xFFFAFAF8),
    gold = Color(0xFF8A8A86),
    cardBorder = Color.Transparent,
    hud = Color(0xFF111111),
    positive = Color(0xFF128A43),
)

/** The palette with the chosen accent and, for dark themes, a true-black background. */
fun nmColors(palette: Palette, accent: Accent = Accent.RED, pureBlack: Boolean = false): NmColors {
    var c = when (palette) {
        Palette.IRON_MAN -> IronManNmColors
        Palette.NOTHING_DARK -> DarkNmColors
        Palette.NOTHING_LIGHT -> LightNmColors
    }
    if (pureBlack && c.isDark) c = c.copy(background = Color.Black, onInverse = if (c.onInverse == c.background) Color.Black else c.onInverse)
    c = when (accent) {
        Accent.RED -> c
        Accent.MONO -> c.copy(accent = c.textPrimary, onAccent = c.background)
        else -> {
            val tone = Color(if (c.isDark) accent.argb else accent.lightArgb)
            val onTone = if (c.isDark && accent.darkText) Color(0xFF041014) else Color.White
            c.copy(accent = tone, onAccent = onTone)
        }
    }
    // Iron Man's HUD is drawn in the accent.
    if (palette == Palette.IRON_MAN) c = c.copy(hud = c.accent)
    return c
}

val LocalNmColors = staticCompositionLocalOf { IronManNmColors }

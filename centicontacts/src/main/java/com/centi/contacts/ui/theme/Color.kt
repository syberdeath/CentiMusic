package com.centi.contacts.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

val AccentRed = Color(0xFFFF3030)

@Immutable
data class NmColors(
    val isDark: Boolean,
    val background: Color,
    /** Slightly raised surfaces: sheets, cards, search field. */
    val surface: Color,
    /** Icon circles, placeholders, pressed states. */
    val surfaceHigh: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textTertiary: Color,
    val accent: Color,
    val onAccent: Color,
    val divider: Color,
    /** Strong contrast fill (selected controls): black on light, white on dark, gold in Iron Man. */
    val inverse: Color,
    val onInverse: Color,
    /** Metallic detail: card borders, HUD ticks, brackets. Neutral in the Nothing themes. */
    val gold: Color,
    /** Thin mechanical border around cards; transparent where the theme has none. */
    val cardBorder: Color,
    /** The ink of the call HUD rings around the avatar. */
    val hud: Color,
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
    accent = AccentRed,
    onAccent = Color.White,
    divider = Color(0xFF252525),
    inverse = Color(0xFFFFFFFF),
    onInverse = Color(0xFF080808),
    gold = Color(0xFF8A8A8A),
    cardBorder = Color.Transparent,
    hud = Color(0xFFFFFFFF),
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
    accent = AccentRed,
    onAccent = Color.White,
    divider = Color(0xFFE5E5E2),
    inverse = Color(0xFF111111),
    onInverse = Color(0xFFFAFAF8),
    gold = Color(0xFF8A8A86),
    cardBorder = Color.Transparent,
    hud = Color(0xFF111111),
)

val LocalNmColors = staticCompositionLocalOf { DarkNmColors }

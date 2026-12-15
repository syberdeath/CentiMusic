package com.centi.kit.look

import androidx.compose.runtime.Immutable

/** The theme the Centi apps wear. [SYSTEM] follows the phone: Nothing Dark or Nothing Light. */
enum class ThemeMode(val label: String, val description: String) {
    IRON_MAN("CentiSuite", "Black, charcoal and metallic red"),
    NOTHING_DARK("Nothing Dark", "Black, white and grey"),
    NOTHING_LIGHT("Nothing Light", "White, grey and red"),
    SYSTEM("Follow system", "Nothing Dark or Light to match your phone"),
}

/** The three palettes behind the themes. */
enum class Palette(val label: String) {
    IRON_MAN("CentiSuite"),
    NOTHING_DARK("Nothing Dark"),
    NOTHING_LIGHT("Nothing Light"),
}

fun ThemeMode.palette(systemDark: Boolean): Palette = when (this) {
    ThemeMode.IRON_MAN -> Palette.IRON_MAN
    ThemeMode.NOTHING_DARK -> Palette.NOTHING_DARK
    ThemeMode.NOTHING_LIGHT -> Palette.NOTHING_LIGHT
    ThemeMode.SYSTEM -> if (systemDark) Palette.NOTHING_DARK else Palette.NOTHING_LIGHT
}

/**
 * Accent colours as ARGB, with a darker tone for the light theme. [RED] is each theme's own red;
 * [MONO] uses the text colour, so the apps are pure black and white.
 */
enum class Accent(val label: String, val argb: Long, val darkText: Boolean = false, val lightArgb: Long = argb) {
    RED("Red", 0xFFFF1725, lightArgb = 0xFFE0141C),
    CYAN("Cyan", 0xFF2BD9FF, darkText = true, lightArgb = 0xFF0089A8),
    ORANGE("Orange", 0xFFFF6A1F, lightArgb = 0xFFD9500B),
    YELLOW("Yellow", 0xFFFFC414, darkText = true, lightArgb = 0xFFB07F00),
    GREEN("Green", 0xFF2BD46F, darkText = true, lightArgb = 0xFF128A43),
    BLUE("Blue", 0xFF3B7BFF),
    MONO("Mono", 0),
}

/** What the three apps share: theme, accent and pure black. */
@Immutable
data class Look(
    val theme: ThemeMode = ThemeMode.IRON_MAN,
    val accent: Accent = Accent.RED,
    /** True black behind dark themes, for OLED screens. */
    val pureBlack: Boolean = false,
)

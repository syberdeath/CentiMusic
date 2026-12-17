package com.centi.kit.look

import androidx.compose.runtime.Immutable

/**
 * The theme the Centi apps wear: the same four as CentiMusic (Dark, Light, JARVIS, Reggae).
 * [SYSTEM] follows the phone: Dark or Light. NOTHING_DARK / NOTHING_LIGHT are older themes, kept
 * so CentiMusic's own pieces and stored settings still resolve; the suite apps show them as Dark
 * and Light ([suiteTheme]).
 */
enum class ThemeMode(val label: String, val description: String) {
    EMO("Dark", "Emo / Gothic: a red moon, smoke and glowing red"),
    ZEN("Light", "Japanese calm: sakura, mountains and white"),
    IRON_MAN("JARVIS", "Black, charcoal and metallic red HUD"),
    REGGAE("Reggae", "Palms, a sunset and red, gold and green"),
    NOTHING_DARK("Nothing Dark", "Black, white and grey"),
    NOTHING_LIGHT("Nothing Light", "White, grey and red"),
    SYSTEM("Follow system", "Dark or Light to match your phone"),
}

/** The themes the suite apps offer, in CentiMusic's order. */
val SuiteThemes = listOf(ThemeMode.EMO, ThemeMode.ZEN, ThemeMode.IRON_MAN, ThemeMode.REGGAE)

/** Older Nothing themes become CentiMusic's Dark and Light in the suite apps. */
fun ThemeMode.suiteTheme(): ThemeMode = when (this) {
    ThemeMode.NOTHING_DARK -> ThemeMode.EMO
    ThemeMode.NOTHING_LIGHT -> ThemeMode.ZEN
    else -> this
}

/** The palettes behind the themes. */
enum class Palette(val label: String) {
    IRON_MAN("JARVIS"),
    NOTHING_DARK("Nothing Dark"),
    NOTHING_LIGHT("Nothing Light"),
    EMO("Dark"),
    ZEN("Light"),
    REGGAE("Reggae"),
}

fun ThemeMode.palette(systemDark: Boolean): Palette = when (this) {
    ThemeMode.IRON_MAN -> Palette.IRON_MAN
    ThemeMode.NOTHING_DARK -> Palette.NOTHING_DARK
    ThemeMode.NOTHING_LIGHT -> Palette.NOTHING_LIGHT
    ThemeMode.EMO -> Palette.EMO
    ThemeMode.ZEN -> Palette.ZEN
    ThemeMode.REGGAE -> Palette.REGGAE
    ThemeMode.SYSTEM -> if (systemDark) Palette.EMO else Palette.ZEN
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

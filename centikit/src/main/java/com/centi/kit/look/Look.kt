package com.centi.kit.look

import androidx.compose.runtime.Immutable
import com.centi.kit.theme.FontChoice

/**
 * The theme the Centi apps wear: the same twenty-three as CentiMusic. [SYSTEM] follows the phone: Dark or Light.
 */
enum class ThemeMode(val label: String, val description: String) {
    EMO("Dark", "Emo / Gothic: a red moon, smoke and glowing red"),
    ZEN("Light", "Japanese calm: sakura, mountains and white"),
    IRON_MAN("JARVIS", "Black, charcoal and metallic red HUD"),
    REGGAE("Reggae", "Palms, a sunset and red, gold and green"),
    NOTHING_DARK("Nothing Dark", "Dot-matrix black and white, one red light"),
    NOTHING_LIGHT("Nothing Light", "Dot-matrix ink on white paper, one red dot"),
    CLOVER("Clover", "Fine sage lines, a lucky clover and deep leaf green"),
    WALLPAPER("Wallpaper", "Material You: colors from your wallpaper, light or dark with your phone"),
    NEON("Neon", "Synthwave nights in magenta and cyan"),
    CAFE("Lo-fi Café", "Coffee browns and cream by a rainy window"),
    GALAXY("Galaxy", "Nebula purples, star blues and orbiting moons"),
    JAZZ("Jazz Noir", "A smoky club in black, gold and deep wine"),
    OCEAN("Ocean", "Teal sea, sand and slow rolling waves"),
    ARCADE("Retro Arcade", "8-bit pixels, CRT glow and coin-op colours"),
    SYNTH("Synthwave Sunset", "A striped sun, palms and a glowing grid"),
    FOREST("Enchanted Forest", "Moss, pines and glowing fireflies"),
    WINTER("Winter Wonderland", "Icy blue, snowfall and a warm red scarf"),
    CASSETTE("Cassette Walkman", "90s beige plastic, orange keys and tape"),
    ROCK("Rock Stage", "Black and red, amps, spotlights and lightning"),
    GRAFFITI("Street Graffiti", "A brick wall, spray paint and drips"),
    KAWAII("Kawaii Pastel", "Candy pink, mint, clouds and hearts"),
    WESTERN("Desert Western", "Dusk over the mesas, cacti and gold stars"),
    CLASSICAL("Classical Concert Hall", "Velvet, ivory and gilt, a chandelier"),
    SYSTEM("Follow system", "Nothing Dark or Nothing Light to match your phone"),
}

/** The themes the suite apps offer, in CentiMusic's order. */
val SuiteThemes = listOf(
    ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT, ThemeMode.CLOVER, ThemeMode.WALLPAPER,
    ThemeMode.EMO, ThemeMode.ZEN, ThemeMode.IRON_MAN, ThemeMode.REGGAE, ThemeMode.NEON,
    ThemeMode.CAFE, ThemeMode.GALAXY, ThemeMode.JAZZ, ThemeMode.OCEAN,
    ThemeMode.ARCADE, ThemeMode.SYNTH, ThemeMode.FOREST, ThemeMode.WINTER, ThemeMode.CASSETTE,
    ThemeMode.ROCK, ThemeMode.GRAFFITI, ThemeMode.KAWAII, ThemeMode.WESTERN, ThemeMode.CLASSICAL,
)

/** Every stored theme is now one the suite apps offer, Nothing Dark and Light included. */
fun ThemeMode.suiteTheme(): ThemeMode = this

/** The palettes behind the themes. */
enum class Palette(val label: String) {
    IRON_MAN("JARVIS"),
    NOTHING_DARK("Nothing Dark"),
    NOTHING_LIGHT("Nothing Light"),
    EMO("Dark"),
    ZEN("Light"),
    REGGAE("Reggae"),
    NEON("Neon"),
    CAFE("Lo-fi Café"),
    GALAXY("Galaxy"),
    JAZZ("Jazz Noir"),
    OCEAN("Ocean"),
    ARCADE("Retro Arcade"),
    SYNTH("Synthwave Sunset"),
    FOREST("Enchanted Forest"),
    WINTER("Winter Wonderland"),
    CASSETTE("Cassette Walkman"),
    ROCK("Rock Stage"),
    GRAFFITI("Street Graffiti"),
    KAWAII("Kawaii Pastel"),
    WESTERN("Desert Western"),
    CLASSICAL("Classical Concert Hall"),
    CLOVER("Clover"),
    WALLPAPER("Wallpaper"),
}

fun ThemeMode.palette(systemDark: Boolean): Palette = when (this) {
    ThemeMode.IRON_MAN -> Palette.IRON_MAN
    ThemeMode.NOTHING_DARK -> Palette.NOTHING_DARK
    ThemeMode.NOTHING_LIGHT -> Palette.NOTHING_LIGHT
    ThemeMode.EMO -> Palette.EMO
    ThemeMode.ZEN -> Palette.ZEN
    ThemeMode.REGGAE -> Palette.REGGAE
    ThemeMode.NEON -> Palette.NEON
    ThemeMode.CAFE -> Palette.CAFE
    ThemeMode.GALAXY -> Palette.GALAXY
    ThemeMode.JAZZ -> Palette.JAZZ
    ThemeMode.OCEAN -> Palette.OCEAN
    ThemeMode.ARCADE -> Palette.ARCADE
    ThemeMode.SYNTH -> Palette.SYNTH
    ThemeMode.FOREST -> Palette.FOREST
    ThemeMode.WINTER -> Palette.WINTER
    ThemeMode.CASSETTE -> Palette.CASSETTE
    ThemeMode.ROCK -> Palette.ROCK
    ThemeMode.GRAFFITI -> Palette.GRAFFITI
    ThemeMode.KAWAII -> Palette.KAWAII
    ThemeMode.WESTERN -> Palette.WESTERN
    ThemeMode.CLASSICAL -> Palette.CLASSICAL
    ThemeMode.CLOVER -> Palette.CLOVER
    ThemeMode.WALLPAPER -> Palette.WALLPAPER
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

/** What the Centi apps share: theme, accent, pure black and font. */
@Immutable
data class Look(
    val theme: ThemeMode = ThemeMode.IRON_MAN,
    val accent: Accent = Accent.RED,
    /** True black behind dark themes, for OLED screens. */
    val pureBlack: Boolean = false,
    val font: FontChoice = FontChoice.THEME,
)

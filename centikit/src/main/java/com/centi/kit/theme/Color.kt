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
    /** CentiSuite's second red: deep, for armour lines, pressed fills and glow falloff. */
    val accentDeep: Color = Color(0xFF8B0000),
    /** Which scenery the backdrop and a few controls draw (CentiMusic's themes). */
    val scene: Scene = Scene.SUITE,
)

/** The backdrop and control styling: the original CentiSuite look, or one of CentiMusic's themes. */
enum class Scene { SUITE, EMO, ZEN, REGGAE, NOTHING, NEON, CAFE, GALAXY, JAZZ, OCEAN, ARCADE, SYNTH, FOREST, WINTER, CASSETTE, ROCK, GRAFFITI, KAWAII, WESTERN, CLASSICAL, CLOVER, WALLPAPER }

/** Dark (Emo / Gothic): near-black, red #FF1744 with blood red, glowing outlines. */
val EmoNmColors = NmColors(
    isDark = true,
    background = Color(0xFF050505),
    surface = Color(0xFF151515),
    surfaceHigh = Color(0xFF1E1E1E),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF999999),
    textTertiary = Color(0xFF7A7A7A),
    accent = Color(0xFFFF1744),
    onAccent = Color.White,
    divider = Color(0xFF292929),
    inverse = Color(0xFFFF1744),
    onInverse = Color.White,
    gold = Color(0xFFFF1744),
    cardBorder = Color(0xFF292929),
    hud = Color(0xFFFF1744),
    positive = Color(0xFF2BD46F),
    accentDeep = Color(0xFF8B0000),
    scene = Scene.EMO,
)

/** Light (Japanese minimalism): paper white, ink black and sakura pink. */
val ZenNmColors = NmColors(
    isDark = false,
    background = Color(0xFFFAFAFA),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFF0F0F0),
    textPrimary = Color(0xFF171717),
    textSecondary = Color(0xFF6E6E6E),
    textTertiary = Color(0xFF737373),
    accent = Color(0xFFE85B68),
    onAccent = Color.White,
    divider = Color(0xFFE5E5E5),
    inverse = Color(0xFF171717),
    onInverse = Color(0xFFFAFAFA),
    gold = Color(0xFFC94A55),
    cardBorder = Color(0xFFE5E5E5),
    hud = Color(0xFF171717),
    positive = Color(0xFF128A43),
    accentDeep = Color(0xFFF4A7B0),
    scene = Scene.ZEN,
)

/** Reggae: black to forest green, gold, with red and green. */
val ReggaeNmColors = NmColors(
    isDark = true,
    background = Color(0xFF080A08),
    surface = Color(0xFF0F1A11),
    surfaceHigh = Color(0xFF16261A),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFA9B5AB),
    textTertiary = Color(0xFF7D8B80),
    accent = Color(0xFFFFD600),
    onAccent = Color(0xFF080A08),
    divider = Color(0xFF1E3323),
    inverse = Color(0xFFFFD600),
    onInverse = Color(0xFF080A08),
    gold = Color(0xFF00C853),
    cardBorder = Color(0xFF1E3323),
    hud = Color(0xFFFFD600),
    positive = Color(0xFF00C853),
    accentDeep = Color(0xFF0B5D2A),
    scene = Scene.REGGAE,
)

/**
 * CentiSuite: black and deep charcoal, aggressive metallic red with a glowing deep red behind it.
 * Kept under the IRON_MAN name so stored settings carry over.
 */
val IronManNmColors = NmColors(
    isDark = true,
    background = Color(0xFF080808),
    surface = Color(0xFF151515),
    surfaceHigh = Color(0xFF1E1E1E),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFF929292),
    textTertiary = Color(0xFF7A7A7A),
    accent = Color(0xFFFF1725),
    onAccent = Color.White,
    divider = Color(0xFF292929),
    inverse = Color(0xFFFF1725),
    onInverse = Color.White,
    gold = Color(0xFFFF1725),
    cardBorder = Color(0xFF292929),
    hud = Color(0xFFFF1725),
    positive = Color(0xFF2BD46F),
    accentDeep = Color(0xFF8B0000),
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
    accentDeep = Color(0xFF5A0A0E),
    scene = Scene.NOTHING,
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
    accentDeep = Color(0xFFF3C9CB),
    scene = Scene.NOTHING,
)

/** Neon: violet-black, hot magenta and electric cyan. */
val NeonNmColors = NmColors(
    isDark = true,
    background = Color(0xFF07040F),
    surface = Color(0xFF120A22),
    surfaceHigh = Color(0xFF1D1033),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xFFB8AAD8),
    textTertiary = Color(0xFF8E80B4),
    accent = Color(0xFFFF2BD6),
    onAccent = Color.White,
    divider = Color(0xFF2C1C4A),
    inverse = Color(0xFFFF2BD6),
    onInverse = Color.White,
    gold = Color(0xFF21E6FF),
    cardBorder = Color(0xFF2C1C4A),
    hud = Color(0xFF21E6FF),
    positive = Color(0xFF21E6FF),
    accentDeep = Color(0xFF5A1E8C),
    scene = Scene.NEON,
)

/** Lo-fi Café: latte cream, espresso ink, caramel and sage. */
val CafeNmColors = NmColors(
    isDark = false,
    background = Color(0xFFF4EADB),
    surface = Color(0xFFFBF4EA),
    surfaceHigh = Color(0xFFEBDDC9),
    textPrimary = Color(0xFF3A2A21),
    textSecondary = Color(0xFF6E5A4C),
    textTertiary = Color(0xFF7D6A5C),
    accent = Color(0xFFB8652B),
    onAccent = Color.White,
    divider = Color(0xFFE2D3BF),
    inverse = Color(0xFF3A2A21),
    onInverse = Color(0xFFF4EADB),
    gold = Color(0xFF6F8F6A),
    cardBorder = Color(0xFFE2D3BF),
    hud = Color(0xFF3A2A21),
    positive = Color(0xFF5E8A58),
    accentDeep = Color(0xFFE8C9A8),
    scene = Scene.CAFE,
)

/** Galaxy: deep space navy, nebula purple and star blue. */
val GalaxyNmColors = NmColors(
    isDark = true,
    background = Color(0xFF070818),
    surface = Color(0xFF111433),
    surfaceHigh = Color(0xFF1A1E48),
    textPrimary = Color(0xFFF2F0FF),
    textSecondary = Color(0xFFA9A8D6),
    textTertiary = Color(0xFF8584B8),
    accent = Color(0xFFB65CFF),
    onAccent = Color.White,
    divider = Color(0xFF262A5C),
    inverse = Color(0xFFB65CFF),
    onInverse = Color.White,
    gold = Color(0xFF5CC8FF),
    cardBorder = Color(0xFF262A5C),
    hud = Color(0xFF5CC8FF),
    positive = Color(0xFF5CC8FF),
    accentDeep = Color(0xFF3B1A78),
    scene = Scene.GALAXY,
)

/** Jazz Noir: smoky black, brass gold and deep wine. */
val JazzNmColors = NmColors(
    isDark = true,
    background = Color(0xFF0B0908),
    surface = Color(0xFF17120F),
    surfaceHigh = Color(0xFF231B15),
    textPrimary = Color(0xFFF1E6CF),
    textSecondary = Color(0xFFB5A68A),
    textTertiary = Color(0xFF948670),
    accent = Color(0xFFD4AF37),
    onAccent = Color(0xFF140F08),
    divider = Color(0xFF2E251C),
    inverse = Color(0xFFD4AF37),
    onInverse = Color(0xFF140F08),
    gold = Color(0xFFD4AF37),
    cardBorder = Color(0xFF3A2E20),
    hud = Color(0xFFD4AF37),
    positive = Color(0xFFD4AF37),
    accentDeep = Color(0xFF7A1E2C),
    scene = Scene.JAZZ,
)

/** Ocean: deep teal water, sea-foam, sand and a touch of coral. */
val OceanNmColors = NmColors(
    isDark = true,
    background = Color(0xFF04212B),
    surface = Color(0xFF0A3240),
    surfaceHigh = Color(0xFF0F4253),
    textPrimary = Color(0xFFEAF8F5),
    textSecondary = Color(0xFF9CC8C6),
    textTertiary = Color(0xFF7FB0B0),
    accent = Color(0xFF2EC4B6),
    onAccent = Color(0xFF032027),
    divider = Color(0xFF165263),
    inverse = Color(0xFF2EC4B6),
    onInverse = Color(0xFF032027),
    gold = Color(0xFFF2D6A2),
    cardBorder = Color(0xFF165263),
    hud = Color(0xFFF2D6A2),
    positive = Color(0xFF2EC4B6),
    accentDeep = Color(0xFF0B5C66),
    scene = Scene.OCEAN,
)

/** The palette with the chosen accent and, for dark themes, a true-black background. */
fun nmColors(palette: Palette, accent: Accent = Accent.RED, pureBlack: Boolean = false): NmColors {
    var c = when (palette) {
        Palette.IRON_MAN -> IronManNmColors
        Palette.NOTHING_DARK -> DarkNmColors
        Palette.NOTHING_LIGHT -> LightNmColors
        Palette.EMO -> EmoNmColors
        Palette.ZEN -> ZenNmColors
        Palette.REGGAE -> ReggaeNmColors
        Palette.NEON -> NeonNmColors
        Palette.CAFE -> CafeNmColors
        Palette.GALAXY -> GalaxyNmColors
        Palette.JAZZ -> JazzNmColors
        Palette.OCEAN -> OceanNmColors
        Palette.ARCADE -> ArcadeNmColors
        Palette.SYNTH -> SynthNmColors
        Palette.FOREST -> ForestNmColors
        Palette.WINTER -> WinterNmColors
        Palette.CASSETTE -> CassetteNmColors
        Palette.ROCK -> RockNmColors
        Palette.GRAFFITI -> GraffitiNmColors
        Palette.KAWAII -> KawaiiNmColors
        Palette.WESTERN -> WesternNmColors
        Palette.CLASSICAL -> ClassicalNmColors
        Palette.CLOVER -> CloverNmColors
        Palette.WALLPAPER -> WallpaperColors.palette.toNmColors()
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
    // CentiSuite draws its HUD, kickers and selected controls in the accent.
    if (palette == Palette.IRON_MAN) c = c.copy(hud = c.accent, gold = c.accent, inverse = c.accent, onInverse = c.onAccent)
    return c
}

val LocalNmColors = staticCompositionLocalOf { IronManNmColors }

package com.centi.kit.theme

import androidx.compose.ui.graphics.Color

/* Palettes for the later CentiMusic themes, so the suite apps match them. */

/** Retro Arcade: 8-bit pixels, CRT glow and coin-op colours. */
val ArcadeNmColors = NmColors(
    isDark = true,
    background = Color(0xFF0F0B24),
    surface = Color(0xFF1A1438),
    surfaceHigh = Color(0xFF251D4D),
    textPrimary = Color(0xFFF4F1FF),
    textSecondary = Color(0xFFB3ACD9),
    textTertiary = Color(0xFF8E87B8),
    accent = Color(0xFFFFE14D),
    onAccent = Color(0xFF0F0B24),
    divider = Color(0xFF2E2660),
    inverse = Color(0xFFFFE14D),
    onInverse = Color(0xFF0F0B24),
    gold = Color(0xFF39FF88),
    cardBorder = Color(0xFF2E2660),
    hud = Color(0xFF39FF88),
    positive = Color(0xFF39FF88),
    accentDeep = Color(0xFF8A6A00),
    scene = Scene.ARCADE,
)

/** Synthwave Sunset: a striped sun, palms and a glowing grid. */
val SynthNmColors = NmColors(
    isDark = true,
    background = Color(0xFF140626),
    surface = Color(0xFF221038),
    surfaceHigh = Color(0xFF2E1748),
    textPrimary = Color(0xFFFFF1F8),
    textSecondary = Color(0xFFD7B8DA),
    textTertiary = Color(0xFFAE8DB6),
    accent = Color(0xFFFF5FA2),
    onAccent = Color(0xFFFFFFFF),
    divider = Color(0xFF3A1F55),
    inverse = Color(0xFFFF5FA2),
    onInverse = Color(0xFFFFFFFF),
    gold = Color(0xFFFFA24C),
    cardBorder = Color(0xFF3A1F55),
    hud = Color(0xFFFFA24C),
    positive = Color(0xFFFFA24C),
    accentDeep = Color(0xFF7A1E4E),
    scene = Scene.SYNTH,
)

/** Enchanted Forest: moss, pines and glowing fireflies. */
val ForestNmColors = NmColors(
    isDark = true,
    background = Color(0xFF0B1A14),
    surface = Color(0xFF13261D),
    surfaceHigh = Color(0xFF1B3327),
    textPrimary = Color(0xFFEAF3E2),
    textSecondary = Color(0xFFADC7A8),
    textTertiary = Color(0xFF8AA887),
    accent = Color(0xFF8CCF6E),
    onAccent = Color(0xFF0B1A14),
    divider = Color(0xFF22402F),
    inverse = Color(0xFF8CCF6E),
    onInverse = Color(0xFF0B1A14),
    gold = Color(0xFFF4E285),
    cardBorder = Color(0xFF22402F),
    hud = Color(0xFFF4E285),
    positive = Color(0xFFF4E285),
    accentDeep = Color(0xFF2F5A22),
    scene = Scene.FOREST,
)

/** Winter Wonderland: icy blue, snowfall and a warm red scarf. */
val WinterNmColors = NmColors(
    isDark = false,
    background = Color(0xFFEFF6FC),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFE1EDF7),
    textPrimary = Color(0xFF1C3550),
    textSecondary = Color(0xFF557089),
    textTertiary = Color(0xFF6C8399),
    accent = Color(0xFF2F7FCF),
    onAccent = Color(0xFFFFFFFF),
    divider = Color(0xFFD3E2EE),
    inverse = Color(0xFF2F7FCF),
    onInverse = Color(0xFFFFFFFF),
    gold = Color(0xFFD9414F),
    cardBorder = Color(0xFFD3E2EE),
    hud = Color(0xFFD9414F),
    positive = Color(0xFFD9414F),
    accentDeep = Color(0xFF9ED3F0),
    scene = Scene.WINTER,
)

/** Cassette Walkman: 90s beige plastic, orange keys and tape. */
val CassetteNmColors = NmColors(
    isDark = false,
    background = Color(0xFFE9E1D3),
    surface = Color(0xFFF5F0E6),
    surfaceHigh = Color(0xFFDDD3C2),
    textPrimary = Color(0xFF2B2622),
    textSecondary = Color(0xFF6B6259),
    textTertiary = Color(0xFF7D746A),
    accent = Color(0xFFE8601C),
    onAccent = Color(0xFFFFFFFF),
    divider = Color(0xFFD2C7B5),
    inverse = Color(0xFFE8601C),
    onInverse = Color(0xFFFFFFFF),
    gold = Color(0xFF2F5F9E),
    cardBorder = Color(0xFFD2C7B5),
    hud = Color(0xFF2F5F9E),
    positive = Color(0xFF2F5F9E),
    accentDeep = Color(0xFFF2C3A0),
    scene = Scene.CASSETTE,
)

/** Rock Stage: black and red, amps, spotlights and lightning. */
val RockNmColors = NmColors(
    isDark = true,
    background = Color(0xFF0A0909),
    surface = Color(0xFF161414),
    surfaceHigh = Color(0xFF221E1E),
    textPrimary = Color(0xFFF3EFEA),
    textSecondary = Color(0xFFB0A8A2),
    textTertiary = Color(0xFF8E8680),
    accent = Color(0xFFE3262E),
    onAccent = Color(0xFFFFFFFF),
    divider = Color(0xFF2E2828),
    inverse = Color(0xFFE3262E),
    onInverse = Color(0xFFFFFFFF),
    gold = Color(0xFFF5B83D),
    cardBorder = Color(0xFF2E2828),
    hud = Color(0xFFF5B83D),
    positive = Color(0xFFF5B83D),
    accentDeep = Color(0xFF6E0F13),
    scene = Scene.ROCK,
)

/** Street Graffiti: a brick wall, spray paint and drips. */
val GraffitiNmColors = NmColors(
    isDark = true,
    background = Color(0xFF1E1A1A),
    surface = Color(0xFF2A2423),
    surfaceHigh = Color(0xFF362E2C),
    textPrimary = Color(0xFFF7F3EE),
    textSecondary = Color(0xFFBDB3AC),
    textTertiary = Color(0xFF9A908A),
    accent = Color(0xFFFF3EA5),
    onAccent = Color(0xFFFFFFFF),
    divider = Color(0xFF3B3230),
    inverse = Color(0xFFFF3EA5),
    onInverse = Color(0xFFFFFFFF),
    gold = Color(0xFF2EE6A6),
    cardBorder = Color(0xFF3B3230),
    hud = Color(0xFF2EE6A6),
    positive = Color(0xFF2EE6A6),
    accentDeep = Color(0xFF7A1450),
    scene = Scene.GRAFFITI,
)

/** Kawaii Pastel: candy pink, mint, clouds and hearts. */
val KawaiiNmColors = NmColors(
    isDark = false,
    background = Color(0xFFFFF1F6),
    surface = Color(0xFFFFFFFF),
    surfaceHigh = Color(0xFFFFE3EE),
    textPrimary = Color(0xFF4A3A5C),
    textSecondary = Color(0xFF7C6A8C),
    textTertiary = Color(0xFF8C7C9A),
    accent = Color(0xFFFF6FAE),
    onAccent = Color(0xFFFFFFFF),
    divider = Color(0xFFF6D6E3),
    inverse = Color(0xFFFF6FAE),
    onInverse = Color(0xFFFFFFFF),
    gold = Color(0xFF6FD6B8),
    cardBorder = Color(0xFFF6D6E3),
    hud = Color(0xFF6FD6B8),
    positive = Color(0xFF6FD6B8),
    accentDeep = Color(0xFFFFD0E4),
    scene = Scene.KAWAII,
)

/** Desert Western: dusk over the mesas, cacti and gold stars. */
val WesternNmColors = NmColors(
    isDark = true,
    background = Color(0xFF24150F),
    surface = Color(0xFF331F16),
    surfaceHigh = Color(0xFF42291D),
    textPrimary = Color(0xFFF6E7C8),
    textSecondary = Color(0xFFCDB592),
    textTertiary = Color(0xFFAE9675),
    accent = Color(0xFFE5803A),
    onAccent = Color(0xFF24150F),
    divider = Color(0xFF4A3022),
    inverse = Color(0xFFE5803A),
    onInverse = Color(0xFF24150F),
    gold = Color(0xFFF2C14E),
    cardBorder = Color(0xFF4A3022),
    hud = Color(0xFFF2C14E),
    positive = Color(0xFFF2C14E),
    accentDeep = Color(0xFF7A3A16),
    scene = Scene.WESTERN,
)

/** Classical Concert Hall: velvet, ivory and gilt, a chandelier. */
val ClassicalNmColors = NmColors(
    isDark = true,
    background = Color(0xFF1C0A0E),
    surface = Color(0xFF2A1217),
    surfaceHigh = Color(0xFF381A20),
    textPrimary = Color(0xFFF5EBDD),
    textSecondary = Color(0xFFCDBBA8),
    textTertiary = Color(0xFFAE9A88),
    accent = Color(0xFFD9B45A),
    onAccent = Color(0xFF1C0A0E),
    divider = Color(0xFF452128),
    inverse = Color(0xFFD9B45A),
    onInverse = Color(0xFF1C0A0E),
    gold = Color(0xFFF2DFA6),
    cardBorder = Color(0xFF452128),
    hud = Color(0xFFF2DFA6),
    positive = Color(0xFFF2DFA6),
    accentDeep = Color(0xFF9E2235),
    scene = Scene.CLASSICAL,
)

/** Clover: night fading into leaf green, pale sage lines and a lucky clover. */
val CloverNmColors = NmColors(
    isDark = true,
    background = Color(0xFF141B0D),
    surface = Color(0xFF1F2A18),
    surfaceHigh = Color(0xFF2A3822),
    textPrimary = Color(0xFFF1F5E6),
    textSecondary = Color(0xFFC0CFB1),
    textTertiary = Color(0xFFA8BA9A),
    accent = Color(0xFFB5D3A1),
    onAccent = Color(0xFF17210F),
    divider = Color(0xFF34452B),
    inverse = Color(0xFFB5D3A1),
    onInverse = Color(0xFF17210F),
    gold = Color(0xFFEFE4A0),
    cardBorder = Color(0xFF34452B),
    hud = Color(0xFFEFE4A0),
    positive = Color(0xFFEFE4A0),
    accentDeep = Color(0xFF3C6A37),
    scene = Scene.CLOVER,
)

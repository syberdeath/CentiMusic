package com.centikeys.keyboard

import android.content.Context
import android.content.res.Configuration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.toArgb
import com.centi.kit.components.SuiteBackdrop
import com.centi.kit.look.Look
import com.centi.kit.look.LookStore
import com.centi.kit.look.ThemeMode
import com.centi.kit.look.palette
import com.centi.kit.theme.LocalNmColors
import com.centi.kit.theme.NmColors
import com.centi.kit.theme.WallpaperColors
import com.centi.kit.theme.nmColors

/**
 * The CentiMusic keyboard theme: the colours and scenery of whatever theme CentiMusic (or any Centi
 * app) is wearing, read through the shared, signature-protected Centi look.
 *
 * Held in snapshot state, so an open keyboard and the settings screen redraw the moment the look
 * changes.
 */
object SuiteKeys {
    /** The keys for the current look; Nothing until the first look arrives. */
    var palette: KeyboardPalette by mutableStateOf(KeyboardPalettes.Nothing)
        private set

    /** The suite colours behind [palette], for drawing the theme's scene. */
    var colors: NmColors? by mutableStateOf(null)
        private set

    /** The theme being followed, for labels. */
    var theme: ThemeMode? by mutableStateOf(null)
        private set

    /** Follows [look]; [systemDark] picks Nothing Dark or Light for "Follow system". */
    fun follow(look: Look, systemDark: Boolean) {
        val c = nmColors(look.theme.palette(systemDark), look.accent, look.pureBlack)
        colors = c
        theme = look.theme
        palette = paletteFor(c, look.theme)
    }

    /** Follows the look this app holds, then asks the other Centi apps for a newer one. */
    suspend fun refresh(context: Context) {
        WallpaperColors.refresh(context)
        val store = LookStore.get(context)
        follow(store.current, context.isNight())
        store.sync()
        follow(store.current, context.isNight())
    }

    private val fixedColors = HashMap<ThemeMode, NmColors>()
    private val fixedPalettes = HashMap<ThemeMode, KeyboardPalette>()

    /** The colours of one CentiMusic theme, on its own (not following anything). */
    fun colorsOf(mode: ThemeMode): NmColors =
        if (mode == ThemeMode.WALLPAPER) nmColors(mode.palette(systemDark = true)) // Changes with the wallpaper.
        else synchronized(fixedColors) { fixedColors.getOrPut(mode) { nmColors(mode.palette(systemDark = true)) } }

    /** The keys of one CentiMusic theme, on its own. */
    fun paletteOf(mode: ThemeMode): KeyboardPalette =
        if (mode == ThemeMode.WALLPAPER) paletteFor(colorsOf(mode), mode)
        else synchronized(fixedPalettes) { fixedPalettes.getOrPut(mode) { paletteFor(colorsOf(mode), mode) } }

    fun Context.isNight(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /**
     * Keys for [theme]: its own hand-made key set (see [designed]), or, for the Nothing themes
     * (which follow the accent chosen in CentiMusic), keys made from the suite colours.
     */
    fun paletteFor(c: NmColors, theme: ThemeMode): KeyboardPalette = when (theme) {
        ThemeMode.WALLPAPER -> wallpaper(c)
        else -> designed(theme) ?: fromSuite(c, theme)
    }

    /** Flat, soft keys in the wallpaper's colours, with no outline. */
    private fun wallpaper(c: NmColors) = KeyboardPalette(
        background = c.background.toArgb(), key = c.surfaceHigh.toArgb(), keyText = c.textPrimary.toArgb(),
        accent = c.accent.toArgb(), border = c.divider.toArgb(), shape = KeyShape.SOFT, borders = BorderStyle.NONE,
    )

    /** Keys from suite colours: slightly see-through so the theme's scene shows around them. */
    private fun fromSuite(c: NmColors, theme: ThemeMode): KeyboardPalette {
        val keyBase = if (c.isDark) c.surface else c.surfaceHigh.takeIf { it != c.background } ?: c.surface
        val border = if (c.cardBorder.alpha > 0.05f) c.cardBorder else c.divider
        return KeyboardPalette(
            background = c.background.toArgb(),
            key = keyBase.copy(alpha = if (c.isDark) 0.86f else 0.9f).toArgb(),
            keyText = c.textPrimary.toArgb(),
            accent = c.accent.toArgb(),
            border = border.copy(alpha = 1f).toArgb(),
            glow = theme in GLOWING,
            dotted = theme == ThemeMode.NOTHING_DARK || theme == ThemeMode.NOTHING_LIGHT,
            hud = theme == ThemeMode.IRON_MAN,
            // Nothing: round keys. Dark keeps a dotted outline; Light is flat, with no outline at all.
            shape = KeyShape.PILL,
            borders = if (c.isDark) BorderStyle.DOTTED else BorderStyle.NONE,
        )
    }

    private fun k(
        background: Long, key: Long, text: Long, accent: Long, border: Long, shape: KeyShape, borders: BorderStyle,
        glowLine: Long = 0, hud: Boolean = false, rows: List<Long> = emptyList(),
    ) = KeyboardPalette(
        background = background.toInt(), key = key.toInt(), keyText = text.toInt(), accent = accent.toInt(), border = border.toInt(),
        shape = shape, borders = borders, glow = borders == BorderStyle.GLOW, glowLine = glowLine.toInt(), hud = hud, rows = rows.map { it.toInt() },
    )

    /**
     * A key set designed for each CentiMusic theme: CentiMusic's own colours for that theme, and a key
     * shape and border no other CentiMusic theme uses together.
     */
    private fun designed(theme: ThemeMode): KeyboardPalette? = when (theme) {
        ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> null
        // Sound-system buttons: raised rows of red, gold and green on jungle green.
        ThemeMode.REGGAE -> k(0xFF080A08, 0xFF16261A, 0xFFFFFFFF, 0xFFFFD600, 0xFF2C4A2F, KeyShape.ROUNDED, BorderStyle.RAISED, rows = listOf(0xFFE02828, 0xFFFFD600, 0xFF00A344))
        // Gothic window arches in blood-red light.
        ThemeMode.EMO -> k(0xFF050505, 0xFF170C10, 0xFFFFFFFF, 0xFFFF1744, 0xFF4A1322, KeyShape.ARCH, BorderStyle.GLOW)
        // Smooth paper stones, a fine line.
        ThemeMode.ZEN -> k(0xFFFAFAFA, 0xFFFFFFFF, 0xFF171717, 0xFFE85B68, 0xFFDDB9B9, KeyShape.SOFT, BorderStyle.THIN)
        // Cut armour plates, lit from below.
        ThemeMode.IRON_MAN -> k(0xFF080808, 0xFF16181C, 0xFFFFFFFF, 0xFFFF1725, 0xFF5A1015, KeyShape.CHAMFER, BorderStyle.EDGE, hud = true)
        // Neon tubes: cyan outline, magenta halo.
        ThemeMode.NEON -> k(0xFF07040F, 0xFF160B2A, 0xFFFFFFFF, 0xFFFF2BD6, 0xFF21E6FF, KeyShape.ROUNDED, BorderStyle.GLOW, glowLine = 0xFF21E6FF)
        // Soft cream biscuits with a coffee edge.
        ThemeMode.CAFE -> k(0xFFF4EADB, 0xFFFBF4EA, 0xFF3A2A21, 0xFFB8652B, 0xFFD9BF9F, KeyShape.SOFT, BorderStyle.RAISED)
        // Little planets with a blue rim and violet halo.
        ThemeMode.GALAXY -> k(0xFF070818, 0xFF151A44, 0xFFF2F0FF, 0xFFB65CFF, 0xFF5CC8FF, KeyShape.PILL, BorderStyle.GLOW, glowLine = 0xFF7F9BFF)
        // Art-deco plates: two brass lines.
        ThemeMode.JAZZ -> k(0xFF0B0908, 0xFF1B1511, 0xFFF1E6CF, 0xFFD4AF37, 0xFF8F7429, KeyShape.SQUARE, BorderStyle.DOUBLE)
        // Portholes with an aqua rim.
        ThemeMode.OCEAN -> k(0xFF04212B, 0xFF0B3645, 0xFFEAF8F5, 0xFF2EC4B6, 0xFF2A8C93, KeyShape.PILL, BorderStyle.BOLD)
        // Pixel blocks with a phosphor-green frame, coin-yellow Enter.
        ThemeMode.ARCADE -> k(0xFF0F0B24, 0xFF1A1438, 0xFFF4F1FF, 0xFFFFE14D, 0xFF2BC46C, KeyShape.SQUARE, BorderStyle.BOLD)
        // Leaning into the sunset: orange line, pink halo.
        ThemeMode.SYNTH -> k(0xFF140626, 0xFF2A1244, 0xFFFFF1F8, 0xFFFF5FA2, 0xFFFFA24C, KeyShape.SLANT, BorderStyle.GLOW, glowLine = 0xFFFFA24C)
        // Leaves.
        ThemeMode.FOREST -> k(0xFF0B1A14, 0xFF1B3327, 0xFFEAF3E2, 0xFF8CCF6E, 0xFF4C7F4F, KeyShape.LEAF, BorderStyle.BOLD)
        // Six-sided ice crystals.
        ThemeMode.WINTER -> k(0xFFEFF6FC, 0xFFFFFFFF, 0xFF1C3550, 0xFF2F7FCF, 0xFF8DBBE3, KeyShape.HEX, BorderStyle.THIN)
        // Tape-deck push buttons.
        ThemeMode.CASSETTE -> k(0xFFE9E1D3, 0xFFF5F0E6, 0xFF2B2622, 0xFFE8601C, 0xFFB9AB92, KeyShape.SQUARE, BorderStyle.RAISED)
        // Guitar picks with an amber stage-light rim.
        ThemeMode.ROCK -> k(0xFF0A0909, 0xFF1C1818, 0xFFF3EFEA, 0xFFE3262E, 0xFFA8292C, KeyShape.PICK, BorderStyle.BOLD)
        // Spray-paint outlines on the brick wall: green lines, pink Enter.
        ThemeMode.GRAFFITI -> k(0xFF1E1A1A, 0xFF2A2423, 0xFFF7F3EE, 0xFFFF3EA5, 0xFF2EE6A6, KeyShape.OUTLINE, BorderStyle.BOLD)
        // Jelly buttons in pastel rows.
        ThemeMode.KAWAII -> k(0xFFFFF1F6, 0xFFFFFFFF, 0xFF4A3A5C, 0xFFFF6FAE, 0xFFF6BFD6, KeyShape.PILL, BorderStyle.RAISED, rows = listOf(0xFFFFD3E5, 0xFFD3E9FF, 0xFFD5F5E3))
        // Saloon tickets with a gold line.
        ThemeMode.WESTERN -> k(0xFF24150F, 0xFF42291D, 0xFFF6E7C8, 0xFFE5803A, 0xFF9C7434, KeyShape.TICKET, BorderStyle.BOLD)
        // Gilded frames on wine-red velvet.
        ThemeMode.CLASSICAL -> k(0xFF1C0A0E, 0xFF32161C, 0xFFF5EBDD, 0xFFD9B45A, 0xFFB08F45, KeyShape.TICKET, BorderStyle.DOUBLE)
        // Fine double frames in sage, like the framed clover.
        ThemeMode.CLOVER -> k(0xFF141B0D, 0xFF26331F, 0xFFF1F5E6, 0xFFB5D3A1, 0xFF5F8A5C, KeyShape.SOFT, BorderStyle.DOUBLE)
        else -> null
    }

    private val GLOWING = setOf(
        ThemeMode.IRON_MAN, ThemeMode.NEON, ThemeMode.SYNTH, ThemeMode.GALAXY, ThemeMode.ARCADE, ThemeMode.ROCK,
    )
}

/**
 * The scenery of [theme]'s CentiMusic theme, filling the parent: the followed theme for
 * [KeyboardThemeId.CENTIMUSIC] (nothing until a look has arrived), or the theme's own.
 */
@Composable
fun BoxScope.SuiteScene(theme: KeyboardThemeId, modifier: Modifier = Modifier, intensity: Float = 0.9f) {
    val c = theme.suite?.let { SuiteKeys.colorsOf(it) } ?: SuiteKeys.colors.takeIf { theme == KeyboardThemeId.CENTIMUSIC } ?: return
    // Clipped: the keyboard keeps transparent room above its keys for popups, and the scene must not show there.
    Box(modifier.matchParentSize().clipToBounds()) {
        CompositionLocalProvider(LocalNmColors provides c) { SuiteBackdrop(intensity = intensity, quiet = false, moving = false) }
        // A light veil of the theme colour keeps the scene behind the keys, not on them.
        Box(Modifier.matchParentSize().drawBehind { drawRect(c.background.copy(alpha = 0.12f)) })
    }
}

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
        val store = LookStore.get(context)
        follow(store.current, context.isNight())
        store.sync()
        follow(store.current, context.isNight())
    }

    private val fixedColors = HashMap<ThemeMode, NmColors>()
    private val fixedPalettes = HashMap<ThemeMode, KeyboardPalette>()

    /** The colours of one CentiMusic theme, on its own (not following anything). */
    fun colorsOf(mode: ThemeMode): NmColors =
        synchronized(fixedColors) { fixedColors.getOrPut(mode) { nmColors(mode.palette(systemDark = true)) } }

    /** The keys of one CentiMusic theme, on its own. */
    fun paletteOf(mode: ThemeMode): KeyboardPalette =
        synchronized(fixedPalettes) { fixedPalettes.getOrPut(mode) { paletteFor(colorsOf(mode), mode) } }

    fun Context.isNight(): Boolean =
        (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

    /**
     * Keys for [theme]: its own hand-made key set (see [designed]), or, for the Nothing themes
     * (which follow the accent chosen in CentiMusic), keys made from the suite colours.
     */
    fun paletteFor(c: NmColors, theme: ThemeMode): KeyboardPalette = designed(theme) ?: fromSuite(c, theme)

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
        )
    }

    private fun k(
        background: Long, key: Long, text: Long, accent: Long, border: Long,
        glow: Boolean = false, edgeGlow: Boolean = false, hud: Boolean = false, rows: List<Long> = emptyList(),
    ) = KeyboardPalette(
        background = background.toInt(), key = key.toInt(), keyText = text.toInt(), accent = accent.toInt(), border = border.toInt(),
        glow = glow, edgeGlow = edgeGlow, hud = hud, rows = rows.map { it.toInt() },
    )

    /** A key set designed for each CentiMusic theme, so no two look alike. Original colour work. */
    private fun designed(theme: ThemeMode): KeyboardPalette? = when (theme) {
        ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> null
        // Rasta: rows of red, gold and green keys on deep jungle green, gold space-side accent.
        ThemeMode.REGGAE -> k(0xFF0B140C, 0xFF16241A, 0xFFFFF4D6, 0xFFFFC72C, 0xFF2C4A2F, rows = listOf(0xFFD52B2B, 0xFFF2B705, 0xFF1F9D45))
        // Gothic: near-black plum keys, blood-red glow.
        ThemeMode.EMO -> k(0xFF0A0608, 0xFF1C0D13, 0xFFF4E2E8, 0xFFFF1744, 0xFF4A1322, glow = true)
        // Japanese calm: paper-white keys on rice paper, sakura accent.
        ThemeMode.ZEN -> k(0xFFF6EFEA, 0xFFFFFFFF, 0xFF2A2626, 0xFFE85B68, 0xFFEBD8D4)
        // JARVIS: gunmetal keys, red HUD light gathering on each key's edge.
        ThemeMode.IRON_MAN -> k(0xFF07080A, 0xFF16181C, 0xFFF2F4F6, 0xFFFF1725, 0xFF5A1015, edgeGlow = true, hud = true)
        // Neon: violet glass keys with cyan outlines and a magenta accent.
        ThemeMode.NEON -> k(0xFF08020F, 0xFF170A28, 0xFFFFE9FF, 0xFFFF2BD6, 0xFF00E5FF, glow = true)
        // Lo-fi café: cream keys, espresso letters, caramel accent.
        ThemeMode.CAFE -> k(0xFFF1E3CE, 0xFFFFF8EC, 0xFF4A3325, 0xFFB5651D, 0xFFE0C9AC)
        // Galaxy: indigo keys, lavender glow.
        ThemeMode.GALAXY -> k(0xFF06071A, 0xFF15183F, 0xFFE8EAFF, 0xFFA66BFF, 0xFF4148A0, glow = true)
        // Jazz noir: smoky brown keys, brass accent and brass letters.
        ThemeMode.JAZZ -> k(0xFF0C0907, 0xFF1D1612, 0xFFEBD8AE, 0xFFD4A64A, 0xFF4E3B21)
        // Ocean: deep teal keys, aqua accent.
        ThemeMode.OCEAN -> k(0xFF031A22, 0xFF0B3340, 0xFFDDF8F7, 0xFF2ED3C6, 0xFF17606F)
        // Retro arcade: navy keys, electric-blue outlines, coin-yellow accent and letters.
        ThemeMode.ARCADE -> k(0xFF07071A, 0xFF13133A, 0xFFFFE45C, 0xFFFFD400, 0xFF3B4BFF, glow = true)
        // Synthwave: purple keys, sunset-orange outlines, hot-pink accent.
        ThemeMode.SYNTH -> k(0xFF10031C, 0xFF2A0B40, 0xFFFFE3F5, 0xFFFF4FA3, 0xFFFF8A3D, glow = true)
        // Forest: moss keys, fern letters, firefly-green accent.
        ThemeMode.FOREST -> k(0xFF0B170F, 0xFF16291C, 0xFFE6F2D8, 0xFF8BD45B, 0xFF2D4C33)
        // Winter: snow-white keys, ice-blue letters and accent.
        ThemeMode.WINTER -> k(0xFFE8F2FB, 0xFFFFFFFF, 0xFF22405E, 0xFF2F7FD6, 0xFFCADDEF)
        // Cassette: beige plastic keys, tape-orange accent.
        ThemeMode.CASSETTE -> k(0xFFEDE3D1, 0xFFFBF6EB, 0xFF3A2E28, 0xFFE8742A, 0xFFD6C3A5)
        // Rock stage: black keys, red stage-light glow.
        ThemeMode.ROCK -> k(0xFF080808, 0xFF181818, 0xFFF2F2F2, 0xFFE5242C, 0xFF4A1013, glow = true)
        // Graffiti: concrete keys, spray-pink accent, cyan outlines.
        ThemeMode.GRAFFITI -> k(0xFF17171B, 0xFF28282F, 0xFFFFFFFF, 0xFFFF3CAC, 0xFF35D8F0)
        // Kawaii: pastel rows of pink, sky and mint on a blush background.
        ThemeMode.KAWAII -> k(0xFFFFEEF5, 0xFFFFFFFF, 0xFF6B3A5A, 0xFFFF6FAE, 0xFFFFD0E4, rows = listOf(0xFFFFDCEB, 0xFFDDEEFF, 0xFFE2F8E4))
        // Western: saddle-leather keys, parchment letters, sunset accent.
        ThemeMode.WESTERN -> k(0xFF24140B, 0xFF3D2414, 0xFFF4DFC0, 0xFFE08A3C, 0xFF6B4226)
        // Concert hall: ebony keys, ivory letters, gold accent.
        ThemeMode.CLASSICAL -> k(0xFF0D0A0F, 0xFF1D1820, 0xFFF3E9D2, 0xFFD9B45A, 0xFF4C3F2A)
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
        CompositionLocalProvider(LocalNmColors provides c) { SuiteBackdrop(intensity = intensity) }
        // A light veil of the theme colour keeps the scene behind the keys, not on them.
        Box(Modifier.matchParentSize().drawBehind { drawRect(c.background.copy(alpha = 0.12f)) })
    }
}

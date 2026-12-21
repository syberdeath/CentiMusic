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

    /** Keys from suite colours: slightly see-through so the theme's scene shows around them. */
    fun paletteFor(c: NmColors, theme: ThemeMode): KeyboardPalette {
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

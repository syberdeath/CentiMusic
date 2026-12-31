package com.centimusic.player.lockscreen

import androidx.compose.ui.graphics.Color
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.ui.theme.NmColors
import com.centimusic.player.ui.themes.Rg

/** Where the parts of the lock screen player go. */
internal enum class LockLayout(
    /** Height as a share of the player's width. */
    val height: Float,
) {
    /** A large cover on top, everything else centred under it. */
    STAGE(1f),

    /** Cover on the left, the song beside it, the controls along the bottom. */
    CARD(0.64f),

    /** The song and controls on the left, a big cover on the right. */
    DECK(0.54f),

    /** The cover between the previous and next buttons, with play on the cover itself. */
    DIAL(0.87f),
}

internal enum class LockFrame { LINE, BRACKETS, GLOW, BANDS, DOUBLE, DASHES, PIXELS, NONE }

internal enum class LockSeek { LINE, WAVE, DOTS, BLOCKS }

internal enum class LockButton { FILLED, RING, SOFT_SQUARE, SQUARE, HEX }

/** How one theme's lock screen player is put together. [corner] is a share of its width; [cut] cuts the corners off instead of rounding them. */
internal class LockLook(
    val layout: LockLayout,
    val frame: LockFrame,
    val seek: LockSeek,
    val button: LockButton,
    val corner: Float,
    val cut: Boolean = false,
    /** The colours of the frame and the played part of the seek line, left to right; the accent if empty. */
    val colors: List<Color> = emptyList(),
)

internal fun lockLook(mode: ThemeMode, c: NmColors): LockLook {
    val two = listOf(c.accent, c.accent2)
    return when (mode) {
        ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> LockLook(LockLayout.CARD, LockFrame.LINE, LockSeek.DOTS, LockButton.FILLED, 0.07f)
        ThemeMode.DARK -> LockLook(LockLayout.STAGE, LockFrame.GLOW, LockSeek.LINE, LockButton.RING, 0.06f)
        ThemeMode.LIGHT -> LockLook(LockLayout.CARD, LockFrame.NONE, LockSeek.LINE, LockButton.FILLED, 0.10f)
        ThemeMode.JARVIS -> LockLook(LockLayout.DIAL, LockFrame.BRACKETS, LockSeek.BLOCKS, LockButton.HEX, 0.05f, cut = true)
        ThemeMode.REGGAE -> LockLook(LockLayout.STAGE, LockFrame.BANDS, LockSeek.LINE, LockButton.FILLED, 0.08f, colors = listOf(Rg.Red, Rg.Yellow, Rg.Green))
        ThemeMode.NEON -> LockLook(LockLayout.DIAL, LockFrame.GLOW, LockSeek.LINE, LockButton.RING, 0.08f, colors = two)
        ThemeMode.CAFE -> LockLook(LockLayout.DECK, LockFrame.DASHES, LockSeek.LINE, LockButton.FILLED, 0.08f)
        ThemeMode.GALAXY -> LockLook(LockLayout.STAGE, LockFrame.GLOW, LockSeek.DOTS, LockButton.RING, 0.12f, colors = two)
        ThemeMode.JAZZ -> LockLook(LockLayout.DECK, LockFrame.DOUBLE, LockSeek.LINE, LockButton.RING, 0.03f)
        ThemeMode.OCEAN -> LockLook(LockLayout.STAGE, LockFrame.LINE, LockSeek.WAVE, LockButton.FILLED, 0.12f)
        ThemeMode.ARCADE -> LockLook(LockLayout.DECK, LockFrame.PIXELS, LockSeek.BLOCKS, LockButton.SQUARE, 0f, colors = two)
        ThemeMode.SYNTH -> LockLook(LockLayout.DIAL, LockFrame.BANDS, LockSeek.LINE, LockButton.RING, 0.05f, colors = two)
        ThemeMode.FOREST -> LockLook(LockLayout.CARD, LockFrame.LINE, LockSeek.WAVE, LockButton.FILLED, 0.09f)
        ThemeMode.WINTER -> LockLook(LockLayout.STAGE, LockFrame.LINE, LockSeek.DOTS, LockButton.FILLED, 0.08f)
        ThemeMode.CASSETTE -> LockLook(LockLayout.DIAL, LockFrame.DOUBLE, LockSeek.BLOCKS, LockButton.SOFT_SQUARE, 0.04f)
        ThemeMode.ROCK -> LockLook(LockLayout.DECK, LockFrame.LINE, LockSeek.BLOCKS, LockButton.HEX, 0.06f, cut = true)
        ThemeMode.GRAFFITI -> LockLook(LockLayout.DECK, LockFrame.BANDS, LockSeek.LINE, LockButton.SOFT_SQUARE, 0.03f, colors = two)
        ThemeMode.KAWAII -> LockLook(LockLayout.STAGE, LockFrame.DASHES, LockSeek.WAVE, LockButton.FILLED, 0.13f)
        ThemeMode.WESTERN -> LockLook(LockLayout.CARD, LockFrame.DASHES, LockSeek.LINE, LockButton.HEX, 0.05f, cut = true)
        ThemeMode.CLASSICAL -> LockLook(LockLayout.CARD, LockFrame.DOUBLE, LockSeek.LINE, LockButton.RING, 0.02f)
        ThemeMode.CLOVER -> LockLook(LockLayout.DIAL, LockFrame.LINE, LockSeek.LINE, LockButton.FILLED, 0.10f)
        ThemeMode.WALLPAPER -> LockLook(LockLayout.CARD, LockFrame.NONE, LockSeek.WAVE, LockButton.SOFT_SQUARE, 0.10f)
    }
}

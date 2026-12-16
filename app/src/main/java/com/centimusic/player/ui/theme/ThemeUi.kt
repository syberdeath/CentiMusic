package com.centimusic.player.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.ui.player.NowPlayingModel
import com.centi.kit.look.ThemeMode as KitThemeMode

/**
 * One CentiMusic personality. Every theme supplies its own palette, typography, backdrop,
 * navigation bar, home hero and Now Playing layout; shared list components (song rows, cards,
 * section headers) also style themselves per [mode]. Implementations live in `ui/themes/`.
 * All of them drive the same player, library and database.
 */
interface ThemeUi {
    val mode: ThemeMode
    val colors: NmColors
    val type: NmType
    /** Palette for the shared CentiSuite kit pieces (marks, dialogs). */
    val kitTheme: KitThemeMode
    /** Corner of cover thumbnails in lists (half the size = circle). */
    fun thumbCorner(size: Dp): Dp
    /** Corner of cards and grid covers. */
    val cardCorner: Dp

    /** Full-screen background drawn behind every screen. */
    @Composable fun Backdrop()

    @Composable fun NavBar(selectedTab: String?, onSelect: (String) -> Unit, modifier: Modifier)

    /** Top of the Home screen: brand, greeting and the theme's signature graphic. */
    @Composable fun HomeHero(compact: Boolean, greeting: String, onSettings: () -> Unit, modifier: Modifier)

    @Composable fun NowPlaying(model: NowPlayingModel)
}

val LocalThemeUi = staticCompositionLocalOf<ThemeUi> { error("No theme provided") }

val LocalThemeMode = staticCompositionLocalOf { ThemeMode.DEFAULT }

package com.centimusic.player.ui.theme

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration

/** Clearly wider than tall: a phone on its side, a tablet in landscape. Now Playing splits in two. */
val isWideScreen: Boolean
    @Composable @ReadOnlyComposable
    get() = LocalConfiguration.current.run { screenWidthDp >= 480 && screenWidthDp > screenHeightDp * 1.15f }

/** A phone on its side: height is precious, so bars move to the side and headers get shorter. */
val isShortScreen: Boolean
    @Composable @ReadOnlyComposable
    get() = isWideScreen && LocalConfiguration.current.screenHeightDp < 520

/** Keeps content clear of the system bars and of a camera cut-out on any side. */
@Composable
fun Modifier.screenInsets(): Modifier = windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout))

/** The left and right part of [screenInsets]: a cut-out or the three-button bar beside the screen. */
@Composable
fun Modifier.sideInsets(): Modifier =
    windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal))

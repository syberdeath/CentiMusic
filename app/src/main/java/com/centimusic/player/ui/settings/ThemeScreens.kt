package com.centimusic.player.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centimusic.player.ui.themes.sceneTheme
import com.centimusic.player.ui.themes.drawReggaeScene
import com.centimusic.player.ui.themes.reggaeGlowBorder
import com.centimusic.player.ui.themes.emoGlowBorder
import com.centimusic.player.ui.themes.drawEmoScene
import com.centimusic.player.ui.themes.drawZenScene
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.data.preferences.PulseStyle
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.navigation.LocalChromePadding
import com.centimusic.player.navigation.LocalNavigator
import com.centimusic.player.ui.appViewModel
import com.centimusic.player.ui.components.TopBar
import com.centimusic.player.ui.components.bottomContentPadding
import com.centimusic.player.ui.components.rememberHaptics
import com.centimusic.player.ui.pulse.ArtworkPulse
import com.centimusic.player.ui.pulse.PulsePreview
import com.centimusic.player.ui.pulse.rememberArtworkPulse
import com.centimusic.player.ui.theme.LocalNmColors
import com.centimusic.player.ui.theme.LocalNmType
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.themes.ReggaeTheme
import com.centimusic.player.ui.themes.themeUi
import com.centimusic.player.ui.themes.Nn
import com.centimusic.player.ui.themes.drawDotGrid
import com.centimusic.player.ui.themes.drawNeonScene
import com.centimusic.player.ui.themes.drawCafeScene
import com.centimusic.player.ui.themes.drawGalaxyPlanet
import com.centimusic.player.ui.themes.drawGalaxySky
import com.centimusic.player.ui.themes.drawJazzClub
import com.centimusic.player.ui.themes.drawOceanSky
import com.centimusic.player.ui.themes.drawOceanWaves
import com.centimusic.player.ui.themes.neonBorder

/** The live audio pulse of whatever is playing, for previews on these screens. */
@Composable
private fun rememberLivePulse(): ArtworkPulse {
    val container = LocalAppContainer.current
    val playback by container.player.state.collectAsStateWithLifecycle()
    return rememberArtworkPulse(playing = playback.isPlaying, trackKey = playback.current?.id, historySize = 48)
}

/** Theme selection: four live preview cards. Picking one restyles the whole app at once. */
@Composable
fun ThemeSelectionScreen() {
    val vm = appViewModel { SettingsViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val haptics = rememberHaptics()
    val pulse = rememberLivePulse()
    val colors = NmTheme.colors
    LazyVerticalGrid(
        columns = if (com.centimusic.player.ui.theme.isWideScreen) GridCells.Adaptive(170.dp) else GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = Spacing.l,
            end = Spacing.l,
            bottom = bottomContentPadding(LocalChromePadding.current).calculateBottomPadding(),
        ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        verticalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        item(span = { GridItemSpan(maxLineSpan) }) {
            Column {
                TopBar(onBack = navigator::back)
                Text("Themes", style = NmTheme.type.screenTitle, color = colors.textPrimary, modifier = Modifier.padding(horizontal = Spacing.s))
                Text(
                    "Each theme is its own player: layout, controls, type, motion and pulse.",
                    style = NmTheme.type.bodySmall,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = Spacing.s, vertical = Spacing.xs),
                )
                Spacer(Modifier.height(Spacing.m))
            }
        }
        items(ThemeMode.entries, key = { it.name }) { mode ->
            ThemeCard(mode, selected = mode == state.prefs.themeMode, pulse = pulse) {
                if (mode != state.prefs.themeMode) haptics.confirm()
                vm.setTheme(mode)
            }
        }
    }
}

@Composable
private fun ThemeCard(mode: ThemeMode, selected: Boolean, pulse: ArtworkPulse, onClick: () -> Unit) {
    val ui = themeUi(mode)
    val outer = NmTheme.colors
    val ring by animateColorAsState(if (selected) outer.accent else outer.divider, label = "ring")
    val corner = RoundedCornerShape(22.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(corner)
            .border(if (selected) 2.dp else 1.dp, ring, corner)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                this.selected = selected
                contentDescription = "${mode.label} theme"
            },
    ) {
        // The preview renders in the card's own theme: its colours, type and pulse.
        CompositionLocalProvider(LocalNmColors provides ui.colors, LocalNmType provides ui.type) {
            ThemeMiniPlayer(mode, pulse, Modifier.fillMaxWidth().aspectRatio(0.78f))
        }
        Column(Modifier.background(outer.surface).fillMaxWidth().padding(Spacing.m)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(mode.label, style = NmTheme.type.title.copy(fontWeight = FontWeight.Bold), color = outer.textPrimary, modifier = Modifier.weight(1f))
                Box(
                    Modifier.size(20.dp).clip(CircleShape)
                        .background(if (selected) outer.accent else Color.Transparent)
                        .border(1.5.dp, if (selected) outer.accent else outer.textTertiary, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (selected) Icon(NmIcons.Check, null, tint = outer.onAccent, modifier = Modifier.size(14.dp))
                }
            }
            Text(mode.description, style = NmTheme.type.caption, color = outer.textSecondary, maxLines = 3, overflow = TextOverflow.Ellipsis)
        }
    }
}

/** A tiny Now Playing in [mode]'s style, with its default pulse running on the live audio. */
@Composable
private fun ThemeMiniPlayer(mode: ThemeMode, pulse: ArtworkPulse, modifier: Modifier) {
    val colors = NmTheme.colors
    val type = NmTheme.type
    Box(
        modifier.background(
            when (mode) {
                ThemeMode.LIGHT -> Brush.verticalGradient(listOf(Color.White, colors.surface))
                ThemeMode.REGGAE -> Brush.verticalGradient(listOf(Color(0xFF241A0F), colors.background))
                ThemeMode.JARVIS -> Brush.radialGradient(listOf(colors.accent.copy(alpha = 0.16f), colors.background))
                ThemeMode.DARK -> Brush.verticalGradient(listOf(colors.background, colors.background))
                ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> Brush.verticalGradient(listOf(colors.background, colors.background))
                ThemeMode.NEON -> Brush.verticalGradient(listOf(Nn.Night, Nn.Dusk))
                ThemeMode.CAFE -> Brush.verticalGradient(listOf(Color(0xFFF7EFE3), colors.background))
                ThemeMode.GALAXY -> Brush.verticalGradient(listOf(Color(0xFF0B0C2A), colors.background))
                ThemeMode.JAZZ -> Brush.verticalGradient(listOf(Color(0xFF15100D), colors.background))
                ThemeMode.OCEAN -> Brush.verticalGradient(listOf(Color(0xFF0B4A5A), colors.background))
                ThemeMode.ARCADE, ThemeMode.SYNTH, ThemeMode.FOREST, ThemeMode.WINTER, ThemeMode.CASSETTE,
                ThemeMode.ROCK, ThemeMode.GRAFFITI, ThemeMode.KAWAII, ThemeMode.WESTERN, ThemeMode.CLASSICAL, ThemeMode.CLOVER, ThemeMode.WALLPAPER -> Brush.verticalGradient(listOf(colors.background, colors.background))
            },
        ),
    ) {
        if (mode == ThemeMode.DARK) {
            // Emo: red moon, smoke, spires and petals.
            Canvas(Modifier.fillMaxSize()) { drawEmoScene(Offset(size.width * 0.78f, size.height * 0.16f), size.width * 0.12f, skyline = true, petals = 8) }
        }
        if (mode == ThemeMode.LIGHT) {
            // Zen: pale sun, mountains and a cherry branch.
            Canvas(Modifier.fillMaxSize()) { drawZenScene(Offset(size.width * 0.22f, size.height * 0.7f), size.width * 0.1f, petals = 6) }
        }
        if (mode == ThemeMode.REGGAE) {
            // Night scene: sunset glow and palms.
            Canvas(Modifier.fillMaxSize()) { drawReggaeScene(Offset(size.width * 0.5f, size.height * 0.4f), size.maxDimension * 0.6f) }
        }
        // Nothing: plain paper, no scenery.
        if (mode == ThemeMode.NEON) {
            // Neon: sunset over the grid.
            Canvas(Modifier.fillMaxSize()) { drawNeonScene(size.width * 0.5f, size.height * 0.72f, size.width * 0.2f, t = 0f, stars = 20) }
        }
        when (mode) {
            ThemeMode.CAFE -> Canvas(Modifier.fillMaxSize()) {
                val ww = size.width * 0.3f
                drawCafeScene(androidx.compose.ui.geometry.Rect(Offset(size.width * 0.66f, size.height * 0.04f), androidx.compose.ui.geometry.Size(ww, ww * 1.2f)), t = 1f, plant = false)
            }
            ThemeMode.GALAXY -> Canvas(Modifier.fillMaxSize()) {
                drawGalaxySky(t = 0f, stars = 40)
                drawGalaxyPlanet(Offset(size.width * 0.84f, size.height * 0.12f), size.width * 0.08f, t = 1.2f, moon = false)
            }
            ThemeMode.JAZZ -> Canvas(Modifier.fillMaxSize()) { drawJazzClub(Offset(size.width * 0.5f, size.height * 0.45f), size.width * 0.3f, t = 0f) }
            ThemeMode.OCEAN -> Canvas(Modifier.fillMaxSize()) {
                drawOceanSky(size.height * 0.2f, size.width * 0.8f, size.width * 0.05f, t = 0f)
                drawOceanWaves(size.height * 0.2f, t = 0f, bubbles = 6, layers = 3)
            }
            else -> sceneTheme(mode)?.let { st ->
                Canvas(Modifier.fillMaxSize()) {
                    with(st) { npBackground(1f, 0f) }
                    drawRect(Brush.verticalGradient(listOf(Color.Transparent, colors.background.copy(alpha = 0.7f))))
                }
            }
        }
        Column(Modifier.fillMaxSize().padding(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (mode) {
                    ThemeMode.JARVIS -> "[ NOW PLAYING ]"
                    ThemeMode.DARK -> "NOW PLAYING"
                    ThemeMode.LIGHT -> "Now playing"
                    ThemeMode.REGGAE -> "NOW SPINNING"
                    ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> "NOW PLAYING"
                    ThemeMode.NEON -> "NOW PLAYING"
                    ThemeMode.CAFE -> "Now brewing"
                    ThemeMode.GALAXY -> "NOW ORBITING"
                    ThemeMode.JAZZ -> "Now spinning"
                    ThemeMode.OCEAN -> "Now drifting"
                    ThemeMode.ARCADE, ThemeMode.SYNTH, ThemeMode.FOREST, ThemeMode.WINTER, ThemeMode.CASSETTE,
                ThemeMode.ROCK, ThemeMode.GRAFFITI, ThemeMode.KAWAII, ThemeMode.WESTERN, ThemeMode.CLASSICAL, ThemeMode.CLOVER, ThemeMode.WALLPAPER -> sceneTheme(mode)!!.npTitle
                },
                style = type.dotCaption,
                color = when (mode) {
                    ThemeMode.JARVIS, ThemeMode.REGGAE, ThemeMode.DARK -> colors.accent
                    ThemeMode.NEON, ThemeMode.GALAXY -> colors.accent2
                    ThemeMode.CAFE, ThemeMode.JAZZ, ThemeMode.OCEAN -> colors.accent
                    ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> colors.textPrimary
                    else -> colors.textSecondary
                },
                maxLines = 1,
            )
            Spacer(Modifier.height(Spacing.xs))
            PulsePreview(
                PulseStyle.defaultFor(mode),
                pulse,
                Modifier.weight(1f).aspectRatio(1f),
                palette = colors,
                artworkFraction = 0.5f,
                drawBackground = false,
            ) {
                // The art stand-in, shaped the way the theme shows artwork.
                Box(
                    Modifier
                        .fillMaxSize(0.5f)
                        .clip(CircleShape)
                        .background(
                            when (mode) {
                                ThemeMode.REGGAE -> Brush.sweepGradient(ReggaeTheme.tri + ReggaeTheme.tri.first())
                                ThemeMode.JARVIS -> Brush.radialGradient(listOf(colors.accent2, colors.accent, Color.Black))
                                ThemeMode.LIGHT -> Brush.linearGradient(listOf(Color(0xFFF9D3D8), Color(0xFFE85B68)))
                                ThemeMode.DARK -> Brush.radialGradient(listOf(Color(0xFFFF4D63), Color(0xFF8B0000), Color(0xFF111111)))
                                ThemeMode.NOTHING_DARK -> Brush.linearGradient(listOf(Color(0xFF3A3A3A), Color(0xFF0A0A0A)))
                                ThemeMode.NOTHING_LIGHT -> Brush.linearGradient(listOf(Color(0xFFFFFFFF), Color(0xFFCFCFCB)))
                                ThemeMode.NEON -> Brush.linearGradient(listOf(Nn.Magenta, Nn.Violet, Nn.Cyan))
                                ThemeMode.CAFE -> Brush.radialGradient(listOf(Color(0xFFE8C9A8), Color(0xFF8A5A3C), Color(0xFF3A2A21)))
                                ThemeMode.GALAXY -> Brush.linearGradient(listOf(Color(0xFFFF7AC8), Color(0xFFB65CFF), Color(0xFF3B1A78)))
                                ThemeMode.JAZZ -> Brush.radialGradient(listOf(Color(0xFF9B2638), Color(0xFF7A1E2C), Color(0xFF050404), Color(0xFF050404)))
                                ThemeMode.OCEAN -> Brush.linearGradient(listOf(Color(0xFFF2D6A2), Color(0xFF2EC4B6), Color(0xFF073B4C)))
                                ThemeMode.ARCADE, ThemeMode.SYNTH, ThemeMode.FOREST, ThemeMode.WINTER, ThemeMode.CASSETTE,
                ThemeMode.ROCK, ThemeMode.GRAFFITI, ThemeMode.KAWAII, ThemeMode.WESTERN, ThemeMode.CLASSICAL, ThemeMode.CLOVER, ThemeMode.WALLPAPER -> Brush.linearGradient(listOf(colors.accent2, colors.accent, colors.accent3))
                            },
                        ),
                )
            }
            Spacer(Modifier.height(Spacing.xs))
            // Progress line and play control, each in the theme's own shape.
            Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                val y = size.height / 2
                when (mode) {
                    ThemeMode.DARK -> {
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
                        drawLine(colors.accent, Offset(0f, y), Offset(size.width * 0.4f, y), 6.dp.toPx(), alpha = 0.2f)
                        drawLine(colors.accent, Offset(0f, y), Offset(size.width * 0.4f, y), 2.dp.toPx())
                        drawCircle(colors.accent, 3.5.dp.toPx(), Offset(size.width * 0.4f, y))
                    }
                    ThemeMode.LIGHT -> {
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 1.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(colors.textPrimary, Offset(0f, y), Offset(size.width * 0.4f, y), 1.5.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawCircle(colors.accent, 3.dp.toPx(), Offset(size.width * 0.4f, y))
                    }
                    ThemeMode.JARVIS -> {
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
                        drawLine(Brush.horizontalGradient(listOf(colors.accent, colors.accent2)), Offset(0f, y), Offset(size.width * 0.4f, y), 2.dp.toPx())
                        drawCircle(colors.accent2, 4.dp.toPx(), Offset(size.width * 0.4f, y), style = Stroke(1.dp.toPx()))
                    }
                    ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> {
                        // A dotted progress line.
                        var x = 0f
                        val step = 5.dp.toPx()
                        while (x <= size.width) {
                            drawCircle(if (x <= size.width * 0.4f) colors.textPrimary else colors.divider, 1.4.dp.toPx(), Offset(x, y))
                            x += step
                        }
                        drawCircle(colors.accent, 3.dp.toPx(), Offset(size.width * 0.4f, y))
                    }
                    ThemeMode.NEON -> {
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(Brush.horizontalGradient(listOf(Nn.Magenta, Nn.Cyan)), Offset(0f, y), Offset(size.width * 0.4f, y), 7.dp.toPx(), alpha = 0.25f, cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(Brush.horizontalGradient(listOf(Nn.Magenta, Nn.Cyan)), Offset(0f, y), Offset(size.width * 0.4f, y), 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawCircle(Color.White, 3.5.dp.toPx(), Offset(size.width * 0.4f, y))
                    }
                    ThemeMode.CAFE, ThemeMode.JAZZ, ThemeMode.OCEAN, ThemeMode.ARCADE, ThemeMode.SYNTH, ThemeMode.FOREST, ThemeMode.WINTER, ThemeMode.CASSETTE,
                ThemeMode.ROCK, ThemeMode.GRAFFITI, ThemeMode.KAWAII, ThemeMode.WESTERN, ThemeMode.CLASSICAL, ThemeMode.CLOVER, ThemeMode.WALLPAPER -> {
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(colors.accent, Offset(0f, y), Offset(size.width * 0.4f, y), 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawCircle(colors.textPrimary, 3.5.dp.toPx(), Offset(size.width * 0.4f, y))
                    }
                    ThemeMode.GALAXY -> {
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(Brush.horizontalGradient(listOf(colors.accent, colors.accent2)), Offset(0f, y), Offset(size.width * 0.4f, y), 3.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawCircle(Color.White, 3.5.dp.toPx(), Offset(size.width * 0.4f, y))
                    }
                    ThemeMode.REGGAE -> {
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(Brush.horizontalGradient(listOf(ReggaeTheme.Red, ReggaeTheme.Gold, ReggaeTheme.Green)), Offset(0f, y), Offset(size.width * 0.4f, y), 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xs))
            val playShape = CircleShape
            Box(
                Modifier
                    .size(30.dp)
                    .then(if (mode == ThemeMode.REGGAE) Modifier.reggaeGlowBorder(CircleShape, 1.5.dp) else if (mode == ThemeMode.DARK) Modifier.emoGlowBorder(CircleShape, 1.5.dp) else if (mode == ThemeMode.NEON) Modifier.neonBorder(CircleShape, Nn.Cyan, 1.2.dp) else Modifier)
                    .clip(playShape)
                    .background(
                        when (mode) {
                            ThemeMode.DARK -> Brush.verticalGradient(listOf(Color(0xFF0A0A0A), Color(0xFF0A0A0A)))
                            ThemeMode.LIGHT -> Brush.linearGradient(listOf(colors.inverse, colors.inverse))
                            ThemeMode.JARVIS -> Brush.radialGradient(listOf(colors.accent, colors.accent.copy(alpha = 0.4f)))
                            ThemeMode.REGGAE -> Brush.verticalGradient(listOf(Color(0xFF0B0F0B), Color(0xFF0B0F0B)))
                            ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> Brush.linearGradient(listOf(colors.inverse, colors.inverse))
                            ThemeMode.NEON -> Brush.linearGradient(listOf(Nn.Magenta, Nn.Violet))
                            ThemeMode.CAFE -> Brush.verticalGradient(listOf(Color(0xFF5A4134), colors.inverse))
                            ThemeMode.GALAXY -> Brush.linearGradient(listOf(Color(0xFFFF7AC8), colors.accent))
                            ThemeMode.JAZZ -> Brush.verticalGradient(listOf(Color(0xFFE8C766), colors.accent))
                            ThemeMode.OCEAN -> Brush.linearGradient(listOf(colors.accent, colors.accent))
                            ThemeMode.ARCADE, ThemeMode.SYNTH, ThemeMode.FOREST, ThemeMode.WINTER, ThemeMode.CASSETTE,
                ThemeMode.ROCK, ThemeMode.GRAFFITI, ThemeMode.KAWAII, ThemeMode.WESTERN, ThemeMode.CLASSICAL, ThemeMode.CLOVER, ThemeMode.WALLPAPER -> Brush.linearGradient(listOf(colors.accent, colors.accent2))
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    NmIcons.Play,
                    null,
                    tint = when (mode) {
                        ThemeMode.DARK -> Color.White
                        ThemeMode.LIGHT -> colors.onInverse
                        ThemeMode.JARVIS -> Color.White
                        ThemeMode.REGGAE -> Color.White
                        ThemeMode.NOTHING_DARK, ThemeMode.NOTHING_LIGHT -> colors.onInverse
                        ThemeMode.NEON -> Color.White
                        ThemeMode.CAFE -> colors.onInverse
                        ThemeMode.GALAXY -> Color.White
                        ThemeMode.JAZZ, ThemeMode.OCEAN -> colors.onAccent
                        ThemeMode.ARCADE, ThemeMode.SYNTH, ThemeMode.FOREST, ThemeMode.WINTER, ThemeMode.CASSETTE,
                ThemeMode.ROCK, ThemeMode.GRAFFITI, ThemeMode.KAWAII, ThemeMode.WESTERN, ThemeMode.CLASSICAL, ThemeMode.CLOVER, ThemeMode.WALLPAPER -> colors.onAccent
                    },
                    modifier = Modifier.size(14.dp),
                )
            }
        }
    }
}

/** Pulse settings: on/off, style (or follow the theme), intensity, sensitivity and battery mode. */
@Composable
fun VisualizerSettingsScreen() {
    val vm = appViewModel { SettingsViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val prefs = state.prefs
    val navigator = LocalNavigator.current
    val haptics = rememberHaptics()
    val pulse = rememberLivePulse()
    val colors = NmTheme.colors
    val type = NmTheme.type
    // Sliders move locally and save when released, so dragging doesn't hammer the preferences file.
    var intensity by remember(prefs.pulseIntensity) { mutableFloatStateOf(prefs.pulseIntensity) }
    var sensitivity by remember(prefs.pulseSensitivity) { mutableFloatStateOf(prefs.pulseSensitivity) }
    val current = prefs.pulseStyle ?: PulseStyle.defaultFor(prefs.themeMode)
    val dim by animateFloatAsState(if (prefs.pulseEnabled) 1f else 0.4f, label = "dim")

    LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomContentPadding(LocalChromePadding.current)) {
        item {
            TopBar(onBack = navigator::back)
            Text("Pulse", style = type.screenTitle, color = colors.textPrimary, modifier = Modifier.padding(horizontal = Spacing.gutter))
            Text(
                "${prefs.themeMode.label} visualizers. They react to the music itself, measured inside the player. Style, intensity, sensitivity and battery mode are saved for ${prefs.themeMode.label} only.",
                style = type.bodySmall,
                color = colors.textSecondary,
                modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.xs),
            )
            // Big live preview with the current settings.
            Box(Modifier.fillMaxWidth().padding(vertical = Spacing.l), contentAlignment = Alignment.Center) {
                PulsePreview(
                    current,
                    pulse,
                    Modifier.size(220.dp),
                    palette = colors,
                    artworkFraction = 0.5f,
                    enabled = prefs.pulseEnabled,
                    intensity = intensity,
                    sensitivity = sensitivity,
                    batterySaver = prefs.pulseBatterySaver,
                    drawBackground = false,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(current.label, style = type.label.copy(fontWeight = FontWeight.Bold), color = colors.textPrimary)
                        Text(if (pulse.activity > 0.05f) "LIVE" else "DEMO", style = type.dotCaption, color = if (pulse.activity > 0.05f) colors.accent else colors.textTertiary)
                    }
                }
            }
        }
        item {
            SettingsCard {
                ToggleRow(NmIcons.Pulse, "Pulse visualizer", "Animate around the artwork", prefs.pulseEnabled) {
                    haptics.tick()
                    vm.setPulseEnabled(prefs.themeMode, it)
                }
                ToggleRow(NmIcons.Shield, "Battery-friendly mode", "Half frame rate and fewer particles", prefs.pulseBatterySaver) {
                    haptics.tick()
                    vm.setPulseBatterySaver(prefs.themeMode, it)
                }
            }
        }
        item { LockPulseSettings(prefs.lockPulsePosition, vm::setLockPulsePosition, prefs.lockHidesSystemPlayer, vm::setLockHidesSystemPlayer) }
        item {
            GroupLabel("Motion")
            SettingsCard {
                SliderRow("Animation intensity", "How fast rings, particles and sweeps move", intensity, 0.5f..1.5f, "%.1f×".format(intensity), prefs.pulseEnabled, { intensity = it }) {
                    vm.setPulseIntensity(prefs.themeMode, intensity)
                }
                SliderRow("Sensitivity", "How strongly it reacts to quiet music", sensitivity, 0.5f..2f, "%.1f×".format(sensitivity), prefs.pulseEnabled, { sensitivity = it }) {
                    vm.setPulseSensitivity(prefs.themeMode, sensitivity)
                }
            }
        }
        item {
            GroupLabel("Style")
            StyleRow(
                title = "Follow theme",
                subtitle = "${PulseStyle.defaultFor(prefs.themeMode).label}, the ${prefs.themeMode.label} default",
                selected = prefs.pulseStyle == null,
                alpha = dim,
                preview = { PulsePreview(PulseStyle.defaultFor(prefs.themeMode), pulse, Modifier.size(64.dp), artworkFraction = 0.5f) },
            ) {
                haptics.confirm()
                vm.setPulseStyle(prefs.themeMode, null)
            }
        }
        // Only the current theme's pulses: each theme keeps its own set and its own choice.
        val families = listOf(prefs.themeMode)
        families.forEach { family ->
            item(key = "h-$family") {
                Text(
                    family.label.uppercase() + " PULSE",
                    style = type.dotCaption,
                    color = if (family == prefs.themeMode) colors.accent else colors.textTertiary,
                    modifier = Modifier.padding(start = Spacing.gutter, top = Spacing.l, bottom = Spacing.xs),
                )
            }
            items(PulseStyle.forTheme(family), key = { it.name }) { style ->
                StyleRow(
                    title = style.label,
                    subtitle = style.description,
                    selected = prefs.pulseStyle == style,
                    alpha = dim,
                    preview = { PulsePreview(style, pulse, Modifier.size(64.dp), artworkFraction = 0.5f) },
                ) {
                    haptics.confirm()
                    vm.setPulseStyle(prefs.themeMode, style)
                }
            }
        }
    }
}

@Composable
private fun SliderRow(
    title: String,
    subtitle: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    valueLabel: String,
    enabled: Boolean,
    onChange: (Float) -> Unit,
    onDone: () -> Unit,
) {
    val colors = NmTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, style = NmTheme.type.title, color = colors.textPrimary)
                Text(subtitle, style = NmTheme.type.caption, color = colors.textSecondary)
            }
            Text(valueLabel, style = NmTheme.type.dotCaption, color = colors.accent)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            onValueChangeFinished = onDone,
            valueRange = range,
            enabled = enabled,
            modifier = Modifier.semantics { stateDescription = valueLabel },
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.surfaceHigh,
            ),
        )
    }
}

@Composable
private fun StyleRow(title: String, subtitle: String, selected: Boolean, alpha: Float, preview: @Composable () -> Unit, onClick: () -> Unit) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l, vertical = 3.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) colors.accent.copy(alpha = 0.10f) else colors.surface.copy(alpha = 0.6f))
            .border(if (selected) 1.5.dp else 0.dp, if (selected) colors.accent else Color.Transparent, RoundedCornerShape(18.dp))
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .padding(Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(64.dp).then(Modifier.background(Color.Transparent))) { preview() }
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title.copy(fontWeight = FontWeight.Bold), color = (if (selected) colors.accent else colors.textPrimary).copy(alpha = alpha))
            Text(subtitle, style = NmTheme.type.caption, color = colors.textSecondary.copy(alpha = alpha), maxLines = 2, overflow = TextOverflow.Ellipsis)
        }
        if (selected) Icon(NmIcons.Check, "Selected", tint = colors.accent, modifier = Modifier.size(20.dp))
    }
}

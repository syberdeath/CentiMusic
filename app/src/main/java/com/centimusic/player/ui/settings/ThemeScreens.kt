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
import com.centimusic.player.ui.themes.drawSunburst
import com.centimusic.player.ui.themes.posterShadow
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
        columns = GridCells.Fixed(2),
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
            },
        ),
    ) {
        if (mode == ThemeMode.DARK) {
            Canvas(Modifier.fillMaxSize()) {
                val step = 9.dp.toPx()
                var y = step / 2
                while (y < size.height) {
                    var x = step / 2
                    while (x < size.width) { drawCircle(colors.textPrimary, 0.6.dp.toPx(), Offset(x, y), alpha = 0.10f); x += step }
                    y += step
                }
            }
        }
        if (mode == ThemeMode.REGGAE) {
            // Poster: a sunburst behind, a torn stripe on top.
            Canvas(Modifier.fillMaxSize()) { drawSunburst(center, size.maxDimension, rays = 24, alpha = 0.2f) }
            com.centimusic.player.ui.themes.BrushStripe(Modifier.fillMaxWidth().height(7.dp), seed = 9)
        }
        Column(Modifier.fillMaxSize().padding(Spacing.m), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                when (mode) {
                    ThemeMode.JARVIS -> "[ NOW PLAYING ]"
                    ThemeMode.DARK -> "NOW PLAYING"
                    ThemeMode.LIGHT -> "Now playing"
                    ThemeMode.REGGAE -> "NOW SPINNING"
                },
                style = type.dotCaption,
                color = if (mode == ThemeMode.JARVIS || mode == ThemeMode.REGGAE) colors.accent else colors.textSecondary,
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
                        .clip(if (mode == ThemeMode.LIGHT) RoundedCornerShape(14.dp) else CircleShape)
                        .background(
                            when (mode) {
                                ThemeMode.REGGAE -> Brush.sweepGradient(ReggaeTheme.tri + ReggaeTheme.tri.first())
                                ThemeMode.JARVIS -> Brush.radialGradient(listOf(colors.accent2, colors.accent, Color.Black))
                                ThemeMode.LIGHT -> Brush.linearGradient(listOf(Color(0xFFE9D8C8), Color(0xFFB4532F)))
                                ThemeMode.DARK -> Brush.radialGradient(listOf(Color(0xFF3A3A3A), Color(0xFF111111)))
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
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        drawLine(colors.textPrimary, Offset(0f, y), Offset(size.width * 0.4f, y), 1.dp.toPx())
                        drawCircle(colors.accent, 2.5.dp.toPx(), Offset(size.width * 0.4f, y))
                    }
                    ThemeMode.LIGHT -> {
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(colors.textPrimary, Offset(0f, y), Offset(size.width * 0.4f, y), 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                    ThemeMode.JARVIS -> {
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 2.dp.toPx())
                        drawLine(Brush.horizontalGradient(listOf(colors.accent, colors.accent2)), Offset(0f, y), Offset(size.width * 0.4f, y), 2.dp.toPx())
                        drawCircle(colors.accent2, 4.dp.toPx(), Offset(size.width * 0.4f, y), style = Stroke(1.dp.toPx()))
                    }
                    ThemeMode.REGGAE -> {
                        drawLine(colors.divider, Offset(0f, y), Offset(size.width, y), 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                        drawLine(Brush.horizontalGradient(listOf(ReggaeTheme.Green, ReggaeTheme.Gold, ReggaeTheme.Red)), Offset(0f, y), Offset(size.width * 0.4f, y), 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                    }
                }
            }
            Spacer(Modifier.height(Spacing.xs))
            val playShape = CircleShape
            Box(
                Modifier
                    .size(30.dp)
                    .then(if (mode == ThemeMode.REGGAE) Modifier.posterShadow(ReggaeTheme.Red, 15.dp, 2.dp, 2.dp) else Modifier)
                    .clip(playShape)
                    .background(
                        when (mode) {
                            ThemeMode.DARK, ThemeMode.LIGHT -> Brush.linearGradient(listOf(colors.inverse, colors.inverse))
                            ThemeMode.JARVIS -> Brush.radialGradient(listOf(colors.accent, colors.accent.copy(alpha = 0.4f)))
                            ThemeMode.REGGAE -> Brush.verticalGradient(listOf(ReggaeTheme.Gold, ReggaeTheme.Gold))
                        },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    NmIcons.Play,
                    null,
                    tint = when (mode) {
                        ThemeMode.DARK, ThemeMode.LIGHT -> colors.onInverse
                        ThemeMode.JARVIS -> Color.White
                        ThemeMode.REGGAE -> com.centimusic.player.ui.themes.ReggaeInk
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
                "${prefs.themeMode.label} visualizers. They react to the music itself, measured inside the player; each theme remembers its own choice.",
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
                    vm.setPulseEnabled(it)
                }
                ToggleRow(NmIcons.Shield, "Battery-friendly mode", "Half frame rate and fewer particles", prefs.pulseBatterySaver) {
                    haptics.tick()
                    vm.setPulseBatterySaver(it)
                }
            }
        }
        item {
            GroupLabel("Motion")
            SettingsCard {
                SliderRow("Animation intensity", "How fast rings, particles and sweeps move", intensity, 0.5f..1.5f, "%.1f×".format(intensity), prefs.pulseEnabled, { intensity = it }) {
                    vm.setPulseIntensity(intensity)
                }
                SliderRow("Sensitivity", "How strongly it reacts to quiet music", sensitivity, 0.5f..2f, "%.1f×".format(sensitivity), prefs.pulseEnabled, { sensitivity = it }) {
                    vm.setPulseSensitivity(sensitivity)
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

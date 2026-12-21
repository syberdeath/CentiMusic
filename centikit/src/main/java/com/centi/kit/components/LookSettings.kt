package com.centi.kit.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.centi.kit.look.Accent
import com.centi.kit.look.Look
import com.centi.kit.look.Palette
import com.centi.kit.look.ThemeMode
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmColors
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Scene
import com.centi.kit.theme.Spacing
import com.centi.kit.theme.nmColors

/**
 * The look section every Centi app shows first in Settings: CentiMusic's four theme cards, follow system,
 * accent and pure black. Whatever is chosen here applies to CentiDial, CentiContact and
 * CentiMessage together.
 *
 * @param extra more appearance rows for this app (inside the same card, after the shared ones).
 */
@Composable
fun LookSection(look: Look, onChange: ((Look) -> Look) -> Unit, extra: (@Composable () -> Unit)? = null) {
    val colors = NmTheme.colors
    GroupLabel("Theme")
    // The same twenty-one themes as CentiMusic, two by two.
    listOf(
        listOf(ThemeMode.NOTHING_DARK to Palette.NOTHING_DARK, ThemeMode.NOTHING_LIGHT to Palette.NOTHING_LIGHT),
        listOf(ThemeMode.EMO to Palette.EMO, ThemeMode.ZEN to Palette.ZEN),
        listOf(ThemeMode.IRON_MAN to Palette.IRON_MAN, ThemeMode.REGGAE to Palette.REGGAE),
        listOf(ThemeMode.NEON to Palette.NEON, ThemeMode.CAFE to Palette.CAFE),
        listOf(ThemeMode.GALAXY to Palette.GALAXY, ThemeMode.JAZZ to Palette.JAZZ),
        listOf(ThemeMode.OCEAN to Palette.OCEAN, ThemeMode.ARCADE to Palette.ARCADE),
        listOf(ThemeMode.SYNTH to Palette.SYNTH, ThemeMode.FOREST to Palette.FOREST),
        listOf(ThemeMode.WINTER to Palette.WINTER, ThemeMode.CASSETTE to Palette.CASSETTE),
        listOf(ThemeMode.ROCK to Palette.ROCK, ThemeMode.GRAFFITI to Palette.GRAFFITI),
        listOf(ThemeMode.KAWAII to Palette.KAWAII, ThemeMode.WESTERN to Palette.WESTERN),
        listOf(ThemeMode.CLASSICAL to Palette.CLASSICAL),
    ).forEachIndexed { i, pair ->
        if (i > 0) Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            pair.forEach { (mode, palette) ->
                ThemeCard(mode, palette, look.accent, mode == look.theme, Modifier.weight(1f)) {
                    onChange { it.copy(theme = mode) }
                }
            }
            // Keep a lone last card the same width as the others.
            if (pair.size == 1) Spacer(Modifier.weight(1f))
        }
    }
    Spacer(Modifier.height(Spacing.m))
    SettingsCard {
        ToggleRow(DialIcons.Sync, "Follow system", ThemeMode.SYSTEM.description, look.theme == ThemeMode.SYSTEM) { on ->
            onChange { it.copy(theme = if (on) ThemeMode.SYSTEM else ThemeMode.NOTHING_DARK) }
        }
        CardDivider()
        AccentRow(look.accent) { a -> onChange { it.copy(accent = a) } }
        CardDivider()
        ToggleRow(DialIcons.Moon, "Pure black", "True black behind dark themes, easy on OLED", look.pureBlack) { on ->
            onChange { it.copy(pureBlack = on) }
        }
        if (extra != null) {
            CardDivider()
            extra()
        }
    }
    Kicker(
        "Shared across CentiSuite: CentiDial, CentiContact & CentiMessage",
        Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.s),
        color = colors.textTertiary,
    )
}

/** A tiny picture of a Centi home screen drawn in [palette], whatever the app is wearing now. */
@Composable
private fun ThemeCard(mode: ThemeMode, palette: Palette, accent: Accent, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = NmTheme.colors
    val p: NmColors = nmColors(palette, accent)
    val shape = RoundedCornerShape(20.dp)
    val edge by animateColorAsState(if (on) c.accent else c.divider, label = "edge")
    Column(
        modifier
            .clip(shape)
            .background(c.surface)
            .border(if (on) 1.6.dp else 1.dp, edge, shape)
            .selectable(on, role = Role.RadioButton, onClick = onClick)
            .padding(8.dp)
            .semantics { contentDescription = "${mode.label} theme" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(104.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(p.background)
                .drawBehind {
                    when (p.scene) {
                        Scene.EMO -> emoScene(0.9f)
                        Scene.ZEN -> zenScene(0.9f)
                        Scene.REGGAE -> reggaeScene(0.9f)
                        Scene.NOTHING -> nothingScene(0.9f, p.textPrimary, p.background, p.accent)
                        Scene.NEON -> neonScene(0.9f)
                        Scene.CAFE -> cafeScene(0.9f)
                        Scene.GALAXY -> galaxyScene(0.9f)
                        Scene.JAZZ -> jazzScene(0.9f)
                        Scene.OCEAN -> oceanScene(0.9f)
                        Scene.ARCADE, Scene.SYNTH, Scene.FOREST, Scene.WINTER, Scene.CASSETTE, Scene.ROCK, Scene.GRAFFITI, Scene.KAWAII, Scene.WESTERN, Scene.CLASSICAL -> moreScene(p.scene, 0.9f)
                        Scene.SUITE -> Unit
                    }
                }
                .padding(horizontal = 8.dp, vertical = 7.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Title, then the red dot and the gold section label.
            Box(Modifier.width(34.dp).height(5.dp).clip(CircleShape).background(p.textPrimary))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(3.dp).clip(CircleShape).background(p.accent))
                Spacer(Modifier.width(3.dp))
                Box(Modifier.width(18.dp).height(2.dp).clip(CircleShape).background(p.gold))
            }
            // Filter pills: the active one filled.
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(p.inverse))
                repeat(2) {
                    Box(Modifier.weight(1f).height(7.dp).clip(CircleShape).background(p.surface).border(0.6.dp, p.cardBorder.takeIf { it.alpha > 0f } ?: p.surfaceHigh, CircleShape))
                }
            }
            // Two list rows.
            repeat(2) { i ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).clip(CircleShape).background(p.surfaceHigh))
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.weight(1f).height(4.dp).clip(CircleShape).background(if (i == 0) p.accent else p.textSecondary))
                    Spacer(Modifier.width(4.dp))
                    Box(Modifier.size(8.dp).clip(CircleShape).background(p.surface).border(0.6.dp, p.cardBorder.takeIf { it.alpha > 0f } ?: p.textTertiary, CircleShape))
                }
            }
            Spacer(Modifier.weight(1f))
            // The floating dock with its red dot.
            Box(
                Modifier
                    .fillMaxWidth(0.8f)
                    .height(12.dp)
                    .align(Alignment.CenterHorizontally)
                    .clip(CircleShape)
                    .background(p.surface)
                    .border(0.6.dp, p.cardBorder, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.size(3.dp).clip(CircleShape).background(p.accent))
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            mode.label,
            style = NmTheme.type.bodySmall,
            color = if (on) c.textPrimary else c.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun AccentRow(selected: Accent, onSelect: (Accent) -> Unit) {
    val c = NmTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.m)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircleIcon(DialIcons.Drop, size = 40.dp)
            Spacer(Modifier.width(Spacing.l))
            Text("Accent", style = NmTheme.type.title, color = c.textPrimary, modifier = Modifier.weight(1f))
            Kicker(selected.label)
        }
        Spacer(Modifier.height(Spacing.m))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Accent.entries.forEach { a ->
                val swatch = when (a) {
                    Accent.MONO -> c.textPrimary
                    Accent.RED -> when (c.scene) {
                        Scene.EMO -> nmColors(Palette.EMO).accent
                        Scene.ZEN -> nmColors(Palette.ZEN).accent
                        Scene.REGGAE -> nmColors(Palette.REGGAE).accent
                        Scene.NOTHING -> nmColors(if (c.isDark) Palette.NOTHING_DARK else Palette.NOTHING_LIGHT).accent
                        Scene.NEON -> nmColors(Palette.NEON).accent
                        Scene.CAFE -> nmColors(Palette.CAFE).accent
                        Scene.GALAXY -> nmColors(Palette.GALAXY).accent
                        Scene.JAZZ -> nmColors(Palette.JAZZ).accent
                        Scene.OCEAN -> nmColors(Palette.OCEAN).accent
                        Scene.ARCADE, Scene.SYNTH, Scene.FOREST, Scene.WINTER, Scene.CASSETTE, Scene.ROCK, Scene.GRAFFITI, Scene.KAWAII, Scene.WESTERN, Scene.CLASSICAL -> nmColors(Palette.valueOf(c.scene.name)).accent
                        Scene.SUITE -> nmColors(if (c.isDark) Palette.NOTHING_DARK else Palette.NOTHING_LIGHT).accent
                    }
                    else -> Color(if (c.isDark) a.argb else a.lightArgb)
                }
                val on = a == selected
                Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .border(2.dp, if (on) c.textPrimary else Color.Transparent, CircleShape)
                        .padding(4.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .selectable(on, role = Role.RadioButton) { onSelect(a) }
                        .semantics { contentDescription = "${a.label} accent" },
                    contentAlignment = Alignment.CenterEnd,
                ) {
                    if (a == Accent.MONO) {
                        // Half black, half white: the "no colour" option.
                        Box(Modifier.fillMaxHeight().fillMaxWidth(0.5f).background(c.background))
                    }
                }
            }
        }
    }
}

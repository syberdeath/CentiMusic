package com.centi.kit.components

import com.centi.kit.look.SuiteThemes
import com.centi.kit.look.DayNight
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.collectAsState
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
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.material3.Icon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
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
 * accent, pure black and font. Whatever is chosen here applies to CentiDial, CentiContact and
 * CentiMessage together.
 *
 * @param extra more appearance rows for this app (inside the same card, after the shared ones).
 */
@Composable
fun LookSection(look: Look, onChange: ((Look) -> Look) -> Unit, extra: (@Composable () -> Unit)? = null) {
    val colors = NmTheme.colors
    GroupLabel("Theme")
    val context = androidx.compose.ui.platform.LocalContext.current
    val store = remember { com.centi.kit.look.LookStore.get(context) }
    val auto by store.dayNight.collectAsState()
    DayNightCard(auto) { change -> store.setDayNight(change) }
    Spacer(Modifier.height(Spacing.m))
    if (auto.on) {
        Text(
            "Pick a theme below to change the one you see now.", style = NmTheme.type.bodySmall, color = colors.textSecondary,
            modifier = Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.m),
        )
    } else {
        MatchMusicCard(look, onChange)
        Spacer(Modifier.height(Spacing.m))
    }
    // The same twenty-three themes as CentiMusic: three across on phones, more on wide screens.
    val themes = listOf(
        ThemeMode.NOTHING_DARK to Palette.NOTHING_DARK, ThemeMode.NOTHING_LIGHT to Palette.NOTHING_LIGHT,
        ThemeMode.CLOVER to Palette.CLOVER, ThemeMode.WALLPAPER to Palette.WALLPAPER,
        ThemeMode.EMO to Palette.EMO, ThemeMode.ZEN to Palette.ZEN,
        ThemeMode.IRON_MAN to Palette.IRON_MAN, ThemeMode.REGGAE to Palette.REGGAE,
        ThemeMode.NEON to Palette.NEON, ThemeMode.CAFE to Palette.CAFE,
        ThemeMode.GALAXY to Palette.GALAXY, ThemeMode.JAZZ to Palette.JAZZ,
        ThemeMode.OCEAN to Palette.OCEAN, ThemeMode.ARCADE to Palette.ARCADE,
        ThemeMode.SYNTH to Palette.SYNTH, ThemeMode.FOREST to Palette.FOREST,
        ThemeMode.WINTER to Palette.WINTER, ThemeMode.CASSETTE to Palette.CASSETTE,
        ThemeMode.ROCK to Palette.ROCK, ThemeMode.GRAFFITI to Palette.GRAFFITI,
        ThemeMode.KAWAII to Palette.KAWAII, ThemeMode.WESTERN to Palette.WESTERN,
        ThemeMode.CLASSICAL to Palette.CLASSICAL,
    )
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Spacing.l)) {
        val columns = when {
            maxWidth < 330.dp -> 2
            maxWidth < 560.dp -> 3
            else -> 4
        }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            themes.chunked(columns).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { (mode, palette) ->
                        ThemeCard(mode, palette, look.accent, mode == look.theme, Modifier.weight(1f)) {
                            onChange { it.copy(theme = mode) }
                        }
                    }
                    // Keep a short last row's cards the same width as the others.
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
    Spacer(Modifier.height(Spacing.m))
    SettingsCard {
        if (!auto.on) {
            ToggleRow(DialIcons.Sync, "Follow system", ThemeMode.SYSTEM.description, look.theme == ThemeMode.SYSTEM) { on ->
                onChange { it.copy(theme = if (on) ThemeMode.SYSTEM else ThemeMode.NOTHING_DARK) }
            }
            CardDivider()
        }
        AccentRow(look.accent) { a -> onChange { it.copy(accent = a) } }
        CardDivider()
        ToggleRow(DialIcons.Moon, "Pure black", "True black behind dark themes, easy on OLED", look.pureBlack) { on ->
            onChange { it.copy(pureBlack = on) }
        }
        CardDivider()
        FontRow(look.font) { f -> onChange { it.copy(font = f) } }
        if (extra != null) {
            CardDivider()
            extra()
        }
    }
    Kicker(
        "Shared with your other Centi apps",
        Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.s),
        color = colors.textTertiary,
    )
}

private enum class DayNightPick { DAY, NIGHT, DAY_FROM, NIGHT_FROM }

/** One theme for the day and one for the night, changing by themselves in every Centi app. */
@Composable
fun DayNightCard(auto: DayNight, onChange: ((DayNight) -> DayNight) -> Unit) {
    var pick by remember { mutableStateOf<DayNightPick?>(null) }
    SettingsCard {
        ToggleRow(DialIcons.Moon, "Day and night themes", "One in the morning, another in the evening", auto.on) { on -> onChange { it.copy(on = on) } }
        if (auto.on) {
            CardDivider()
            NavigationRow(DialIcons.Sun, "Day theme", { pick = DayNightPick.DAY }, value = auto.day.label)
            CardDivider()
            NavigationRow(DialIcons.Clock, "Day starts", { pick = DayNightPick.DAY_FROM }, value = DayNight.clock(auto.dayFrom))
            CardDivider()
            NavigationRow(DialIcons.Moon, "Night theme", { pick = DayNightPick.NIGHT }, value = auto.night.label)
            CardDivider()
            NavigationRow(DialIcons.Clock, "Night starts", { pick = DayNightPick.NIGHT_FROM }, value = DayNight.clock(auto.nightFrom))
        }
    }
    val close = { pick = null }
    when (pick) {
        DayNightPick.DAY -> ChoiceDialog("Day theme", SuiteThemes, auto.day, { it.label }, { t -> onChange { it.copy(day = t) }; close() }, close)
        DayNightPick.NIGHT -> ChoiceDialog("Night theme", SuiteThemes, auto.night, { it.label }, { t -> onChange { it.copy(night = t) }; close() }, close)
        DayNightPick.DAY_FROM -> ChoiceDialog("Day starts", DayNight.DAY_TIMES, auto.dayFrom, { DayNight.clock(it) }, { t -> onChange { it.copy(dayFrom = t) }; close() }, close)
        DayNightPick.NIGHT_FROM -> ChoiceDialog("Night starts", DayNight.NIGHT_TIMES, auto.nightFrom, { DayNight.clock(it) }, { t -> onChange { it.copy(nightFrom = t) }; close() }, close)
        null -> Unit
    }
}

/** A tiny picture of a Centi home screen drawn in [palette], whatever the app is wearing now. */
@Composable
private fun ThemeCard(mode: ThemeMode, palette: Palette, accent: Accent, on: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val c = NmTheme.colors
    val p: NmColors = nmColors(palette, accent)
    val shape = RoundedCornerShape(20.dp)
    val edge by animateColorAsState(if (on) c.accent else c.divider, label = "edge")
    val lift by androidx.compose.animation.core.animateFloatAsState(if (on) 1f else 0f, label = "lift")
    Column(
        modifier
            .clip(shape)
            .background(c.surface)
            .background(c.accent.copy(alpha = 0.08f * lift))
            .border(if (on) 2.dp else 1.dp, edge, shape)
            .selectable(on, role = Role.RadioButton, onClick = onClick)
            .padding(6.dp)
            .semantics { contentDescription = "${mode.label} theme" },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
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
                        Scene.ARCADE, Scene.SYNTH, Scene.FOREST, Scene.WINTER, Scene.CASSETTE, Scene.ROCK, Scene.GRAFFITI, Scene.KAWAII, Scene.WESTERN, Scene.CLASSICAL, Scene.CLOVER, Scene.WALLPAPER -> moreScene(p.scene, 0.9f)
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
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (on) {
                Box(Modifier.size(6.dp).clip(CircleShape).background(c.accent))
                Spacer(Modifier.width(5.dp))
            }
            Text(
                mode.label,
                style = NmTheme.type.caption.copy(fontSize = 12.sp, fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal),
                color = if (on) c.textPrimary else c.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * "Match CentiMusic": shows the theme CentiMusic is wearing and takes it with one tap. Changing the
 * theme in CentiMusic is also picked up on its own whenever this app comes to the front.
 */
@Composable
private fun MatchMusicCard(look: Look, onChange: ((Look) -> Look) -> Unit) {
    val c = NmTheme.colors
    val context = androidx.compose.ui.platform.LocalContext.current
    val music by androidx.compose.runtime.produceState<Look?>(null, look) {
        value = com.centi.kit.look.LookStore.get(context).centiMusic()
    }
    val theirs = music?.theme
    val inSync = theirs != null && theirs == look.theme
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.l)
            .clip(shape)
            .background(c.surface)
            .border(1.dp, if (inSync) c.accent.copy(alpha = 0.6f) else c.divider, shape)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(DialIcons.Sync, size = 40.dp, tint = c.accent)
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text("Match CentiMusic", style = NmTheme.type.title, color = c.textPrimary)
            Text(
                when {
                    theirs == null -> "Open CentiMusic once to share its theme here"
                    inSync -> "In sync: ${theirs.label}"
                    else -> "CentiMusic is wearing ${theirs.label}"
                },
                style = NmTheme.type.bodySmall,
                color = c.textSecondary,
                maxLines = 2,
            )
        }
        if (theirs != null && !inSync) {
            Spacer(Modifier.width(Spacing.s))
            Box(
                Modifier
                    .clip(CircleShape)
                    .background(c.accent)
                    .selectable(false, role = Role.Button) { onChange { it.copy(theme = theirs) } }
                    .padding(horizontal = 16.dp, vertical = 9.dp),
            ) {
                Text("Match", style = NmTheme.type.label, color = c.onAccent)
            }
        } else if (inSync) {
            Icon(DialIcons.Check, null, tint = c.accent, modifier = Modifier.size(22.dp))
        }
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
                        Scene.ARCADE, Scene.SYNTH, Scene.FOREST, Scene.WINTER, Scene.CASSETTE, Scene.ROCK, Scene.GRAFFITI, Scene.KAWAII, Scene.WESTERN, Scene.CLASSICAL, Scene.CLOVER, Scene.WALLPAPER -> nmColors(Palette.valueOf(c.scene.name)).accent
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

package com.centimusic.calculator.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.kit.components.CardDivider
import com.centi.kit.components.CircleIcon
import com.centi.kit.components.ConfirmDialog
import com.centi.kit.components.EmptyState
import com.centi.kit.components.GroupLabel
import com.centi.kit.components.LookSection
import com.centi.kit.components.NmDivider
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.SettingsCard
import com.centi.kit.components.ToggleRow
import com.centi.kit.components.TopBar
import com.centi.kit.look.LookStore
import com.centi.kit.look.rememberSharedLook
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centimusic.calculator.engine.AngleMode

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HistoryScreen(vm: CalcViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val c = NmTheme.colors
    var clearing by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopBar({ vm.open(Page.CALCULATOR) }, title = "History") {
            if (state.history.isNotEmpty()) NmIconButton(DialIcons.Trash, "Clear history", { clearing = true }, iconSize = 21.dp)
        }
        if (state.history.isEmpty()) {
            EmptyState("Nothing here yet", "Each answer is kept here, so you can come back to it.")
        } else {
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 64.dp)) {
                item {
                    Text(
                        "Tap to use an answer again, hold to copy it.", style = NmTheme.type.bodySmall, color = c.textSecondary,
                        modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                    )
                }
                items(state.history) { entry ->
                    Row(
                        Modifier.fillMaxWidth()
                            .combinedClickable(onClickLabel = "Use", onLongClickLabel = "Copy", onLongClick = { context.copyNumber(entry.result) }) { vm.recall(entry) }
                            .padding(start = Spacing.gutter, end = Spacing.xs, top = Spacing.m, bottom = Spacing.m),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(entry.expression, style = NmTheme.type.body.copy(fontSize = 15.sp), color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text(entry.result, style = NmTheme.type.number.copy(fontSize = 25.sp, lineHeight = 30.sp, letterSpacing = 0.sp), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        NmIconButton(DialIcons.Close, "Remove", { vm.removeFromHistory(entry) }, iconSize = 18.dp, tint = c.textSecondary)
                    }
                    NmDivider(Modifier.padding(horizontal = Spacing.gutter))
                }
            }
        }
    }
    if (clearing) {
        ConfirmDialog(
            "Clear history?", "All ${state.history.size} answers are removed from this phone.", "Clear",
            onConfirm = { vm.clearHistory(); clearing = false }, onDismiss = { clearing = false },
        )
    }
}

@Composable
fun SettingsScreen(vm: CalcViewModel) {
    val c = NmTheme.colors
    val context = LocalContext.current
    val options by vm.options.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val look = rememberSharedLook()
    val lookStore = remember { LookStore.get(context) }
    val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—" }
    Column(Modifier.fillMaxSize()) {
        TopBar({ vm.open(Page.CALCULATOR) }, title = "Settings")
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 64.dp)) {
            item {
                GroupLabel("Calculator")
                SettingsCard {
                    ToggleRow(DialIcons.Vibrate, "Vibrate on key press", null, options.haptics) { on -> vm.setOptions { it.copy(haptics = on) } }
                    CardDivider()
                    ToggleRow(CalcIcons.Sun, "Keep the screen on", "While CentiCalc is open", options.keepAwake) { on -> vm.setOptions { it.copy(keepAwake = on) } }
                    CardDivider()
                    ToggleRow(CalcIcons.Angle, "Angles in radians", "Off uses degrees", state.angle == AngleMode.RAD) { on -> vm.setAngle(if (on) AngleMode.RAD else AngleMode.DEG) }
                }
            }
            item { LookSection(look, onChange = { change -> lookStore.update(change) }) }
            item {
                GroupLabel("What's new")
                SettingsCard {
                    Column(Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.s)) {
                        Text("Redesigned, with all your themes", style = NmTheme.type.title, color = c.textPrimary)
                        Text("Dec 31, 2026", style = NmTheme.type.bodySmall, color = c.textSecondary)
                        Spacer(Modifier.height(Spacing.s))
                        listOf(
                            "Basic, Scientific, Convert and Tools are now at the bottom, under your thumb",
                            "Day and night themes: one for the day, another for the evening, in all your Centi apps",
                            "Currency converter: you type the rate once and it is kept",
                            "Split a bill by person, with shared items, tip and tax, and share the result",
                            "Pick a font in Settings: ten typefaces, your phone's own, or the theme's",
                            "Every theme's background now moves: petals, snow, bubbles, fireflies and more",
                            "New app icon: a white calculator on gray",
                            "All 22 CentiMusic themes, each with its own key shape and borders, shared with your other Centi apps",
                            "Unit converter: length, weight, temperature, volume, area, speed, time, data, energy and pressure",
                            "Tools: tip and split, discount, percent and loan payments",
                            "Memory keys, and copy and paste for numbers",
                            "History has its own page: use, copy or remove any answer",
                            "New layouts for small phones, tablets and sideways",
                        ).forEach { line ->
                            Row(Modifier.padding(vertical = 5.dp)) {
                                Box(Modifier.padding(top = 7.dp).size(5.dp).clip(CircleShape).background(c.accent))
                                Spacer(Modifier.width(Spacing.m))
                                Text(line, style = NmTheme.type.body, color = c.textPrimary)
                            }
                        }
                    }
                }
            }
            item {
                GroupLabel("About")
                SettingsCard {
                    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                        CircleIcon(DialIcons.Calculator, size = 40.dp, tint = c.accent)
                        Spacer(Modifier.width(Spacing.l))
                        Column(Modifier.weight(1f)) {
                            Text("CentiCalc $version", style = NmTheme.type.title, color = c.textPrimary)
                            Text("Works offline: it has no internet access, no accounts and no tracking.", style = NmTheme.type.bodySmall, color = c.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

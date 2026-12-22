package com.centikeys.settings

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.ui.platform.LocalConfiguration
import com.centikeys.keyboard.ui.KeycapMascot
import com.centikeys.keyboard.ui.keyboardBackdrop
import com.centikeys.keyboard.SuiteScene
import com.centikeys.keyboard.SuiteKeys
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centikeys.keyboard.CentiKeyboardService
import com.centikeys.keyboard.ColorSlot
import com.centikeys.keyboard.KeyboardPalette
import com.centikeys.keyboard.KeyboardThemeId
import com.centikeys.keyboard.ui.KeyboardColors
import com.centikeys.keyboard.ui.MiniKeyboard
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.lifecycle.viewmodel.compose.viewModel
import com.centikeys.keyboard.KeyboardPreferencesRepository
import com.centikeys.keyboard.KeyboardBackground
import com.centikeys.keyboard.rememberKeyboardBackground
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import kotlinx.coroutines.launch
import com.centikeys.keyboard.KeyboardSettings
import com.centikeys.keyboard.SystemNavigation
import com.centikeys.keyboard.LetterLayout
import com.centikeys.keyboard.BorderStyle
import com.centikeys.keyboard.GlyphStyle
import com.centikeys.keyboard.KeyShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import kotlin.math.roundToInt
import com.centikeys.keyboard.ui.DotLogo
import com.centikeys.ui.GroupLabel
import com.centikeys.ui.LocalMessenger
import com.centikeys.ui.NmDivider
import com.centikeys.ui.PillButton
import com.centikeys.ui.SettingsCard
import com.centikeys.ui.SettingsDivider
import com.centikeys.ui.ToggleRow
import com.centikeys.keyboard.DictionaryStore
import com.centikeys.keyboard.KeyFont
import com.centikeys.keyboard.KeySound
import com.centikeys.keyboard.PressStyle
import com.centikeys.ui.theme.NmIcons
import com.centikeys.ui.theme.NmTheme
import com.centikeys.ui.theme.Spacing

/** Keyboard (CentiKeys) settings: setup, live preview, themes, custom colours and typing options. */
@Composable
fun KeyboardSettingsScreen(initialTab: SettingsTab = SettingsTab.THEMES) {
    val appContext = LocalContext.current.applicationContext
    val vm = viewModel { KeyboardSettingsViewModel(KeyboardPreferencesRepository(appContext)) }
    val state by vm.state.collectAsStateWithLifecycle()
    val message = LocalMessenger.current
    val colors = NmTheme.colors
    val status = rememberKeyboardStatus()
    var editing by remember { mutableStateOf<ColorSlot?>(null) }
    val photo = rememberKeyboardBackground(state.saved)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var dimDraft by remember { mutableStateOf<Int?>(null) }
    val pickPhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            scope.launch {
                if (KeyboardBackground.save(context.applicationContext, uri)) {
                    vm.setBackgroundImage(true)
                    message("Background photo set")
                } else {
                    message("Couldn't open that photo")
                }
            }
        }
    }
    // Follows the slider while dragging; saved when the finger lifts.
    var heightDraft by remember { mutableStateOf<Int?>(null) }
    val height = heightDraft ?: state.saved.heightPercent
    var spaceDraft by remember { mutableStateOf<Int?>(null) }
    val gestureNav = remember { SystemNavigation.isGesture(appContext) }
    val bottomSpaceAuto = spaceDraft == null && state.saved.bottomSpace == KeyboardSettings.AUTO_BOTTOM_SPACE
    val bottomSpace = spaceDraft ?: state.saved.effectiveBottomSpace(gestureNav)
    // Sliders save as they move (so a value sticks even if the slider never reports the drag ending);
    // their drafts only bridge the moment until the saved value comes back.
    LaunchedEffect(state.saved.bottomSpace) { if (spaceDraft == state.saved.bottomSpace) spaceDraft = null }
    LaunchedEffect(state.saved.heightPercent) { if (heightDraft == state.saved.heightPercent) heightDraft = null }
    LaunchedEffect(state.saved.backgroundDim) { if (dimDraft == state.saved.backgroundDim) dimDraft = null }

    var tab by rememberSaveable { mutableStateOf(initialTab) }
    val setUp = status.enabled && status.active

    val screenWidth = LocalConfiguration.current.screenWidthDp
    // Cards per row: two on phones, more on tablets and landscape (content is capped at MaxContent).
    val themeColumns = (minOf(screenWidth, MaxContent.value.toInt()) / 170).coerceIn(2, 5)
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal))
            .imePadding(),
    ) {
        // Fixed top: the header and the tabs. Everything else scrolls.
        Header(setUp, state.saved.theme, state.saved.theme.palette(state.saved.custom))
        Spacer(Modifier.height(Spacing.m))
        val unseenUpdates = state.loaded && state.saved.seenUpdates < Changelog.size
        TabRow(tab, unseenUpdates, onSelect = { tab = it })
        // Opening About marks the updates as seen.
        LaunchedEffect(tab, unseenUpdates) {
            if (tab == SettingsTab.ABOUT && unseenUpdates) vm.markUpdatesSeen(Changelog.size)
        }
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(top = Spacing.xs, bottom = Spacing.xxl + if (state.dirty) 0.dp else navBottom),
        ) {
            // Setup steps until CentiKeys is on and chosen, above whichever tab is open.
            if (!setUp) {
                item(key = "setup") {
                    Column(Modifier.centered()) {
                        SectionTitle("Get started")
                        SetupCard(status)
                    }
                }
            }
            when (tab) {
                SettingsTab.THEMES -> {
                    themeGrid(state, themeColumns, onSelect = vm::select)
                    section(if (state.selected == KeyboardThemeId.CUSTOM) "Custom colours" else "Colours") {
                        ColorsCard(state.palette, custom = state.selected == KeyboardThemeId.CUSTOM, onEdit = { editing = it }, onReset = vm::resetCustom)
                    }
                }
                SettingsTab.STYLE -> {
                    section("Toolbar text") { ToolbarTextCard(state.saved.toolbarText, vm::setToolbarText) }
                    if (state.selected == KeyboardThemeId.CRIMSON_PLATE || state.saved.theme == KeyboardThemeId.CRIMSON_PLATE) {
                        section("Crimson Plate text") {
                            PlateTextCard(state.saved) { t, g, l, sp -> vm.setPlateText(t, g, l, sp) }
                        }
                    }
                    section("HUD effects") { HudEffectsCard(state.saved.hudEffects, vm::setHudEffects) }
                    section("Keyboard mode") {
                        KeyboardModeCard(state.saved.keyboardMode, state.saved.oneHandedRight, vm::setKeyboardMode, vm::setOneHandedRight)
                    }
                    section("Key shape") { KeyShapeCard(state.saved.keyShape, state.palette, vm::setKeyShape) }
                    section("Key borders") { BorderStyleCard(state.saved.borderStyle, state.palette, vm::setBorderStyle) }
                    section("Background photo") {
                        PhotoCard(
                            photo = photo,
                            enabled = state.saved.backgroundImage,
                            dim = dimDraft ?: state.saved.backgroundDim,
                            blur = state.saved.backgroundBlur,
                            onPick = { pickPhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                            onRemove = {
                                vm.setBackgroundImage(false)
                                scope.launch { KeyboardBackground.delete(context.applicationContext) }
                            },
                            onDim = {
                                if (it != dimDraft) {
                                    dimDraft = it
                                    vm.setBackgroundDim(it)
                                }
                            },
                            onDimDone = {
                                // Saved while dragging; the draft clears once the saved value catches up.
                            },
                            onBlur = vm::setBackgroundBlur,
                        )
                    }
                    section("Size") {
                        HeightCard(
                            value = height,
                            onChange = {
                                if (it != heightDraft) {
                                    heightDraft = it
                                    vm.setHeightPercent(it)
                                }
                            },
                            onDone = {
                                // Saved while dragging; the draft clears once the saved value catches up.
                            },
                            bottomSpace = bottomSpace,
                            bottomSpaceAuto = bottomSpaceAuto,
                            onSpaceAuto = {
                                spaceDraft = null
                                vm.setBottomSpace(KeyboardSettings.AUTO_BOTTOM_SPACE)
                            },
                            onSpaceChange = {
                                if (it != spaceDraft) {
                                    spaceDraft = it
                                    vm.setBottomSpace(it)
                                }
                            },
                            onSpaceDone = {
                                // Saved while dragging; the draft clears once the saved value catches up.
                            },
                        )
                    }
                }
                SettingsTab.TYPING -> {
                    section("Keyboard layout") { LayoutCard(state.saved.layout, vm::setLayout) }
                    section("Typing") {
                        SettingsCard {
                            ToggleRow(NmIcons.Keyboard, "Key popup", "Show the letter above your finger", state.saved.keyPopup, vm::setKeyPopup)
                            SettingsDivider()
                            ToggleRow(NmIcons.Waveform, "Vibrate on keypress", "A light tap you can feel", state.saved.haptics, vm::setHaptics)
                            SettingsDivider()
                            ToggleRow(NmIcons.Sort, "Number row", "Show 1–0 above the letters", state.saved.numberRow, vm::setNumberRow)
                            SettingsDivider()
                            ToggleRow(NmIcons.Phone, "Number pad for numbers", "Phone-style pad in number and phone fields", state.saved.numberPad, vm::setNumberPad)
                            SettingsDivider()
                            ToggleRow(NmIcons.Note, "Word suggestions", "Never shown in password fields", state.saved.suggestions, vm::setSuggestions)
                            SettingsDivider()
                            ToggleRow(NmIcons.Pulse, "Glyph light", "Dots along the top light up as you type", state.saved.glyphLight, vm::setGlyphLight)
                            if (state.saved.glyphLight) GlyphStyleRow(state.saved.glyphStyle, vm::setGlyphStyle)
                            SettingsDivider()
                            ToggleRow(NmIcons.Play, "Boot animation", "Keys power on when the keyboard opens", state.saved.bootAnimation, vm::setBootAnimation)
                        }
                    }
                    section("Sound & feel") {
                        SettingsCard {
                            ChoiceRow("Key sound", KeySound.entries, state.saved.keySound, { it.label }, { it.description }, vm::setKeySound)
                            SettingsDivider()
                            ChoiceRow("Press style", PressStyle.entries, state.saved.pressStyle, { it.label }, { it.description }, vm::setPressStyle)
                            SettingsDivider()
                            ChoiceRow("Key font", KeyFont.entries, state.saved.keyFont, { it.label }, { null }, vm::setKeyFont)
                        }
                    }
                    section("Dictionary") { DictionaryCard(state.saved.learnWords, vm::setLearnWords) }
                    section("Voice typing") { VoiceCard() }
                    section("Try it") { TryField() }
                }
                SettingsTab.ABOUT -> {
                    section("What's new") { UpdatesCard() }
                    section("About") { AboutCard() }
                }
            }
        }
        // Only there when a picked theme or colour hasn't been applied yet.
        AnimatedVisibility(
            visible = state.dirty,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            ApplyBar(
                dirty = state.dirty,
                label = state.selected.label,
                onApply = { vm.apply { message("${state.selected.label} theme applied") } },
            )
        }
    }

    editing?.let { slot ->
        ColorPickerDialog(
            title = slot.label,
            initial = state.palette[slot],
            onConfirm = {
                vm.setColor(slot, it)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

// ---- Layout pieces -----------------------------------------------------------------------------

enum class SettingsTab(val label: String) { THEMES("Themes"), STYLE("Style"), TYPING("Typing"), ABOUT("About") }

/** Widest the settings get: on tablets and in landscape the content sits centred at this width. */
private val MaxContent = 840.dp

/** Full width on phones; centred and capped at [MaxContent] on wider screens. */
private fun Modifier.centered(): Modifier = fillMaxWidth().wrapContentWidth(Alignment.CenterHorizontally).widthIn(max = MaxContent)

/** A titled section of the list: a small label, then its card. */
private fun androidx.compose.foundation.lazy.LazyListScope.section(title: String, content: @Composable () -> Unit) {
    item(key = "section-$title") {
        Column(Modifier.centered()) {
            SectionTitle(title)
            content()
        }
    }
}

/** A selectable pill, used by every row of choices. */
@Composable
private fun Chip(text: String, on: Boolean, onClick: () -> Unit) {
    val colors = NmTheme.colors
    val fill by animateColorAsState(if (on) colors.accent else colors.surfaceHigh, label = "chipFill")
    val ink by animateColorAsState(if (on) colors.onAccent else colors.textSecondary, label = "chipInk")
    Box(
        Modifier
            .height(36.dp)
            .clip(RoundedCornerShape(50))
            .background(fill)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = on }
            .padding(horizontal = 14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text.uppercase(), style = NmTheme.type.dotCaption, color = ink, maxLines = 1)
    }
}

/** Choice pills that wrap onto more lines instead of scrolling sideways. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChipFlow(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    FlowRow(
        modifier,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) { content() }
}

/** Animated logo and name, and a status badge once CentiKeys is the keyboard. */
@Composable
private fun Header(setUp: Boolean, theme: KeyboardThemeId, palette: KeyboardPalette) {
    val colors = NmTheme.colors
    val pulse by rememberInfiniteTransition(label = "status").animateFloat(
        initialValue = 1f,
        targetValue = 0.35f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse",
    )
    Row(
        Modifier
            .statusBarsPadding()
            .centered()
            .padding(start = Spacing.l, end = Spacing.l, top = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // The theme in use, as a moving mascot in place of the logo (like CentiMusic's home header).
        Box(Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            ThemeCardMascot(theme, palette, animate = true, size = 52.dp)
        }
        Spacer(Modifier.width(Spacing.s))
        AnimatedWordmark(
            "CentiKeys",
            style = NmTheme.type.screenTitle.copy(fontSize = 26.sp),
            color = colors.textPrimary,
            accent = colors.accent,
            modifier = Modifier.weight(1f),
        )
        if (setUp) {
            Row(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.surface)
                    .padding(horizontal = Spacing.m, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(7.dp).graphicsLayer { alpha = pulse }.clip(CircleShape).background(colors.accent))
                Spacer(Modifier.width(Spacing.s))
                Text("ACTIVE", style = NmTheme.type.dotCaption, color = colors.textSecondary)
            }
        }
    }
}

/** Segmented control for the four sections. */
@Composable
private fun TabRow(selected: SettingsTab, aboutDot: Boolean, onSelect: (SettingsTab) -> Unit) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .centered()
            .padding(horizontal = Spacing.l)
            .height(46.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.surface)
            .border(1.dp, colors.divider, RoundedCornerShape(50))
            .padding(4.dp),
    ) {
        SettingsTab.entries.forEach { tab ->
            val on = tab == selected
            val fill by animateColorAsState(if (on) colors.inverse else colors.surface, label = "tabFill")
            val text by animateColorAsState(if (on) colors.onInverse else colors.textSecondary, label = "tabText")
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(50))
                    .background(fill)
                    .clickable(role = Role.Tab) { onSelect(tab) }
                    .semantics { this.selected = on },
                contentAlignment = Alignment.Center,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(tab.label.uppercase(), style = NmTheme.type.dotCaption, color = text, maxLines = 1)
                    if (tab == SettingsTab.ABOUT && aboutDot) {
                        Spacer(Modifier.width(4.dp))
                        Box(Modifier.size(6.dp).clip(CircleShape).background(colors.accent))
                    }
                }
            }
        }
    }
}

/** Small dot-matrix label above a card. */
@Composable
private fun SectionTitle(text: String) {
    Text(
        text.uppercase(),
        style = NmTheme.type.dotCaption,
        color = NmTheme.colors.textSecondary,
        modifier = Modifier.padding(start = Spacing.gutter + Spacing.xs, end = Spacing.gutter, top = Spacing.xl, bottom = Spacing.s),
    )
}

// ---- Setup -------------------------------------------------------------------------------------

private data class KeyboardStatus(val enabled: Boolean, val active: Boolean)

private fun readKeyboardStatus(context: Context): KeyboardStatus {
    val component = ComponentName(context, CentiKeyboardService::class.java)
    val imm = context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
    val enabled = runCatching { imm.enabledInputMethodList.any { it.component == component } }.getOrDefault(false)
    val active = runCatching {
        Settings.Secure.getString(context.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD)
            ?.let { ComponentName.unflattenFromString(it) } == component
    }.getOrDefault(false)
    return KeyboardStatus(enabled, active)
}

/** Whether CentiKeys is enabled and selected; updates when the user returns or switches keyboards. */
@Composable
private fun rememberKeyboardStatus(): KeyboardStatus {
    val context = LocalContext.current
    var status by remember { mutableStateOf(readKeyboardStatus(context)) }
    LifecycleResumeEffect(Unit) {
        status = readKeyboardStatus(context)
        onPauseOrDispose { }
    }
    DisposableEffect(Unit) {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                status = readKeyboardStatus(context)
            }
        }
        val resolver = context.contentResolver
        resolver.registerContentObserver(Settings.Secure.getUriFor(Settings.Secure.DEFAULT_INPUT_METHOD), false, observer)
        resolver.registerContentObserver(Settings.Secure.getUriFor(Settings.Secure.ENABLED_INPUT_METHODS), false, observer)
        onDispose { resolver.unregisterContentObserver(observer) }
    }
    return status
}

@Composable
private fun SetupCard(status: KeyboardStatus) {
    val context = LocalContext.current
    SettingsCard {
        StepRow(
            number = 1,
            title = "Enable CentiKeys",
            subtitle = if (status.enabled) "Turned on in system settings" else "Turn it on in system keyboard settings",
            done = status.enabled,
            onClick = {
                runCatching { context.startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
            },
        )
        SettingsDivider()
        StepRow(
            number = 2,
            title = "Switch to CentiKeys",
            subtitle = if (status.active) "It's your keyboard now" else "Choose it from the keyboard list",
            done = status.active,
            enabled = status.enabled,
            onClick = {
                (context.getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager).showInputMethodPicker()
            },
        )
    }
}

@Composable
private fun StepRow(number: Int, title: String, subtitle: String, done: Boolean, onClick: () -> Unit, enabled: Boolean = true) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .graphicsLayer { alpha = if (enabled) 1f else 0.45f }
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (done) colors.accent else colors.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            if (done) {
                Icon(NmIcons.Check, null, tint = colors.onAccent, modifier = Modifier.size(20.dp))
            } else {
                Text(number.toString(), style = NmTheme.type.label, color = colors.textPrimary)
            }
        }
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = colors.textPrimary)
            Text(subtitle, style = NmTheme.type.caption, color = colors.textSecondary)
        }
        if (done) {
            Text("DONE", style = NmTheme.type.dotCaption, color = colors.textTertiary)
        } else {
            Icon(NmIcons.ChevronRight, null, tint = colors.textTertiary, modifier = Modifier.size(18.dp))
        }
    }
}

// ---- Layout ----------------------------------------------------------------------------------

/** Letter layout choice; each row shows the layout's top row so they're easy to tell apart. */
@Composable
private fun LayoutCard(selected: LetterLayout, onSelect: (LetterLayout) -> Unit) {
    val colors = NmTheme.colors
    SettingsCard {
        LetterLayout.entries.forEachIndexed { i, layout ->
            if (i > 0) SettingsDivider()
            val on = layout == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .clickable(role = Role.RadioButton) { onSelect(layout) }
                    .semantics { this.selected = on }
                    .padding(horizontal = Spacing.gutter, vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // A strip of mini keys spelling the top row.
                Row(Modifier.width(132.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    layout.top.take(6).forEach { c ->
                        Box(
                            Modifier
                                .size(20.dp)
                                .clip(RoundedCornerShape(5.dp))
                                .background(if (on) colors.accent else colors.surfaceHigh),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                c.uppercase(),
                                style = NmTheme.type.dotCaption.copy(fontSize = 11.sp),
                                color = if (on) colors.onAccent else colors.textPrimary,
                            )
                        }
                    }
                }
                Spacer(Modifier.width(Spacing.m))
                Column(Modifier.weight(1f)) {
                    Text(layout.label, style = NmTheme.type.title, color = colors.textPrimary)
                    Text(layout.description, style = NmTheme.type.caption, color = colors.textSecondary)
                }
                if (on) Icon(NmIcons.Check, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
            }
        }
    }
}

// ---- Key shape ---------------------------------------------------------------------------------

/** Four key shapes, each shown as a sample key in the current theme. */
@Composable
private fun KeyShapeCard(selected: KeyShape, palette: KeyboardPalette, onSelect: (KeyShape) -> Unit) {
    val colors = NmTheme.colors
    val kb = remember(palette) { KeyboardColors.from(palette) }
    SettingsCard {
      BoxWithConstraints {
        // Three to a row on phones, more on wider screens (all seven on a tablet).
        val perRow = (maxWidth / 104.dp).toInt().coerceIn(3, KeyShape.entries.size)
      Column {
        KeyShape.entries.chunked(perRow).forEach { rowShapes ->
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            rowShapes.forEach { shape ->
                val on = shape == selected
                val sampleShape: androidx.compose.ui.graphics.Shape = when (shape) {
                    KeyShape.ROUNDED, KeyShape.OUTLINE -> RoundedCornerShape(10.dp)
                    KeyShape.SOFT -> RoundedCornerShape(14.dp)
                    KeyShape.PILL -> RoundedCornerShape(20.dp)
                    KeyShape.SQUARE -> RoundedCornerShape(3.dp)
                    KeyShape.CHAMFER -> androidx.compose.foundation.shape.CutCornerShape(8.dp)
                    KeyShape.HEX -> androidx.compose.foundation.shape.GenericShape { size, _ ->
                        val c = size.width * 0.28f
                        moveTo(0f, size.height / 2)
                        lineTo(c, 0f)
                        lineTo(size.width - c, 0f)
                        lineTo(size.width, size.height / 2)
                        lineTo(size.width - c, size.height)
                        lineTo(c, size.height)
                        close()
                    }
                }
                val outline = shape == KeyShape.OUTLINE
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (on) colors.surfaceHigh else Color.Transparent)
                        .clickable(role = Role.RadioButton) { onSelect(shape) }
                        .semantics { this.selected = on }
                        .padding(vertical = Spacing.s),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .size(width = 56.dp, height = 50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(kb.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            Modifier
                                .size(width = 34.dp, height = 40.dp)
                                .clip(sampleShape)
                                .background(if (outline) Color.Transparent else kb.key)
                                .border(if (outline) 2.dp else 1.dp, if (outline) androidx.compose.ui.graphics.lerp(kb.border, kb.text, 0.35f) else kb.border, sampleShape),
                            contentAlignment = Alignment.Center,
                        ) { Text("a", style = NmTheme.type.label, color = kb.text) }
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    Text(shape.label, style = NmTheme.type.caption, color = if (on) colors.textPrimary else colors.textSecondary, maxLines = 1)
                }
            }
            // Keeps the last row's samples the same size as the rows above.
            repeat(perRow - rowShapes.size) { Spacer(Modifier.weight(1f)) }
        }
        }
      }
      }
    }
}

// ---- What's new ----------------------------------------------------------------------------------

/** The latest update in full, and earlier ones folded under "Earlier updates". */
@Composable
private fun UpdatesCard() {
    val colors = NmTheme.colors
    var showEarlier by remember { mutableStateOf(false) }
    SettingsCard {
        Column(Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.m)) {
            Changelog.firstOrNull()?.let { ReleaseBlock(it, latest = true) }
            if (Changelog.size > 1) {
                Spacer(Modifier.height(Spacing.s))
                NmDivider()
                Text(
                    if (showEarlier) "HIDE EARLIER UPDATES" else "EARLIER UPDATES",
                    style = NmTheme.type.dotCaption,
                    color = colors.accent,
                    modifier = Modifier
                        .padding(top = Spacing.s)
                        .clip(RoundedCornerShape(50))
                        .clickable(role = Role.Button) { showEarlier = !showEarlier }
                        .padding(vertical = Spacing.s),
                )
                if (showEarlier) {
                    Changelog.drop(1).forEach { release ->
                        Spacer(Modifier.height(Spacing.m))
                        ReleaseBlock(release, latest = false)
                    }
                }
            }
        }
    }
}

@Composable
private fun ReleaseBlock(release: Release, latest: Boolean) {
    val colors = NmTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (latest) {
            Text(
                "NEW",
                style = NmTheme.type.dotCaption,
                color = colors.onAccent,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(colors.accent)
                    .padding(horizontal = Spacing.s, vertical = 2.dp),
            )
            Spacer(Modifier.width(Spacing.s))
        }
        Text(release.title, style = NmTheme.type.title, color = colors.textPrimary, modifier = Modifier.weight(1f))
        Text(release.date.uppercase(), style = NmTheme.type.dotCaption, color = colors.textTertiary)
    }
    Spacer(Modifier.height(Spacing.xs))
    release.items.forEach { item ->
        Row(Modifier.padding(top = 3.dp)) {
            Text("·", style = NmTheme.type.body, color = colors.accent, modifier = Modifier.width(14.dp))
            Text(item, style = NmTheme.type.bodySmall, color = colors.textSecondary)
        }
    }
}

// ---- Crimson Plate text ------------------------------------------------------------------------

/** The header title, tag and tagline for the Crimson Plate theme. */
@Composable
private fun PlateTextCard(saved: KeyboardSettings, onChange: (String, String, String, String) -> Unit) {
    val colors = NmTheme.colors
    var title by remember { mutableStateOf<String?>(null) }
    var tag by remember { mutableStateOf<String?>(null) }
    var tagline by remember { mutableStateOf<String?>(null) }
    var space by remember { mutableStateOf<String?>(null) }
    val t = title ?: saved.headerTitle
    val g = tag ?: saved.headerTag
    val l = tagline ?: saved.headerTagline
    val sp = space ?: saved.spaceLabel
    SettingsCard {
        Column(Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.m), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
            PlateField("Title", t, 16) { title = it; onChange(it, g, l, sp) }
            PlateField("Tag (in red)", g, 12) { tag = it; onChange(t, it, l, sp) }
            PlateField("Tagline", l, 40) { tagline = it; onChange(t, g, it, sp) }
        }
    }
}

@Composable
private fun PlateField(label: String, value: String, max: Int, onChange: (String) -> Unit) {
    val colors = NmTheme.colors
    Column {
        Text(label.uppercase(), style = NmTheme.type.dotCaption, color = colors.textSecondary)
        Spacer(Modifier.height(Spacing.xs))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.surfaceHigh)
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
        ) {
            BasicTextField(
                value = value,
                onValueChange = { onChange(it.replace("\n", " ").take(max)) },
                singleLine = true,
                textStyle = NmTheme.type.body.copy(color = colors.textPrimary),
                cursorBrush = SolidColor(colors.accent),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

// ---- HUD effects ---------------------------------------------------------------------------------

/** One switch per HUD effect. */
@Composable
private fun HudEffectsCard(effects: com.centikeys.keyboard.HudEffects, onChange: (com.centikeys.keyboard.HudEffects) -> Unit) {
    SettingsCard {
        ToggleRow(NmIcons.Shield, "HUD frame", "Corner brackets, ticks and a faint grid", effects.frame) { onChange(effects.copy(frame = it)) }
        SettingsDivider()
        ToggleRow(NmIcons.Pulse, "Reactor space bar", "A glowing core that spins up as you type", effects.reactor) { onChange(effects.copy(reactor = it)) }
        SettingsDivider()
        ToggleRow(NmIcons.Waveform, "Shockwave presses", "A ring and a targeting reticle on each key", effects.shockwave) { onChange(effects.copy(shockwave = it)) }
        SettingsDivider()
        ToggleRow(NmIcons.Edit, "Light trail", "A line joins your last few keys", effects.trail) { onChange(effects.copy(trail = it)) }
        SettingsDivider()
        ToggleRow(NmIcons.Play, "Terminal boot line", "\"SYSTEMS ONLINE\" types out when the keyboard opens", effects.terminal) { onChange(effects.copy(terminal = it)) }
        SettingsDivider()
        ToggleRow(NmIcons.Palette, "Theme switch glitch", "A quick glitch when the theme changes", effects.glitch) { onChange(effects.copy(glitch = it)) }
        SettingsDivider()
        ToggleRow(NmIcons.Refresh, "Curved one-handed rows", "Rows bend to follow your thumb", effects.curved) { onChange(effects.copy(curved = it)) }
    }
}

// ---- Keyboard mode -------------------------------------------------------------------------------

/** Full, one-handed (with side choice) or floating. */
@Composable
private fun KeyboardModeCard(
    mode: com.centikeys.keyboard.KeyboardMode,
    right: Boolean,
    onMode: (com.centikeys.keyboard.KeyboardMode) -> Unit,
    onRight: (Boolean) -> Unit,
) {
    val colors = NmTheme.colors
    SettingsCard {
        ChipFlow(Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.m)) {
            com.centikeys.keyboard.KeyboardMode.entries.forEach { m ->
                Chip(m.label, m == mode) { onMode(m) }
            }
        }
        if (mode == com.centikeys.keyboard.KeyboardMode.ONE_HANDED) {
            ToggleRow(NmIcons.ChevronRight, "Keys on the right", "Off puts them on the left", right, onRight)
        }
        Text(
            when (mode) {
                com.centikeys.keyboard.KeyboardMode.FULL -> "The full-width keyboard."
                com.centikeys.keyboard.KeyboardMode.ONE_HANDED -> "Narrower keys on one side; the side strip swaps sides or goes back to full."
                com.centikeys.keyboard.KeyboardMode.FLOATING -> "Drag the handle to move it anywhere; the arrow on the handle docks it again."
            },
            style = NmTheme.type.caption,
            color = colors.textTertiary,
            modifier = Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.m),
        )
    }
}

// ---- Glyph style --------------------------------------------------------------------------------

/** Chips for the Glyph light's reaction, shown under its switch. */
@Composable
private fun GlyphStyleRow(selected: GlyphStyle, onSelect: (GlyphStyle) -> Unit) {
    val colors = NmTheme.colors
    Column(Modifier.padding(start = 76.dp, end = Spacing.l, bottom = Spacing.m)) {
        ChipFlow {
            GlyphStyle.entries.forEach { style -> Chip(style.label, style == selected) { onSelect(style) } }
        }
        Spacer(Modifier.height(Spacing.xs))
        Text(selected.description, style = NmTheme.type.caption, color = colors.textTertiary)
    }
}

// ---- Sound & feel ------------------------------------------------------------------------------

/** A titled row of choice chips, with the chosen one's description underneath. */
@Composable
private fun <T> ChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    description: (T) -> String?,
    onSelect: (T) -> Unit,
) {
    val colors = NmTheme.colors
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.m)) {
        Text(title, style = NmTheme.type.title, color = colors.textPrimary)
        Spacer(Modifier.height(Spacing.s))
        ChipFlow {
            options.forEach { option -> Chip(label(option), option == selected) { onSelect(option) } }
        }
        description(selected)?.let {
            Spacer(Modifier.height(Spacing.xs))
            Text(it, style = NmTheme.type.caption, color = colors.textTertiary)
        }
    }
}

/** Learning new words: on/off, how many are known, and forget them all. */
@Composable
private fun DictionaryCard(learn: Boolean, onLearn: (Boolean) -> Unit) {
    val colors = NmTheme.colors
    val context = LocalContext.current
    LaunchedEffect(Unit) { DictionaryStore.get(context) }
    val count by DictionaryStore.count.collectAsState()
    val message = LocalMessenger.current
    SettingsCard {
        ToggleRow(NmIcons.Note, "Learn new words", "Your words are suggested first. Kept on this phone only, never in password fields", learn, onLearn)
        SettingsDivider()
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (count == 1) "1 word remembered" else "$count words remembered",
                style = NmTheme.type.body,
                color = colors.textSecondary,
                modifier = Modifier.weight(1f),
            )
            Text(
                "CLEAR",
                style = NmTheme.type.dotCaption,
                color = if (count > 0) colors.accent else colors.textTertiary,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(enabled = count > 0, role = Role.Button) {
                        DictionaryStore.clear(context)
                        message("Dictionary cleared")
                    }
                    .padding(horizontal = Spacing.m, vertical = Spacing.s),
            )
        }
    }
}

/** Voice typing: whether the microphone is allowed, with a button to allow it. */
@Composable
private fun VoiceCard() {
    val colors = NmTheme.colors
    val context = LocalContext.current
    fun granted() = context.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED
    var allowed by remember { mutableStateOf(granted()) }
    // Re-check when coming back, e.g. after allowing it in system settings.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        allowed = granted()
        onPauseOrDispose { }
    }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission(),
    ) { allowed = it }
    SettingsCard {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Microphone", style = NmTheme.type.title, color = colors.textPrimary)
                Text(
                    if (allowed) "Tap the mic on the keyboard. Say “new line”, “delete that” or “send”." else "Needed to hear you. Only used while the voice panel is open.",
                    style = NmTheme.type.caption,
                    color = colors.textSecondary,
                )
            }
            Spacer(Modifier.width(Spacing.m))
            if (allowed) {
                Icon(NmIcons.Check, contentDescription = "Allowed", tint = colors.accent, modifier = Modifier.size(20.dp))
            } else {
                Text(
                    "ALLOW",
                    style = NmTheme.type.dotCaption,
                    color = colors.onAccent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(colors.accent)
                        .clickable(role = Role.Button) { ask.launch(android.Manifest.permission.RECORD_AUDIO) }
                        .padding(horizontal = Spacing.m, vertical = Spacing.s),
                )
            }
        }
    }
}

// ---- Key borders -------------------------------------------------------------------------------

/** Five border styles, each shown on a sample key in the current theme's colours. */
@Composable
private fun BorderStyleCard(selected: BorderStyle, palette: KeyboardPalette, onSelect: (BorderStyle) -> Unit) {
    val colors = NmTheme.colors
    val kb = remember(palette) { KeyboardColors.from(palette) }
    SettingsCard {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.l, vertical = Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            BorderStyle.entries.forEach { style ->
                val on = style == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (on) colors.surfaceHigh else Color.Transparent)
                        .clickable(role = Role.RadioButton) { onSelect(style) }
                        .semantics { this.selected = on }
                        .padding(vertical = Spacing.s),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // A sample key on the theme's background.
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .widthIn(max = 52.dp)
                            .aspectRatio(52f / 46f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(kb.background),
                        contentAlignment = Alignment.Center,
                    ) {
                        androidx.compose.foundation.Canvas(Modifier.size(width = 36.dp, height = 32.dp)) {
                            val r = androidx.compose.ui.geometry.CornerRadius(9.dp.toPx())
                            val glow = style == BorderStyle.GLOW
                            if (glow) {
                                drawRoundRect(kb.accent.copy(alpha = 0.25f), topLeft = androidx.compose.ui.geometry.Offset(-2.dp.toPx(), -2.dp.toPx()),
                                    size = androidx.compose.ui.geometry.Size(size.width + 4.dp.toPx(), size.height + 4.dp.toPx()),
                                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(11.dp.toPx()),
                                    style = androidx.compose.ui.graphics.drawscope.Stroke(3.dp.toPx()))
                            }
                            drawRoundRect(kb.key, cornerRadius = r)
                            val w = if (style == BorderStyle.BOLD) 2.2.dp.toPx() else 1.dp.toPx()
                            val stroke = when (style) {
                                BorderStyle.NONE -> null
                                BorderStyle.DOTTED -> androidx.compose.ui.graphics.drawscope.Stroke(
                                    1.7.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round,
                                    pathEffect = androidx.compose.ui.graphics.PathEffect.dashPathEffect(floatArrayOf(0.01f, 4.dp.toPx())),
                                )
                                else -> androidx.compose.ui.graphics.drawscope.Stroke(w)
                            }
                            val line = when (style) {
                                BorderStyle.GLOW -> kb.accent
                                BorderStyle.DOTTED -> androidx.compose.ui.graphics.lerp(kb.border, kb.text, 0.45f)
                                BorderStyle.BOLD -> kb.border.copy(alpha = 1f)
                                else -> kb.border.copy(alpha = 0.6f)
                            }
                            if (stroke != null) {
                                drawRoundRect(line, topLeft = androidx.compose.ui.geometry.Offset(w / 2, w / 2),
                                    size = androidx.compose.ui.geometry.Size(size.width - w, size.height - w), cornerRadius = r, style = stroke)
                            }
                        }
                        Text("a", style = NmTheme.type.label, color = kb.text)
                    }
                    Spacer(Modifier.height(Spacing.xs))
                    Text(style.label, style = NmTheme.type.caption, color = if (on) colors.textPrimary else colors.textSecondary, maxLines = 1)
                }
            }
        }
        Text(
            selected.description,
            style = NmTheme.type.caption,
            color = colors.textTertiary,
            modifier = Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.m),
        )
    }
}

// ---- Toolbar text ------------------------------------------------------------------------------

/** The label at the left of the keyboard's toolbar: any text, saved as you type. */
@Composable
private fun ToolbarTextCard(saved: String, onChange: (String) -> Unit) {
    val colors = NmTheme.colors
    // Follows what's saved until the user starts typing, then keeps their text (saves can lag behind keystrokes).
    var draft by remember { mutableStateOf<String?>(null) }
    val text = draft ?: saved
    SettingsCard {
        Column(Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.m)) {
            Text("Shown at the left of the keyboard's toolbar", style = NmTheme.type.caption, color = colors.textSecondary)
            Spacer(Modifier.height(Spacing.s))
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceHigh)
                    .padding(horizontal = Spacing.l, vertical = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.weight(1f)) {
                    if (text.isEmpty()) Text("Leave empty for no text", style = NmTheme.type.label, color = colors.textTertiary)
                    BasicTextField(
                        value = text,
                        onValueChange = {
                            val v = it.replace("\n", " ").take(KeyboardSettings.MAX_TOOLBAR_TEXT)
                            draft = v
                            onChange(v)
                        },
                        singleLine = true,
                        textStyle = NmTheme.type.label.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.width(Spacing.s))
                Text("${text.length}/${KeyboardSettings.MAX_TOOLBAR_TEXT}", style = NmTheme.type.caption, color = colors.textTertiary)
            }
            if (text != KeyboardSettings.DEFAULT_TOOLBAR_TEXT) {
                Spacer(Modifier.height(Spacing.s))
                PillButton("Reset", {
                    draft = KeyboardSettings.DEFAULT_TOOLBAR_TEXT
                    onChange(KeyboardSettings.DEFAULT_TOOLBAR_TEXT)
                }, icon = NmIcons.Refresh)
            }
        }
    }
}

// ---- Background photo --------------------------------------------------------------------------

@Composable
private fun PhotoCard(
    photo: ImageBitmap?,
    enabled: Boolean,
    dim: Int,
    blur: Boolean,
    onPick: () -> Unit,
    onRemove: () -> Unit,
    onDim: (Int) -> Unit,
    onDimDone: () -> Unit,
    onBlur: (Boolean) -> Unit,
) {
    val colors = NmTheme.colors
    SettingsCard {
        Row(
            Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier
                    .size(width = 64.dp, height = 44.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.surfaceHigh),
                contentAlignment = Alignment.Center,
            ) {
                if (enabled && photo != null) {
                    androidx.compose.foundation.Image(
                        photo,
                        contentDescription = "Background photo",
                        contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(NmIcons.Import, null, tint = colors.textTertiary, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.width(Spacing.l))
            Column(Modifier.weight(1f)) {
                Text(if (enabled) "Photo set" else "No photo", style = NmTheme.type.title, color = colors.textPrimary)
                Text("Shows behind the keys, on any theme", style = NmTheme.type.caption, color = colors.textSecondary)
            }
        }
        Row(
            Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            PillButton(if (enabled) "Change" else "Choose photo", onPick, icon = NmIcons.Import)
            if (enabled) PillButton("Remove", onRemove, icon = NmIcons.Trash)
        }
        if (enabled) {
            SettingsDivider()
            Row(
                Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.m),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Dim", style = NmTheme.type.title, color = colors.textPrimary, modifier = Modifier.weight(1f))
                Text("$dim%", style = NmTheme.type.dotCaption, color = colors.textSecondary)
            }
            Slider(
                value = dim.toFloat(),
                onValueChange = { onDim(((it / 5f).roundToInt() * 5).coerceIn(0, 90)) },
                onValueChangeFinished = onDimDone,
                valueRange = 0f..90f,
                steps = 17,
                colors = SliderDefaults.colors(
                    thumbColor = colors.accent,
                    activeTrackColor = colors.accent,
                    inactiveTrackColor = colors.surfaceHigh,
                    activeTickColor = colors.onAccent.copy(alpha = 0.5f),
                    inactiveTickColor = colors.textTertiary.copy(alpha = 0.5f),
                ),
                modifier = Modifier.padding(horizontal = Spacing.l),
            )
            ToggleRow(NmIcons.Appearance, "Blur", "Frosted glass look", blur, onBlur)
        }
    }
}

// ---- Height ------------------------------------------------------------------------------------

@Composable
private fun HeightCard(
    value: Int,
    onChange: (Int) -> Unit,
    onDone: () -> Unit,
    bottomSpace: Int,
    bottomSpaceAuto: Boolean,
    onSpaceAuto: () -> Unit,
    onSpaceChange: (Int) -> Unit,
    onSpaceDone: () -> Unit,
) {
    val colors = NmTheme.colors
    val min = KeyboardSettings.MIN_HEIGHT
    val max = KeyboardSettings.MAX_HEIGHT
    SettingsCard {
        Row(
            Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Key height", style = NmTheme.type.title, color = colors.textPrimary, modifier = Modifier.weight(1f))
            Text(
                when {
                    value < 90 -> "Short · $value%"
                    value > 110 -> "Tall · $value%"
                    else -> "Normal · $value%"
                },
                style = NmTheme.type.dotCaption,
                color = colors.textSecondary,
            )
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(((it / 5f).roundToInt() * 5).coerceIn(min, max)) },
            onValueChangeFinished = onDone,
            valueRange = min.toFloat()..max.toFloat(),
            steps = (max - min) / 5 - 1,
            colors = SliderDefaults.colors(
                thumbColor = colors.accent,
                activeTrackColor = colors.accent,
                inactiveTrackColor = colors.surfaceHigh,
                activeTickColor = colors.onAccent.copy(alpha = 0.5f),
                inactiveTickColor = colors.textTertiary.copy(alpha = 0.5f),
            ),
            modifier = Modifier.padding(horizontal = Spacing.l),
        )
        Row(Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, bottom = Spacing.s)) {
            Text("Shorter", style = NmTheme.type.caption, color = colors.textTertiary, modifier = Modifier.weight(1f))
            if (value != KeyboardSettings.DEFAULT_HEIGHT) {
                Text(
                    "Reset",
                    style = NmTheme.type.label,
                    color = colors.accent,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            onChange(KeyboardSettings.DEFAULT_HEIGHT)
                            onDone()
                        }
                        .padding(horizontal = Spacing.s),
                )
                Spacer(Modifier.weight(1f))
            }
            Text("Taller", style = NmTheme.type.caption, color = colors.textTertiary)
        }
        SettingsDivider()
        Row(
            Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Space below keys", style = NmTheme.type.title, color = colors.textPrimary)
                Text("Keeps the bottom row clear of system buttons. Auto adds more room with gesture navigation.", style = NmTheme.type.caption, color = colors.textSecondary)
            }
            Spacer(Modifier.width(Spacing.m))
            Text("$bottomSpace DP", style = NmTheme.type.dotCaption, color = colors.textSecondary)
        }
        // Tap to choose: saves at once, no dragging involved.
        ChipFlow(Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.m, bottom = Spacing.l)) {
            val options = listOf(KeyboardSettings.AUTO_BOTTOM_SPACE) + (0..KeyboardSettings.MAX_BOTTOM_SPACE step 8).toList()
            options.forEach { option ->
                val auto = option == KeyboardSettings.AUTO_BOTTOM_SPACE
                val on = if (auto) bottomSpaceAuto else !bottomSpaceAuto && bottomSpace == option
                Chip(if (auto) "Auto" else "$option", on) { if (auto) onSpaceAuto() else onSpaceChange(option) }
            }
        }
    }
}

// ---- Theme cards -------------------------------------------------------------------------------

/**
 * The theme cards, one lazy row at a time so only the rows on screen draw: CentiMusic's themes
 * first (Match CentiMusic and each theme on its own), then CentiKeys' own.
 */
private fun androidx.compose.foundation.lazy.LazyListScope.themeGrid(
    state: KeyboardSettingsUi,
    columns: Int,
    onSelect: (KeyboardThemeId) -> Unit,
) {
    val (fromMusic, ownThemes) = KeyboardThemeId.entries.partition { it.hasScene }
    val groups = listOf(
        Triple("CentiMusic themes", "Colours, scenery and mascot from CentiMusic", fromMusic),
        Triple("Keyboard themes", "CentiKeys' own looks and your custom colours", ownThemes),
    )
    for ((title, subtitle, group) in groups) {
        item(key = "head-$title") { Box(Modifier.centered()) { GroupHeader(title, subtitle, group.size) } }
        group.chunked(columns).forEachIndexed { r, row ->
            item(key = "row-$title-$r") {
                Row(
                    Modifier.centered().padding(horizontal = Spacing.l).padding(bottom = Spacing.m),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                ) {
                    row.forEach { id ->
                        ThemeCard(
                            id = id,
                            palette = id.palette(state.custom),
                            isSelected = id == state.selected,
                            inUse = state.loaded && id == state.saved.theme,
                            onClick = { onSelect(id) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun GroupHeader(title: String, subtitle: String, count: Int) {
    val colors = NmTheme.colors
    Column(Modifier.fillMaxWidth().padding(start = Spacing.gutter + Spacing.xs, end = Spacing.gutter + Spacing.xs, top = Spacing.xl, bottom = Spacing.m)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title.uppercase(), style = NmTheme.type.dotCaption, color = colors.textPrimary, modifier = Modifier.weight(1f))
            Text("$count", style = NmTheme.type.dotCaption, color = colors.textSecondary)
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(subtitle, style = NmTheme.type.caption, color = colors.textSecondary)
    }
}

/**
 * A theme card: a little poster of the theme (its scenery, its mascot and the keyboard in its
 * colours), then its name and a line about it.
 */
@Composable
private fun ThemeCard(id: KeyboardThemeId, palette: KeyboardPalette, isSelected: Boolean, inUse: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val shape = RoundedCornerShape(20.dp)
    val borderColor by animateColorAsState(if (isSelected) colors.accent else colors.divider, label = "cardBorder")
    val keys = remember(palette) { KeyboardColors.from(palette) }
    Column(
        modifier
            .clip(shape)
            .background(colors.surface)
            .border(if (isSelected) 2.dp else 1.dp, borderColor, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { selected = isSelected }
            .padding(Spacing.s),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(0.95f)
                .clip(RoundedCornerShape(14.dp))
                .keyboardBackdrop(keys),
        ) {
            if (id.hasScene) SuiteScene(id)
            // The theme's mascot, moving, in the top-left corner.
            Box(Modifier.align(Alignment.TopStart).padding(start = 4.dp, top = 4.dp)) {
                ThemeCardMascot(id, palette, animate = true, size = 50.dp)
            }
            MiniKeyboard(
                palette,
                scene = id,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .fillMaxHeight(0.54f),
            )
            Row(
                Modifier.align(Alignment.TopEnd).padding(Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
            if (inUse) {
                Text(
                    "IN USE",
                    style = NmTheme.type.dotCaption.copy(fontSize = 9.sp),
                    color = colors.onAccent,
                    modifier = Modifier
                        .background(colors.accent, RoundedCornerShape(50))
                        .padding(horizontal = 7.dp, vertical = 3.dp),
                )
            }
            if (isSelected) {
                Box(
                    Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(colors.accent),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(NmIcons.Check, contentDescription = "Selected", tint = colors.onAccent, modifier = Modifier.size(14.dp))
                }
            }
            }
        }
        Spacer(Modifier.height(Spacing.s))
        Row(Modifier.padding(horizontal = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
            Text(
                id.label,
                // Long names (Match CentiMusic) step down a size so they fit narrow cards.
                style = NmTheme.type.label.let { if (id.label.length > 13) it.copy(fontSize = it.fontSize * 0.8f) else it },
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(Modifier.height(Spacing.xxs))
        Text(
            id.tagline,
            style = NmTheme.type.caption,
            color = colors.textSecondary,
            maxLines = 2,
            minLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Spacing.xs).padding(bottom = Spacing.xs),
        )
    }
}

/** The card's mascot: the CentiMusic theme's own, or the CentiKeys keycap for the keyboard's themes. */
@Composable
private fun ThemeCardMascot(id: KeyboardThemeId, palette: KeyboardPalette, animate: Boolean, size: androidx.compose.ui.unit.Dp = 50.dp) {
    val suite = id.suite ?: SuiteKeys.theme.takeIf { id == KeyboardThemeId.CENTIMUSIC }
    if (suite != null || id == KeyboardThemeId.CENTIMUSIC) {
        com.centi.kit.mascot.ThemeMascot(suite ?: com.centi.kit.look.ThemeMode.NOTHING_DARK, size = size, animate = animate)
    } else {
        KeycapMascot(palette, size = size * 0.9f, animate = animate)
    }
}

@Composable
private fun ColorsCard(palette: KeyboardPalette, custom: Boolean, onEdit: (ColorSlot) -> Unit, onReset: () -> Unit) {
    val colors = NmTheme.colors
    SettingsCard {
        Text(
            if (custom) "Tap a colour to change it." else "Tap a colour to start a custom theme from this one.",
            style = NmTheme.type.caption,
            color = colors.textSecondary,
            modifier = Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.m),
        )
        // One swatch per colour, side by side.
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.m),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            ColorSlot.entries.forEach { slot ->
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(role = Role.Button) { onEdit(slot) }
                        .semantics { contentDescription = "Change ${slot.label}" }
                        .padding(vertical = Spacing.xs),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .widthIn(max = 64.dp)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(palette[slot]))
                            .border(1.dp, colors.textPrimary.copy(alpha = 0.18f), RoundedCornerShape(14.dp)),
                    )
                    Spacer(Modifier.height(Spacing.xs))
                    Text(slot.short, style = NmTheme.type.caption, color = colors.textPrimary, maxLines = 1)
                    Text(
                        KeyboardPalette.toHex(palette[slot]).removePrefix("#"),
                        style = NmTheme.type.dotCaption.copy(fontSize = 9.sp),
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
            }
        }
        if (custom) {
            Box(Modifier.fillMaxWidth().padding(start = Spacing.m, end = Spacing.m, bottom = Spacing.m), contentAlignment = Alignment.CenterEnd) {
                PillButton("Reset colours", onReset, icon = NmIcons.Refresh)
            }
        }
    }
}

/** Short names for the swatches. */
private val ColorSlot.short: String
    get() = when (this) {
        ColorSlot.BACKGROUND -> "Base"
        ColorSlot.KEY -> "Keys"
        ColorSlot.TEXT -> "Text"
        ColorSlot.ACCENT -> "Accent"
        ColorSlot.BORDER -> "Border"
    }

// ---- Try it / Apply ----------------------------------------------------------------------------

/** A real text field, so the installed keyboard can be tried without leaving the app. */
@Composable
private fun TryField() {
    val colors = NmTheme.colors
    var value by remember { mutableStateOf("") }
    Box(
        Modifier
            .padding(horizontal = Spacing.l)
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(colors.surface)
            .padding(horizontal = Spacing.l, vertical = Spacing.l),
    ) {
        if (value.isEmpty()) Text("Tap here to type with your keyboard", style = NmTheme.type.body, color = colors.textTertiary)
        BasicTextField(
            value = value,
            onValueChange = { value = it },
            textStyle = NmTheme.type.body.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accent),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ApplyBar(dirty: Boolean, label: String, onApply: () -> Unit) {
    val colors = NmTheme.colors
    val fill by animateColorAsState(if (dirty) colors.accent else colors.surfaceHigh, label = "applyFill")
    val content by animateColorAsState(if (dirty) colors.onAccent else colors.textSecondary, label = "applyText")
    Box(
        Modifier
            .fillMaxWidth()
            .background(colors.background)
            .navigationBarsPadding()
            .padding(horizontal = Spacing.gutter, vertical = Spacing.m),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .widthIn(max = 520.dp)
                .fillMaxWidth()
                .height(54.dp)
                .clip(RoundedCornerShape(50))
                .background(fill)
                .clickable(enabled = dirty, role = Role.Button, onClick = onApply),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (!dirty) {
                Icon(NmIcons.Check, null, tint = content, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(Spacing.s))
            }
            Text(
                if (dirty) "APPLY ${label.uppercase()} THEME" else "THEME APPLIED",
                style = NmTheme.type.label.copy(fontSize = 15.sp),
                color = content,
            )
        }
    }
}

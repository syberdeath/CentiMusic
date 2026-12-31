package com.centimusic.player.ui.settings

import com.centimusic.player.ui.components.ConfirmDialog
import androidx.compose.animation.animateColorAsState
import com.centimusic.player.R
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.centimusic.player.AppContainer
import com.centimusic.player.BuildConfig
import com.centimusic.player.data.media.ScanState
import com.centimusic.player.data.preferences.ThemeMode
import com.centimusic.player.data.preferences.PulseStyle
import com.centimusic.player.data.preferences.SplashChoice
import com.centimusic.player.navigation.LocalReplaySplash
import com.centimusic.player.ui.components.TextInputDialog
import com.centimusic.player.data.preferences.UserPreferences
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.navigation.LocalChromePadding
import com.centimusic.player.navigation.LocalLibraryAccess
import com.centimusic.player.navigation.LocalMessenger
import com.centimusic.player.navigation.LocalNavigator
import com.centimusic.player.ui.appViewModel
import com.centimusic.player.ui.components.ChoiceDialog
import com.centimusic.player.ui.components.CircleIcon
import com.centimusic.player.ui.components.DotLoader
import com.centimusic.player.ui.components.Kicker
import com.centimusic.player.ui.components.NavigationRow
import com.centimusic.player.ui.components.NmDivider
import com.centimusic.player.ui.components.TopBar
import com.centimusic.player.ui.components.bottomContentPadding
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SettingsUiState(
    val prefs: UserPreferences = UserPreferences(),
    val songs: Int = 0,
    val albums: Int = 0,
    val artists: Int = 0,
    val scanning: Boolean = false,
)

class SettingsViewModel(private val container: AppContainer) : ViewModel() {
    private val prefs = container.preferences

    val state: StateFlow<SettingsUiState> = combine(prefs.preferences, container.music.library, container.music.scanState) { p, lib, scan ->
        SettingsUiState(p, lib.songs.size, lib.albums.size, lib.artists.size, scan == ScanState.Scanning)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setTheme(mode: ThemeMode) {
        viewModelScope.launch { prefs.setThemeMode(mode) }
    }
    fun setRememberModes(v: Boolean) {
        viewModelScope.launch { prefs.setRememberPlaybackModes(v) }
    }
    fun setResume(v: Boolean) {
        viewModelScope.launch { prefs.setResumeLastQueue(v) }
    }
    fun setPauseOnDisconnect(v: Boolean) {
        viewModelScope.launch { prefs.setPauseOnDisconnect(v) }
    }
    fun setSkipSilence(v: Boolean) {
        viewModelScope.launch { prefs.setSkipSilence(v) }
    }
    fun setAlwaysFullSplash(v: Boolean) {
        viewModelScope.launch { prefs.setAlwaysFullSplash(v) }
    }
    fun setSplashChoice(choice: SplashChoice) {
        viewModelScope.launch { prefs.setSplashChoice(choice) }
    }
    fun setGreetingName(name: String) {
        viewModelScope.launch { prefs.setGreetingName(name) }
    }
    fun setFadeSeconds(seconds: Int) {
        viewModelScope.launch { prefs.setFadeSeconds(seconds) }
    }
    fun setPulseStyle(theme: ThemeMode, style: PulseStyle?) {
        viewModelScope.launch { prefs.setPulseStyle(theme, style) }
    }
    fun setLockHidesSystemPlayer(v: Boolean) {
        viewModelScope.launch { prefs.setLockHidesSystemPlayer(v) }
    }
    fun setLockPulsePosition(v: com.centimusic.player.data.preferences.LockPulsePosition) {
        viewModelScope.launch { prefs.setLockPulsePosition(v) }
    }
    fun setMonochromeArt(v: Boolean) {
        viewModelScope.launch { prefs.setMonochromeArt(v) }
    }
    fun setPulseEnabled(theme: ThemeMode, v: Boolean) {
        viewModelScope.launch { prefs.setPulseEnabled(theme, v) }
    }
    fun setPulseIntensity(theme: ThemeMode, v: Float) {
        viewModelScope.launch { prefs.setPulseIntensity(theme, v) }
    }
    fun setPulseSensitivity(theme: ThemeMode, v: Float) {
        viewModelScope.launch { prefs.setPulseSensitivity(theme, v) }
    }
    fun setPulseBatterySaver(theme: ThemeMode, v: Boolean) {
        viewModelScope.launch { prefs.setPulseBatterySaver(theme, v) }
    }
    fun setEqualizerEnabled(v: Boolean) {
        viewModelScope.launch { prefs.setEqualizerEnabled(v) }
    }
    fun setEqualizerPreset(p: com.centimusic.player.data.preferences.EqPreset) {
        viewModelScope.launch { prefs.setEqualizerPreset(p) }
    }
    fun setEqualizerBand(band: Int, db: Float) {
        viewModelScope.launch { prefs.setEqualizerBand(band, db) }
    }
    fun setBassBoost(v: Float) {
        viewModelScope.launch { prefs.setBassBoost(v) }
    }
    fun setVirtualizer(v: Float) {
        viewModelScope.launch { prefs.setVirtualizer(v) }
    }
    fun setHideDuplicates(v: Boolean) {
        viewModelScope.launch { prefs.setHideDuplicates(v) }
    }
    fun setIgnoreShort(v: Boolean) {
        viewModelScope.launch { prefs.setIgnoreShortTracks(v) }
    }
    suspend fun rescan(): Int {
        container.music.rescan()
        return container.music.library.value.songs.size
    }
    fun clearSearchHistory() {
        viewModelScope.launch { container.history.clearSearches() }
    }
}

@Composable
fun SettingsScreen() {
    val vm = appViewModel { SettingsViewModel(it) }
    val state by vm.state.collectAsStateWithLifecycle()
    val navigator = LocalNavigator.current
    val access = LocalLibraryAccess.current
    val replaySplash = LocalReplaySplash.current
    val message = LocalMessenger.current
    val scope = LocalAppContainer.current.scope
    val colors = NmTheme.colors
    val prefs = state.prefs
    var dialog by remember { mutableStateOf<SettingsDialog?>(null) }
    val backup = rememberBackupActions()
    val lyricsFolder = rememberLyricsFolderPicker()

    LazyColumn(Modifier.fillMaxSize(), contentPadding = bottomContentPadding(LocalChromePadding.current)) {
        item {
            TopBar(onBack = navigator::back)
            Text(
                "Settings",
                style = NmTheme.type.screenTitle,
                color = colors.textPrimary,
                modifier = Modifier.padding(horizontal = Spacing.gutter),
            )
            Spacer(Modifier.height(Spacing.xl))
        }
        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircleIcon(NmIcons.Waveform, size = 56.dp)
                Spacer(Modifier.width(Spacing.l))
                Column(Modifier.weight(1f)) {
                    Text("Your library", style = NmTheme.type.title, color = colors.textPrimary)
                    Text(
                        "${state.songs} songs · ${state.albums} albums · ${state.artists} artists",
                        style = NmTheme.type.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                if (state.scanning) DotLoader()
            }
            Spacer(Modifier.height(Spacing.m))
            NmDivider(Modifier.padding(horizontal = Spacing.gutter))
        }

        item {
            GroupLabel("Appearance")
            SettingsCard {
                NavigationRow(NmIcons.Appearance, "Theme", navigator::themes, value = prefs.themeMode.label, iconSize = 40.dp)
                SettingsDivider()
                val looks = com.centi.kit.look.LookStore.get(androidx.compose.ui.platform.LocalContext.current)
                DayNightRows(looks)
                var pickFont by remember { mutableStateOf(false) }
                val font = com.centi.kit.theme.CentiFont.choice
                NavigationRow(com.centi.kit.theme.DialIcons.Letters, "Font", { pickFont = true }, value = font.label, iconSize = 40.dp)
                if (pickFont) com.centi.kit.components.FontDialog(font, onSelect = { f -> looks.update { it.copy(font = f) }; pickFont = false }, onDismiss = { pickFont = false })
                SettingsDivider()
                if (prefs.themeMode == ThemeMode.DARK) {
                    ToggleRow(NmIcons.Disc, "Monochrome artwork", "Show covers in black and white", prefs.monochromeArt, vm::setMonochromeArt)
                    SettingsDivider()
                }
                NavigationRow(NmIcons.Waveform, "Pulse visualizer", navigator::visualizer, value = if (!prefs.pulseEnabled) "Off" else prefs.pulseStyle?.label ?: "Theme default", iconSize = 40.dp)
                SettingsDivider()
                NavigationRow(NmIcons.Disc, "Splash animation", { dialog = SettingsDialog.Splash }, value = prefs.splashChoice.label, iconSize = 40.dp)
                SettingsDivider()
                ToggleRow(NmIcons.Clock, "Always play full splash", null, prefs.alwaysFullSplash, vm::setAlwaysFullSplash)
                SettingsDivider()
                NavigationRow(NmIcons.Person, "Greeting name", { dialog = SettingsDialog.Greeting }, value = prefs.greetingName.ifBlank { "None" }, iconSize = 40.dp)
            }
        }
        item {
            GroupLabel("Playback")
            SettingsCard {
                NavigationRow(
                    NmIcons.Waveform,
                    "Equalizer",
                    navigator::equalizer,
                    value = if (prefs.equalizer.enabled) prefs.equalizer.preset.label else "Off",
                    iconSize = 40.dp,
                )
                SettingsDivider()
                ToggleRow(NmIcons.Shuffle, "Remember shuffle & repeat", null, prefs.rememberPlaybackModes, vm::setRememberModes)
                SettingsDivider()
                ToggleRow(NmIcons.Clock, "Resume where you left off", null, prefs.resumeLastQueue, vm::setResume)
                SettingsDivider()
                ToggleRow(NmIcons.Headphones, "Pause when audio disconnects", null, prefs.pauseOnDisconnect, vm::setPauseOnDisconnect)
                SettingsDivider()
                NavigationRow(
                    NmIcons.Waveform,
                    "Blend between songs",
                    { dialog = SettingsDialog.Fade },
                    value = if (prefs.fadeSeconds == 0) "Off" else "${prefs.fadeSeconds} s",
                    iconSize = 40.dp,
                )
                SettingsDivider()
                ToggleRow(NmIcons.Waveform, "Skip silence", null, prefs.skipSilence, vm::setSkipSilence)
            }
        }
        item {
            GroupLabel("Library")
            SettingsCard {
                ToggleRow(NmIcons.Note, "Hide duplicate songs", "Same title, artist and length", prefs.hideDuplicates, vm::setHideDuplicates)
                SettingsDivider()
                NavigationRow(
                    NmIcons.Folder,
                    "Hidden folders",
                    navigator::hiddenFolders,
                    value = if (prefs.hiddenFolders.isEmpty()) "None" else prefs.hiddenFolders.size.toString(),
                    iconSize = 40.dp,
                )
                SettingsDivider()
                NavigationRow(
                    NmIcons.Lyrics,
                    "Lyrics folder",
                    { if (prefs.lyricsFolder.isEmpty()) lyricsFolder() else dialog = SettingsDialog.Lyrics },
                    subtitle = "Where your .lrc files are",
                    value = lyricsFolderName(prefs.lyricsFolder) ?: "None",
                    iconSize = 40.dp,
                )
                SettingsDivider()
                ToggleRow(NmIcons.Note, "Ignore short audio", "Under 30 seconds, like ringtones", prefs.ignoreShortTracks, vm::setIgnoreShort)
                if (!access.granted) {
                    SettingsDivider()
                    NavigationRow(NmIcons.Shield, "Allow music access", access.request, subtitle = "Required to scan music on this device", iconSize = 40.dp)
                }
            }
        }
        item {
            GroupLabel("Backup")
            SettingsCard {
                NavigationRow(NmIcons.Download, "Back up to a file", backup.save, subtitle = "Playlists, favorites, play counts, song edits, themes and settings", iconSize = 40.dp, showChevron = false)
                SettingsDivider()
                NavigationRow(NmIcons.Import, "Restore from a file", backup.restore, subtitle = "Adds to what is already here", iconSize = 40.dp, showChevron = false)
            }
        }
        item {
            GroupLabel("Actions")
            SettingsCard {
                NavigationRow(NmIcons.Refresh, "Rescan library", {
                    scope.launch {
                        val count = vm.rescan()
                        message("Library updated · $count songs")
                    }
                }, iconSize = 40.dp, showChevron = false)
                SettingsDivider()
                NavigationRow(NmIcons.Import, "Import audio files", access.importFiles, iconSize = 40.dp, showChevron = false)
                SettingsDivider()
                NavigationRow(NmIcons.Play, "Preview splash", replaySplash, iconSize = 40.dp, showChevron = false)
                SettingsDivider()
                NavigationRow(NmIcons.Search, "Clear search history", {
                    vm.clearSearchHistory()
                    message("Search history cleared")
                }, iconSize = 40.dp, showChevron = false)
            }
        }
        item {
            GroupLabel("About")
            SettingsCard {
                NavigationRow(NmIcons.Shield, "Privacy", { dialog = SettingsDialog.Privacy }, iconSize = 40.dp)
                SettingsDivider()
                NavigationRow(NmIcons.Refresh, "What's new", { dialog = SettingsDialog.News }, iconSize = 40.dp)
                SettingsDivider()
                NavigationRow(NmIcons.Info, "About CentiMusic", { dialog = SettingsDialog.About }, value = BuildConfig.VERSION_NAME, iconSize = 40.dp)
            }
        }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = Spacing.xxxl),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("CentiMusic", style = NmTheme.type.brand, color = colors.textSecondary)
                Spacer(Modifier.height(Spacing.xs))
                Text("Local music. A clearer mind.", style = NmTheme.type.caption, color = colors.textTertiary)
            }
        }
    }

    when (dialog) {
        SettingsDialog.Fade -> ChoiceDialog(
            title = "Blend between songs",
            options = listOf(0, 2, 4, 6, 8),
            selected = prefs.fadeSeconds,
            label = { if (it == 0) "Off (gapless)" else "$it seconds" },
            onSelect = {
                vm.setFadeSeconds(it)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Splash -> ChoiceDialog(
            title = "Splash animation",
            options = SplashChoice.entries,
            selected = prefs.splashChoice,
            label = { it.label },
            onSelect = {
                vm.setSplashChoice(it)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Greeting -> TextInputDialog(
            title = "Greeting name",
            confirmLabel = "Save",
            initial = prefs.greetingName,
            placeholder = "Your name",
            onConfirm = {
                vm.setGreetingName(it)
                dialog = null
            },
            onDismiss = { dialog = null },
        )
        SettingsDialog.Privacy -> InfoDialog(
            "Privacy",
            "CentiMusic works entirely offline. It reads audio files on this device to build your library, " +
                "and stores playlists, likes, history and settings only on this device. The app has no internet " +
                "permission, no accounts, no analytics and no ads.",
        ) { dialog = null }
        SettingsDialog.Lyrics -> {
            val container = LocalAppContainer.current
            ConfirmDialog(
                title = "Lyrics folder",
                message = "CentiMusic looks for lyrics in “${lyricsFolderName(prefs.lyricsFolder)}”. Stop using this folder? Your files stay where they are.",
                confirmLabel = "Stop using it",
                onConfirm = {
                    scope.launch { container.lyrics.setFolder(null) }
                    dialog = null
                },
                onDismiss = { dialog = null },
            )
        }
        SettingsDialog.News -> WhatsNewDialog { dialog = null }
        SettingsDialog.About -> ThemedAboutDialog(prefs.themeMode) { dialog = null }
        null -> Unit
    }
}

private enum class SettingsDialog { News, Lyrics, Fade, Splash, Greeting, Privacy, About }

@Composable
internal fun GroupLabel(text: String) {
    Kicker(text, Modifier.padding(start = Spacing.gutter, end = Spacing.gutter, top = Spacing.xxl, bottom = Spacing.s))
}

@Composable
internal fun ToggleRow(icon: ImageVector, title: String, subtitle: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    val colors = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .semantics { stateDescription = if (checked) "On" else "Off" }
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CircleIcon(icon, size = 40.dp)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = colors.textPrimary)
            if (subtitle != null) Text(subtitle, style = NmTheme.type.caption, color = colors.textSecondary)
        }
        Spacer(Modifier.width(Spacing.m))
        DotSwitch(checked)
    }
}

/** Minimal pill switch: hollow when off, red with a white dot when on. */
@Composable
internal fun DotSwitch(checked: Boolean) {
    val colors = NmTheme.colors
    val track by animateColorAsState(if (checked) colors.accent else colors.surfaceHigh, label = "track")
    val thumbColor by animateColorAsState(if (checked) colors.onAccent else colors.textSecondary, label = "thumb")
    val offset by animateDpAsState(if (checked) 18.dp else 0.dp, label = "offset")
    Box(
        Modifier
            .size(width = 42.dp, height = 24.dp)
            .clip(RoundedCornerShape(50))
            .background(track)
            .padding(4.dp),
    ) {
        Box(
            Modifier
                .offset(x = offset)
                .size(16.dp)
                .clip(CircleShape)
                .background(thumbColor),
        )
    }
}

@Composable
private fun InfoDialog(title: String, text: String, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(20),
        title = { Text(title, style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = { Text(text, style = NmTheme.type.body, color = colors.textSecondary) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = colors.accent) } },
    )
}

/** Nothing OS-style grouped card for settings rows. */
@Composable
internal fun SettingsCard(content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit) {
    Column(
        Modifier
            .padding(horizontal = Spacing.l)
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(NmTheme.colors.surface)
            .padding(vertical = Spacing.xs),
        content = content,
    )
}

@Composable
private fun SettingsDivider() = NmDivider(Modifier.padding(start = 76.dp, end = Spacing.l))

private enum class DayNightPick { DAY, NIGHT, DAY_FROM, NIGHT_FROM }

/** One theme for the day and one for the night, shared with the other Centi apps. */
@Composable
private fun DayNightRows(looks: com.centi.kit.look.LookStore) {
    val auto by looks.dayNight.collectAsStateWithLifecycle()
    var pick by remember { mutableStateOf<DayNightPick?>(null) }
    ToggleRow(com.centi.kit.theme.DialIcons.Moon, "Day and night themes", "One in the morning, another in the evening", auto.on) { on -> looks.setDayNight { it.copy(on = on) } }
    SettingsDivider()
    if (auto.on) {
        val clock: (Int) -> String = { com.centi.kit.look.DayNight.clock(it) }
        NavigationRow(com.centi.kit.theme.DialIcons.Sun, "Day theme", { pick = DayNightPick.DAY }, value = auto.day.label, iconSize = 40.dp)
        SettingsDivider()
        NavigationRow(NmIcons.Clock, "Day starts", { pick = DayNightPick.DAY_FROM }, value = clock(auto.dayFrom), iconSize = 40.dp)
        SettingsDivider()
        NavigationRow(com.centi.kit.theme.DialIcons.Moon, "Night theme", { pick = DayNightPick.NIGHT }, value = auto.night.label, iconSize = 40.dp)
        SettingsDivider()
        NavigationRow(NmIcons.Clock, "Night starts", { pick = DayNightPick.NIGHT_FROM }, value = clock(auto.nightFrom), iconSize = 40.dp)
        SettingsDivider()
        val close = { pick = null }
        val themes = com.centi.kit.look.SuiteThemes
        when (pick) {
            DayNightPick.DAY -> ChoiceDialog("Day theme", themes, auto.day, { it.label }, { t -> looks.setDayNight { it.copy(day = t) }; close() }, close)
            DayNightPick.NIGHT -> ChoiceDialog("Night theme", themes, auto.night, { it.label }, { t -> looks.setDayNight { it.copy(night = t) }; close() }, close)
            DayNightPick.DAY_FROM -> ChoiceDialog("Day starts", com.centi.kit.look.DayNight.DAY_TIMES, auto.dayFrom, { clock(it) }, { t -> looks.setDayNight { it.copy(dayFrom = t) }; close() }, close)
            DayNightPick.NIGHT_FROM -> ChoiceDialog("Night starts", com.centi.kit.look.DayNight.NIGHT_TIMES, auto.nightFrom, { clock(it) }, { t -> looks.setDayNight { it.copy(nightFrom = t) }; close() }, close)
            null -> Unit
        }
    }
}

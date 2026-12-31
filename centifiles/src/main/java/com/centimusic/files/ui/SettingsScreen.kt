package com.centimusic.files.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.kit.components.*
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centimusic.files.data.*
import com.centimusic.files.theme.FIcons
import com.centi.kit.look.LookStore
import com.centi.kit.look.rememberSharedLook

@Composable
fun SettingsScreen(vm: AppViewModel) {
    val s by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val look = rememberSharedLook()
    val lookStore = remember { LookStore.get(context) }
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "—"
    }
    var allNews by remember { mutableStateOf(false) }
    val c = NmTheme.colors

    Column(Modifier.fillMaxSize()) {
        PageBar("Settings", { vm.back() })
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 64.dp)) {
            item {
                GroupLabel("Files")
                SettingsCard {
                    ToggleRow(FIcons.Grid, "Show folders as a grid", "Off shows them as a list", s.viewMode == ViewMode.GRID) { on ->
                        vm.updateSettings { it.copy(viewMode = if (on) ViewMode.GRID else ViewMode.LIST) }
                    }
                    CardDivider()
                    ToggleRow(FIcons.Image, "Open pictures and text here", "Off opens them in your other apps", s.preview) { on -> vm.updateSettings { it.copy(preview = on) } }
                    CardDivider()
                    ToggleRow(FIcons.Eye, "Show hidden files", "Names that start with a dot", s.showHidden) { on -> vm.updateSettings { it.copy(showHidden = on) } }
                }
            }
            item {
                GroupLabel("Deleting")
                SettingsCard {
                    ToggleRow(FIcons.Delete, "Use the recycle bin", "Keeps deleted files for ${RecycleBin.KEEP_DAYS} days", s.useBin) { on -> vm.updateSettings { it.copy(useBin = on) } }
                    CardDivider()
                    ToggleRow(FIcons.Info, "Ask before deleting", null, s.confirmDelete) { on -> vm.updateSettings { it.copy(confirmDelete = on) } }
                }
            }
            item { LookSection(look, onChange = { change -> lookStore.update(change) }) }
            item {
                GroupLabel("Data")
                SettingsCard {
                    NavigationRow(FIcons.Restore, "Read storage again", { vm.refresh(force = true); vm.say("Reading storage again") }, subtitle = "If a file or size looks out of date", showChevron = false)
                    CardDivider()
                    NavigationRow(FIcons.Clock, "Clear recent searches", { vm.clearSearches(); vm.say("Recent searches cleared") }, value = s.recentSearches.size.toString(), showChevron = false)
                }
            }
            item {
                GroupLabel("What's new")
                SettingsCard {
                    Column(Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.s)) {
                        (if (allNews) Changelog else Changelog.take(1)).forEach { release ->
                            Text(release.title, style = NmTheme.type.title, color = c.textPrimary)
                            Text(release.date, style = NmTheme.type.bodySmall, color = c.textSecondary)
                            Spacer(Modifier.height(Spacing.s))
                            release.items.forEach { line ->
                                Row(Modifier.padding(vertical = 5.dp)) {
                                    Box(Modifier.padding(top = 7.dp).size(5.dp).clip(CircleShape).background(c.accent))
                                    Spacer(Modifier.width(Spacing.m))
                                    Text(line, style = NmTheme.type.body, color = c.textPrimary)
                                }
                            }
                            Spacer(Modifier.height(Spacing.s))
                        }
                        if (Changelog.size > 1) TextAction(if (allNews) "Show less" else "Older updates", { allNews = !allNews })
                    }
                }
            }
            item {
                GroupLabel("About")
                SettingsCard {
                    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.gutter, vertical = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
                        CircleIcon(FIcons.Folder, size = 40.dp, tint = c.accent)
                        Spacer(Modifier.width(Spacing.l))
                        Column(Modifier.weight(1f)) {
                            Text("CentiFiles $version", style = NmTheme.type.title, color = c.textPrimary)
                            Text("Works offline: it has no internet access, no accounts and no tracking.", style = NmTheme.type.bodySmall, color = c.textSecondary)
                        }
                    }
                }
            }
        }
    }
}

/** One update in "What's new". */
private class Release(val title: String, val date: String, val items: List<String>)

/** Newest first. Add an entry at the top with each update. */
private val Changelog = listOf(
    Release(
        "Search under your thumb",
        "Dec 31, 2026",
        listOf(
            "Search and its filters are now at the bottom of the screen",
            "Day and night themes: one for the day, another for the evening, in all your Centi apps",
        ),
    ),
    Release(
        "Private folder",
        "Dec 31, 2026",
        listOf(
            "Move files to a private folder that opens with your fingerprint or screen lock. Other apps can't see them",
            "It locks again as soon as you leave the app, and screenshots are blocked while it is open",
        ),
    ),
    Release(
        "Fonts and moving backgrounds",
        "Dec 30, 2026",
        listOf(
            "Pick a font in Settings: ten typefaces, your phone's own, or the theme's. It is shared with your other Centi apps",
            "Every theme's background now moves: petals, snow, bubbles, fireflies and more",
        ),
    ),
    Release(
        "Wallpaper theme",
        "Dec 29, 2026",
        listOf("A new theme that takes its colors from your wallpaper (Material You), light or dark with your phone"),
    ),
    Release(
        "New app icon",
        "Dec 24, 2026",
        listOf("A simple icon: a white folder on yellow"),
    ),
    Release(
        "Storage widget",
        "Dec 23, 2026",
        listOf("Free space on your home screen, in your theme's colors. Tap it to see what uses the space", "Calmer backgrounds behind lists"),
    ),
    Release(
        "Faster, redesigned, all your themes",
        "Dec 23, 2026",
        listOf(
            "Sizes and folders show at once: CentiFiles remembers your storage and updates only what changed",
            "Every folder shows how big it is, without waiting",
            "All 22 CentiMusic themes, shared with your other Centi apps",
            "New design for every screen, with a Storage tab: space by type, largest folders and largest files",
            "Recycle bin: deleted files can be brought back for 30 days, with Undo right after you delete",
            "Make zip files and extract them",
            "Search by type, size and date",
            "Look at pictures and read text files without leaving the app",
            "Rename many files at once, make new text files, and stop a long copy",
            "SD cards and USB drives show under Places",
        ),
    ),
    Release("CentiFiles", "Nov 2, 2026", listOf("Browse, search, copy, move and clean up files")),
)

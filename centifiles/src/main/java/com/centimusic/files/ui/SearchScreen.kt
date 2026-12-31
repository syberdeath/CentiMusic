package com.centimusic.files.ui

import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable
import kotlinx.coroutines.delay

/** Search by name across the phone, with filters that also work on their own ("videos over 1 GB"). */
@Composable
fun SearchScreen(vm: AppViewModel) {
    val c = NmTheme.colors
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val revision by vm.revision.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf<FileKind?>(null) }
    var size by rememberSaveable { mutableStateOf(SizeFilter.ANY) }
    var date by rememberSaveable { mutableStateOf(DateFilter.ANY) }
    val filter = SearchFilter(kind, size, date)
    var results by remember { mutableStateOf<List<FileItem>?>(null) }
    var picking by remember { mutableStateOf<Picking?>(null) }
    var sheetFor by remember { mutableStateOf<FileItem?>(null) }
    var infoFor by remember { mutableStateOf<FileItem?>(null) }
    val idle = query.isBlank() && !filter.isActive

    LaunchedEffect(query, filter, revision) {
        if (idle) { results = null; return@LaunchedEffect }
        delay(120) // Wait for a pause in typing. The last results stay up meanwhile.
        results = vm.repo.search(query, filter)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        LazyColumn(Modifier.fillMaxWidth().weight(1f).statusBarsPadding(), contentPadding = PaddingValues(top = Spacing.s, bottom = Spacing.l)) {
            val found = results
            when {
                idle && settings.recentSearches.isEmpty() ->
                    item { Nothing("Find anything", "Type part of a name, or pick a type, size or date to see everything that fits.", FIcons.Search) }
                idle -> {
                    item { SectionTitle("Recent searches", action = "Clear", onAction = vm::clearSearches) }
                    items(settings.recentSearches) { s ->
                        Row(
                            Modifier.fillMaxWidth().clickable(role = Role.Button) { query = s }.padding(horizontal = Spacing.gutter).heightIn(min = 52.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(FIcons.Clock, null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(Spacing.l))
                            Text(s, style = NmTheme.type.title.copy(fontWeight = FontWeight.Normal), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                found == null -> item { Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { DotLoader() } }
                found.isEmpty() -> item { Nothing("Nothing found", if (query.isBlank()) "No files fit these filters." else "Nothing matches \"${query.trim()}\".", FIcons.Search) }
                else -> {
                    item {
                        Text(
                            "${if (found.size >= 500) "First 500 results" else if (found.size == 1) "1 result" else "${found.size} results"}  ·  ${formatSize(found.sumOf { if (it.isDirectory) 0 else it.size })}",
                            style = NmTheme.type.bodySmall, color = c.textSecondary, modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.xs),
                        )
                    }
                    items(found, key = { it.path }) { f ->
                        val place = f.parent.removePrefix(vm.repo.root).trim('/').ifEmpty { "Internal storage" }
                        FileRow(
                            f, vm.thumbnails, if (f.size > 0 || !f.isDirectory) "${formatSize(f.size)}  ·  $place" else place,
                            selected = false, selecting = false, favourite = f.path in settings.favourites,
                            onClick = { vm.rememberSearch(query); vm.openItem(context, f, found) },
                            onLongClick = { sheetFor = f }, onMore = { sheetFor = f },
                        )
                    }
                }
            }
        }

        // The filters and the field sit at the bottom, just above the keyboard.
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = Spacing.l, vertical = Spacing.s),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            FilterPill(kind?.label() ?: "Any type", kind != null, { picking = Picking.TYPE })
            FilterPill(size.label, size != SizeFilter.ANY, { picking = Picking.SIZE })
            FilterPill(date.label, date != DateFilter.ANY, { picking = Picking.DATE })
            if (filter.isActive) FilterPill("Reset", false, { kind = null; size = SizeFilter.ANY; date = DateFilter.ANY }, icon = FIcons.Close)
        }
        Row(Modifier.navigationBarsPadding().padding(start = Spacing.xs, end = Spacing.l, bottom = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
            NmIconButton(FIcons.Back, "Back", { vm.back() })
            SearchField(query, { query = it }, Modifier.weight(1f), placeholder = "Search files and folders", autoFocus = query.isEmpty())
        }
    }

    when (picking) {
        Picking.TYPE -> ChoiceSheet(
            "Type", listOf(null, FileKind.IMAGE, FileKind.VIDEO, FileKind.AUDIO, FileKind.DOCUMENT, FileKind.APK, FileKind.ARCHIVE, FileKind.OTHER),
            kind, { it?.label() ?: "Any type" }, { picking = null },
        ) { kind = it }
        Picking.SIZE -> ChoiceSheet("Size", SizeFilter.entries, size, { it.label }, { picking = null }) { size = it }
        Picking.DATE -> ChoiceSheet("Changed", DateFilter.entries, date, { it.label }, { picking = null }) { date = it }
        null -> Unit
    }
    sheetFor?.let { f ->
        ActionSheet(f.name, f.parent, { sheetFor = null }, buildList {
            if (!f.isDirectory) add(SheetAction("Open with another app", FIcons.File) { if (!context.openFile(f)) vm.say("No app on this phone can open this file") })
            add(SheetAction("Show in folder", FIcons.Folder) { vm.open(Screen.Folder(f.parent)) })
            if (!f.isDirectory) add(SheetAction("Share", FIcons.Share) { context.shareFiles(listOf(f)) })
            add(SheetAction("Copy to…", FIcons.Copy) { vm.copy(listOf(f.path)); vm.say("Open a folder, then tap Paste") })
            add(SheetAction("Move to…", FIcons.Move) { vm.cut(listOf(f.path)); vm.say("Open a folder, then tap Move here") })
            add(SheetAction("Info", FIcons.Info) { infoFor = f })
        })
    }
    infoFor?.let { InfoDialog(it, vm.repo) { infoFor = null } }
}

private enum class Picking { TYPE, SIZE, DATE }

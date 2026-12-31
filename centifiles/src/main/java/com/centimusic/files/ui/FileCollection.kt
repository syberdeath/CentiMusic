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
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.saveable.rememberSaveable

/**
 * The shared list or grid of files used by folders, categories, recents and favourites: selection,
 * per-file menu, dialogs, and the copy / move "paste here" flow.
 */
@Composable
fun FileCollection(
    vm: AppViewModel,
    items: List<FileItem>?,
    title: String,
    emptyTitle: String,
    emptyBody: String,
    subtitle: String? = null,
    currentFolder: String? = null,
    /** False keeps the order given (recents). */
    sortable: Boolean = true,
    /** Show day headings: "Today", "Yesterday"… */
    byDay: Boolean = false,
    /** Pictures and videos start as a grid whatever folders use; the button here then changes only this page. */
    startAsGrid: Boolean = false,
    header: (@Composable () -> Unit)? = null,
) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val selection by vm.selection.collectAsStateWithLifecycle()
    val clipboard by vm.clipboard.collectAsStateWithLifecycle()
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()

    var ownGrid by rememberSaveable { mutableStateOf(true) }
    val grid = if (startAsGrid) ownGrid else settings.viewMode == ViewMode.GRID
    val shown = remember(items, settings.sort, sortable, snapshot) {
        items?.withFolderSizes(snapshot)?.let { if (sortable) it.sortFiles(settings.sort) else it }
    }
    val selecting = selection.isNotEmpty()

    var sheetFor by remember { mutableStateOf<FileItem?>(null) }
    var renameFor by remember { mutableStateOf<FileItem?>(null) }
    var infoFor by remember { mutableStateOf<FileItem?>(null) }
    var zipFor by remember { mutableStateOf<List<String>?>(null) }
    var deleteFor by remember { mutableStateOf<List<String>?>(null) }
    var archiveFor by remember { mutableStateOf<FileItem?>(null) }
    var renameMany by remember { mutableStateOf<List<String>?>(null) }
    var naming by remember { mutableStateOf<NewItem?>(null) }
    var newOpen by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    var moreOpen by remember { mutableStateOf(false) }
    var selectionMore by remember { mutableStateOf(false) }

    fun openItem(item: FileItem) = when {
        selecting -> vm.toggleSelect(item.path)
        item.extension == "zip" -> archiveFor = item
        else -> vm.openItem(context, item, shown.orEmpty())
    }
    fun requestDelete(paths: List<String>) { if (settings.confirmDelete) deleteFor = paths else vm.delete(paths) }
    fun share(files: List<FileItem>) { if (!context.shareFiles(files)) vm.say("Folders can't be shared. Compress them first") }

    var privateFor by remember { mutableStateOf<List<String>?>(null) }
    fun askPrivate(files: List<FileItem>) {
        // Without a screen lock there would be nothing to keep anyone out.
        if (context.hasScreenLock()) privateFor = files.map { it.path } else vm.say("Set a screen lock or fingerprint in your phone's settings first")
    }

    // Kept in the order shown, so "Trip 1, 2, 3" follows the list.
    val selected = remember(selection, shown) { shown.orEmpty().filter { it.path in selection } }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            if (selecting) {
                PageBar("${selection.size} selected", vm::clearSelection, formatSize(selected.sumOf { it.size })) {
                    TextAction("All", { vm.selectAll(shown.orEmpty().map { it.path }) })
                }
            } else {
                PageBar(title, { vm.back() }, subtitle) {
                    NmIconButton(if (grid) FIcons.ListView else FIcons.Grid, if (grid) "Show as list" else "Show as grid", {
                        if (startAsGrid) ownGrid = !grid
                        else vm.updateSettings { it.copy(viewMode = if (grid) ViewMode.LIST else ViewMode.GRID) }
                    }, iconSize = 22.dp)
                    if (sortable) NmIconButton(FIcons.Sort, "Sort", { sortOpen = true }, iconSize = 22.dp)
                    NmIconButton(FIcons.More, "More options", { moreOpen = true }, iconSize = 22.dp)
                }
            }
            header?.invoke()

            val groups = remember(shown, byDay) {
                if (byDay) shown.orEmpty().groupBy { dayGroup(it.modified) }.toList() else listOf("" to shown.orEmpty())
            }
            when {
                shown == null -> Box(Modifier.fillMaxWidth().padding(top = 80.dp), contentAlignment = Alignment.Center) { DotLoader() }
                shown.isEmpty() -> LazyColumn(Modifier.fillMaxSize()) { item { Nothing(emptyTitle, emptyBody) } }
                grid -> LazyVerticalGrid(
                    columns = GridCells.Adaptive(104.dp),
                    contentPadding = PaddingValues(start = 10.dp, end = 10.dp, bottom = 160.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    groups.forEach { (day, files) ->
                        if (day.isNotEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { SectionRule(day) }
                        items(files, key = { it.path }, contentType = { "file" }) { item ->
                            FileGridCell(
                                item, vm.thumbnails, if (item.isDirectory) itemDetail(item, vm.repo, settings.showHidden) else formatSize(item.size),
                                selected = item.path in selection, onClick = { openItem(item) }, onLongClick = { vm.toggleSelect(item.path) },
                            )
                        }
                    }
                }
                else -> LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 160.dp)) {
                    groups.forEach { (day, files) ->
                        if (day.isNotEmpty()) item(key = "day:$day") { SectionRule(day) }
                        items(files, key = { it.path }, contentType = { "file" }) { item ->
                            FileRow(
                                item, vm.thumbnails, itemDetail(item, vm.repo, settings.showHidden),
                                selected = item.path in selection,
                                selecting = selecting,
                                favourite = item.path in settings.favourites,
                                onClick = { openItem(item) },
                                onLongClick = { vm.toggleSelect(item.path) },
                                onMore = { sheetFor = item },
                            )
                        }
                    }
                }
            }
        }

        if (currentFolder != null && !selecting && clipboard == null) {
            SuiteFab(FIcons.Plus, "New folder or file", { newOpen = true }, Modifier.align(Alignment.BottomEnd).navigationBarsPadding().padding(Spacing.xl))
        }
        // Bottom bars: selection actions, or paste-here while something is on the clipboard.
        Box(Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(Spacing.l).widthIn(max = 520.dp)) {
            if (selecting) {
                ActionBar {
                    BarAction(FIcons.Copy, "Copy", { vm.copy(selection); vm.say("Open a folder, then tap Paste") })
                    BarAction(FIcons.Move, "Move", { vm.cut(selection); vm.say("Open a folder, then tap Move here") })
                    BarAction(FIcons.Share, "Share", { share(selected) })
                    BarAction(FIcons.Delete, "Delete", { requestDelete(selection.toList()) }, accent = true)
                    BarAction(FIcons.More, "More", { selectionMore = true })
                }
            } else {
                clipboard?.let { clip ->
                    PasteBar(
                        label = "${if (clip.move) "Move" else "Copy"} ${itemCount(clip.paths.size)}",
                        action = if (currentFolder != null) (if (clip.move) "Move here" else "Paste") else null,
                        onAction = { currentFolder?.let(vm::paste) },
                        onCancel = vm::cancelClipboard,
                    )
                }
            }
        }
    }

    sheetFor?.let { item ->
        val fav = item.path in settings.favourites
        ActionSheet(
            title = item.name,
            subtitle = item.subtitle(vm.repo.rememberedCount(item, settings.showHidden)),
            onDismiss = { sheetFor = null },
            actions = buildList {
                if (item.extension == "zip") add(SheetAction("Extract here", FIcons.Archive) { vm.extract(item) })
                if (!item.isDirectory) {
                    add(SheetAction("Open with another app", FIcons.File) { if (!context.openFile(item)) vm.say("No app on this phone can open this file") })
                    add(SheetAction("Share", FIcons.Share) { share(listOf(item)) })
                }
                if (currentFolder == null) add(SheetAction("Show in folder", FIcons.Folder) { vm.open(Screen.Folder(item.parent)) })
                add(SheetAction("Select", FIcons.Check) { vm.toggleSelect(item.path) })
                add(SheetAction(if (fav) "Remove from favourites" else "Add to favourites", if (fav) FIcons.StarFilled else FIcons.Star) {
                    vm.toggleFavourite(listOf(item.path))
                })
                add(SheetAction("Copy to…", FIcons.Copy) { vm.copy(listOf(item.path)); vm.say("Open a folder, then tap Paste") })
                add(SheetAction("Move to…", FIcons.Move) { vm.cut(listOf(item.path)); vm.say("Open a folder, then tap Move here") })
                if (!item.isDirectory) add(SheetAction("Move to private folder", FIcons.Lock) { askPrivate(listOf(item)) })
                add(SheetAction("Rename", FIcons.Rename) { renameFor = item })
                add(SheetAction("Compress to zip", FIcons.Archive) { zipFor = listOf(item.path) })
                add(SheetAction(if (item.isDirectory) "Folder info" else "File info", FIcons.Info) { infoFor = item })
                add(SheetAction("Delete", FIcons.Delete, destructive = true) { requestDelete(listOf(item.path)) })
            },
        )
    }

    if (selectionMore) {
        val paths = selected.map { it.path }
        ActionSheet("${selection.size} selected", formatSize(selected.sumOf { it.size }), { selectionMore = false }, buildList {
            if (paths.size == 1) {
                add(SheetAction("Rename", FIcons.Rename) { renameFor = selected.first() })
                add(SheetAction("Info", FIcons.Info) { infoFor = selected.first() })
            } else if (paths.isNotEmpty()) {
                add(SheetAction("Rename all", FIcons.Rename) { renameMany = paths })
            }
            if (paths.isNotEmpty()) {
                if (selected.none { it.isDirectory }) add(SheetAction("Move to private folder", FIcons.Lock) { askPrivate(selected) })
                add(SheetAction("Compress to zip", FIcons.Archive) { zipFor = paths })
                add(SheetAction("Add to or remove from favourites", FIcons.Star) { vm.toggleFavourite(paths) })
            }
        })
    }

    if (moreOpen) {
        ActionSheet(
            title = title,
            subtitle = currentFolder,
            onDismiss = { moreOpen = false },
            actions = buildList {
                if (!shown.isNullOrEmpty()) add(SheetAction("Select all", FIcons.Check) { vm.selectAll(shown.map { it.path }) })
                if (currentFolder != null) {
                    val fav = currentFolder in settings.favourites
                    add(SheetAction(if (fav) "Remove folder from favourites" else "Add folder to favourites", if (fav) FIcons.StarFilled else FIcons.Star) {
                        vm.toggleFavourite(listOf(currentFolder))
                    })
                    add(SheetAction(if (settings.showHidden) "Hide hidden files" else "Show hidden files", FIcons.Eye) {
                        vm.updateSettings { it.copy(showHidden = !it.showHidden) }
                    })
                }
                add(SheetAction("Refresh", FIcons.Restore) { vm.refresh(force = true) })
            },
        )
    }
    if (newOpen) {
        ActionSheet("New", null, { newOpen = false }, listOf(
            SheetAction("Folder", FIcons.FolderPlus) { naming = NewItem.FOLDER },
            SheetAction("Text file", FIcons.Text) { naming = NewItem.TEXT },
        ))
    }

    privateFor?.let { paths -> MakePrivateDialog(paths.size, { vm.hide(paths); privateFor = null }, { privateFor = null }) }
    if (sortOpen) SortSheet(settings.sort, onChange = { s -> vm.updateSettings { it.copy(sort = s) } }, onDismiss = { sortOpen = false })

    archiveFor?.let { zip ->
        ActionSheet(zip.name, formatSize(zip.size), { archiveFor = null }, listOf(
            SheetAction("Extract here", FIcons.Archive) { vm.extract(zip) },
            SheetAction("Open with another app", FIcons.File) { if (!context.openFile(zip)) vm.say("No app on this phone can open this file") },
        ))
    }
    renameFor?.let { item ->
        NameDialog("Rename", item.name, "Rename", onConfirm = { vm.rename(item.path, it); renameFor = null }, onDismiss = { renameFor = null })
    }
    renameMany?.let { paths ->
        NameDialog(
            "Rename ${itemCount(paths.size)}", "File", "Rename",
            hint = { base -> batchNames(paths.map { it.substringAfterLast('/') }, base.ifEmpty { "File" }).let { "${it.first()}  to  ${it.last()}" } },
            onConfirm = { vm.renameAll(paths, it); renameMany = null }, onDismiss = { renameMany = null },
        )
    }
    zipFor?.let { paths ->
        val first = paths.first().substringAfterLast('/')
        NameDialog(
            "Compress ${itemCount(paths.size)}", (if (paths.size == 1) first.substringBeforeLast('.', first) else "Archive") + ".zip", "Compress",
            onConfirm = { vm.compress(paths, it); zipFor = null }, onDismiss = { zipFor = null },
        )
    }
    naming?.let { what ->
        val folder = currentFolder ?: return@let
        NameDialog(
            if (what == NewItem.FOLDER) "New folder" else "New text file", if (what == NewItem.FOLDER) "" else "Note.txt", "Create",
            onConfirm = { if (what == NewItem.FOLDER) vm.createFolder(folder, it) else vm.createTextFile(folder, it); naming = null },
            onDismiss = { naming = null },
        )
    }
    infoFor?.let { InfoDialog(it, vm.repo) { infoFor = null } }
    deleteFor?.let { paths ->
        ConfirmDialog(
            title = "Delete ${itemCount(paths.size)}?",
            message = if (settings.useBin) "You can bring ${if (paths.size == 1) "it" else "them"} back from the recycle bin for ${RecycleBin.KEEP_DAYS} days."
            else "The recycle bin is off, so ${if (paths.size == 1) "it" else "they"} can't be brought back. Folders are deleted with everything inside.",
            confirm = "Delete",
            onConfirm = { vm.delete(paths); deleteFor = null },
            onDismiss = { deleteFor = null },
        )
    }
}

private enum class NewItem { FOLDER, TEXT }

@Composable
private fun ActionBar(content: @Composable RowScope.() -> Unit) {
    val c = NmTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.surfaceHigh).border(1.dp, c.divider, shape).padding(Spacing.xs),
        content = content,
    )
}

@Composable
private fun RowScope.BarAction(icon: ImageVector, label: String, onClick: () -> Unit, accent: Boolean = false) {
    val c = NmTheme.colors
    val tint = if (accent) c.accent else c.textPrimary
    Column(
        Modifier.weight(1f).clip(RoundedCornerShape(22.dp)).clickable(role = Role.Button, onClick = onClick).heightIn(min = 56.dp).padding(vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(Spacing.xs))
        Text(label, style = NmTheme.type.bodySmall.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp), color = tint, maxLines = 1)
    }
}

@Composable
private fun PasteBar(label: String, action: String?, onAction: () -> Unit, onCancel: () -> Unit) {
    val c = NmTheme.colors
    val shape = RoundedCornerShape(26.dp)
    Row(
        Modifier.fillMaxWidth().clip(shape).background(c.surfaceHigh).border(1.dp, c.divider, shape)
            .padding(start = Spacing.xl, end = Spacing.s, top = Spacing.s, bottom = Spacing.s).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, style = NmTheme.type.title, color = c.textPrimary)
            if (action == null) Text("Open the folder to put them in", style = NmTheme.type.bodySmall, color = c.textSecondary)
        }
        TextAction("Cancel", onCancel, color = c.textSecondary)
        if (action != null) PillButton(action, onAction, accent = true)
    }
}

// ---- Screens built on FileCollection ------------------------------------------------------------

@Composable
fun FolderScreen(vm: AppViewModel, path: String) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val revision by vm.revision.collectAsStateWithLifecycle()
    // What was here last time shows at once; the fresh list replaces it when it's read.
    var items by remember(path, settings.showHidden) { mutableStateOf(vm.repo.remembered(path, settings.showHidden)) }
    LaunchedEffect(path, revision, settings.showHidden) { items = vm.repo.list(path, settings.showHidden) }
    val volume = remember(path) { vm.repo.volumeOf(path) }
    val crumbs = remember(path) { breadcrumbs(path, volume.path, volume.label) }
    FileCollection(
        vm = vm,
        items = items,
        title = if (path == volume.path) volume.label else path.substringAfterLast('/'),
        subtitle = items?.let { itemCount(it.size) },
        emptyTitle = "Empty folder",
        emptyBody = "Nothing in here yet. Tap + to add a folder or a text file.",
        currentFolder = path,
        header = { if (crumbs.size > 1) Breadcrumbs(crumbs, onJump = vm::jumpTo) },
    )
}

@Composable
private fun Breadcrumbs(crumbs: List<Pair<String, String>>, onJump: (String) -> Unit) {
    val c = NmTheme.colors
    val scroll = rememberScrollState()
    LaunchedEffect(crumbs, scroll.maxValue) { scroll.scrollTo(scroll.maxValue) }
    Row(Modifier.fillMaxWidth().horizontalScroll(scroll).padding(horizontal = Spacing.m), verticalAlignment = Alignment.CenterVertically) {
        crumbs.forEachIndexed { i, (label, path) ->
            val last = i == crumbs.lastIndex
            Box(
                Modifier.clip(CircleShape).clickable(enabled = !last) { onJump(path) }.heightIn(min = 40.dp).padding(horizontal = Spacing.s),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, style = NmTheme.type.bodySmall.copy(fontWeight = if (last) FontWeight.SemiBold else FontWeight.Normal), color = if (last) c.accent else c.textSecondary)
            }
            if (!last) Icon(FIcons.ChevronRight, null, tint = c.textTertiary, modifier = Modifier.size(13.dp))
        }
    }
}

/** Lists small enough to pick out of the index without anyone noticing are there from the first frame. */
@Composable
private fun rememberFromIndex(vm: AppViewModel, key: Any, pick: suspend (Snapshot) -> List<FileItem>, now: (Snapshot) -> List<FileItem>): List<FileItem>? {
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    var items by remember(key) { mutableStateOf(vm.snapshot.value?.takeIf { it.files.size < 5000 }?.let(now)) }
    LaunchedEffect(key, snapshot) {
        val snap = snapshot ?: vm.repo.index.current()
        items = pick(snap)
    }
    // Something another app deleted may still be listed; check once the list is up.
    LaunchedEffect(key, items == null) { items?.let { vm.repo.index.prune(it) } }
    return items
}

@Composable
fun CategoryScreen(vm: AppViewModel, category: Category) {
    val items = rememberFromIndex(vm, category, { s -> onDefault { s.category(category) } }, { it.category(category) })
    val downloads = category == Category.DOWNLOADS
    FileCollection(
        vm = vm,
        items = items,
        title = category.label,
        subtitle = items?.let(::summary),
        emptyTitle = "Nothing here",
        emptyBody = "There are no ${category.label.lowercase()} on this phone.",
        currentFolder = if (downloads) vm.repo.downloads else null,
        startAsGrid = category == Category.IMAGES || category == Category.VIDEOS,
    )
}

/** Every file of one kind, largest first unless sorted another way: opened from Storage. */
@Composable
fun KindScreen(vm: AppViewModel, kind: FileKind) {
    val pick: (Snapshot) -> List<FileItem> = { s -> s.files.filter { it.kind == kind }.sortedByDescending { it.size } }
    val items = rememberFromIndex(vm, kind, { s -> onDefault { pick(s) } }, pick)
    FileCollection(
        vm = vm, items = items, title = kind.label(), subtitle = items?.let(::summary),
        emptyTitle = "Nothing here", emptyBody = "No files of this kind.", sortable = false,
    )
}

@Composable
fun RecentScreen(vm: AppViewModel) {
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    FileCollection(
        vm = vm, items = snapshot?.recent, title = "Recent", subtitle = "Newest first",
        emptyTitle = "Nothing recent", emptyBody = "New photos, downloads and documents show up here.", sortable = false, byDay = true,
    )
}

@Composable
fun FavouritesScreen(vm: AppViewModel) {
    val settings by vm.settings.collectAsStateWithLifecycle()
    val revision by vm.revision.collectAsStateWithLifecycle()
    var items by remember { mutableStateOf<List<FileItem>?>(null) }
    LaunchedEffect(settings.favourites, revision) { items = vm.repo.files(settings.favourites) }
    FileCollection(
        vm = vm, items = items, title = "Favourites", subtitle = items?.let { itemCount(it.size) },
        emptyTitle = "No favourites yet", emptyBody = "Choose \"Add to favourites\" from any file or folder's menu to keep it here.",
    )
}

private fun summary(items: List<FileItem>) = "${fileCount(items.size)}  ·  ${formatSize(items.sumOf { it.size })}"

private suspend fun <T> onDefault(block: () -> T): T = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { block() }

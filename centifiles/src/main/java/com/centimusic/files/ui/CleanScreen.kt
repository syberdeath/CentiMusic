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

fun CleanKind.icon(): ImageVector = when (this) {
    CleanKind.JUNK -> FIcons.Clean
    CleanKind.DUPLICATES -> FIcons.Duplicate
    CleanKind.LARGE -> FIcons.Large
    CleanKind.OLD_DOWNLOADS -> FIcons.Download
    CleanKind.OLD_SCREENSHOTS -> FIcons.Screenshot
}

fun CleanReport.files(kind: CleanKind): List<FileItem> = when (kind) {
    CleanKind.JUNK -> junk
    CleanKind.DUPLICATES -> duplicates.flatten()
    CleanKind.LARGE -> large
    CleanKind.OLD_DOWNLOADS -> oldDownloads
    CleanKind.OLD_SCREENSHOTS -> oldScreenshots
}

/** What a kind can free: for duplicates only the extra copies count. */
fun CleanReport.reclaimable(kind: CleanKind): Long = when (kind) {
    CleanKind.DUPLICATES -> duplicates.sumOf { g -> g.drop(1).sumOf { it.size } }
    else -> files(kind).sumOf { it.size }
}

/** Default selection: all junk, every duplicate except the oldest copy, nothing else. */
fun CleanReport.defaultSelection(kind: CleanKind): Set<String> = when (kind) {
    CleanKind.JUNK -> junk.map { it.path }.toSet()
    CleanKind.DUPLICATES -> duplicates.flatMap { g -> g.dropLast(1).map { it.path } }.toSet()
    else -> emptySet()
}

/** What the lists add up to, counting a file once even when it is large, old and a duplicate. */
fun CleanReport.reclaimableTotal(): Long {
    val spare = junk + duplicates.flatMap { it.dropLast(1) } + large + oldDownloads + oldScreenshots
    return spare.distinctBy { it.path }.sumOf { it.size }
}

@Composable
fun CleanScreen(vm: AppViewModel) {
    val state by vm.clean.collectAsStateWithLifecycle()
    val bin by vm.binItems.collectAsStateWithLifecycle()
    val c = NmTheme.colors
    var confirm by remember { mutableStateOf<CleanConfirm?>(null) }
    LaunchedEffect(Unit) { if (state.report == null) vm.scan() }
    val report = state.report

    Column(Modifier.fillMaxSize()) {
        AppHeader("Clean", if (state.scanning) "Looking" else "Free up space") {
            if (!state.scanning) TextAction("Scan again", vm::scan, Modifier.padding(end = Spacing.s))
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = Spacing.xs, bottom = SuiteDockClearance + Spacing.l)) {
            item {
                Panel(Modifier.padding(horizontal = Spacing.l)) {
                    Row(Modifier.padding(Spacing.xl), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("You can free up to", style = NmTheme.type.body, color = c.textSecondary)
                            Spacer(Modifier.height(Spacing.xs))
                            Text(
                                if (report == null) "…" else formatSize(report.reclaimableTotal() + bin.sumOf { it.size }),
                                style = NmTheme.type.screenTitle.copy(fontSize = 34.sp, lineHeight = 40.sp), color = c.textPrimary,
                            )
                            Spacer(Modifier.height(Spacing.xs))
                            Text(
                                when {
                                    state.scanning && report != null -> "Still checking for duplicates"
                                    state.scanning -> "Looking through your files"
                                    report?.reclaimableTotal() == 0L && bin.isEmpty() -> "Your storage is tidy"
                                    else -> "You choose what goes"
                                },
                                style = NmTheme.type.bodySmall, color = c.textSecondary,
                            )
                        }
                        if (state.scanning) DotLoader() else IconTile(FIcons.Clean, c.accent, size = 56.dp)
                    }
                }
            }
            if (bin.isNotEmpty()) {
                item {
                    CleanCard(
                        FIcons.Delete, "Recycle bin", "Deleted files, kept for ${RecycleBin.KEEP_DAYS} days", itemCount(bin.size), bin.sumOf { it.size },
                        action = "Empty", onAction = { confirm = CleanConfirm.Bin }, onOpen = { vm.open(Screen.Bin) },
                    )
                }
            }
            if (report != null) {
                items(CleanKind.entries.filter { report.files(it).isNotEmpty() }, key = { it.name }) { kind ->
                    val n = if (kind == CleanKind.DUPLICATES) report.duplicates.size else report.files(kind).size
                    CleanCard(
                        kind.icon(), kind.title, kind.blurb,
                        if (kind == CleanKind.DUPLICATES) (if (n == 1) "1 set of copies" else "$n sets of copies") else itemCount(n),
                        report.reclaimable(kind),
                        action = if (kind == CleanKind.JUNK) "Clear" else "Review",
                        onAction = { if (kind == CleanKind.JUNK) confirm = CleanConfirm.Junk else vm.open(Screen.CleanDetail(kind)) },
                        onOpen = { vm.open(Screen.CleanDetail(kind)) },
                    )
                }
            }
        }
    }

    when (confirm) {
        CleanConfirm.Junk -> ConfirmDialog(
            "Clear junk?",
            "This deletes ${itemCount(report?.junk.orEmpty().size)} (${formatSize(report?.reclaimable(CleanKind.JUNK) ?: 0)}). Apps make their thumbnails again when they need them.",
            "Clear", onConfirm = { vm.delete(report?.junk.orEmpty().map { it.path }, forever = true); confirm = null }, onDismiss = { confirm = null },
        )
        CleanConfirm.Bin -> ConfirmDialog(
            "Empty the recycle bin?", "${itemCount(bin.size)} (${formatSize(bin.sumOf { it.size })}) will be deleted for good.",
            "Empty", onConfirm = { vm.erase(bin); confirm = null }, onDismiss = { confirm = null },
        )
        null -> Unit
    }
}

private enum class CleanConfirm { Junk, Bin }

@Composable
private fun CleanCard(
    icon: ImageVector, title: String, blurb: String, count: String, size: Long,
    action: String, onAction: () -> Unit, onOpen: () -> Unit,
) {
    val c = NmTheme.colors
    Panel(Modifier.padding(start = Spacing.l, end = Spacing.l, top = Spacing.m), onOpen) {
        Row(Modifier.padding(Spacing.l), verticalAlignment = Alignment.CenterVertically) {
            IconTile(icon, c.accent, size = 44.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(title, style = NmTheme.type.title, color = c.textPrimary)
                Spacer(Modifier.height(2.dp))
                Text(blurb, style = NmTheme.type.bodySmall, color = c.textSecondary)
                Spacer(Modifier.height(6.dp))
                Text(
                    if (size > 0) "${formatSize(size)}  ·  $count" else count,
                    style = NmTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.textPrimary,
                )
            }
            Spacer(Modifier.width(Spacing.s))
            PillButton(action, onAction, accent = action != "Review")
        }
    }
}

@Composable
fun CleanDetailScreen(vm: AppViewModel, kind: CleanKind) {
    val state by vm.clean.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val report = state.report
    // Choices survive the list being updated behind them (duplicates arriving, files deleted).
    var changed by remember(kind) { mutableStateOf<Set<String>?>(null) }
    val all = remember(report, kind) { report?.files(kind).orEmpty() }
    val paths = remember(all) { all.map { it.path }.toSet() }
    val selected = (changed ?: remember(report, kind) { report?.defaultSelection(kind).orEmpty() }).intersect(paths)
    var confirm by remember { mutableStateOf(false) }
    val size = remember(selected, all) { all.filter { it.path in selected }.sumOf { it.size } }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            PageBar(kind.title, { vm.back() }, kind.blurb) {
                if (all.isNotEmpty()) {
                    val everything = selected.size == paths.size
                    TextAction(if (everything) "None" else "All", { changed = if (everything) emptySet() else paths })
                }
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = Spacing.xs, bottom = 140.dp)) {
                if (report == null || all.isEmpty() && state.scanning) {
                    item { Box(Modifier.fillMaxWidth().padding(64.dp), contentAlignment = Alignment.Center) { DotLoader() } }
                } else if (all.isEmpty()) {
                    item { Nothing("All clear", "Nothing left here.", FIcons.Clean) }
                }
                val row: @Composable (FileItem, String) -> Unit = { f, detail ->
                    FileRow(
                        f, vm.thumbnails, detail, selected = f.path in selected, selecting = true, favourite = f.path in settings.favourites,
                        onClick = { changed = if (f.path in selected) selected - f.path else selected + f.path },
                        onLongClick = { vm.openItem(context, f, listOf(f)) }, onMore = {},
                    )
                }
                if (kind == CleanKind.DUPLICATES && report != null) {
                    report.duplicates.forEach { group ->
                        item(key = "g:${group.first().path}") {
                            SectionRule("${group.size} copies, ${formatSize(group.first().size)} each")
                        }
                        items(group, key = { it.path }) { f ->
                            row(f, "${f.parent.removePrefix(vm.repo.root).trim('/').ifEmpty { "Internal storage" }}  ·  ${formatDate(f.modified)}")
                        }
                    }
                } else {
                    items(all, key = { it.path }) { f -> row(f, itemDetail(f, vm.repo, true)) }
                }
            }
        }
        if (selected.isNotEmpty()) {
            PillButton(
                "Delete ${selected.size}  ·  ${formatSize(size)}", { confirm = true }, icon = FIcons.Delete, accent = true,
                modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(Spacing.l).widthIn(max = 480.dp).fillMaxWidth().height(54.dp),
            )
        }
    }

    if (confirm) {
        ConfirmDialog(
            "Delete ${itemCount(selected.size)}?", "This frees ${formatSize(size)}. They skip the recycle bin and can't be brought back.",
            "Delete", onConfirm = { vm.delete(selected, forever = true); confirm = false; changed = emptySet() }, onDismiss = { confirm = false },
        )
    }
}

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

/** Home: free space, the kinds of files, what's new, and the places files live. */
@Composable
fun BrowseScreen(vm: AppViewModel) {
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val volumes by vm.volumes.collectAsStateWithLifecycle()
    val bin by vm.binItems.collectAsStateWithLifecycle()
    val settings by vm.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val c = NmTheme.colors
    val main = volumes.firstOrNull()

    Column(Modifier.fillMaxSize()) {
        AppHeader("CentiFiles", if (main != null && main.stats.total > 0) "${formatSize(main.stats.free)} free" else "Your files") {
            NmIconButton(FIcons.Settings, "Settings", { vm.open(Screen.Settings) })
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = SuiteDockClearance + Spacing.l)) {
            item { SearchButton { vm.open(Screen.Search) } }
            if (main != null) {
                item {
                    StorageSummary(main, snapshot?.kinds(main.path).orEmpty(), Modifier.padding(horizontal = Spacing.l).padding(top = Spacing.m)) {
                        vm.selectTab(Tab.STORAGE)
                    }
                }
            }

            item { SectionTitle("Categories") }
            item { CategoryGrid(snapshot) { vm.open(Screen.CategoryList(it)) } }

            val recent = snapshot?.recent.orEmpty()
            if (recent.isNotEmpty()) {
                item { SectionTitle("Recent", action = "See all") { vm.open(Screen.Recent) } }
                item {
                    LazyRow(contentPadding = PaddingValues(horizontal = Spacing.l), horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                        items(recent.take(12), key = { it.path }) { f ->
                            RecentTile(f, vm.thumbnails) { vm.openItem(context, f, recent) }
                        }
                    }
                }
            }

            item { SectionTitle("Places") }
            item {
                Panel(Modifier.padding(horizontal = Spacing.l)) {
                    volumes.forEach { v ->
                        NavigationRow(
                            if (v.removable) FIcons.SdCard else FIcons.Storage, v.label, { vm.open(Screen.Folder(v.path)) },
                            subtitle = if (v.stats.total > 0) "${formatSize(v.stats.free)} free of ${formatSize(v.stats.total)}" else null,
                        )
                        CardDivider()
                    }
                    NavigationRow(
                        FIcons.Star, "Favourites", { vm.open(Screen.Favourites) },
                        subtitle = if (settings.favourites.isEmpty()) "Star a file or folder to keep it here" else itemCount(settings.favourites.size),
                    )
                    CardDivider()
                    NavigationRow(
                        FIcons.Delete, "Recycle bin", { vm.open(Screen.Bin) },
                        subtitle = if (bin.isEmpty()) "Empty" else "${itemCount(bin.size)}  ·  ${formatSize(bin.sumOf { it.size })}",
                    )
                }
            }
            if (snapshot == null) item { Box(Modifier.fillMaxWidth().padding(Spacing.xxl), contentAlignment = Alignment.Center) { DotLoader() } }
        }
    }
}

@Composable
private fun SearchButton(onClick: () -> Unit) {
    val c = NmTheme.colors
    Row(
        Modifier
            .padding(horizontal = Spacing.l, vertical = Spacing.xs)
            .fillMaxWidth()
            .height(52.dp)
            .mechanicalBorder(RoundedCornerShape(18.dp))
            .clip(RoundedCornerShape(18.dp))
            .background(c.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(FIcons.Search, null, tint = c.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Spacing.m))
        Text("Search files and folders", style = NmTheme.type.body.copy(fontSize = 15.sp), color = c.textSecondary)
    }
}

/** Free space large, how full it is, and a bar split by kind of file. */
@Composable
fun StorageSummary(volume: Volume, kinds: List<Pair<FileKind, Total>>, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val c = NmTheme.colors
    val s = volume.stats
    Panel(modifier, onClick) {
        Column(Modifier.padding(Spacing.xl)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(volume.label, style = NmTheme.type.body, color = c.textSecondary, modifier = Modifier.weight(1f))
                Text("${(s.usedFraction * 100).toInt()}% full", style = NmTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = if (s.usedFraction > 0.9f) c.accent else c.textPrimary)
            }
            Spacer(Modifier.height(Spacing.s))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    formatSize(s.free), color = c.textPrimary,
                    style = NmTheme.type.screenTitle.copy(fontSize = 34.sp, lineHeight = 40.sp), modifier = Modifier.alignByBaseline(),
                )
                Spacer(Modifier.width(Spacing.s))
                Text("free of ${formatSize(s.total)}", style = NmTheme.type.body, color = c.textSecondary, modifier = Modifier.alignByBaseline())
            }
            Spacer(Modifier.height(Spacing.l))
            ShareBar(storageParts(volume, kinds))
        }
    }
}

/** The bar's segments: each kind of file, then everything else that takes up space (the system and apps). */
@Composable
fun storageParts(volume: Volume, kinds: List<Pair<FileKind, Total>>): List<Pair<Color, Float>> {
    val total = volume.stats.total.takeIf { it > 0 }?.toFloat() ?: return emptyList()
    val other = (volume.stats.used - kinds.sumOf { it.second.size }).coerceAtLeast(0)
    return kinds.map { (kind, t) -> kind.color() to t.size / total } + (NmTheme.colors.textPrimary.copy(alpha = 0.32f) to other / total)
}

@Composable
private fun CategoryGrid(snapshot: Snapshot?, onOpen: (Category) -> Unit) {
    BoxWithConstraints(Modifier.fillMaxWidth().padding(horizontal = Spacing.l)) {
        val columns = when { maxWidth < 300.dp -> 2; maxWidth < 600.dp -> 3; else -> 6 }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Category.entries.chunked(columns).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    row.forEach { cat -> CategoryTile(cat, snapshot?.categories?.get(cat), Modifier.weight(1f)) { onOpen(cat) } }
                }
            }
        }
    }
}

@Composable
private fun CategoryTile(cat: Category, total: Total?, modifier: Modifier, onClick: () -> Unit) {
    val c = NmTheme.colors
    val tint = when (cat) {
        Category.DOWNLOADS -> c.accent
        Category.IMAGES -> FileKind.IMAGE.color()
        Category.VIDEOS -> FileKind.VIDEO.color()
        Category.AUDIO -> FileKind.AUDIO.color()
        Category.DOCUMENTS -> FileKind.DOCUMENT.color()
        Category.APPS -> FileKind.APK.color()
    }
    Panel(modifier, onClick) {
        Column(Modifier.padding(start = 14.dp, end = Spacing.s, top = 14.dp, bottom = Spacing.m)) {
            IconTile(cat.icon(), tint, size = 38.dp)
            Spacer(Modifier.height(Spacing.m))
            Text(cat.label, style = NmTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(1.dp))
            Text(
                when { total == null -> " "; total.count == 0 -> "None"; else -> formatSize(total.size) },
                style = NmTheme.type.bodySmall, color = c.textSecondary, maxLines = 1,
            )
        }
    }
}

@Composable
private fun RecentTile(item: FileItem, thumbs: Thumbnails, onClick: () -> Unit) {
    val c = NmTheme.colors
    Column(Modifier.width(112.dp).clip(RoundedCornerShape(18.dp)).clickable(role = Role.Button, onClick = onClick)) {
        FileThumb(item, thumbs, 112.dp, corner = 18.dp)
        Spacer(Modifier.height(Spacing.s))
        Text(item.name, style = NmTheme.type.bodySmall, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 2.dp))
        Text(formatSize(item.size), style = NmTheme.type.caption.copy(fontSize = 12.sp, lineHeight = 16.sp), color = c.textSecondary, maxLines = 1, modifier = Modifier.padding(horizontal = 2.dp))
        Spacer(Modifier.height(Spacing.xs))
    }
}

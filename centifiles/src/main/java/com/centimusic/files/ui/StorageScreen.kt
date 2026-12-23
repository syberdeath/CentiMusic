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

/** Where the space goes: by kind, by folder and by file. Everything comes from the index, so it opens at once. */
@Composable
fun StorageScreen(vm: AppViewModel) {
    val snapshot by vm.snapshot.collectAsStateWithLifecycle()
    val volumes by vm.volumes.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var shown by remember { mutableStateOf<String?>(null) }
    val volume = volumes.firstOrNull { it.path == shown } ?: volumes.firstOrNull()
    val c = NmTheme.colors

    Column(Modifier.fillMaxSize()) {
        AppHeader("Storage", volume?.let { "${formatSize(it.stats.used)} used" } ?: "") {
            NmIconButton(FIcons.Restore, "Read storage again", { vm.refresh(force = true); vm.say("Reading storage again") })
        }
        if (volumes.size > 1) FilterPills(volumes, volume, { it?.label.orEmpty() }, { shown = it?.path })
        val snap = snapshot
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(top = Spacing.xs, bottom = SuiteDockClearance + Spacing.l)) {
            if (volume == null || snap == null) {
                item { Box(Modifier.fillMaxWidth().padding(64.dp), contentAlignment = Alignment.Center) { DotLoader() } }
                return@LazyColumn
            }
            val kinds = snap.kinds(volume.path)
            item { StorageSummary(volume, kinds, Modifier.padding(horizontal = Spacing.l)) }

            item { SectionTitle("By type") }
            item {
                Panel(Modifier.padding(horizontal = Spacing.l)) {
                    kinds.forEach { (kind, total) ->
                        UsageRow(kind.icon(), kind.color(), kind.label(), fileCount(total.count), total.size) { vm.open(Screen.KindList(kind)) }
                    }
                    val rest = volume.stats.used - kinds.sumOf { it.second.size }
                    if (rest > 0) {
                        UsageRow(
                            FIcons.Settings, c.textSecondary, if (volume.removable) "Everything else" else "System and apps",
                            if (volume.removable) "Hidden files and folders" else "Android, installed apps and their data", rest, null,
                        )
                    }
                }
            }

            val folders = snap.largestFolders(volume.path, 6)
            if (folders.isNotEmpty()) {
                item { SectionTitle("Largest folders") }
                item {
                    Panel(Modifier.padding(horizontal = Spacing.l)) {
                        folders.forEach { (path, total) ->
                            UsageRow(FIcons.Folder, c.accent, path.substringAfterLast('/'), fileCount(total.count), total.size) { vm.open(Screen.Folder(path)) }
                        }
                    }
                }
            }

            val files = snap.largest.filter { isInside(it.path, volume.path) }.take(6)
            if (files.isNotEmpty()) {
                item { SectionTitle("Largest files", action = "Clean up") { vm.selectTab(Tab.CLEAN) } }
                item {
                    Panel(Modifier.padding(horizontal = Spacing.l)) {
                        files.forEach { f ->
                            UsageRow(f.kind.icon(), f.kind.color(), f.name, f.parent.removePrefix(volume.path).trim('/').ifEmpty { volume.label }, f.size) {
                                vm.openItem(context, f, files)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun UsageRow(icon: ImageVector, tint: Color, title: String, detail: String, size: Long, onClick: (() -> Unit)?) {
    val c = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = Spacing.l, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconTile(icon, tint, size = 40.dp)
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title.copy(fontSize = 15.sp), color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(detail, style = NmTheme.type.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.width(Spacing.m))
        Text(formatSize(size), style = NmTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = c.textPrimary)
    }
}

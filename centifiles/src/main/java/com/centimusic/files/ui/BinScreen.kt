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

/** Deleted files, waiting to be restored or erased. */
@Composable
fun BinScreen(vm: AppViewModel) {
    val items by vm.binItems.collectAsStateWithLifecycle()
    val c = NmTheme.colors
    var sheetFor by remember { mutableStateOf<BinItem?>(null) }
    var eraseOne by remember { mutableStateOf<BinItem?>(null) }
    var emptyAll by remember { mutableStateOf(false) }
    val now = remember(items) { System.currentTimeMillis() }

    Column(Modifier.fillMaxSize()) {
        PageBar("Recycle bin", { vm.back() }, if (items.isEmpty()) null else "${itemCount(items.size)}  ·  ${formatSize(items.sumOf { it.size })}") {
            if (items.isNotEmpty()) TextAction("Empty", { emptyAll = true })
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 48.dp)) {
            if (items.isEmpty()) {
                item { Nothing("The bin is empty", "Files you delete stay here for ${RecycleBin.KEEP_DAYS} days, so you can bring them back.", FIcons.Delete) }
            } else {
                item {
                    Text(
                        "Files are deleted for good after ${RecycleBin.KEEP_DAYS} days.", style = NmTheme.type.bodySmall, color = c.textSecondary,
                        modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                    )
                }
            }
            items(items, key = { it.id }) { b ->
                val file = remember(b) { FileItem(b.path, b.name, b.isDirectory, b.size, b.deletedAt) }
                val left = RecycleBin.KEEP_DAYS - ((now - b.deletedAt) / 86_400_000L).toInt()
                FileRow(
                    file, vm.thumbnails, "${formatSize(b.size)}  ·  ${if (left <= 1) "Last day" else "$left days left"}",
                    selected = false, selecting = false, favourite = false,
                    onClick = { sheetFor = b }, onLongClick = { sheetFor = b }, onMore = { sheetFor = b },
                )
            }
        }
    }

    sheetFor?.let { b ->
        ActionSheet(
            b.name, "From ${b.from.substringBeforeLast('/').removePrefix(vm.repo.root).trim('/').ifEmpty { "Internal storage" }}", { sheetFor = null },
            listOf(
                SheetAction("Restore", FIcons.Restore) { vm.restore(listOf(b)) },
                SheetAction("Delete for good", FIcons.Delete, destructive = true) { eraseOne = b },
            ),
        )
    }
    eraseOne?.let { b ->
        ConfirmDialog("Delete for good?", "\"${b.name}\" can't be brought back after this.", "Delete", { vm.erase(listOf(b)); eraseOne = null }, { eraseOne = null })
    }
    if (emptyAll) {
        ConfirmDialog("Empty the recycle bin?", "${itemCount(items.size)} will be deleted for good.", "Empty", { vm.erase(items); emptyAll = false }, { emptyAll = false })
    }
}

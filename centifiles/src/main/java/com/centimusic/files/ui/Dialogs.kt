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
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.DateFormat
import java.util.Date

// ---- Opening and sharing ------------------------------------------------------------------------

private fun Context.uriFor(path: String): Uri = FileProvider.getUriForFile(this, "$packageName.files", File(path))

/** Opens a file in the app the user picks for its type. Returns false when nothing can open it. */
fun Context.openFile(item: FileItem): Boolean = try {
    startActivity(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uriFor(item.path), item.mimeType)
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
    )
    true
} catch (_: ActivityNotFoundException) {
    false
} catch (_: IllegalArgumentException) {
    false
}

/** Pictures the app can show itself. */
val FileItem.isPicture: Boolean get() = kind == FileKind.IMAGE && extension !in setOf("svg", "dng", "gif")

private val textExtensions = setOf("txt", "md", "log", "json", "xml", "csv")
val FileItem.isText: Boolean get() = extension in textExtensions

/** Folders open here, pictures and text too when that's on in Settings, the rest in another app. */
fun AppViewModel.openItem(context: Context, item: FileItem, siblings: List<FileItem>) {
    when {
        item.isDirectory -> open(Screen.Folder(item.path))
        settings.value.preview && item.isPicture -> {
            val pictures = siblings.filter { it.isPicture }.ifEmpty { listOf(item) }
            open(Screen.Pictures(pictures, pictures.indexOfFirst { it.path == item.path }.coerceAtLeast(0)))
        }
        settings.value.preview && item.isText -> open(Screen.TextFile(item))
        !context.openFile(item) -> say("No app on this phone can open this file")
    }
}

fun Context.shareFiles(items: List<FileItem>): Boolean {
    val files = items.filter { !it.isDirectory }
    if (files.isEmpty()) return false
    val uris = ArrayList(files.map { uriFor(it.path) })
    val types = files.map { it.mimeType }.distinct()
    val type = types.singleOrNull() ?: types.map { it.substringBefore('/') }.distinct().singleOrNull()?.let { "$it/*" } ?: "*/*"
    val send = if (uris.size == 1) {
        Intent(Intent.ACTION_SEND).putExtra(Intent.EXTRA_STREAM, uris.first())
    } else {
        Intent(Intent.ACTION_SEND_MULTIPLE).putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
    }.setType(type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    startActivity(Intent.createChooser(send, null).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    return true
}

// ---- Dialogs ------------------------------------------------------------------------------------

/** Asks for a name. With [hint], explains what will happen under the field. */
@Composable
fun NameDialog(title: String, initial: String, confirm: String, hint: (String) -> String? = { null }, onConfirm: (String) -> Unit, onDismiss: () -> Unit) {
    val c = NmTheme.colors
    val selectEnd = initial.lastIndexOf('.').takeIf { it > 0 } ?: initial.length
    var value by remember { mutableStateOf(TextFieldValue(initial, TextRange(0, selectEnd))) }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    val name = value.text.trim()
    val valid = isValidName(name)
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(title, style = NmTheme.type.sectionTitle, color = c.textPrimary) },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { if (valid) onConfirm(name) }),
                    textStyle = NmTheme.type.title.copy(color = c.textPrimary),
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                )
                val note = if (name.isNotEmpty() && !valid) "A name can't contain /" else hint(name)
                if (note != null) {
                    Spacer(Modifier.height(Spacing.s))
                    Text(note, style = NmTheme.type.bodySmall, color = c.textSecondary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirm(name) }, enabled = valid) { Text(confirm, color = if (valid) c.accent else c.textTertiary) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = c.textSecondary) } },
    )
}

/** Everything about one file. A folder is measured exactly, hidden files included, while this is open. */
@Composable
fun InfoDialog(item: FileItem, repo: FileRepository, onDismiss: () -> Unit) {
    val c = NmTheme.colors
    val inside by produceState<Total?>(null, item) { if (item.isDirectory) value = repo.measure(item.path) }
    val picture by produceState<String?>(null, item) {
        if (item.kind == FileKind.IMAGE) value = withContext(Dispatchers.IO) {
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(item.path, o)
            if (o.outWidth > 0) "${o.outWidth} × ${o.outHeight}" else null
        }
    }
    val rows = buildList {
        add("Name" to item.name)
        add("Location" to item.parent)
        if (item.isDirectory) {
            add("Size" to (inside?.let { "${formatSize(it.size)} (${"%,d".format(it.size)} bytes)" } ?: "Measuring…"))
            add("Contains" to (inside?.let { fileCount(it.count) } ?: "Counting…"))
        } else {
            add("Size" to "${formatSize(item.size)} (${"%,d".format(item.size)} bytes)")
            add("Type" to item.mimeType.takeIf { it != "*/*" }.orEmpty().ifEmpty { item.extension.uppercase().ifEmpty { "File" } })
            picture?.let { add("Dimensions" to it) }
        }
        add("Modified" to DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(item.modified)))
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (item.isDirectory) "Folder info" else "File info", style = NmTheme.type.sectionTitle, color = c.textPrimary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                rows.forEach { (k, v) ->
                    Column {
                        Text(k, style = NmTheme.type.bodySmall, color = c.textSecondary)
                        Text(v, style = NmTheme.type.body.copy(fontSize = 15.sp), color = c.textPrimary)
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Done", color = c.accent) } },
    )
}

// ---- Sheets -------------------------------------------------------------------------------------

data class SheetAction(val label: String, val icon: ImageVector, val destructive: Boolean = false, val run: () -> Unit)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Sheet(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val c = NmTheme.colors
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = c.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        dragHandle = { Box(Modifier.padding(vertical = Spacing.m).size(36.dp, 4.dp).clip(CircleShape).background(c.textPrimary.copy(alpha = 0.2f))) },
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Spacing.l), content = content)
    }
}

@Composable
fun ActionSheet(title: String, subtitle: String?, onDismiss: () -> Unit, actions: List<SheetAction>) {
    val c = NmTheme.colors
    Sheet(onDismiss) {
        Text(
            title, style = NmTheme.type.sectionTitle, color = c.textPrimary, maxLines = 2, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = Spacing.gutter),
        )
        if (!subtitle.isNullOrEmpty()) {
            Text(subtitle, style = NmTheme.type.bodySmall, color = c.textSecondary, modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = 2.dp))
        }
        Spacer(Modifier.height(Spacing.s))
        actions.forEach { a ->
            val tint = if (a.destructive) c.accent else c.textPrimary
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onDismiss(); a.run() }.padding(horizontal = Spacing.gutter).heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(a.icon, null, tint = tint, modifier = Modifier.size(21.dp))
                Spacer(Modifier.width(Spacing.l))
                Text(a.label, style = NmTheme.type.title.copy(fontWeight = FontWeight.Normal), color = tint)
            }
        }
    }
}

/** Pick one of [options]. */
@Composable
fun <T> ChoiceSheet(title: String, options: List<T>, selected: T, label: (T) -> String, onDismiss: () -> Unit, onPick: (T) -> Unit) {
    val c = NmTheme.colors
    Sheet(onDismiss) {
        Text(title, style = NmTheme.type.sectionTitle, color = c.textPrimary, modifier = Modifier.padding(horizontal = Spacing.gutter))
        Spacer(Modifier.height(Spacing.s))
        options.forEach { option ->
            val on = option == selected
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.RadioButton) { onPick(option); onDismiss() }.padding(horizontal = Spacing.gutter).heightIn(min = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    label(option), style = NmTheme.type.title.copy(fontWeight = if (on) FontWeight.SemiBold else FontWeight.Normal),
                    color = if (on) c.accent else c.textPrimary, modifier = Modifier.weight(1f),
                )
                if (on) Icon(FIcons.Check, "Selected", tint = c.accent, modifier = Modifier.size(20.dp))
            }
        }
    }
}

private val SortChoices = listOf(
    SortOrder(SortField.NAME, true) to "Name, A to Z",
    SortOrder(SortField.NAME, false) to "Name, Z to A",
    SortOrder(SortField.DATE, false) to "Newest first",
    SortOrder(SortField.DATE, true) to "Oldest first",
    SortOrder(SortField.SIZE, false) to "Largest first",
    SortOrder(SortField.SIZE, true) to "Smallest first",
    SortOrder(SortField.TYPE, true) to "Type",
)

@Composable
fun SortSheet(current: SortOrder, onChange: (SortOrder) -> Unit, onDismiss: () -> Unit) {
    val selected = SortChoices.firstOrNull { it.first == current } ?: SortChoices.first { it.first.field == current.field }
    ChoiceSheet("Sort by", SortChoices, selected, { it.second }, onDismiss) { onChange(it.first) }
}

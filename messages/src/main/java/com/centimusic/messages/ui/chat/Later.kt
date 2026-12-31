package com.centimusic.messages.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centi.kit.components.EmptyState
import com.centi.kit.components.NmDivider
import com.centi.kit.components.TopBar
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centimusic.messages.data.LaterTime
import com.centimusic.messages.data.Waiting
import com.centimusic.messages.ui.components.Avatar
import com.centimusic.messages.ui.components.laterLabel
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

/** When to send the text: a few common times, or any date and time. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SendLaterDialog(onPick: (Long) -> Unit, onDismiss: () -> Unit) {
    val c = NmTheme.colors
    var step by rememberSaveable { mutableStateOf(0) }
    val today = remember { LocalDate.now() }
    val date = rememberDatePickerState(
        initialSelectedDateMillis = today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
        yearRange = today.year..today.year + 2,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long) = !utcTimeMillis.day().isBefore(today)
        },
    )
    val start = remember { ZonedDateTime.now().plusHours(1) }
    val time = rememberTimePickerState(
        start.hour, 0, android.text.format.DateFormat.is24HourFormat(androidx.compose.ui.platform.LocalContext.current),
    )
    when (step) {
        0 -> AlertDialog(
            onDismissRequest = onDismiss,
            containerColor = c.surface,
            shape = RoundedCornerShape(24.dp),
            title = { Text("Send later", style = NmTheme.type.sectionTitle, color = c.textPrimary) },
            text = {
                Column {
                    LaterTime.offered().forEach { t -> PickRow(t.label) { onPick(t.from(ZonedDateTime.now()).toInstant().toEpochMilli()) } }
                    PickRow("Pick a date and time") { step = 1 }
                }
            },
            confirmButton = { TextButton(onDismiss) { Text("Cancel", color = c.textSecondary) } },
        )
        1 -> DatePickerDialog(
            onDismissRequest = onDismiss,
            colors = DatePickerDefaults.colors(containerColor = c.surface),
            confirmButton = { TextButton({ step = 2 }, enabled = date.selectedDateMillis != null) { Text("Next", color = c.accent) } },
            dismissButton = { TextButton(onDismiss) { Text("Cancel", color = c.textSecondary) } },
        ) {
            DatePicker(date, showModeToggle = false, colors = DatePickerDefaults.colors(containerColor = c.surface))
        }
        else -> {
            val day = (date.selectedDateMillis ?: 0L).day()
            val at = day.atTime(time.hour, time.minute).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val ok = at > System.currentTimeMillis()
            AlertDialog(
                onDismissRequest = onDismiss,
                containerColor = c.surface,
                shape = RoundedCornerShape(24.dp),
                title = { Text(if (ok) laterLabel(at) else "That time has passed", style = NmTheme.type.sectionTitle, color = c.textPrimary) },
                text = { Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) { TimePicker(time) } },
                confirmButton = { TextButton({ onPick(at) }, enabled = ok) { Text("Schedule", color = if (ok) c.accent else c.textTertiary) } },
                dismissButton = { TextButton({ step = 1 }) { Text("Back", color = c.textSecondary) } },
            )
        }
    }
}

private fun Long.day(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()

@Composable
private fun PickRow(label: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 48.dp).padding(horizontal = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) { Text(label, style = NmTheme.type.title, color = NmTheme.colors.textPrimary) }
}

/** Edits the saved replies: change one, clear one to delete it, or fill the empty line to add one. */
@Composable
fun SavedRepliesDialog(replies: List<String>, onSave: (List<String>) -> Unit, onDismiss: () -> Unit) {
    val c = NmTheme.colors
    var drafts by rememberSaveable { mutableStateOf(replies + "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = c.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Saved replies", style = NmTheme.type.sectionTitle, color = c.textPrimary) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Text("Clear a line to remove it.", style = NmTheme.type.bodySmall, color = c.textSecondary)
                drafts.forEachIndexed { i, text ->
                    BasicTextField(
                        text,
                        { v ->
                            val next = drafts.toMutableList().also { it[i] = v.take(500) }
                            // There is always one empty line left at the end to add another.
                            drafts = if (next.last().isNotBlank() && next.size < 20) next + "" else next
                        },
                        textStyle = NmTheme.type.body.copy(color = c.textPrimary),
                        cursorBrush = SolidColor(c.accent),
                        modifier = Modifier.semantics { contentDescription = "Saved reply ${i + 1}" },
                        decorationBox = { inner ->
                            Box(
                                Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(c.surfaceHigh).heightIn(min = 48.dp).padding(Spacing.m),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (text.isEmpty()) Text("Add a reply", style = NmTheme.type.body, color = c.textSecondary)
                                inner()
                            }
                        },
                    )
                }
            }
        },
        confirmButton = { TextButton({ onSave(drafts.map { it.trim() }.filter { it.isNotEmpty() }.distinct()) }) { Text("Save", color = c.accent) } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = c.textSecondary) } },
    )
}

/** Every text waiting to go out, whoever it is to. */
@Composable
fun ScheduledScreen(items: List<Waiting>, nameOf: (String) -> String, onOpen: (address: String) -> Unit, onBack: () -> Unit) {
    val c = NmTheme.colors
    Column(Modifier.fillMaxSize()) {
        TopBar(onBack, title = "Scheduled")
        if (items.isEmpty()) {
            EmptyState("Nothing scheduled", "Write a text, then tap the clock beside it to send it later.")
        } else LazyColumn(Modifier.fillMaxSize().navigationBarsPadding()) {
            items(items, key = { it.id }) { item ->
                val name = remember(item.address) { nameOf(item.address) }
                Row(
                    Modifier.fillMaxWidth().clickable { onOpen(item.address) }.padding(horizontal = Spacing.gutter, vertical = Spacing.m),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Avatar(name, size = 46.dp)
                    Spacer(Modifier.width(Spacing.l))
                    Column(Modifier.weight(1f)) {
                        Text(name, style = NmTheme.type.title, color = c.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(item.body, style = NmTheme.type.body, color = c.textSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Row(Modifier.padding(top = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                            Icon(DialIcons.Clock, null, tint = c.accent, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(Spacing.xs))
                            Text(if (item.failed) "Not sent" else laterLabel(item.at), style = NmTheme.type.bodySmall, color = if (item.failed) c.accent else c.textPrimary)
                        }
                    }
                }
                NmDivider(Modifier.padding(horizontal = Spacing.gutter))
            }
        }
    }
}

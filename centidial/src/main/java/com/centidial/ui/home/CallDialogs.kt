package com.centidial.ui.home

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.kit.components.NmIconButton
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centidial.call.CallBackTime
import com.centidial.call.CallBacks
import com.centidial.data.CallNotes
import com.centidial.data.PhoneText
import com.centidial.ui.call.NoteField
import java.time.ZonedDateTime

/** Picks when to be reminded to call [number] back. */
@Composable
fun RemindDialog(number: String, name: String?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Remind me to call back", style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = {
            Column {
                CallBackTime.offered().forEach { time ->
                    Row(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .clickable {
                                CallBacks.add(context, number, name, time.from(ZonedDateTime.now()).toInstant().toEpochMilli())
                                Toast.makeText(context, "Reminder set", Toast.LENGTH_SHORT).show()
                                onDismiss()
                            }
                            .heightIn(min = 48.dp).padding(horizontal = Spacing.s),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { Text(time.label, style = NmTheme.type.title, color = colors.textPrimary) }
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } },
    )
}

/** The notes about [number], to read, add to and delete. */
@Composable
fun NotesDialog(number: String, title: String, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val all by CallNotes.state(context).collectAsStateWithLifecycle()
    val notes = all[CallNotes.key(number)].orEmpty()
    val now = remember(notes) { System.currentTimeMillis() }
    var draft by rememberSaveable { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Notes · $title", style = NmTheme.type.sectionTitle, color = colors.textPrimary, maxLines = 2) },
        text = {
            Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState())) {
                NoteField(draft, { draft = it })
                Spacer(Modifier.height(Spacing.s))
                notes.forEach { note ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f).padding(vertical = Spacing.s)) {
                            Text(note.text, style = NmTheme.type.body, color = colors.textPrimary)
                            Text(PhoneText.whenLabel(note.at, now), style = NmTheme.type.bodySmall, color = colors.textSecondary)
                        }
                        NmIconButton(DialIcons.Trash, "Delete note", { CallNotes.remove(context, number, note) }, tint = colors.textSecondary, iconSize = 18.dp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { CallNotes.add(context, number, draft); onDismiss() }) { Text(if (draft.isBlank()) "Done" else "Save", color = colors.accent) }
        },
        dismissButton = { if (draft.isNotBlank()) TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } },
    )
}

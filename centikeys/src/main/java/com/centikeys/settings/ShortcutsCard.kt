package com.centikeys.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centikeys.keyboard.Shortcuts
import com.centikeys.ui.SettingsCard
import com.centikeys.ui.SettingsDivider
import com.centikeys.ui.theme.NmIcons
import com.centikeys.ui.theme.NmTheme
import com.centikeys.ui.theme.Spacing

/** The text shortcuts: tap one to change it, or add another. */
@Composable
internal fun ShortcutsCard() {
    val colors = NmTheme.colors
    val context = LocalContext.current
    val all by remember { Shortcuts.state(context) }.collectAsState()
    // The shortcut being edited; "" adds a new one.
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    SettingsCard {
        Column(Modifier.padding(horizontal = Spacing.gutter, vertical = 14.dp)) {
            Text("Type a short word, get the whole text", style = NmTheme.type.title, color = colors.textPrimary)
            Text("For example addr for your address. Kept on this phone only", style = NmTheme.type.caption, color = colors.textSecondary)
        }
        all.forEach { (name, text) ->
            SettingsDivider(start = Spacing.gutter)
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClickLabel = "Edit") { editing = name }
                    .heightIn(min = 56.dp).padding(start = Spacing.gutter, end = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(name, style = NmTheme.type.title, color = colors.accent, maxLines = 1)
                Spacer(Modifier.width(Spacing.m))
                Text(
                    text.replace('\n', ' '), style = NmTheme.type.body, color = colors.textPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.size(48.dp).clip(CircleShape).clickable(role = Role.Button) { Shortcuts.remove(context, name) },
                    contentAlignment = Alignment.Center,
                ) { Icon(NmIcons.Close, contentDescription = "Remove $name", tint = colors.textSecondary, modifier = Modifier.size(20.dp)) }
            }
        }
        SettingsDivider(start = Spacing.gutter)
        Box(
            Modifier.fillMaxWidth().clickable(role = Role.Button) { editing = "" }.heightIn(min = 52.dp).padding(horizontal = Spacing.gutter),
            contentAlignment = Alignment.CenterStart,
        ) { Text("Add a shortcut", style = NmTheme.type.title, color = colors.accent) }
    }
    editing?.let { name ->
        ShortcutDialog(
            name, all[name].orEmpty(),
            onSave = { newName, text ->
                if (name.isNotEmpty() && name != newName) Shortcuts.remove(context, name)
                Shortcuts.put(context, newName, text)
                editing = null
            },
            onDismiss = { editing = null },
        )
    }
}

@Composable
internal fun ShortcutDialog(name: String, text: String, onSave: (String, String) -> Unit, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    var short by rememberSaveable { mutableStateOf(name) }
    var long by rememberSaveable { mutableStateOf(text) }
    val ready = short.isNotEmpty() && long.isNotBlank()
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text(if (name.isEmpty()) "New shortcut" else "Edit shortcut", style = NmTheme.type.title, color = colors.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                Line("You type", short, "addr") { short = Shortcuts.clean(it) }
                Line("You get", long, "The whole text", lines = 5) { long = it.take(Shortcuts.MAX_TEXT) }
            }
        },
        confirmButton = {
            TextButton({ onSave(short, long) }, enabled = ready) { Text("Save", color = if (ready) colors.accent else colors.textTertiary) }
        },
        dismissButton = { TextButton(onDismiss) { Text("Cancel", color = colors.textSecondary) } },
    )
}

@Composable
private fun Line(label: String, value: String, hint: String, lines: Int = 1, onChange: (String) -> Unit) {
    val colors = NmTheme.colors
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(label, style = NmTheme.type.caption, color = colors.textSecondary)
        BasicTextField(
            value, onChange,
            singleLine = lines == 1,
            maxLines = lines,
            textStyle = NmTheme.type.body.copy(color = colors.textPrimary),
            cursorBrush = SolidColor(colors.accent),
            modifier = Modifier.semantics { contentDescription = label },
            decorationBox = { inner ->
                Box(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(colors.background).heightIn(min = 48.dp).padding(Spacing.m),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    if (value.isEmpty()) Text(hint, style = NmTheme.type.body, color = colors.textTertiary)
                    inner()
                }
            },
        )
    }
}

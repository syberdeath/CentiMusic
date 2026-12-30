package com.centi.kit.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.FontChoice
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centi.kit.theme.inFont

/** The "Font" row of a settings card; it opens the list of fonts. */
@Composable
fun FontRow(selected: FontChoice, onSelect: (FontChoice) -> Unit) {
    var open by remember { mutableStateOf(false) }
    NavigationRow(DialIcons.Letters, "Font", { open = true }, value = selected.label)
    if (open) FontDialog(selected, onSelect = { onSelect(it); open = false }, onDismiss = { open = false })
}

/** Every font, each written in itself. */
@Composable
fun FontDialog(selected: FontChoice, onSelect: (FontChoice) -> Unit, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.surface,
        shape = RoundedCornerShape(24.dp),
        title = { Text("Font", style = NmTheme.type.sectionTitle, color = colors.textPrimary) },
        text = { FontList(selected, onSelect, Modifier.heightIn(max = 440.dp)) },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) } },
    )
}

@Composable
fun FontList(selected: FontChoice, onSelect: (FontChoice) -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    // Opens with the chosen font in view.
    val state = rememberLazyListState((selected.ordinal - 2).coerceAtLeast(0))
    LazyColumn(modifier, state) {
        items(FontChoice.entries) { font ->
            val on = font == selected
            Row(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 60.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .selectable(on, role = Role.RadioButton) { onSelect(font) }
                    .padding(horizontal = Spacing.s, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        font.label,
                        style = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 19.sp, lineHeight = 25.sp).inFont(font),
                        color = if (on) colors.accent else colors.textPrimary,
                        maxLines = 1,
                    )
                    Text(
                        font.note,
                        style = TextStyle(fontSize = 13.sp, lineHeight = 18.sp).inFont(font),
                        color = colors.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (on) {
                    Spacer(Modifier.width(Spacing.s))
                    Icon(DialIcons.Check, null, tint = colors.accent, modifier = Modifier.size(20.dp))
                }
            }
        }
    }
}

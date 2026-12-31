package com.centidial.ui.call

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.centi.kit.components.PillButton
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

/** Under "Call ended": write something down, or close. [draft] is null until "Add note" is tapped. */
@Composable
internal fun AfterCall(draft: String?, onDraft: (String?) -> Unit, onSave: () -> Unit, onClose: () -> Unit) {
    Box(Modifier.fillMaxWidth().heightIn(min = 120.dp).padding(horizontal = Spacing.gutter), contentAlignment = Alignment.Center) {
        if (draft == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                PillButton("Add note", { onDraft("") }, icon = DialIcons.Note, filled = true)
                PillButton("Close", onClose)
            }
        } else {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val focus = remember { FocusRequester() }
                LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
                NoteField(draft, { onDraft(it) }, Modifier.focusRequester(focus))
                Spacer(Modifier.height(Spacing.m))
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
                    PillButton("Save", onSave, filled = true)
                    PillButton("Cancel", { onDraft(null) })
                }
            }
        }
    }
}

@Composable
internal fun NoteField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    BasicTextField(
        value, onChange,
        textStyle = NmTheme.type.body.copy(color = colors.textPrimary),
        cursorBrush = SolidColor(colors.accent),
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
        maxLines = 4,
        modifier = modifier.fillMaxWidth().semantics { contentDescription = "Note" },
        decorationBox = { inner ->
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(colors.surfaceHigh).heightIn(min = 72.dp).padding(Spacing.l),
            ) {
                if (value.isEmpty()) Text("What was it about?", style = NmTheme.type.body, color = colors.textSecondary)
                inner()
            }
        },
    )
}

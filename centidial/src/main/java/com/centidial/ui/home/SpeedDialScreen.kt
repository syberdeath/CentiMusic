package com.centidial.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centi.kit.components.CardDivider
import com.centi.kit.components.EmptyState
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.SearchField
import com.centi.kit.components.SettingsCard
import com.centi.kit.components.TopBar
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centidial.data.Contact
import com.centidial.data.DialSettings
import com.centidial.data.PhoneText
import com.centidial.data.SpeedDial
import com.centidial.ui.components.ContactAvatar
import com.centidial.ui.components.LocalPrefs

/**
 * Who each key calls when it is held. With [pick] it opens on choosing someone for that key, and
 * goes back to the keypad once that is done.
 */
@Composable
fun SpeedDialScreen(contacts: List<Contact>, actions: DialerActions, pick: Int? = null) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    val speedDial = LocalPrefs.current.speedDial
    var choosing by rememberSaveable { mutableStateOf(pick) }
    fun set(key: Int, to: SpeedDial?) = DialSettings.update(context) { p -> p.copy(speedDial = if (to == null) p.speedDial - key else p.speedDial + (key to to)) }

    val key = choosing
    if (key != null) {
        PersonPicker(key, contacts, actions, onBack = { if (pick != null) actions.back() else choosing = null }) {
            set(key, it)
            if (pick != null) actions.back() else choosing = null
        }
        return
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(actions.back, title = "Speed dial")
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.xxxl)) {
            item {
                Text(
                    "Hold a key on the empty keypad to call. Key 1 is voicemail.",
                    style = NmTheme.type.bodySmall, color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.m),
                )
            }
            item {
                SettingsCard {
                    for (n in 2..9) {
                        if (n > 2) CardDivider()
                        val who = speedDial[n]
                        Row(
                            Modifier.fillMaxWidth().clickable(onClickLabel = "Choose who key $n calls") { choosing = n }
                                .padding(start = Spacing.l, end = Spacing.s, top = Spacing.s, bottom = Spacing.s),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(colors.surfaceHigh), contentAlignment = Alignment.Center) {
                                Text("$n", style = NmTheme.type.title, color = colors.accent)
                            }
                            Spacer(Modifier.width(Spacing.l))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    who?.name ?: who?.number ?: "Add someone", style = NmTheme.type.title,
                                    color = if (who != null) colors.textPrimary else colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                )
                                if (who?.name != null) Text(actions.formatter.format(who.number), style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 1)
                            }
                            if (who != null) NmIconButton(DialIcons.Close, "Clear key $n", { set(n, null) }, tint = colors.textSecondary, iconSize = 18.dp)
                            else Spacer(Modifier.size(Spacing.touchTarget))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonPicker(key: Int, contacts: List<Contact>, actions: DialerActions, onBack: () -> Unit, onPick: (SpeedDial) -> Unit) {
    val colors = NmTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    val found = remember(query, contacts) {
        contacts.flatMap { c -> c.numbers.map { c to it } }.filter { (c, n) -> PhoneText.matchesText(c.name, n.number, query) }
    }
    val typed = query.takeIf { q -> q.count { it.isDigit() } >= 3 && q.all { it.isDigit() || it in "+*# -()" } }
    androidx.activity.compose.BackHandler(onBack = onBack)
    Column(Modifier.fillMaxSize()) {
        TopBar(onBack, title = "Key $key calls")
        SearchField(query, { query = it }, Modifier.padding(horizontal = Spacing.l, vertical = Spacing.xs), placeholder = "Name or number", autoFocus = false)
        if (found.isEmpty() && typed == null) {
            EmptyState("Nobody found", if (contacts.isEmpty()) "Type a number above to use it." else "Try another name, or type a number.")
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = Spacing.xxxl)) {
            if (typed != null) item(key = "typed") { PersonRow(null, null, "Use ${typed.trim()}", "This number") { onPick(SpeedDial(PhoneText.normalize(typed).ifEmpty { typed }, null)) } }
            items(found, key = { (c, n) -> "${c.id}-${n.number}" }) { (c, n) ->
                PersonRow(c.name, c.photoUri, c.name, "${n.label} · ${actions.formatter.format(n.number)}") { onPick(SpeedDial(n.number, c.name)) }
            }
        }
    }
}

@Composable
private fun PersonRow(name: String?, photo: String?, title: String, subtitle: String, onClick: () -> Unit) {
    val colors = NmTheme.colors
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(name, photo, 44.dp)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

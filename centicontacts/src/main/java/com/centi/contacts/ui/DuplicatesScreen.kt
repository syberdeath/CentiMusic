package com.centi.contacts.ui

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.contacts.data.DuplicateGroup
import com.centi.contacts.data.SameThing
import com.centi.contacts.ui.components.ContactAvatar
import com.centi.kit.components.ConfirmDialog
import com.centi.kit.components.EmptyState
import com.centi.kit.components.Kicker
import com.centi.kit.components.PillButton
import com.centi.kit.components.SettingsCard
import com.centi.kit.components.TopBar
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

/** People saved more than once, to join with a tap. */
@Composable
fun DuplicatesScreen(vm: ContactsViewModel, nav: Nav) {
    val context = LocalContext.current
    val groups by vm.duplicates.collectAsStateWithLifecycle()
    var undo by remember { mutableStateOf<List<List<Long>>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }
    val merge: (List<DuplicateGroup>) -> Unit = { chosen ->
        if (!busy) {
            busy = true
            vm.merge(chosen) { joined ->
                busy = false
                if (joined.isEmpty()) Toast.makeText(context, "Couldn't merge. Allow contacts access and try again.", Toast.LENGTH_LONG).show() else undo = joined
            }
        }
    }
    DuplicatesContent(
        groups, undo.size, nav, onMerge = merge, onKeep = vm::notDuplicates,
        onUndo = { vm.undoMerge(undo); undo = emptyList() },
    )
}

@Composable
internal fun DuplicatesContent(
    groups: List<DuplicateGroup>?,
    merged: Int,
    nav: Nav,
    onMerge: (List<DuplicateGroup>) -> Unit,
    onKeep: (DuplicateGroup) -> Unit,
    onUndo: () -> Unit,
) {
    val colors = NmTheme.colors
    var confirmAll by rememberSaveable { mutableStateOf(false) }
    val sameName = groups.orEmpty().filter { it.same == SameThing.NAME }
    Column(Modifier.fillMaxSize()) {
        TopBar(nav.back, title = "Merge duplicates") {
            if (sameName.size > 1) PillButton("Merge all", { confirmAll = true }, Modifier.padding(end = Spacing.m), accent = true)
        }
        if (merged > 0) {
            SettingsCard {
                Row(Modifier.fillMaxWidth().padding(start = Spacing.l, end = Spacing.s, top = Spacing.xs, bottom = Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (merged == 1) "Merged" else "$merged people merged", style = NmTheme.type.body, color = colors.textPrimary, modifier = Modifier.weight(1f))
                    PillButton("Undo", onUndo)
                }
            }
        }
        when {
            groups == null -> LoadingState("Comparing contacts")
            groups.isEmpty() -> EmptyState("No duplicates", "Everyone is saved only once.")
            else -> LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(top = Spacing.s, bottom = DockClearance),
                verticalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                item(key = "about") {
                    Text(
                        "Merged people show as one contact with all their numbers. Nothing is deleted.",
                        style = NmTheme.type.bodySmall, color = colors.textSecondary, modifier = Modifier.padding(horizontal = Spacing.gutter),
                    )
                }
                items(groups, key = { it.key }) { group -> GroupCard(group, nav, { onMerge(listOf(group)) }, { onKeep(group) }) }
            }
        }
    }
    if (confirmAll) {
        ConfirmDialog(
            "Merge ${sameName.size} people?", "Only those with exactly the same name. You can undo it right after.", "Merge",
            { confirmAll = false; onMerge(sameName) }, { confirmAll = false },
        )
    }
}

@Composable
private fun GroupCard(group: DuplicateGroup, nav: Nav, onMerge: () -> Unit, onKeep: () -> Unit) {
    val colors = NmTheme.colors
    SettingsCard {
        Kicker(group.same.label, Modifier.padding(start = Spacing.l, top = Spacing.m, bottom = Spacing.xs), color = colors.gold)
        group.people.forEach { card ->
            Row(
                Modifier.fillMaxWidth().clickable { nav.openContact(card.contact.id) }.padding(horizontal = Spacing.l, vertical = Spacing.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ContactAvatar(card.contact.name, card.contact.photoThumbUri, 40.dp)
                Spacer(Modifier.width(Spacing.l))
                Column(Modifier.weight(1f)) {
                    Text(card.contact.name, style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        (card.phones + card.emails).distinct().joinToString(" · ").ifEmpty { "No number or email" },
                        style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.height(Spacing.xs))
        Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.l, vertical = Spacing.s), horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            PillButton("Different people", onKeep, Modifier.weight(1f))
            PillButton("Merge", onMerge, Modifier.weight(1f), filled = true)
        }
    }
}

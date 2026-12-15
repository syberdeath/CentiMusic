package com.centi.contacts.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centi.contacts.data.matches
import com.centi.contacts.ui.components.Kicker
import com.centi.contacts.ui.components.PillButton
import com.centi.contacts.ui.components.TopBar
import com.centi.contacts.ui.theme.DialIcons
import com.centi.contacts.ui.theme.NmTheme
import com.centi.contacts.ui.theme.Spacing

/**
 * "Save this number" — what CentiDial opens for an unknown caller. Make a new contact,
 * or pick someone to add the number (or email) to.
 */
@Composable
fun SaveScreen(page: Page.SaveTo, state: ContactsUiState, nav: Nav) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    val people = remember(query, state.contacts) {
        if (query.isBlank()) state.contacts else state.contacts.filter { it.matches(query) }
    }
    val what = page.number ?: page.email ?: ""

    Column(Modifier.fillMaxSize()) {
        TopBar(nav.back)
        Column(Modifier.padding(horizontal = Spacing.gutter)) {
            Kicker(if (page.number != null) "Save number" else "Save email", color = colors.gold)
            Spacer(Modifier.height(Spacing.xs))
            Text(
                what,
                style = if (page.number != null) NmTheme.type.number else NmTheme.type.sectionTitle,
                color = colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!page.name.isNullOrBlank()) {
                Text(page.name, style = NmTheme.type.body, color = colors.textSecondary)
            }
            Spacer(Modifier.height(Spacing.l))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                PillButton("New contact", {
                    ContactActions.add(context, page.number, page.email, page.name)
                    nav.back()
                }, icon = DialIcons.PersonAdd, accent = true)
            }
            Spacer(Modifier.height(Spacing.xl))
            Kicker("Or add to someone")
            Spacer(Modifier.height(Spacing.s))
            SearchField(query, { query = it }, placeholder = "Find a contact", autoFocus = false)
        }
        LazyColumn(
            Modifier.fillMaxWidth().weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(top = Spacing.s, bottom = Spacing.xxxl),
        ) {
            items(people, key = { it.id }) { person ->
                ContactRow(
                    person,
                    onClick = {
                        ContactActions.edit(context, person, page.number, page.email)
                        nav.back()
                    },
                    trailing = { Icon(DialIcons.Plus, "Add to ${person.name}", tint = colors.textSecondary, modifier = Modifier.size(20.dp)) },
                )
            }
        }
    }
}

package com.centi.contacts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centi.contacts.data.Contact
import com.centi.contacts.ui.components.Avatar
import com.centi.contacts.ui.components.Label
import com.centi.contacts.ui.components.Notice
import com.centi.contacts.ui.components.RoundButton
import com.centi.contacts.ui.theme.C
import com.centi.contacts.ui.theme.CIcons

/** Favourites as a wall of square widgets, two across. */
@Composable
fun StarredPage(state: ContactsUiState, onOpen: (Contact) -> Unit, gate: @Composable () -> Unit) {
    if (!state.granted || state.loading || state.error != null) {
        gate()
        return
    }
    val context = LocalContext.current
    val starred = state.favourites
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = C.gutter, end = C.gutter, bottom = 32.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        if (starred.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                Notice("*", "Nothing starred", "Open someone and tap the star. They'll live here, one tap from a call.")
            }
        } else {
            item(key = "count", span = { GridItemSpan(maxLineSpan) }) {
                Label("${starred.size.toString().padStart(2, '0')} starred", Modifier.padding(start = 6.dp, bottom = 2.dp))
            }
            items(starred, key = { it.id }) { person ->
                StarTile(person, onClick = { onOpen(person) }, onCall = person.phone?.let { n -> { ContactActions.call(context, n) } })
            }
        }
    }
}

@Composable
private fun StarTile(contact: Contact, onClick: () -> Unit, onCall: (() -> Unit)?) {
    val colors = C.colors
    val first = contact.name.substringBefore(' ')
    val rest = contact.name.substringAfter(' ', "")
    Column(
        Modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(C.cardRadius))
            .background(colors.card)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
            Avatar(contact.initials, contact.photoThumbUri, 48.dp)
            Spacer(Modifier.weight(1f))
            if (onCall != null) {
                RoundButton(CIcons.CallFilled, "Call ${contact.name}", onCall, size = 44.dp, background = colors.red, tint = colors.onRed)
            }
        }
        Column {
            Text(first, style = C.type.dot, color = colors.text, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Box(Modifier.height(14.dp)) {
                if (rest.isNotEmpty()) Label(rest, color = colors.textFaint)
            }
        }
    }
}

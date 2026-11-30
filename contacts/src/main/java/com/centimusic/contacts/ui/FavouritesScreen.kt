package com.centimusic.contacts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centimusic.contacts.data.Contact

@Composable
fun FavouritesScreen(state: ContactsUiState, onOpen: (Contact) -> Unit) {
    val context = LocalContext.current
    val favourites = state.favourites
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = DockPadding + Spacing.l),
        verticalArrangement = Arrangement.spacedBy(Spacing.l),
    ) {
        item(key = "title", span = { GridItemSpan(maxLineSpan) }) {
            ScreenTitle("Favourites")
        }
        if (favourites.isEmpty()) {
            item(key = "empty", span = { GridItemSpan(maxLineSpan) }) {
                EmptyState(
                    title = "No favourites yet",
                    message = "Open someone and tap the star to keep them one tap away.",
                    icon = ContactIcons.Star,
                )
            }
        } else {
            item(key = "count", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    "${favourites.size} STARRED",
                    style = NmTheme.type.dotCaption,
                    color = NmTheme.colors.textTertiary,
                    modifier = Modifier.padding(horizontal = Spacing.gutter),
                )
            }
            items(favourites, key = { it.id }) { person ->
                FavouriteTile(
                    person,
                    onClick = { onOpen(person) },
                    onCall = person.phone?.let { number -> { ContactActions.call(context, number) } },
                )
            }
        }
    }
}

/** Big avatar with a small red call disc tucked into its corner. */
@Composable
private fun FavouriteTile(contact: Contact, onClick: () -> Unit, onCall: (() -> Unit)?) {
    val colors = NmTheme.colors
    val haptics = rememberHaptics()
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.s),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box {
            ContactAvatar(contact, 88.dp)
            if (onCall != null) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 2.dp, y = 2.dp)
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.background)
                        .padding(3.dp)
                        .clip(CircleShape)
                        .background(colors.accent)
                        .clickable(role = Role.Button) {
                            haptics.tick()
                            onCall()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(ContactIcons.CallFilled, "Call ${contact.name}", tint = colors.onAccent, modifier = Modifier.size(14.dp))
                }
            }
        }
        Spacer(Modifier.height(Spacing.s))
        Text(
            contact.name,
            style = NmTheme.type.bodySmall,
            color = colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Spacing.xs),
        )
    }
}

package com.centimusic.contacts.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.centimusic.contacts.data.Contact
import com.centimusic.contacts.data.matches

@Composable
fun SearchScreen(state: ContactsUiState, onOpen: (Contact) -> Unit) {
    val context = LocalContext.current
    val colors = NmTheme.colors
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(query, state.contacts) {
        if (query.isBlank()) emptyList() else state.contacts.filter { it.matches(query) }
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = DockPadding + Spacing.l)) {
        item(key = "title") { ScreenTitle("Search") }
        item(key = "field") {
            Row(
                Modifier
                    .padding(horizontal = Spacing.gutter, vertical = Spacing.s)
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(colors.surface)
                    .padding(horizontal = Spacing.l),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(NmIcons.Search, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(Spacing.m))
                Box(Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text("Name, number or initials", style = NmTheme.type.title, color = colors.textTertiary)
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = NmTheme.type.title.copy(color = colors.textPrimary),
                        cursorBrush = SolidColor(colors.accent),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focus),
                    )
                }
                if (query.isNotEmpty()) {
                    NmIconButton(NmIcons.Close, "Clear", { query = "" }, tint = colors.textSecondary, iconSize = 18.dp)
                }
            }
            Spacer(Modifier.height(Spacing.s))
        }
        when {
            !state.granted -> item(key = "nope") {
                EmptyState("Nothing to search", "Allow access to contacts from the Contacts tab first.", icon = NmIcons.Search)
            }
            query.isBlank() -> item(key = "hint") {
                EmptyState("Find anyone", "Search by name, by part of a number, or by initials.", icon = NmIcons.Search)
            }
            results.isEmpty() -> item(key = "none") {
                EmptyState("No match", "Nobody called “${query.trim()}”.", icon = NmIcons.Search)
            }
            else -> {
                item(key = "count") {
                    Text(
                        "${results.size} ${if (results.size == 1) "RESULT" else "RESULTS"}",
                        style = NmTheme.type.dotCaption,
                        color = colors.textTertiary,
                        modifier = Modifier.padding(horizontal = Spacing.gutter, vertical = Spacing.s),
                    )
                }
                items(results, key = { it.id }) { person ->
                    ContactRow(
                        person,
                        onClick = { onOpen(person) },
                        onCall = person.phone?.let { number -> { ContactActions.call(context, number) } },
                    )
                }
            }
        }
    }
}

package com.centimusic.player.ui.search

import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.data.media.pluralSongs
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.navigation.LocalChromePadding
import com.centimusic.player.navigation.LocalNavigator
import com.centimusic.player.navigation.LocalSongMenu
import com.centimusic.player.ui.appViewModel
import com.centimusic.player.ui.components.AlbumCard
import com.centimusic.player.ui.components.EmptyState
import com.centimusic.player.ui.components.NavigationRow
import com.centimusic.player.ui.components.NmIconButton
import com.centimusic.player.ui.components.ScreenTitle
import com.centimusic.player.ui.components.SectionHeader
import com.centimusic.player.ui.components.SongRow
import com.centimusic.player.ui.components.bottomContentPadding
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.themes.reggaeGlowBorder
import com.centimusic.player.ui.themes.emoGlowBorder
import androidx.compose.ui.draw.shadow
import com.centimusic.player.ui.theme.Spacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen() {
    val vm = appViewModel { SearchViewModel(it) }
    val query by vm.query.collectAsStateWithLifecycle()
    val state by vm.state.collectAsStateWithLifecycle()
    val container = LocalAppContainer.current
    val navigator = LocalNavigator.current
    val menu = LocalSongMenu.current
    val focus = LocalFocusManager.current
    val colors = NmTheme.colors
    val results = state.results

    val chrome = LocalChromePadding.current
    Box(Modifier.fillMaxSize()) {
    LazyColumn(Modifier.fillMaxSize().imePadding(), contentPadding = bottomContentPadding(chrome + 56.dp)) {
        item(key = "title") { ScreenTitle("Search") }
        if (query.isBlank()) {
            if (state.topArtists.isNotEmpty()) {
                item(key = "artists") {
                    SectionHeader("Your artists")
                    Spacer(Modifier.height(Spacing.m))
                    FlowRow(
                        Modifier.padding(horizontal = Spacing.gutter),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s),
                    ) {
                        state.topArtists.forEach { name ->
                            Chip(name) { vm.setQuery(name); vm.commit(name) }
                        }
                    }
                    Spacer(Modifier.height(Spacing.xxl))
                }
            }
            if (state.recentSearches.isNotEmpty()) {
                item(key = "recentHeader") {
                    SectionHeader("Recent Searches", action = "Clear", onAction = { vm.clearRecent() })
                    Spacer(Modifier.height(Spacing.xs))
                }
                items(state.recentSearches, key = { "recent:$it" }) { recent ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable { vm.setQuery(recent) }
                            .padding(start = Spacing.gutter, end = Spacing.xs),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(NmIcons.Clock, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(Spacing.l))
                        Text(recent, style = NmTheme.type.body, color = colors.textPrimary, modifier = Modifier.weight(1f))
                        NmIconButton(NmIcons.Close, "Remove $recent", { vm.deleteRecent(recent) }, tint = colors.textTertiary, iconSize = 16.dp)
                    }
                }
            }
            if (state.topArtists.isEmpty() && state.recentSearches.isEmpty()) {
                item(key = "hint") {
                    EmptyState(
                        "Search your library",
                        if (state.librarySize > 0) "Find songs, artists, albums and playlists among ${state.librarySize.pluralSongs()}." else "Your library is empty.",
                        icon = NmIcons.Search,
                    )
                }
            }
        } else if (results.query.isNotEmpty() && results.isEmpty) {
            item(key = "none") {
                EmptyState("No results", "Nothing matches \"${results.query}\". Check the spelling or try fewer words.", icon = NmIcons.Search)
            }
        } else {
            if (results.artists.isNotEmpty()) {
                item(key = "artistsHeader") { SectionHeader("Artists") }
                items(results.artists.take(5), key = { "artist:${it.name}" }) { artist ->
                    NavigationRow(
                        NmIcons.Person,
                        artist.name,
                        { vm.commit(); navigator.artist(artist.name) },
                        subtitle = artist.songs.size.pluralSongs(),
                        iconSize = 44.dp,
                    )
                }
                item(key = "artistsGap") { Spacer(Modifier.height(Spacing.l)) }
            }
            if (results.albums.isNotEmpty()) {
                item(key = "albums") {
                    SectionHeader("Albums")
                    Spacer(Modifier.height(Spacing.s))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = Spacing.gutter),
                        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
                    ) {
                        items(results.albums, key = { it.key }) { album ->
                            AlbumCard(album, { vm.commit(); navigator.album(album.key) }, Modifier.width(120.dp))
                        }
                    }
                    Spacer(Modifier.height(Spacing.l))
                }
            }
            if (results.playlists.isNotEmpty()) {
                item(key = "playlistsHeader") { SectionHeader("Playlists") }
                items(results.playlists, key = { "playlist:${it.id}" }) { playlist ->
                    NavigationRow(
                        NmIcons.Note,
                        playlist.name,
                        { vm.commit(); navigator.playlist(playlist.id) },
                        subtitle = playlist.songs.size.pluralSongs(),
                        iconSize = 44.dp,
                    )
                }
                item(key = "playlistsGap") { Spacer(Modifier.height(Spacing.l)) }
            }
            if (results.songs.isNotEmpty()) {
                item(key = "songsHeader") { SectionHeader("Songs") }
                itemsIndexed(results.songs, key = { _, song -> "song:${song.id}" }) { index, song ->
                    SongRow(
                        song = song,
                        onClick = {
                            vm.commit()
                            container.player.play(results.songs, index)
                        },
                        onMore = { menu.open(song) },
                    )
                }
            }
        }
    }
    // Under the thumb: above the bottom bar, or above the keyboard while typing.
    SearchField(
        value = query,
        onValueChange = vm::setQuery,
        onSearch = {
            vm.commit()
            focus.clearFocus()
        },
        modifier = Modifier.align(Alignment.BottomCenter)
            .padding(start = Spacing.gutter, end = Spacing.gutter, bottom = com.centi.kit.components.reachBottom(chrome + Spacing.s))
            .widthIn(max = 520.dp)
            .clip(RoundedCornerShape(50)).background(colors.background),
    )
    }
}

@Composable
fun SearchField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search songs, artists, albums…",
    onSearch: () -> Unit = {},
) {
    val colors = NmTheme.colors
    // Reggae: a dark pill with a red-yellow-green neon edge.
    val reggae = NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE
    // Emo (Dark): dark pill with a red glow. Zen (Light): white pill on a soft shadow.
    val emo = NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK
    val zen = NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT
    val fieldShape = RoundedCornerShape(50)
    val ink = colors.textPrimary
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .then(
                when {
                    reggae -> Modifier.reggaeGlowBorder(fieldShape, 1.2.dp, if (value.isNotEmpty()) 1f else 0.55f)
                    emo -> Modifier.emoGlowBorder(fieldShape, 1.dp, if (value.isNotEmpty()) 0.9f else 0.35f)
                    zen -> Modifier.shadow(6.dp, fieldShape, clip = false, ambientColor = androidx.compose.ui.graphics.Color(0x14000000), spotColor = androidx.compose.ui.graphics.Color(0x22000000))
                    else -> Modifier
                },
            )
            .clip(fieldShape)
            .background(if (reggae) com.centimusic.player.ui.themes.Rg.Card else if (emo) com.centimusic.player.ui.themes.Em.Card else colors.surface)
            .border(1.dp, if (reggae || emo) androidx.compose.ui.graphics.Color.Transparent else if (value.isNotEmpty()) colors.accent.copy(alpha = 0.6f) else colors.divider, fieldShape)
            .padding(start = Spacing.l, end = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NmIcons.Search, contentDescription = null, tint = colors.accent, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(Spacing.m))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, style = NmTheme.type.body, color = if (reggae) ink.copy(alpha = 0.5f) else colors.textTertiary)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = NmTheme.type.body.copy(color = ink),
                cursorBrush = SolidColor(if (reggae) ink else colors.accent),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearch() }),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            NmIconButton(NmIcons.Close, "Clear search", { onValueChange("") }, tint = if (reggae) ink else colors.textSecondary, iconSize = 18.dp)
        }
    }
}

@Composable
private fun Chip(label: String, onClick: () -> Unit) {
    Text(
        label,
        style = NmTheme.type.bodySmall,
        color = NmTheme.colors.textPrimary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(NmTheme.colors.surface)
            .border(1.dp, NmTheme.colors.divider, RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    )
}

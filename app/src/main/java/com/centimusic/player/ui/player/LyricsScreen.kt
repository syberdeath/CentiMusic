package com.centimusic.player.ui.player

import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.draw.drawWithContent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centimusic.player.data.lyrics.Lyrics
import com.centimusic.player.data.lyrics.LyricsSource
import com.centimusic.player.data.media.formatDuration
import com.centimusic.player.navigation.LocalAppContainer
import com.centimusic.player.navigation.LocalMessenger
import com.centimusic.player.ui.components.Artwork
import com.centimusic.player.ui.components.DotLoader
import com.centimusic.player.ui.components.EmptyState
import com.centimusic.player.ui.components.NmIconButton
import com.centimusic.player.ui.theme.LocalThemeUi
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import com.centimusic.player.ui.theme.isWideScreen
import com.centimusic.player.ui.theme.screenInsets
import com.centimusic.player.ui.themes.LineSeekBar
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Opens the lyrics; every theme's Now Playing has one in its top bar. */
@Composable
fun LyricsButton(model: NowPlayingModel, tint: Color) {
    NmIconButton(NmIcons.Lyrics, "Lyrics", model.actions.lyrics, tint = tint, iconSize = 22.dp)
}

sealed interface LyricsState {
    data object Loading : LyricsState
    data object None : LyricsState
    data class Ready(val lyrics: Lyrics) : LyricsState
}

/** The lyrics of the playing song over Now Playing, wired to the files on this phone. */
@Composable
fun LyricsScreen(model: NowPlayingModel, onClose: () -> Unit) {
    val container = LocalAppContainer.current
    val message = LocalMessenger.current
    val scope = rememberCoroutineScope()
    val changes by container.lyrics.changes.collectAsStateWithLifecycle()
    val song = model.song
    val state by produceState<LyricsState>(LyricsState.Loading, song.id, changes) {
        value = LyricsState.Loading
        value = container.lyrics.load(song)?.let { LyricsState.Ready(it) } ?: LyricsState.None
    }
    // The song may move on while the picker is open; the file belongs to the one it was opened for.
    var target by remember { mutableStateOf(song) }
    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) scope.launch {
            message(if (container.lyrics.choose(target, uri)) "Lyrics added to ${target.title}" else "There are no lyrics in that file")
        }
    }
    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) scope.launch { container.lyrics.setFolder(uri) }
    }
    BackHandler(onBack = onClose)
    LyricsView(
        model = model,
        state = state,
        onClose = onClose,
        // .lrc has no agreed file type, so every file is shown.
        onChooseFile = { target = song; runCatching { filePicker.launch(arrayOf("*/*")) }.onFailure { message("No file picker found") } },
        onChooseFolder = { runCatching { folderPicker.launch(null) }.onFailure { message("No file picker found") } },
        onForget = { scope.launch { container.lyrics.forgetChosen(song) } },
    )
}

/** Lyrics in the theme's own colours and type: beside the controls on a wide screen, above them otherwise. */
@Composable
fun LyricsView(
    model: NowPlayingModel,
    state: LyricsState,
    onClose: () -> Unit,
    onChooseFile: () -> Unit,
    onChooseFolder: () -> Unit,
    onForget: () -> Unit,
) {
    val colors = NmTheme.colors
    val view = LocalView.current
    // Reading along without touching the phone: keep the screen on while these are open.
    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }
    Box(
        Modifier.fillMaxSize().background(colors.background)
            // Touches stop here instead of reaching the player underneath.
            .pointerInput(Unit) {},
    ) {
        // The theme's scenery, faint enough to read over.
        LocalThemeUi.current.Backdrop()
        Box(Modifier.fillMaxSize().background(colors.background.copy(alpha = 0.72f)))
        val menu: @Composable () -> Unit = { LyricsMenu(state, onChooseFile, onChooseFolder, onForget) }
        if (isWideScreen) {
            Row(Modifier.fillMaxSize().screenInsets()) {
                Column(
                    Modifier.weight(0.4f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = Spacing.xs, end = Spacing.s, bottom = Spacing.s),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        NmIconButton(NmIcons.ChevronDown, "Close lyrics", onClose)
                        Text("Lyrics", style = NmTheme.type.sectionTitle, color = colors.textPrimary, maxLines = 1, modifier = Modifier.weight(1f))
                        menu()
                    }
                    Column(Modifier.widthIn(max = 420.dp).padding(horizontal = Spacing.m)) {
                        SongLine(model, artSize = 56)
                        Spacer(Modifier.height(Spacing.m))
                        LyricsControls(model)
                    }
                }
                LyricsBody(model, state, onChooseFile, onChooseFolder, Modifier.weight(0.6f).fillMaxHeight())
            }
        } else {
            Column(Modifier.fillMaxSize().screenInsets()) {
                Row(Modifier.fillMaxWidth().padding(Spacing.xs), verticalAlignment = Alignment.CenterVertically) {
                    NmIconButton(NmIcons.ChevronDown, "Close lyrics", onClose)
                    SongLine(model, artSize = 44, Modifier.weight(1f))
                    menu()
                }
                LyricsBody(model, state, onChooseFile, onChooseFolder, Modifier.weight(1f).fillMaxWidth())
                Column(Modifier.padding(horizontal = Spacing.gutter).padding(bottom = Spacing.m)) { LyricsControls(model) }
            }
        }
    }
}

@Composable
private fun SongLine(model: NowPlayingModel, artSize: Int, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Artwork(model.song, Modifier.size(artSize.dp), corner = LocalThemeUi.current.thumbCorner(artSize.dp), sizeHint = 64.dp)
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(model.song.title, style = NmTheme.type.title, color = colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(model.song.artist, style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun LyricsControls(model: NowPlayingModel) {
    val colors = NmTheme.colors
    LineSeekBar(model, track = colors.divider, played = colors.accent, thumb = colors.accent, thickness = 3.dp, thumbRadius = 6.dp)
    Row(Modifier.fillMaxWidth()) {
        Text(model.shownPositionMs.formatDuration(), style = NmTheme.type.label, color = if (model.scrubbing) colors.accent else colors.textSecondary)
        Spacer(Modifier.weight(1f))
        Text(model.playback.durationMs.formatDuration(), style = NmTheme.type.label, color = colors.textSecondary)
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
        NmIconButton(NmIcons.Previous, "Previous track", model.actions.previous, iconSize = 26.dp)
        Spacer(Modifier.width(Spacing.l))
        Box(
            Modifier.size(56.dp).clip(CircleShape).background(colors.accent).clickable(role = Role.Button, onClick = model.actions.togglePlay),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (model.playback.isPlaying) NmIcons.Pause else NmIcons.Play,
                if (model.playback.isPlaying) "Pause" else "Play",
                tint = colors.onAccent,
                modifier = Modifier.size(24.dp),
            )
        }
        Spacer(Modifier.width(Spacing.l))
        NmIconButton(NmIcons.Next, "Next track", model.actions.next, iconSize = 26.dp, enabled = model.playback.hasNext)
    }
}

@Composable
private fun LyricsMenu(state: LyricsState, onChooseFile: () -> Unit, onChooseFolder: () -> Unit, onForget: () -> Unit) {
    val colors = NmTheme.colors
    var open by remember { mutableStateOf(false) }
    Box {
        NmIconButton(NmIcons.MoreVertical, "Lyrics options", { open = true })
        DropdownMenu(expanded = open, onDismissRequest = { open = false }, containerColor = colors.surface) {
            DropdownMenuItem(
                text = { Text("Choose a lyrics file", color = colors.textPrimary) },
                leadingIcon = { Icon(NmIcons.Note, null, tint = colors.textPrimary) },
                onClick = { open = false; onChooseFile() },
            )
            DropdownMenuItem(
                text = { Text("Choose a lyrics folder", color = colors.textPrimary) },
                leadingIcon = { Icon(NmIcons.Folder, null, tint = colors.textPrimary) },
                onClick = { open = false; onChooseFolder() },
            )
            if (state is LyricsState.Ready && state.lyrics.source == LyricsSource.CHOSEN) {
                DropdownMenuItem(
                    text = { Text("Remove the chosen file", color = colors.textPrimary) },
                    leadingIcon = { Icon(NmIcons.Trash, null, tint = colors.textPrimary) },
                    onClick = { open = false; onForget() },
                )
            }
        }
    }
}

@Composable
private fun LyricsBody(model: NowPlayingModel, state: LyricsState, onChooseFile: () -> Unit, onChooseFolder: () -> Unit, modifier: Modifier) {
    when (state) {
        LyricsState.Loading -> Box(modifier, contentAlignment = Alignment.Center) { DotLoader() }
        LyricsState.None -> Box(modifier, contentAlignment = Alignment.Center) {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                EmptyState(
                    title = "No lyrics found",
                    message = "CentiMusic is offline, so it shows lyrics saved in the song itself or in .lrc files on your phone.",
                    icon = NmIcons.Lyrics,
                    actionLabel = "Choose a file",
                    onAction = onChooseFile,
                    secondaryLabel = "Choose a folder",
                    onSecondary = onChooseFolder,
                )
            }
        }
        is LyricsState.Ready -> LyricsLines(model, state.lyrics, modifier)
    }
}

/** The words. With times, the line being sung is lit and kept in the upper middle; tap a line to go to it. */
@Composable
private fun LyricsLines(model: NowPlayingModel, lyrics: Lyrics, modifier: Modifier) {
    val colors = NmTheme.colors
    val current = lyrics.lineAt(model.shownPositionMs)
    val list = rememberLazyListState()
    val dragged by list.interactionSource.collectIsDraggedAsState()
    // After a drag, leave the reader alone for a few seconds before following the song again.
    var held by remember { mutableStateOf(false) }
    LaunchedEffect(dragged) {
        if (dragged) held = true else if (held) {
            delay(3_500)
            held = false
        }
    }
    LaunchedEffect(lyrics) { if (!lyrics.synced) list.scrollToItem(0) }
    LaunchedEffect(current, held, lyrics) {
        if (!lyrics.synced || held) return@LaunchedEffect
        val target = current.coerceAtLeast(0)
        // A seek far away jumps close first, so the scroll never races through the whole song.
        if (kotlin.math.abs(list.firstVisibleItemIndex - target) > 12) list.scrollToItem((target - 2).coerceAtLeast(0))
        if (model.motion.enabled) list.animateScrollToItem(target) else list.scrollToItem(target)
    }
    val style = NmTheme.type.trackTitle.let { it.copy(fontSize = it.fontSize * 0.92f, lineHeight = it.fontSize * 1.3f) }
    BoxWithConstraints(modifier) {
        val above = if (lyrics.synced) maxHeight * 0.32f else Spacing.l
        LazyColumn(
            Modifier.fillMaxSize().fadeEnds(),
            state = list,
            contentPadding = PaddingValues(start = Spacing.gutter, end = Spacing.gutter, top = above, bottom = if (lyrics.synced) maxHeight * 0.6f else Spacing.xxl),
        ) {
            itemsIndexed(lyrics.lines) { i, line ->
                if (!lyrics.synced) {
                    Text(line.text, style = NmTheme.type.title.copy(lineHeight = 28.sp), color = colors.textPrimary, modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp))
                } else {
                    val lit = i == current
                    val color by animateColorAsState(if (lit) colors.textPrimary else colors.textSecondary.copy(alpha = 0.75f), label = "lyricColor")
                    val grow by animateFloatAsState(if (lit) 1f else 0.94f, label = "lyricSize")
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClickLabel = "Play from this line") { model.actions.seek(line.timeMs) }
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // A small bar in the theme's accent marks the line, so it doesn't rest on colour alone.
                        Box(Modifier.width(4.dp).height(22.dp).clip(CircleShape).background(if (lit) colors.accent else Color.Transparent))
                        Spacer(Modifier.width(Spacing.m))
                        Text(
                            line.text.ifEmpty { "· · ·" },
                            style = style,
                            color = color,
                            modifier = Modifier.weight(1f).graphicsLayer {
                                scaleX = grow
                                scaleY = grow
                                transformOrigin = TransformOrigin(0f, 0.5f)
                            },
                        )
                    }
                }
            }
            item {
                Column(Modifier.padding(top = Spacing.xl)) {
                    lyrics.source?.let { Text(it.label, style = NmTheme.type.bodySmall, color = colors.textSecondary) }
                    if (!lyrics.synced) Text("These lyrics have no times, so they don't follow the song.", style = NmTheme.type.bodySmall, color = colors.textSecondary)
                }
            }
        }
    }
}

/** Lines soften into the page at the top and bottom instead of being cut. */
private fun Modifier.fadeEnds(): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val edge = (28.dp.toPx() / size.height.coerceAtLeast(1f)).coerceAtMost(0.25f)
        drawRect(
            Brush.verticalGradient(0f to Color.Transparent, edge to Color.Black, 1f - edge to Color.Black, 1f to Color.Transparent),
            blendMode = BlendMode.DstIn,
        )
    }

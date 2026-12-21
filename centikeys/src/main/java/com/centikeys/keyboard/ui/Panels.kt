package com.centikeys.keyboard.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centikeys.keyboard.KeyAction
import com.centikeys.keyboard.EditCommand
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.centikeys.keyboard.KeyKind
import com.centikeys.keyboard.KeySpec
import com.centikeys.keyboard.KeyboardLayer
import com.centikeys.keyboard.KeyboardOption
import com.centikeys.keyboard.KeyboardPalette
import com.centikeys.keyboard.KeyboardThemeId
import com.centikeys.keyboard.ShiftState
import com.centikeys.keyboard.ToolbarAction
import com.centikeys.ui.theme.DotFamily
import com.centikeys.ui.theme.NmIcons
import com.centikeys.ui.theme.SansFamily

private val abcKey = KeySpec("ABC", KeyAction.Layer(KeyboardLayer.LETTERS), 1.5f, KeyKind.FUNCTION)
private val deleteKey = KeySpec("⌫", KeyAction.Backspace, 1.5f, KeyKind.FUNCTION)

/** ABC on the left, backspace on the right, and optional panel actions between them. */
@Composable
internal fun PanelBottomRow(
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    haptics: Boolean,
    onKey: (KeyAction) -> Unit,
    middle: @Composable RowScope.() -> Unit = { Spacer(Modifier.weight(7f)) },
) {
    Row(
        Modifier
            .fillMaxWidth()
            .height(metrics.keyHeight),
        horizontalArrangement = Arrangement.spacedBy(metrics.keyGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        KeyBox(abcKey, ShiftState.OFF, EnterKind.RETURN, colors, metrics, haptics, onKey, Modifier.weight(1.5f).fillMaxHeight())
        middle()
        KeyBox(deleteKey, ShiftState.OFF, EnterKind.RETURN, colors, metrics, haptics, onKey, Modifier.weight(1.5f).fillMaxHeight())
    }
}

@Composable
private fun PanelTitle(text: String, colors: KeyboardColors) {
    Text(
        text.uppercase(),
        style = TextStyle(fontFamily = DotFamily, fontSize = 12.sp, letterSpacing = 0.08.sp),
        color = colors.text.copy(alpha = 0.6f),
        modifier = Modifier.padding(start = 6.dp, bottom = 6.dp),
    )
}

/** Recently copied text, newest first; tap to paste. Kept in memory only, never saved. */
@Composable
internal fun ClipboardPanel(
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    clips: List<String>,
    haptics: Boolean,
    onKey: (KeyAction) -> Unit,
    onToolbar: (ToolbarAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        PanelTitle("Clipboard", colors)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (clips.isEmpty()) {
                Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    DotIcon(NmIcons.Clipboard, colors.text.copy(alpha = 0.5f), Modifier.size(32.dp))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Text you copy shows up here",
                        style = TextStyle(fontFamily = SansFamily, fontSize = 14.sp, textAlign = TextAlign.Center),
                        color = colors.text.copy(alpha = 0.6f),
                    )
                }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                contentPadding = PaddingValues(bottom = 6.dp),
            ) {
                items(clips) { text ->
                    val shape = RoundedCornerShape(metrics.corner)
                    PressableBox(
                        onClick = { onToolbar(ToolbarAction.Paste(text)) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(colors.key, shape)
                            .border(1.dp, colors.border.copy(alpha = 0.75f), shape),
                        label = "Paste $text",
                    ) {
                        Text(
                            text,
                            style = TextStyle(fontFamily = SansFamily, fontSize = 15.sp),
                            color = colors.text,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(metrics.rowGap))
        PanelBottomRow(colors, metrics, haptics, onKey) {
            PressableBox(
                onClick = { onToolbar(ToolbarAction.ClearClipboard) },
                modifier = Modifier.weight(7f).fillMaxHeight(),
                label = "Clear clipboard",
            ) {
                if (clips.isNotEmpty()) {
                    Text("CLEAR", style = TextStyle(fontFamily = DotFamily, fontSize = 14.sp), color = colors.text.copy(alpha = 0.75f))
                }
            }
        }
    }
}

/** Theme swatches; tapping one applies it straight away. */
@Composable
internal fun ThemesPanel(
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    current: KeyboardThemeId,
    custom: KeyboardPalette,
    haptics: Boolean,
    onKey: (KeyAction) -> Unit,
    onToolbar: (ToolbarAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        PanelTitle("Themes", colors)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 104.dp),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(KeyboardThemeId.entries) { id ->
                val selected = id == current
                val shape = RoundedCornerShape(14.dp)
                PressableBox(
                    onClick = { onToolbar(ToolbarAction.Theme(id)) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(shape)
                        .border(if (selected) 2.dp else 1.dp, if (selected) colors.accent else colors.border, shape),
                    label = "${id.label} theme",
                ) {
                    Column {
                        MiniKeyboard(id.palette(custom), Modifier.fillMaxWidth().aspectRatio(1.7f), scene = id)
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .background(colors.key)
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                id.label.uppercase(),
                                style = TextStyle(fontFamily = DotFamily, fontSize = 12.sp),
                                color = colors.text,
                                modifier = Modifier.weight(1f),
                            )
                            if (selected) Box(Modifier.size(7.dp).background(colors.accent, CircleShape))
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(metrics.rowGap))
        PanelBottomRow(colors, metrics, haptics, onKey)
    }
}

/** Quick actions and switches: voice, switch keyboard, hide, and typing options. */
@Composable
internal fun MorePanel(
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    haptics: Boolean,
    onKey: (KeyAction) -> Unit,
    onToolbar: (ToolbarAction) -> Unit,
    modifier: Modifier = Modifier,
    options: Map<KeyboardOption, Boolean>,
) {
    data class Tile(val icon: ImageVector, val label: String, val on: Boolean?, val onClick: () -> Unit)
    val tiles = listOf(
        Tile(NmIcons.Edit, "Text editing", null) { onKey(KeyAction.Layer(KeyboardLayer.EDIT)) },
        Tile(NmIcons.Keyboard, "Number pad", null) { onKey(KeyAction.Layer(KeyboardLayer.NUMPAD)) },
        Tile(NmIcons.Back, "One-handed", null) { onToolbar(ToolbarAction.SetMode(com.centikeys.keyboard.KeyboardMode.ONE_HANDED)) },
        Tile(NmIcons.Plus, "Floating", null) { onToolbar(ToolbarAction.SetMode(com.centikeys.keyboard.KeyboardMode.FLOATING)) },
        Tile(NmIcons.Mic, "Voice typing", null) { onToolbar(ToolbarAction.Voice) },
        Tile(NmIcons.Keyboard, "Switch keyboard", null) { onToolbar(ToolbarAction.SwitchKeyboard) },
        Tile(NmIcons.ChevronDown, "Hide keyboard", null) { onToolbar(ToolbarAction.Hide) },
    ) + KeyboardOption.entries.map { option ->
        val icon = when (option) {
            KeyboardOption.NUMBER_ROW -> NmIcons.Keyboard
            KeyboardOption.KEY_POPUP -> NmIcons.Plus
            KeyboardOption.HAPTICS -> NmIcons.Waveform
            KeyboardOption.SUGGESTIONS -> NmIcons.Note
            KeyboardOption.GLYPH -> NmIcons.Pulse
        }
        Tile(icon, option.label, options[option] == true) { onToolbar(ToolbarAction.Toggle(option)) }
    }
    Column(modifier.fillMaxWidth()) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(5),
            modifier = Modifier.weight(1f).fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items(tiles) { tile ->
                val shape = RoundedCornerShape(metrics.corner)
                val lit = tile.on == true
                PressableBox(
                    onClick = tile.onClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(metrics.keyHeight * 1.2f)
                        .clip(shape)
                        .background(colors.key, shape)
                        .border(1.dp, if (lit) colors.accent else colors.border.copy(alpha = 0.75f), shape),
                    label = tile.label + when (tile.on) {
                        true -> ", on"
                        false -> ", off"
                        null -> ""
                    },
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            tile.icon,
                            contentDescription = null,
                            tint = if (lit) colors.accent else colors.text.copy(alpha = if (tile.on == false) 0.55f else 0.95f),
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            tile.label,
                            style = TextStyle(fontFamily = SansFamily, fontSize = 11.sp, textAlign = TextAlign.Center),
                            color = colors.text.copy(alpha = if (tile.on == false) 0.55f else 0.9f),
                            maxLines = 2,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(metrics.rowGap))
        PanelBottomRow(colors, metrics, haptics, onKey)
    }
}

/**
 * Text editing: arrows (hold to repeat), Home/End, Select (arrows then extend the selection),
 * select all, copy, cut, paste, undo, redo and forward delete.
 */
@Composable
internal fun EditPanel(
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    selecting: Boolean,
    haptics: Boolean,
    onKey: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grid = listOf(
        listOf(EditCommand.HOME, EditCommand.UP, EditCommand.END, EditCommand.SELECT_ALL, EditCommand.COPY),
        listOf(EditCommand.LEFT, EditCommand.SELECT, EditCommand.RIGHT, EditCommand.CUT, EditCommand.PASTE),
        listOf(EditCommand.UNDO, EditCommand.DOWN, EditCommand.REDO, EditCommand.FORWARD_DELETE, null),
    )
    Column(modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            grid.forEach { row ->
                Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { command ->
                        if (command == null) {
                            Spacer(Modifier.weight(1f))
                        } else {
                            EditButton(command, command == EditCommand.SELECT && selecting, colors, metrics, haptics, onKey, Modifier.weight(1f).fillMaxHeight())
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(metrics.rowGap))
        PanelBottomRow(colors, metrics, haptics, onKey)
    }
}

@Composable
private fun EditButton(
    command: EditCommand,
    active: Boolean,
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    haptics: Boolean,
    onKey: (KeyAction) -> Unit,
    modifier: Modifier,
) {
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val current by rememberUpdatedState(onKey)
    var pressed by remember { mutableStateOf(false) }
    val shape = RoundedCornerShape(metrics.corner)
    val arrow = command == EditCommand.LEFT || command == EditCommand.RIGHT || command == EditCommand.UP || command == EditCommand.DOWN
    Box(
        modifier
            .clip(shape)
            .background(if (active) colors.accent else if (arrow) colors.functionKey else colors.key, shape)
            .border(1.dp, colors.border.copy(alpha = 0.5f), shape)
            .background(if (pressed) colors.text.copy(alpha = 0.14f) else Color.Transparent, shape)
            .semantics {
                role = Role.Button
                contentDescription = command.label
            }
            .pointerInput(command, haptics) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    pressed = true
                    if (haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                    var job: Job? = null
                    var repeated = false
                    if (command.repeats) {
                        job = scope.launch {
                            delay(400)
                            repeated = true
                            while (true) {
                                current(KeyAction.Edit(command))
                                delay(60)
                            }
                        }
                    }
                    val up = waitForUpOrCancellation()
                    job?.cancel()
                    pressed = false
                    if (up != null && !repeated) current(KeyAction.Edit(command))
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (active) colors.onAccent else colors.text
        when (command) {
            EditCommand.LEFT -> Icon(NmIcons.Back, null, tint = tint, modifier = Modifier.size(22.dp))
            EditCommand.RIGHT -> Icon(NmIcons.ChevronRight, null, tint = tint, modifier = Modifier.size(22.dp))
            EditCommand.DOWN -> Icon(NmIcons.ChevronDown, null, tint = tint, modifier = Modifier.size(22.dp))
            EditCommand.UP -> Icon(NmIcons.ChevronDown, null, tint = tint, modifier = Modifier.size(22.dp).rotate(180f))
            else -> Text(
                command.label,
                style = TextStyle(fontFamily = SansFamily, fontSize = 13.sp, textAlign = TextAlign.Center),
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 4.dp),
            )
        }
    }
}

private val EditCommand.label: String
    get() = when (this) {
        EditCommand.LEFT -> "Left"
        EditCommand.RIGHT -> "Right"
        EditCommand.UP -> "Up"
        EditCommand.DOWN -> "Down"
        EditCommand.HOME -> "Home"
        EditCommand.END -> "End"
        EditCommand.SELECT -> "Select"
        EditCommand.SELECT_ALL -> "Select all"
        EditCommand.COPY -> "Copy"
        EditCommand.CUT -> "Cut"
        EditCommand.PASTE -> "Paste"
        EditCommand.UNDO -> "Undo"
        EditCommand.REDO -> "Redo"
        EditCommand.FORWARD_DELETE -> "Delete"
    }

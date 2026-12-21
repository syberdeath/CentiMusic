package com.centikeys.keyboard.ui

import android.graphics.Paint
import android.view.HapticFeedbackConstants
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centikeys.keyboard.EmojiData
import com.centikeys.keyboard.KeyAction
import com.centikeys.keyboard.KeyKind
import com.centikeys.keyboard.KeySpec
import com.centikeys.keyboard.KeyboardLayer
import com.centikeys.keyboard.ShiftState
import com.centikeys.ui.theme.NmIcons
import com.centikeys.ui.theme.SansFamily

private val abcKey = KeySpec("ABC", KeyAction.Layer(KeyboardLayer.LETTERS), 1.5f, KeyKind.FUNCTION)
private val deleteKey = KeySpec("⌫", KeyAction.Backspace, 1.5f, KeyKind.FUNCTION)

/** Emoji the phone's font can't draw are left out, so older Android never shows empty boxes. */
private val drawableCategories: List<com.centikeys.keyboard.EmojiCategory> by lazy {
    val paint = Paint()
    EmojiData.categories.map { c -> c.copy(emojis = c.emojis.filter { paint.hasGlyph(it) }) }.filter { it.emojis.isNotEmpty() }
}

/** Works out the drawable emoji ahead of time (call off the main thread). */
internal fun warmUpEmoji() {
    drawableCategories
}

/** Emoji grid with category tabs; tab 0 is recently used. */
@Composable
internal fun EmojiPanel(
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    recent: List<String>,
    haptics: Boolean,
    onKey: (KeyAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val categories = remember { drawableCategories }
    var tab by remember { mutableIntStateOf(if (recent.isEmpty()) 1 else 0) }
    val emojis = if (tab == 0) recent.distinct() else categories.getOrNull(tab - 1)?.emojis.orEmpty()
    val grid = rememberLazyGridState()
    LaunchedEffect(tab) { grid.scrollToItem(0) }

    Column(modifier.fillMaxWidth()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (emojis.isEmpty()) {
                Text(
                    "Emoji you use will show up here",
                    style = TextStyle(fontFamily = SansFamily, fontSize = 14.sp, textAlign = TextAlign.Center),
                    color = colors.text.copy(alpha = 0.6f),
                    modifier = Modifier.align(Alignment.Center),
                )
            }
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = metrics.keyHeight * 0.92f),
                state = grid,
                modifier = Modifier.fillMaxSize(),
            ) {
                items(emojis, key = { it }) { emoji ->
                    PressableBox(
                        onClick = {
                            if (haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
                            onKey(KeyAction.Emoji(emoji))
                        },
                        modifier = Modifier.aspectRatio(1f),
                        label = emoji,
                    ) {
                        Text(emoji, fontSize = (metrics.keyHeight.value * 0.56f).sp, lineHeight = (metrics.keyHeight.value * 0.7f).sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(metrics.rowGap))
        Row(
            Modifier
                .fillMaxWidth()
                .height(metrics.keyHeight),
            horizontalArrangement = Arrangement.spacedBy(metrics.keyGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            KeyBox(abcKey, ShiftState.OFF, EnterKind.RETURN, colors, metrics, haptics, onKey, Modifier.weight(1.5f).fillMaxHeight())
            LazyRow(Modifier.weight(7f).fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                val tabs = listOf<String?>(null) + categories.map { it.icon }
                itemsIndexed(tabs) { index, icon ->
                    val selected = index == tab
                    PressableBox(
                        onClick = { tab = index },
                        modifier = Modifier.width(metrics.keyHeight * 0.95f).fillMaxHeight(),
                        label = if (index == 0) "Recent" else categories[index - 1].name,
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(Modifier.size(metrics.keyHeight * 0.55f), contentAlignment = Alignment.Center) {
                                if (icon == null) {
                                    Icon(NmIcons.Clock, null, tint = colors.text.copy(alpha = if (selected) 1f else 0.55f), modifier = Modifier.size(metrics.keyHeight * 0.46f))
                                } else {
                                    Text(
                                        icon,
                                        fontSize = (metrics.keyHeight.value * 0.4f).sp,
                                        color = colors.text.copy(alpha = if (selected) 1f else 0.5f),
                                    )
                                }
                            }
                            Box(
                                Modifier
                                    .padding(top = 3.dp)
                                    .size(4.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) colors.accent else colors.accent.copy(alpha = 0f)),
                            )
                        }
                    }
                }
            }
            KeyBox(deleteKey, ShiftState.OFF, EnterKind.RETURN, colors, metrics, haptics, onKey, Modifier.weight(1.5f).fillMaxHeight())
        }
    }
}

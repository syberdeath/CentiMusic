package com.centikeys.keyboard.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import com.centikeys.keyboard.KeyAction
import com.centikeys.keyboard.ToolbarAction
import com.centikeys.keyboard.gif.GifUi
import com.centikeys.ui.theme.DotFamily
import com.centikeys.ui.theme.NmIcons
import com.centikeys.ui.theme.SansFamily

/** Quick GIF categories; "" is trending. */
private val categories = listOf(
    "" to "Trending", "haha" to "Haha", "love" to "Love", "yes" to "Yes", "no" to "No", "wow" to "Wow",
    "sad" to "Sad", "thank you" to "Thanks", "hello" to "Hello", "party" to "Party", "ok" to "OK",
    "facepalm" to "Facepalm", "sleepy" to "Sleepy", "dance" to "Dance",
)

/** GIFs: search, categories, a grid of animated previews (tap to send), and GIPHY attribution. */
@Composable
internal fun GifPanel(
    colors: KeyboardColors,
    metrics: KeyboardMetrics,
    gif: GifUi,
    imageLoader: ImageLoader?,
    haptics: Boolean,
    onKey: (KeyAction) -> Unit,
    onToolbar: (ToolbarAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val grid = rememberLazyStaggeredGridState()
    LaunchedEffect(gif.query) { grid.scrollToItem(0) }
    Column(modifier.fillMaxWidth()) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp), contentPadding = PaddingValues(bottom = 6.dp)) {
            item {
                Chip("Search", gif.query.isNotBlank() && categories.none { it.first == gif.query }, colors, icon = true) {
                    onToolbar(ToolbarAction.GifSearch)
                }
            }
            items(categories) { (query, label) ->
                Chip(label, gif.query == query, colors) { onToolbar(ToolbarAction.GifQuery(query)) }
            }
        }
        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            when {
                !gif.available -> Message("Add a free GIPHY API key in CentiKeys settings (Typing → GIFs) to search GIFs.", colors)
                gif.error != null && gif.items.isEmpty() -> Message(gif.error, colors)
                gif.loading && gif.items.isEmpty() -> Loading(colors)
                gif.items.isEmpty() -> Message("No GIFs found", colors)
                else -> LazyVerticalStaggeredGrid(
                    columns = StaggeredGridCells.Adaptive(minSize = 104.dp),
                    state = grid,
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalItemSpacing = 4.dp,
                ) {
                    items(gif.items, key = { it.id }) { item ->
                        val shape = RoundedCornerShape(10.dp)
                        PressableBox(
                            onClick = { onToolbar(ToolbarAction.GifPick(item)) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio((item.width.toFloat() / item.height.coerceAtLeast(1)).coerceIn(0.5f, 2.5f))
                                .clip(shape)
                                .background(colors.key, shape),
                            label = item.title,
                        ) {
                            if (imageLoader != null) {
                                AsyncImage(
                                    model = item.previewUrl,
                                    contentDescription = item.title,
                                    imageLoader = imageLoader,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(
            "Powered by GIPHY",
            style = TextStyle(fontFamily = SansFamily, fontSize = 10.sp),
            color = colors.text.copy(alpha = 0.45f),
            modifier = Modifier.align(Alignment.End).padding(top = 3.dp, end = 4.dp),
        )
        Spacer(Modifier.height(metrics.rowGap / 2))
        PanelBottomRow(colors, metrics, haptics, onKey)
    }
}

@Composable
private fun Chip(label: String, selected: Boolean, colors: KeyboardColors, icon: Boolean = false, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    PressableBox(
        onClick = onClick,
        modifier = Modifier
            .height(30.dp)
            .clip(shape)
            .background(if (selected) colors.accent else colors.key, shape)
            .border(1.dp, colors.border.copy(alpha = 0.5f), shape)
            .padding(horizontal = 12.dp),
        label = label,
    ) {
        val tint = if (selected) colors.onAccent else colors.text
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon) {
                Icon(NmIcons.Search, null, tint = tint, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
            }
            Text(label, style = TextStyle(fontFamily = SansFamily, fontSize = 13.sp), color = tint, maxLines = 1)
        }
    }
}

@Composable
private fun Message(text: String, colors: KeyboardColors) {
    Text(
        text,
        style = TextStyle(fontFamily = SansFamily, fontSize = 14.sp, textAlign = TextAlign.Center),
        color = colors.text.copy(alpha = 0.65f),
        modifier = Modifier.padding(horizontal = 24.dp),
    )
}

@Composable
private fun Loading(colors: KeyboardColors) {
    val t by rememberInfiniteTransition(label = "gifLoading").animateFloat(
        0.3f, 1f, infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse), label = "alpha",
    )
    Text(
        "LOADING GIFS",
        style = TextStyle(fontFamily = DotFamily, fontSize = 14.sp),
        color = colors.text,
        modifier = Modifier.graphicsLayer { alpha = t },
    )
}

/** Replaces the toolbar while a GIF search is typed: the query, a blinking cursor, and cancel. */
@Composable
internal fun GifSearchBar(colors: KeyboardColors, metrics: KeyboardMetrics, query: String, onToolbar: (ToolbarAction) -> Unit) {
    val cursor by rememberInfiniteTransition(label = "gifCursor").animateFloat(
        1f, 0f, infiniteRepeatable(tween(500, easing = LinearEasing), RepeatMode.Reverse), label = "cursor",
    )
    val shape = RoundedCornerShape(50)
    Row(
        Modifier
            .fillMaxWidth()
            .height(metrics.barHeight)
            .padding(vertical = 4.dp)
            .clip(shape)
            .background(colors.key, shape)
            .border(1.dp, colors.accent.copy(alpha = 0.7f), shape)
            .padding(start = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(NmIcons.Search, null, tint = colors.text.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Box(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    query.ifEmpty { "Search GIFs" },
                    style = TextStyle(fontFamily = SansFamily, fontSize = 16.sp),
                    color = colors.text.copy(alpha = if (query.isEmpty()) 0.5f else 1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    Modifier
                        .padding(start = 2.dp)
                        .width(2.dp)
                        .height(18.dp)
                        .graphicsLayer { alpha = cursor }
                        .background(colors.accent),
                )
            }
        }
        PressableBox(
            onClick = { onToolbar(ToolbarAction.GifSearchCancel) },
            modifier = Modifier.fillMaxHeight().width(metrics.barHeight),
            label = "Cancel search",
        ) {
            Icon(NmIcons.Close, null, tint = colors.text, modifier = Modifier.size(18.dp))
        }
    }
}

package com.centimusic.files.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.centi.kit.components.*
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing
import com.centimusic.files.data.*
import com.centimusic.files.theme.FIcons
import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

// ---- Pictures -----------------------------------------------------------------------------------

/** Pictures on black: swipe between them, pinch or double-tap to zoom, tap to hide the buttons. */
@Composable
fun PicturesScreen(vm: AppViewModel, items: List<FileItem>, start: Int) {
    val context = LocalContext.current
    val settings by vm.settings.collectAsStateWithLifecycle()
    val pager = rememberPagerState(initialPage = start) { items.size }
    var zoomed by remember { mutableStateOf(false) }
    var bars by remember { mutableStateOf(true) }
    var infoFor by remember { mutableStateOf<FileItem?>(null) }
    var deleteFor by remember { mutableStateOf<FileItem?>(null) }
    val item = items[pager.currentPage.coerceIn(items.indices)]

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        HorizontalPager(pager, Modifier.fillMaxSize(), userScrollEnabled = !zoomed, key = { items[it].path }) { page ->
            Picture(items[page], isCurrent = page == pager.settledPage, onZoomed = { zoomed = it }, onTap = { bars = !bars })
        }
        AnimatedVisibility(bars, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.TopCenter)) {
            Row(
                Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).statusBarsPadding().padding(horizontal = Spacing.xs).heightIn(min = 60.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                NmIconButton(FIcons.Back, "Back", { vm.back() }, tint = Color.White)
                Column(Modifier.weight(1f).padding(horizontal = Spacing.s)) {
                    Text(item.name, style = NmTheme.type.title, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${pager.currentPage + 1} of ${items.size}  ·  ${item.subtitle()}", style = NmTheme.type.bodySmall, color = Color.White.copy(alpha = 0.75f), maxLines = 1)
                }
            }
        }
        AnimatedVisibility(bars, enter = fadeIn(), exit = fadeOut(), modifier = Modifier.align(Alignment.BottomCenter)) {
            Row(
                Modifier.fillMaxWidth().background(Color.Black.copy(alpha = 0.55f)).navigationBarsPadding().padding(Spacing.s),
                horizontalArrangement = Arrangement.SpaceEvenly,
            ) {
                NmIconButton(FIcons.Share, "Share", { context.shareFiles(listOf(item)) }, tint = Color.White)
                val private = vm.repo.isPrivate(item.path)
                if (!private) NmIconButton(if (item.path in settings.favourites) FIcons.StarFilled else FIcons.Star, "Favourite", { vm.toggleFavourite(listOf(item.path)) }, tint = Color.White)
                NmIconButton(FIcons.File, "Open with another app", { if (!context.openFile(item)) vm.say("No app on this phone can open this file") }, tint = Color.White)
                NmIconButton(FIcons.Info, "File info", { infoFor = item }, tint = Color.White)
                if (!private) NmIconButton(FIcons.Delete, "Delete", { deleteFor = item }, tint = Color.White)
            }
        }
    }
    infoFor?.let { InfoDialog(it, vm.repo) { infoFor = null } }
    deleteFor?.let { f ->
        ConfirmDialog(
            "Delete this picture?", if (settings.useBin) "It goes to the recycle bin for ${RecycleBin.KEEP_DAYS} days." else "The recycle bin is off, so it can't be brought back.",
            "Delete", onConfirm = { deleteFor = null; vm.back(); vm.delete(listOf(f.path)) }, onDismiss = { deleteFor = null },
        )
    }
}

@Composable
private fun Picture(item: FileItem, isCurrent: Boolean, onZoomed: (Boolean) -> Unit, onTap: () -> Unit) {
    var failed by remember(item.path) { mutableStateOf(false) }
    val bitmap by produceState<Bitmap?>(null, item.path) {
        value = withContext(Dispatchers.IO) { runCatching { decodePicture(item.path) }.getOrNull() }
        failed = value == null
    }
    var scale by remember(item.path) { mutableFloatStateOf(1f) }
    var offset by remember(item.path) { mutableStateOf(Offset.Zero) }
    LaunchedEffect(isCurrent) { if (!isCurrent) { scale = 1f; offset = Offset.Zero } }
    LaunchedEffect(isCurrent, scale > 1f) { if (isCurrent) onZoomed(scale > 1f) }

    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(item.path) {
                detectTapGestures(
                    onTap = { onTap() },
                    onDoubleTap = { at ->
                        if (scale > 1f) { scale = 1f; offset = Offset.Zero } else {
                            scale = 2.5f
                            offset = (Offset(size.width / 2f, size.height / 2f) - at) * 1.5f
                        }
                    },
                )
            }
            .pointerInput(item.path) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        // One finger on an unzoomed picture belongs to the pager.
                        if (event.changes.count { it.pressed } > 1 || scale > 1f) {
                            scale = (scale * event.calculateZoom()).coerceIn(1f, 6f)
                            val limitX = size.width * (scale - 1) / 2
                            val limitY = size.height * (scale - 1) / 2
                            val moved = offset + event.calculatePan()
                            offset = Offset(moved.x.coerceIn(-limitX, limitX), moved.y.coerceIn(-limitY, limitY))
                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        val b = bitmap
        when {
            b != null -> Image(
                remember(b) { b.asImageBitmap() }, item.name, contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().graphicsLayer {
                    scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y
                },
            )
            failed -> Text("This picture can't be shown", style = NmTheme.type.body, color = Color.White)
            else -> DotLoader()
        }
    }
}

/** Decodes a picture no larger than about twice the screen, the right way up. */
private fun decodePicture(path: String): Bitmap? {
    val screen = Resources.getSystem().displayMetrics
    val limit = (maxOf(screen.widthPixels, screen.heightPixels) * 3 / 2).coerceIn(1280, 4096)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        return ImageDecoder.decodeBitmap(ImageDecoder.createSource(File(path))) { decoder, info, _ ->
            val largest = maxOf(info.size.width, info.size.height)
            if (largest > limit) decoder.setTargetSampleSize((largest + limit - 1) / limit)
        }
    }
    val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    BitmapFactory.decodeFile(path, options)
    options.inSampleSize = 1
    while (maxOf(options.outWidth, options.outHeight) / options.inSampleSize > limit) options.inSampleSize *= 2
    options.inJustDecodeBounds = false
    val bitmap = BitmapFactory.decodeFile(path, options) ?: return null
    val degrees = when (ExifInterface(path).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> return bitmap
    }
    return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, Matrix().apply { postRotate(degrees) }, true)
}

// ---- Text ---------------------------------------------------------------------------------------

private const val TEXT_LIMIT = 1_000_000

private class TextContent(val lines: List<String>, val cut: Boolean)

/** A text file to read and copy from. */
@Composable
fun TextScreen(vm: AppViewModel, item: FileItem) {
    val c = NmTheme.colors
    val context = LocalContext.current
    val content by produceState<Result<TextContent>?>(null, item.path) {
        value = withContext(Dispatchers.IO) {
            runCatching {
                val bytes = File(item.path).inputStream().use { input ->
                    val buffer = ByteArray(minOf(item.size, TEXT_LIMIT.toLong()).toInt())
                    var n = 0
                    while (n < buffer.size) { val r = input.read(buffer, n, buffer.size - n); if (r < 0) break; n += r }
                    buffer.copyOf(n)
                }
                TextContent(String(bytes, Charsets.UTF_8).removePrefix("\uFEFF").lines(), item.size > TEXT_LIMIT)
            }
        }
    }
    Column(Modifier.fillMaxSize()) {
        PageBar(item.name, { vm.back() }, item.subtitle()) {
            NmIconButton(FIcons.Share, "Share", { context.shareFiles(listOf(item)) }, iconSize = 22.dp)
            NmIconButton(FIcons.File, "Open with another app", { if (!context.openFile(item)) vm.say("No app on this phone can open this file") }, iconSize = 22.dp)
        }
        val result = content
        val text = result?.getOrNull()
        when {
            result == null -> Box(Modifier.fillMaxWidth().padding(64.dp), contentAlignment = Alignment.Center) { DotLoader() }
            text == null -> Nothing("Couldn't read this file", "It may have been moved or deleted.", FIcons.Document)
            item.size == 0L -> Nothing("Empty file", "There's nothing written in it yet.", FIcons.Document)
            else -> Panel(Modifier.padding(horizontal = Spacing.l).padding(bottom = Spacing.l).navigationBarsPadding().weight(1f, fill = false)) {
                SelectionContainer {
                    LazyColumn(contentPadding = PaddingValues(Spacing.l)) {
                        itemsIndexed(text.lines) { _, line ->
                            Text(
                                line.ifEmpty { " " }, color = c.textPrimary,
                                style = NmTheme.type.body.copy(
                                    fontSize = 15.sp, lineHeight = 22.sp,
                                    fontFamily = if (item.extension == "txt" || item.extension == "md") FontFamily.SansSerif else FontFamily.Monospace,
                                ),
                            )
                        }
                        if (text.cut) item { Text("Only the first 1 MB is shown.", style = NmTheme.type.bodySmall, color = c.textSecondary, modifier = Modifier.padding(top = Spacing.l)) }
                    }
                }
            }
        }
    }
}

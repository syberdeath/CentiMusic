package com.centimusic.files.ui

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.components.NmIconButton
import com.centi.kit.components.mechanicalBorder
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Scene
import com.centi.kit.theme.Spacing
import com.centimusic.files.data.Category
import com.centimusic.files.data.FileItem
import com.centimusic.files.data.FileKind
import com.centimusic.files.data.FileRepository
import com.centimusic.files.data.Thumbnails
import com.centimusic.files.data.formatSize
import com.centimusic.files.theme.FIcons
import java.text.DateFormat
import java.util.Date

fun FileKind.icon(): ImageVector = when (this) {
    FileKind.FOLDER -> FIcons.Folder
    FileKind.IMAGE -> FIcons.Image
    FileKind.VIDEO -> FIcons.Video
    FileKind.AUDIO -> FIcons.Audio
    FileKind.DOCUMENT -> FIcons.Document
    FileKind.APK -> FIcons.Apk
    FileKind.ARCHIVE -> FIcons.Archive
    FileKind.OTHER -> FIcons.File
}

fun FileKind.label(): String = when (this) {
    FileKind.FOLDER -> "Folders"
    FileKind.IMAGE -> "Images"
    FileKind.VIDEO -> "Videos"
    FileKind.AUDIO -> "Audio"
    FileKind.DOCUMENT -> "Documents"
    FileKind.APK -> "Apps"
    FileKind.ARCHIVE -> "Archives"
    FileKind.OTHER -> "Other files"
}

fun Category.icon(): ImageVector = when (this) {
    Category.DOWNLOADS -> FIcons.Download
    Category.IMAGES -> FIcons.Image
    Category.VIDEOS -> FIcons.Video
    Category.AUDIO -> FIcons.Audio
    Category.DOCUMENTS -> FIcons.Document
    Category.APPS -> FIcons.Apk
}

/**
 * A steady colour for each kind of file, so a chart, its legend and the icons agree. The Nothing
 * themes stay black, white and one accent; every other theme leans the colours towards its accent.
 */
@Composable
fun FileKind.color(): Color {
    val c = NmTheme.colors
    if (c.scene == Scene.NOTHING) {
        return when (this) {
            FileKind.IMAGE -> c.accent
            FileKind.VIDEO -> c.textPrimary
            FileKind.AUDIO -> lerp(c.textPrimary, c.background, 0.25f)
            FileKind.DOCUMENT -> lerp(c.textPrimary, c.background, 0.42f)
            FileKind.APK -> lerp(c.textPrimary, c.background, 0.56f)
            FileKind.ARCHIVE -> lerp(c.textPrimary, c.background, 0.66f)
            else -> lerp(c.textPrimary, c.background, 0.74f)
        }
    }
    val base = when (this) {
        FileKind.IMAGE -> if (c.isDark) Color(0xFF5B9DFF) else Color(0xFF2F6FD6)
        FileKind.VIDEO -> if (c.isDark) Color(0xFFB07CFF) else Color(0xFF7B45CF)
        FileKind.AUDIO -> if (c.isDark) Color(0xFFFF8A5C) else Color(0xFFC9501F)
        FileKind.DOCUMENT -> if (c.isDark) Color(0xFF35C9A5) else Color(0xFF12846A)
        FileKind.APK -> if (c.isDark) Color(0xFFF2C14E) else Color(0xFF9A6B00)
        FileKind.ARCHIVE -> if (c.isDark) Color(0xFFFF7FA8) else Color(0xFFBF3A68)
        else -> c.textTertiary
    }
    return lerp(base, c.accent, 0.12f)
}

private val dateFormat: DateFormat = DateFormat.getDateInstance(DateFormat.MEDIUM)

fun formatDate(time: Long): String = if (time > 0) synchronized(dateFormat) { dateFormat.format(Date(time)) } else ""

fun itemCount(n: Int): String = when (n) { 0 -> "Empty"; 1 -> "1 item"; else -> "$n items" }

fun fileCount(n: Int): String = if (n == 1) "1 file" else "%,d files".format(n)

private const val DOT = "  ·  "

/** "3.4 MB · 3 May 2026", or for a folder "12 items · 1.2 GB". */
fun FileItem.subtitle(children: Int? = null): String =
    if (!isDirectory) listOf(formatSize(size), formatDate(modified)).filter { it.isNotEmpty() }.joinToString(DOT)
    else listOfNotNull(children?.let(::itemCount), size.takeIf { it > 0 }?.let(::formatSize)).joinToString(DOT).ifEmpty { "Folder" }

/** The line under a file's name. A folder's count is looked up only while its row is on screen. */
@Composable
fun itemDetail(item: FileItem, repo: FileRepository, showHidden: Boolean): String {
    if (!item.isDirectory) return remember(item) { item.subtitle() }
    var children by remember(item.path, item.modified, showHidden) { mutableStateOf(repo.rememberedCount(item, showHidden)) }
    if (children == null) LaunchedEffect(item.path, item.modified, showHidden) { children = repo.childCount(item, showHidden) }
    return item.subtitle(children)
}

// ---- Surfaces -----------------------------------------------------------------------------------

val CardShape = RoundedCornerShape(22.dp)

/** The rounded card everything sits on. */
@Composable
fun Panel(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    val c = NmTheme.colors
    Column(
        modifier
            .fillMaxWidth()
            .mechanicalBorder(CardShape)
            .clip(CardShape)
            .background(Brush.verticalGradient(listOf(c.surfaceHigh, c.surface)))
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
        content = content,
    )
}

/** An icon in a soft square of its own colour. */
@Composable
fun IconTile(icon: ImageVector, tint: Color, modifier: Modifier = Modifier, size: Dp = 42.dp) {
    Box(
        modifier.size(size).clip(RoundedCornerShape(size * 0.32f)).background(tint.copy(alpha = if (NmTheme.colors.isDark) 0.16f else 0.12f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f)) }
}

/** Section title inside a page, with an optional button on the right. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, action: String? = null, onAction: () -> Unit = {}) {
    val c = NmTheme.colors
    Row(
        modifier.fillMaxWidth().padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.xl).heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, style = NmTheme.type.sectionTitle, color = c.textPrimary, modifier = Modifier.weight(1f))
        if (action != null) TextAction(action, onAction)
    }
}

/** A word that can be tapped. */
@Composable
fun TextAction(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, color: Color = NmTheme.colors.accent) {
    Box(
        modifier.heightIn(min = 44.dp).clip(CircleShape).clickable(role = Role.Button, onClick = onClick).padding(horizontal = Spacing.m),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = NmTheme.type.body.copy(fontWeight = FontWeight.SemiBold), color = color, maxLines = 1) }
}

/** The bar on inner pages: back, title with a line under it, actions. */
@Composable
fun PageBar(title: String, onBack: () -> Unit, subtitle: String? = null, actions: @Composable RowScope.() -> Unit = {}) {
    val c = NmTheme.colors
    Row(
        Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = Spacing.xs).heightIn(min = 64.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NmIconButton(FIcons.Back, "Back", onBack)
        Column(Modifier.weight(1f).padding(start = Spacing.xs, end = Spacing.s)) {
            Text(
                title, style = NmTheme.type.sectionTitle.copy(fontSize = 20.sp, lineHeight = 24.sp), color = c.textPrimary,
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrEmpty()) {
                Text(subtitle, style = NmTheme.type.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        actions()
    }
}

// ---- Storage bars -------------------------------------------------------------------------------

/** Shares of a whole as one rounded bar; what's left over stays empty. */
@Composable
fun ShareBar(parts: List<Pair<Color, Float>>, modifier: Modifier = Modifier, height: Dp = 12.dp) {
    val track = NmTheme.colors.textPrimary.copy(alpha = 0.10f)
    var shown by remember { mutableStateOf(!animateBars) }
    LaunchedEffect(Unit) { shown = true }
    val grow by animateFloatAsState(if (shown) 1f else 0f, tween(700), label = "bar")
    Box(
        modifier.fillMaxWidth().height(height).clip(CircleShape).drawBehind {
            drawRect(track)
            val gap = 2.dp.toPx()
            var x = 0f
            parts.forEach { (color, share) ->
                val w = size.width * share.coerceIn(0f, 1f) * grow
                if (w > gap) drawRoundRect(color, Offset(x, 0f), Size(w - gap, size.height), CornerRadius(2.dp.toPx()))
                x += w
            }
        },
    )
}

/** Screenshot tests turn this off to see the finished bar. */
var animateBars = true

// ---- Files --------------------------------------------------------------------------------------

private val WithThumbnails = setOf(FileKind.IMAGE, FileKind.VIDEO, FileKind.AUDIO, FileKind.APK)

/** A thumbnail when one exists (images, videos, artwork, APK icons), otherwise the kind's icon. */
@Composable
fun FileThumb(item: FileItem, thumbs: Thumbnails, size: Dp, modifier: Modifier = Modifier, corner: Dp = 13.dp) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    var bmp by remember(item.path, item.modified, px) { mutableStateOf<Bitmap?>(thumbs.cached(item, px)) }
    if (bmp == null && item.kind in WithThumbnails) {
        LaunchedEffect(item.path, item.modified, px) { bmp = thumbs.load(item, px) }
    }
    val tint = if (item.isDirectory) NmTheme.colors.accent else item.kind.color()
    Box(
        // Solid underneath, so the theme's scenery stays behind the tile.
        modifier.size(size).clip(RoundedCornerShape(corner)).background(NmTheme.colors.surface).background(tint.copy(alpha = if (NmTheme.colors.isDark) 0.16f else 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        val b = bmp
        if (b != null) {
            Image(
                remember(b) { b.asImageBitmap() }, null,
                contentScale = if (item.kind == FileKind.APK) ContentScale.Fit else ContentScale.Crop,
                modifier = Modifier.fillMaxSize().then(if (item.kind == FileKind.APK) Modifier.padding(size / 6) else Modifier),
            )
        } else {
            Icon(item.kind.icon(), null, tint = tint, modifier = Modifier.size((size * 0.46f).coerceAtMost(44.dp)))
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileRow(
    item: FileItem,
    thumbs: Thumbnails,
    detail: String,
    selected: Boolean,
    selecting: Boolean,
    favourite: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    onMore: () -> Unit,
) {
    val c = NmTheme.colors
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s)
            .clip(RoundedCornerShape(18.dp))
            .background(if (selected) c.accent.copy(alpha = 0.12f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = Spacing.m)
            .heightIn(min = 68.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FileThumb(item, thumbs, 46.dp)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f).padding(vertical = Spacing.s)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.name, style = NmTheme.type.title.copy(fontSize = 15.sp), color = c.textPrimary,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
                )
                if (favourite) {
                    Spacer(Modifier.width(6.dp))
                    Icon(FIcons.StarFilled, "Favourite", tint = c.accent, modifier = Modifier.size(13.dp))
                }
            }
            Spacer(Modifier.height(3.dp))
            Text(detail, style = NmTheme.type.bodySmall, color = c.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        if (selecting) {
            Box(Modifier.size(Spacing.touchTarget), contentAlignment = Alignment.Center) { SelectCircle(selected) }
        } else {
            NmIconButton(FIcons.More, "More about ${item.name}", onMore, tint = c.textSecondary, iconSize = 20.dp)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FileGridCell(
    item: FileItem,
    thumbs: Thumbnails,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val c = NmTheme.colors
    Column(
        Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) c.accent.copy(alpha = 0.14f) else Color.Transparent)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(6.dp),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f)) {
            FileThumb(item, thumbs, maxWidth, corner = 16.dp)
            if (selected) SelectedBadge(Modifier.align(Alignment.TopEnd).padding(Spacing.s))
        }
        Spacer(Modifier.height(Spacing.s))
        Text(
            item.name, style = NmTheme.type.bodySmall.copy(fontWeight = FontWeight.Medium), color = c.textPrimary, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = Spacing.xs),
        )
        Text(
            detail, style = NmTheme.type.caption.copy(fontSize = 12.sp, lineHeight = 16.sp), color = c.textSecondary, maxLines = 1,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = Spacing.xs),
        )
        Spacer(Modifier.height(Spacing.xs))
    }
}

@Composable
fun SelectedBadge(modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    Box(modifier.size(24.dp).clip(CircleShape).background(c.accent), contentAlignment = Alignment.Center) {
        Icon(FIcons.Check, "Selected", tint = c.onAccent, modifier = Modifier.size(16.dp))
    }
}

@Composable
fun SelectCircle(selected: Boolean) {
    if (selected) SelectedBadge() else Box(Modifier.size(24.dp).border(1.6.dp, NmTheme.colors.textTertiary, CircleShape))
}

/** Three dots lighting in turn. */
@Composable
fun DotLoader(modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    val phase by rememberInfiniteTransition(label = "loader").animateFloat(0f, 3f, infiniteRepeatable(tween(900, easing = LinearEasing)), label = "phase")
    Row(modifier.semantics { contentDescription = "Loading" }, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
        repeat(3) { i -> Box(Modifier.size(8.dp).clip(CircleShape).background(if (i == phase.toInt()) c.accent else c.textPrimary.copy(alpha = 0.16f))) }
    }
}

/** Nothing to show, or nothing found. */
@Composable
fun Nothing(title: String, body: String, icon: ImageVector = FIcons.Folder) {
    com.centi.kit.components.EmptyState(title, body, Modifier.padding(top = Spacing.xxxl), art = {
        IconTile(icon, NmTheme.colors.accent, size = 84.dp)
    })
}

/** The message pill at the bottom, with its Undo button. */
@Composable
fun NoticePill(notice: Notice?, onDone: () -> Unit, modifier: Modifier = Modifier) {
    val c = NmTheme.colors
    var last by remember { mutableStateOf<Notice?>(null) }
    if (notice != null) last = notice
    AnimatedVisibility(
        visible = notice != null,
        enter = fadeIn() + slideInVertically { it / 2 },
        exit = fadeOut() + slideOutVertically { it / 2 },
        modifier = modifier,
    ) {
        val n = last ?: return@AnimatedVisibility
        Row(
            Modifier
                .padding(horizontal = Spacing.l)
                .widthIn(max = 480.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(c.textPrimary)
                .heightIn(min = 52.dp)
                .padding(start = Spacing.xl, end = if (n.action != null) Spacing.xs else Spacing.xl),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                n.text, style = NmTheme.type.body, color = c.background, maxLines = 2, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false).padding(vertical = Spacing.s),
            )
            if (n.action != null) TextAction(n.action, { n.run(); onDone() }, color = c.background)
        }
    }
}

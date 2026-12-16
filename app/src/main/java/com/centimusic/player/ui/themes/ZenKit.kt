package com.centimusic.player.ui.themes

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centimusic.player.data.media.formatTotalDuration
import com.centimusic.player.data.media.pluralSongs
import com.centimusic.player.data.repository.Playlist
import com.centimusic.player.ui.playlists.PlaylistCover
import com.centimusic.player.ui.pulse.ArtworkPulse
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The Light design language: Japanese minimalism. Warm white paper, misty mountains under a pale
 * sun, cherry-blossom branches and drifting petals, a small red seal, thin lines, soft shadows and
 * generous space. Used only when the Light theme is selected; the shared components call these
 * Zen versions behind a theme check, so Dark, JARVIS and Reggae are untouched.
 */

/** The Zen palette. */
object Zn {
    val Paper = Color(0xFFFAFAFA)
    val Mist = Color(0xFFF0F0F0)
    val Card = Color(0xFFFFFFFF)
    val Ink = Color(0xFF171717)
    val Muted = Color(0xFF777777)
    val Sakura = Color(0xFFE85B68)
    val Blossom = Color(0xFFF4A7B0)
    val Pale = Color(0xFFF9D3D8)
    val Border = Color(0xFFE5E5E5)
    val Bark = Color(0xFF5B4A45)
    val Sun = Color(0xFFF3A59A)
}

// ---------------------------------------------------------------------------------------------
// Effects
// ---------------------------------------------------------------------------------------------

/** White card with a hairline and a soft, low shadow. */
fun Modifier.zenCard(shape: Shape, elevation: Dp = 6.dp): Modifier = this
    .shadow(elevation, shape, clip = false, ambientColor = Color(0x14000000), spotColor = Color(0x1F000000))
    .clip(shape)
    .background(Zn.Card)
    .border(1.dp, Zn.Border, shape)

private fun zseed(k: Int, salt: Int): Float {
    var h = k * 374761393 + salt * 668265263
    h = (h xor (h ushr 13)) * 1274126177
    h = h xor (h ushr 16)
    return (h and 0xFFFF) / 65535f
}

/** A five-petal cherry blossom. */
fun DrawScope.drawSakura(at: Offset, r: Float, alpha: Float = 1f, turn: Float = 0f) {
    for (p in 0 until 5) {
        val a = turn + p * 2f * PI.toFloat() / 5f
        drawCircle(if (p % 2 == 0) Zn.Blossom else Zn.Pale, radius = r * 0.52f, center = Offset(at.x + cos(a) * r * 0.55f, at.y + sin(a) * r * 0.55f), alpha = alpha)
    }
    drawCircle(Zn.Sakura, radius = r * 0.2f, center = at, alpha = alpha)
}

/** A cherry branch growing from [from] towards [deg], with blossoms along it. */
fun DrawScope.drawSakuraBranch(from: Offset, length: Float, deg: Float, alpha: Float = 1f) {
    fun branch(start: Offset, len: Float, d: Float, w: Float, depth: Int, k: Int) {
        val a = (d * PI / 180f).toFloat()
        val end = Offset(start.x + cos(a) * len, start.y + sin(a) * len)
        val mid = Offset((start.x + end.x) / 2f + sin(a) * len * 0.08f, (start.y + end.y) / 2f - cos(a) * len * 0.08f)
        val p = Path().apply { moveTo(start.x, start.y); quadraticTo(mid.x, mid.y, end.x, end.y) }
        drawPath(p, Zn.Bark, alpha = alpha * 0.85f, style = Stroke(width = w, cap = StrokeCap.Round))
        if (depth == 0) {
            drawSakura(end, len * 0.32f, alpha, k.toFloat())
            return
        }
        drawSakura(mid, len * 0.16f, alpha * 0.9f, k * 1.3f)
        branch(end, len * 0.7f, d - 22f, w * 0.62f, depth - 1, k * 2 + 1)
        branch(end, len * 0.6f, d + 26f, w * 0.58f, depth - 1, k * 2 + 2)
    }
    branch(from, length * 0.4f, deg, 5f * density, 3, 1)
}

/** Petals resting in the air at fixed places. */
fun DrawScope.drawZenPetals(count: Int, alpha: Float = 0.7f) {
    for (k in 0 until count) {
        val x = size.width * zseed(k, 41)
        val y = size.height * zseed(k, 42)
        val len = (5f + 5f * zseed(k, 43)) * density
        rotate(zseed(k, 44) * 360f, Offset(x, y)) {
            drawOval(if (k % 3 == 0) Zn.Pale else Zn.Blossom, topLeft = Offset(x - len / 2f, y - len * 0.3f), size = Size(len, len * 0.6f), alpha = alpha * (0.5f + 0.5f * zseed(k, 45)))
        }
    }
}

/** A mountain range across the width, peaking at [peaks] (x fractions) to [height]. */
fun DrawScope.drawRange(baseY: Float, height: Float, peaks: List<Float>, color: Color, alpha: Float) {
    val p = Path().apply {
        moveTo(0f, size.height)
        lineTo(0f, baseY)
        var lastX = 0f
        for ((i, px) in peaks.withIndex()) {
            val x = size.width * px
            val h = height * (0.65f + 0.35f * zseed(i, 51))
            quadraticTo((lastX + x) / 2f, baseY - h * 0.35f, x, baseY - h)
            lastX = x
        }
        quadraticTo((lastX + size.width) / 2f, baseY - height * 0.2f, size.width, baseY)
        lineTo(size.width, size.height)
        close()
    }
    drawPath(p, color, alpha = alpha)
}

/** A small torii gate silhouette. */
fun DrawScope.drawTorii(base: Offset, h: Float, color: Color, alpha: Float = 1f) {
    val w = h * 1.1f
    drawLine(color, Offset(base.x - w * 0.32f, base.y), Offset(base.x - w * 0.32f, base.y - h * 0.82f), strokeWidth = h * 0.07f, alpha = alpha)
    drawLine(color, Offset(base.x + w * 0.32f, base.y), Offset(base.x + w * 0.32f, base.y - h * 0.82f), strokeWidth = h * 0.07f, alpha = alpha)
    drawLine(color, Offset(base.x - w * 0.42f, base.y - h * 0.66f), Offset(base.x + w * 0.42f, base.y - h * 0.66f), strokeWidth = h * 0.06f, alpha = alpha)
    val top = Path().apply {
        moveTo(base.x - w * 0.56f, base.y - h * 0.92f)
        quadraticTo(base.x, base.y - h * 0.84f, base.x + w * 0.56f, base.y - h * 0.92f)
        lineTo(base.x + w * 0.5f, base.y - h * 0.84f)
        quadraticTo(base.x, base.y - h * 0.78f, base.x - w * 0.5f, base.y - h * 0.84f)
        close()
    }
    drawPath(top, color, alpha = alpha)
}

/**
 * The Zen scene: paper white, a pale sun at [sun], misty mountain ranges, a torii on the near
 * hill, and a cherry branch reaching in from the top corner.
 */
fun DrawScope.drawZenScene(sun: Offset, sunR: Float, mountains: Boolean = true, branch: Boolean = true, petals: Int = 12, torii: Boolean = true) {
    drawRect(Brush.verticalGradient(listOf(Zn.Paper, Color(0xFFFBF4F2), Zn.Paper)))
    drawCircle(Brush.radialGradient(listOf(Zn.Sun.copy(alpha = 0.35f), Color.Transparent), center = sun, radius = sunR * 3f), radius = sunR * 3f, center = sun)
    drawCircle(Brush.verticalGradient(listOf(Color(0xFFF7B9AE), Zn.Sun), startY = sun.y - sunR, endY = sun.y + sunR), radius = sunR, center = sun, alpha = 0.85f)
    if (mountains) {
        drawRange(size.height * 0.9f, size.height * 0.30f, listOf(0.18f, 0.42f, 0.7f, 0.9f), Color(0xFFDADBE0), 0.55f)
        drawRange(size.height * 0.95f, size.height * 0.22f, listOf(0.1f, 0.33f, 0.58f, 0.82f), Color(0xFFC9CACF), 0.55f)
        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Zn.Paper.copy(alpha = 0.85f)), startY = size.height * 0.72f, endY = size.height * 0.92f), topLeft = Offset(0f, size.height * 0.72f), size = Size(size.width, size.height * 0.28f))
        drawRange(size.height * 1.0f, size.height * 0.12f, listOf(0.25f, 0.75f), Color(0xFFB8B9BE), 0.45f)
        if (torii) drawTorii(Offset(size.width * 0.76f, size.height * 0.955f), size.height * 0.05f, Color(0xFFC94A55), 0.75f)
    }
    if (branch) drawSakuraBranch(Offset(size.width * 1.02f, size.height * 0.02f), size.width * 0.7f, 158f, 0.9f)
    if (petals > 0) drawZenPetals(petals, 0.75f)
}

/** The bottom waveform: thin ink bars, mirrored, the centre few tipped in sakura pink. */
@Composable
fun ZenWaveform(pulse: ArtworkPulse, modifier: Modifier, bars: Int = 64) {
    val sens = com.centimusic.player.ui.pulse.LocalPulseSettings.current.sensitivity
    Canvas(modifier) {
        val bands = pulse.bands
        val a = pulse.activity
        pulse.level
        val step = size.width / bars
        val mid = size.height / 2f
        for (i in 0 until bars) {
            val d = kotlin.math.abs(i - (bars - 1) / 2f) / ((bars - 1) / 2f)
            val v = if (bands.isEmpty()) 0f else {
                val x = d * (bands.size - 1)
                val lo = x.toInt().coerceIn(0, bands.size - 1)
                val hi = (lo + 1).coerceAtMost(bands.size - 1)
                ((bands[lo] + (bands[hi] - bands[lo]) * (x - lo)) * sens).coerceIn(0f, 1f)
            }
            val h = 1.5.dp.toPx() + mid * 0.9f * v * a
            val x = step * i + step / 2f
            drawLine(if (d < 0.12f) Zn.Sakura else Zn.Ink, Offset(x, mid - h), Offset(x, mid + h), strokeWidth = 1.4.dp.toPx(), cap = StrokeCap.Round, alpha = 0.25f + 0.45f * a)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Components (called by the shared components when the Light theme is on)
// ---------------------------------------------------------------------------------------------

/** Pill button: ink fill with white text, or a white card pill with ink text. */
@Composable
fun ZenButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, filled: Boolean = false, trailingIcon: ImageVector? = null) {
    val shape = RoundedCornerShape(50)
    val content = if (filled) Color.White else Zn.Ink
    Row(
        modifier
            .height(44.dp)
            .springClick(onClick = onClick)
            .then(if (filled) Modifier.shadow(4.dp, shape, clip = false, spotColor = Color(0x33000000)).clip(shape).background(Zn.Ink) else Modifier.zenCard(shape, 2.dp))
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text, style = NmTheme.type.label, color = content)
        if (trailingIcon != null) {
            Spacer(Modifier.width(Spacing.xs))
            Icon(trailingIcon, contentDescription = null, tint = content, modifier = Modifier.size(16.dp))
        }
    }
}

/** Ink title, small sakura "See all". */
@Composable
fun ZenSectionHeader(title: String, modifier: Modifier, action: String?, onAction: (() -> Unit)?, number: Int?) {
    Row(modifier.fillMaxWidth().padding(horizontal = Spacing.gutter), verticalAlignment = Alignment.CenterVertically) {
        if (number != null) {
            Text(number.toString().padStart(2, '0'), style = NmTheme.type.dotCaption, color = Zn.Sakura)
            Spacer(Modifier.width(Spacing.s))
        }
        Text(title, style = NmTheme.type.sectionTitle, color = Zn.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                style = NmTheme.type.label.copy(fontSize = 13.sp),
                color = Zn.Sakura,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = Spacing.xs, vertical = Spacing.s),
            )
        }
    }
}

/** A small red seal (hanko) with the note in white. */
@Composable
fun ZenSeal(size: Dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.22f)).background(Zn.Sakura), contentAlignment = Alignment.Center) {
        Icon(NmIcons.Note, null, tint = Color.White, modifier = Modifier.size(size * 0.6f))
    }
}

@Composable
fun ZenScreenTitle(title: String, modifier: Modifier, actions: @Composable RowScope.() -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = NmTheme.type.screenTitle, color = Zn.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.width(Spacing.s))
        Box(Modifier.size(7.dp).clip(CircleShape).background(Zn.Sakura))
        Spacer(Modifier.weight(1f))
        actions()
    }
}

/** Stat card: white card, a thin pink icon, a light number and a grey label. */
@Composable
fun ZenStatTile(icon: ImageVector, value: String, label: String, onClick: () -> Unit, modifier: Modifier, height: Dp) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier
            .height(height)
            .springClick(onClick = onClick)
            .zenCard(shape)
            .padding(Spacing.l),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(icon, null, tint = Zn.Sakura, modifier = Modifier.size(22.dp))
        Column {
            Text(value, style = NmTheme.type.screenTitle.copy(fontSize = 30.sp, lineHeight = 34.sp), color = Zn.Ink, maxLines = 1)
            Text(label, style = NmTheme.type.bodySmall, color = Zn.Muted, maxLines = 1)
        }
    }
}

/** Icon on a soft grey disc. */
@Composable
fun ZenIconDisc(icon: ImageVector, size: Dp, tint: Color = Zn.Ink) {
    Box(Modifier.size(size).clip(CircleShape).background(Zn.Mist), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.42f))
    }
}

@Composable
fun ZenNavigationRow(icon: ImageVector, title: String, onClick: () -> Unit, modifier: Modifier, subtitle: String?, value: String?, iconSize: Dp, showChevron: Boolean) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = 4.dp)
            .zenCard(shape, 3.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ZenIconDisc(icon, iconSize)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Text(title, style = NmTheme.type.title, color = Zn.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (subtitle != null) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(subtitle, style = NmTheme.type.bodySmall, color = Zn.Muted, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (value != null) {
            Text(value, style = NmTheme.type.bodySmall, color = Zn.Muted)
            Spacer(Modifier.width(Spacing.xs))
        }
        if (showChevron) Icon(NmIcons.ChevronRight, contentDescription = null, tint = Zn.Muted, modifier = Modifier.size(18.dp))
    }
}

/** Empty-state art: an ensō brush circle round a pale sun and mountains, a blossom at its open end. */
@Composable
fun ZenEmptyArt(icon: ImageVector, modifier: Modifier = Modifier) {
    Box(modifier.size(140.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension * 0.4f
            drawCircle(Zn.Sun, radius = r * 0.32f, center = center - Offset(0f, r * 0.2f), alpha = 0.7f)
            val m = Path().apply {
                moveTo(center.x - r * 0.75f, center.y + r * 0.45f)
                lineTo(center.x - r * 0.2f, center.y - r * 0.1f)
                lineTo(center.x + r * 0.1f, center.y + r * 0.2f)
                lineTo(center.x + r * 0.35f, center.y)
                lineTo(center.x + r * 0.75f, center.y + r * 0.45f)
                close()
            }
            drawPath(m, Color(0xFFCFCFD4), alpha = 0.8f)
            // Ensō: a brush circle, thick to thin, left open.
            for (k in 0 until 40) {
                val t = k / 39f
                val a = (-60f + 320f * t) * PI.toFloat() / 180f
                drawCircle(Zn.Ink, radius = (4.2f - 3f * t) * density, center = Offset(center.x + cos(a) * r, center.y + sin(a) * r), alpha = 0.85f)
            }
            drawSakura(Offset(center.x + cos(-1.05f) * r, center.y + sin(-1.05f) * r), 9f * density)
        }
        Icon(icon, null, tint = Zn.Ink, modifier = Modifier.size(18.dp).padding(top = 0.dp))
    }
}

/** Loader: three ink dots breathing in turn, the middle one pink. */
@Composable
fun ZenLoader(modifier: Modifier = Modifier) {
    val phase = rememberInfiniteTransition(label = "zen").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing)),
        label = "p",
    )
    Canvas(modifier.size(width = 44.dp, height = 16.dp)) {
        for (k in 0 until 3) {
            val v = 0.5f + 0.5f * sin(phase.value * 2f * PI.toFloat() - k * 1.2f)
            drawCircle(if (k == 1) Zn.Sakura else Zn.Ink, radius = (2.5f + 1.5f * v) * density, center = Offset(size.width * (0.2f + 0.3f * k), size.height / 2f), alpha = 0.35f + 0.6f * v)
        }
    }
}

/** Chip: ink fill when selected, white with a hairline otherwise. */
@Composable
fun ZenChip(text: String, selected: Boolean, onClick: () -> Unit) {
    val shape = RoundedCornerShape(50)
    Box(
        Modifier
            .height(36.dp)
            .springClick(onClick = onClick)
            .clip(shape)
            .background(if (selected) Zn.Ink else Zn.Card)
            .border(1.dp, if (selected) Zn.Ink else Zn.Border, shape)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = NmTheme.type.label.copy(fontSize = 13.sp), color = if (selected) Color.White else Zn.Ink, maxLines = 1)
    }
}

/** Play/pause: a quiet ink circle with a hairline sakura ring. */
@Composable
fun ZenPlayButton(playing: Boolean, onClick: () -> Unit, size: Dp, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(size)
            .springClick(onClick = onClick)
            .shadow(8.dp, CircleShape, clip = false, spotColor = Color(0x40000000))
            .clip(CircleShape)
            .background(Zn.Ink),
        contentAlignment = Alignment.Center,
    ) {
        Icon(if (playing) NmIcons.Pause else NmIcons.Play, if (playing) "Pause" else "Play", tint = Color.White, modifier = Modifier.size(size * 0.34f))
    }
}

/** Playlist card: cover (or a blossom tile), name and count, on a white card. */
@Composable
fun ZenPlaylistRow(playlist: Playlist, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = 5.dp)
            .zenCard(shape, 3.dp)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(56.dp).clip(RoundedCornerShape(12.dp)).background(Zn.Mist), contentAlignment = Alignment.Center) {
            if (playlist.songs.isNotEmpty()) {
                PlaylistCover(playlist, 56.dp, corner = 12.dp)
            } else {
                Canvas(Modifier.fillMaxSize()) { drawSakura(center, size.minDimension * 0.26f) }
            }
        }
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(playlist.name, style = NmTheme.type.title, color = Zn.Ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${playlist.songs.size.pluralSongs()} · ${playlist.durationMs.formatTotalDuration()}", style = NmTheme.type.bodySmall, color = Zn.Muted)
        }
        Icon(NmIcons.ChevronRight, contentDescription = null, tint = Zn.Muted, modifier = Modifier.size(18.dp))
    }
}

/** Library shortcuts as a row of chips. */
@Composable
fun ZenLibraryChips(onSongs: () -> Unit, onAlbums: () -> Unit, onArtists: () -> Unit, onPlaylists: () -> Unit, onFavorites: () -> Unit, onRecent: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        ZenChip("All Songs", true, onSongs)
        ZenChip("Albums", false, onAlbums)
        ZenChip("Artists", false, onArtists)
        ZenChip("Playlists", false, onPlaylists)
        ZenChip("Favorites", false, onFavorites)
        ZenChip("Recent", false, onRecent)
    }
}

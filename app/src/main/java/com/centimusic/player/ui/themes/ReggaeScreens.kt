package com.centimusic.player.ui.themes

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centimusic.player.data.media.formatTotalDuration
import com.centimusic.player.data.media.pluralSongs
import com.centimusic.player.data.repository.Playlist
import com.centimusic.player.ui.playlists.PlaylistCover
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import kotlin.math.cos
import kotlin.math.sin

/** Decorative category for a playlist card, chosen from its name (the playlist itself is unchanged). */
enum class Vibe { Love, Palm, Wave, Vinyl, Sun, Note }

fun vibeFor(name: String, id: Long): Vibe {
    val n = name.lowercase()
    return when {
        listOf("fav", "love", "liked", "heart").any { it in n } -> Vibe.Love
        listOf("chill", "vibe", "island", "relax", "beach", "tropic").any { it in n } -> Vibe.Palm
        listOf("dub", "bass", "wave").any { it in n } -> Vibe.Wave
        listOf("root", "classic", "vinyl", "old").any { it in n } -> Vibe.Vinyl
        listOf("hit", "party", "summer", "sun", "dance").any { it in n } -> Vibe.Sun
        else -> Vibe.entries[(kotlin.math.abs(id) % 5).toInt() + 1]
    }
}

/** The vibe's little icon, drawn in its colour. */
@Composable
fun VibeIcon(vibe: Vibe, size: Dp) {
    if (vibe == Vibe.Love || vibe == Vibe.Note) {
        Icon(if (vibe == Vibe.Love) NmIcons.HeartFilled else NmIcons.Note, null, tint = if (vibe == Vibe.Love) Rg.Red else Rg.Yellow, modifier = Modifier.size(size))
        return
    }
    Canvas(Modifier.size(size)) { drawVibe(vibe) }
}

private fun DrawScope.drawVibe(vibe: Vibe) {
    val w = size.width
    val px = density
    when (vibe) {
        Vibe.Palm -> {
            drawPalm(Offset(w * 0.42f, w * 0.98f), w * 0.92f, 0.35f, Rg.Green)
            drawCircle(Rg.Orange, radius = w * 0.13f, center = Offset(w * 0.8f, w * 0.78f))
        }
        Vibe.Sun -> {
            val c = Offset(w / 2f, w / 2f)
            for (i in 0 until 12) {
                val a = (i * 30.0 * Math.PI / 180.0).toFloat()
                drawLine(Rg.Orange, Offset(c.x + cos(a) * w * 0.3f, c.y + sin(a) * w * 0.3f), Offset(c.x + cos(a) * w * 0.46f, c.y + sin(a) * w * 0.46f), strokeWidth = 2f * px, cap = StrokeCap.Round)
            }
            drawCircle(Rg.Yellow, radius = w * 0.24f, center = c)
        }
        Vibe.Wave -> {
            for (k in 0 until 3) {
                val p = Path()
                val y0 = w * (0.3f + 0.2f * k)
                var x = 0f
                p.moveTo(0f, y0)
                while (x <= w) {
                    p.lineTo(x, y0 + sin(x / w * 2f * Math.PI.toFloat() * 1.5f) * w * 0.08f)
                    x += w / 24f
                }
                drawPath(p, Rg.tri[k], style = Stroke(width = 2.4f * px, cap = StrokeCap.Round))
            }
        }
        Vibe.Vinyl -> {
            val c = Offset(w / 2f, w / 2f)
            drawCircle(Color(0xFF050605), radius = w * 0.46f, center = c)
            drawCircle(Color.White, radius = w * 0.36f, center = c, alpha = 0.15f, style = Stroke(width = 1f * px))
            drawCircle(Color.White, radius = w * 0.28f, center = c, alpha = 0.15f, style = Stroke(width = 1f * px))
            for (k in 0 until 3) drawArc(Rg.tri[k], k * 120f, 120f, true, Offset(c.x - w * 0.18f, c.y - w * 0.18f), androidx.compose.ui.geometry.Size(w * 0.36f, w * 0.36f))
            drawCircle(Color(0xFF050605), radius = w * 0.04f, center = c)
        }
        else -> Unit
    }
}

/** Playlist card: cover with its vibe badge, name, count and length, on a neon-edged dark card. */
@Composable
fun ReggaePlaylistRow(playlist: Playlist, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val vibe = vibeFor(playlist.name, playlist.id)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.m, vertical = 5.dp)
            .reggaeGlowBorder(shape, 1.dp, 0.45f)
            .clip(shape)
            .reggaeCardBackground()
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(58.dp)) {
            if (playlist.songs.isNotEmpty()) {
                PlaylistCover(playlist, 52.dp, corner = 12.dp)
            } else {
                Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp)).reggaeCardBackground(), contentAlignment = Alignment.Center) { VibeIcon(vibe, 30.dp) }
            }
            if (playlist.songs.isNotEmpty()) {
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .size(26.dp)
                        .reggaeGlowBorder(CircleShape, 1.dp, 0.8f)
                        .clip(CircleShape)
                        .reggaeCardBackground(),
                    contentAlignment = Alignment.Center,
                ) { VibeIcon(vibe, 16.dp) }
            }
        }
        Spacer(Modifier.width(Spacing.m))
        Column(Modifier.weight(1f)) {
            Text(playlist.name, style = NmTheme.type.title, color = Rg.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text("${playlist.songs.size.pluralSongs()} · ${playlist.durationMs.formatTotalDuration()}", style = NmTheme.type.bodySmall, color = Rg.Muted)
        }
        Icon(NmIcons.ChevronRight, contentDescription = null, tint = Rg.Muted, modifier = Modifier.size(18.dp))
    }
}

/** Library shortcuts as chips: All Songs (highlighted), Albums, Artists, Playlists, Favorites, Recent. */
@Composable
fun ReggaeLibraryChips(
    onSongs: () -> Unit,
    onAlbums: () -> Unit,
    onArtists: () -> Unit,
    onPlaylists: () -> Unit,
    onFavorites: () -> Unit,
    onRecent: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.gutter, vertical = Spacing.s),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        ReggaeChip("All Songs", NmIcons.Note, true, onSongs)
        ReggaeChip("Albums", NmIcons.Disc, false, onAlbums)
        ReggaeChip("Artists", NmIcons.Person, false, onArtists)
        ReggaeChip("Playlists", NmIcons.Queue, false, onPlaylists)
        ReggaeChip("Favorites", NmIcons.HeartFilled, false, onFavorites)
        ReggaeChip("Recent", NmIcons.Clock, false, onRecent)
    }
}

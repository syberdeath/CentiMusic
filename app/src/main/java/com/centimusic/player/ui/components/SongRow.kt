package com.centimusic.player.ui.components

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.centimusic.player.data.media.Album
import com.centimusic.player.data.media.Song
import com.centimusic.player.data.media.formatDuration
import com.centimusic.player.ui.theme.NmIcons
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing
import androidx.compose.ui.unit.sp
import com.centimusic.player.ui.themes.reggaeGlowBorder
import com.centimusic.player.ui.themes.emoGlowBorder
import androidx.compose.ui.draw.shadow

/** Track row: artwork, title/artist, duration and an overflow menu. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SongRow(
    song: Song,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isCurrent: Boolean = false,
    index: Int? = null,
    showArtwork: Boolean = true,
    onMore: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    /** Long-press action; defaults to the overflow menu. */
    onLongClick: (() -> Unit)? = onMore,
    /** Non-null while a multi-selection is active: shows a check circle instead of the trailing actions. */
    selected: Boolean? = null,
) {
    val colors = NmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.s, vertical = 1.dp)
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(16.dp))
            .background(
                when {
                    selected == true -> colors.accent.copy(alpha = 0.10f)
                    isCurrent -> colors.accent.copy(alpha = 0.06f)
                    else -> androidx.compose.ui.graphics.Color.Transparent
                },
            )
            .border(
                1.dp,
                if (isCurrent) colors.accent.copy(alpha = 0.45f) else androidx.compose.ui.graphics.Color.Transparent,
                androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
            )
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(start = Spacing.m, end = 0.dp, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (index != null) {
            Box(Modifier.width(24.dp)) {
                if (isCurrent && !showArtwork) {
                    PlayingDots()
                } else {
                    Text(
                        index.toString().padStart(2, '0'),
                        style = NmTheme.type.dotCaption,
                        color = colors.textTertiary,
                    )
                }
            }
        }
        if (showArtwork && (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE || NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK || NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT)) {
            // Reggae, Emo (Dark) and Zen (Light): rounded cover, edged in the theme's colour for the playing song.
            Box(
                Modifier
                    .size(48.dp)
                    .then(
                        if (!isCurrent) Modifier
                        else when (NmTheme.mode) {
                            com.centimusic.player.data.preferences.ThemeMode.DARK -> Modifier.emoGlowBorder(RoundedCornerShape(10.dp), 1.5.dp)
                            com.centimusic.player.data.preferences.ThemeMode.LIGHT -> Modifier.border(1.5.dp, com.centimusic.player.ui.themes.Zn.Sakura, RoundedCornerShape(10.dp))
                            else -> Modifier.reggaeGlowBorder(RoundedCornerShape(10.dp), 1.5.dp)
                        },
                    )
                    .clip(RoundedCornerShape(10.dp)),
            ) {
                Artwork(song, Modifier.size(48.dp), corner = 10.dp, sizeHint = 48.dp)
                if (isCurrent) {
                    Box(Modifier.size(48.dp).background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f)), contentAlignment = Alignment.Center) {
                        PlayingDots(dot = 3.5.dp)
                    }
                }
            }
            Spacer(Modifier.width(Spacing.m + 2.dp))
        } else if (showArtwork) {
            // Circular cover in a thin ring, red and glowing for the playing song.
            Box(
                Modifier
                    .size(50.dp)
                    .then(if (isCurrent) Modifier.neonGlow(colors.accent, spread = 4.dp) else Modifier)
                    .border(1.dp, if (isCurrent) colors.accent else colors.divider, CircleShape)
                    .padding(3.dp),
            ) {
                Artwork(song, Modifier.size(44.dp), corner = com.centimusic.player.ui.theme.LocalThemeUi.current.thumbCorner(44.dp), sizeHint = 48.dp)
                if (isCurrent) {
                    // Playing: the cover dims behind a little red dot equalizer.
                    Box(
                        Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.55f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        PlayingDots(dot = 3.5.dp)
                    }
                }
            }
            Spacer(Modifier.width(Spacing.m))
        }
        Column(Modifier.weight(1f)) {
            Text(song.title, style = if (NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE) NmTheme.type.title.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Bold, fontSize = 15.sp) else NmTheme.type.body, color = if (isCurrent) colors.accent else colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(2.dp))
            Text(
                song.artist,
                style = NmTheme.type.caption,
                color = colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(Spacing.s))
        Text(song.durationMs.formatDuration(), style = NmTheme.type.dotCaption, color = colors.textTertiary)
        if (selected != null) {
            Box(Modifier.size(Spacing.touchTarget), contentAlignment = Alignment.Center) {
                if (selected) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(colors.accent),
                        contentAlignment = Alignment.Center,
                    ) { androidx.compose.material3.Icon(NmIcons.Check, "Selected", tint = colors.onAccent, modifier = Modifier.size(14.dp)) }
                } else {
                    Box(
                        Modifier
                            .size(22.dp)
                            .border(1.5.dp, colors.textTertiary, CircleShape),
                    )
                }
            }
        } else if (trailing != null) {
            trailing()
        } else if (onMore != null) {
            NmIconButton(NmIcons.MoreVertical, "More options for ${song.title}", onMore, tint = colors.textSecondary, iconSize = 20.dp)
        } else {
            Spacer(Modifier.width(Spacing.l))
        }
    }
}

/** Square cover with two lines of text below — the Recently Played / album grid card. */
@Composable
fun CoverCard(
    song: Song?,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    seed: Int? = null,
    titleStyle: androidx.compose.ui.text.TextStyle = NmTheme.type.bodySmall,
    onPlay: (() -> Unit)? = null,
    artModifier: Modifier = Modifier,
) {
    // Each theme shapes its cards: square Nothing tiles, soft Light cards, rounded Reggae, HUD.
    val corner = com.centimusic.player.ui.theme.LocalThemeUi.current.cardCorner
    val flat = NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT
    Column(
        modifier
            .clip(RoundedCornerShape(corner))
            .clickable(onClick = onClick),
    ) {
        val reggae = NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.REGGAE
        Box(
            when {
                reggae -> Modifier.reggaeGlowBorder(RoundedCornerShape(corner), 1.2.dp, 0.8f)
                NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.DARK -> Modifier.emoGlowBorder(RoundedCornerShape(corner), 1.dp, 0.35f)
                NmTheme.mode == com.centimusic.player.data.preferences.ThemeMode.LIGHT -> Modifier.shadow(6.dp, RoundedCornerShape(corner), clip = false, ambientColor = androidx.compose.ui.graphics.Color(0x14000000), spotColor = androidx.compose.ui.graphics.Color(0x22000000)).border(1.dp, NmTheme.colors.divider, RoundedCornerShape(corner))
                else -> Modifier.border(1.dp, NmTheme.colors.divider, RoundedCornerShape(corner))
            },
        ) {
            if (song != null || seed == null) {
                Artwork(song, Modifier.fillMaxWidth().aspectRatio(1f).then(artModifier), corner = corner, sizeHint = 192.dp)
            } else {
                ArtworkPlaceholder(seed, Modifier.fillMaxWidth().aspectRatio(1f).clip(RoundedCornerShape(corner)))
            }
            if (onPlay != null) {
                val haptics = rememberHaptics()
                Box(
                    Modifier
                        .align(Alignment.BottomEnd)
                        .padding(Spacing.s)
                        .size(36.dp)
                        .neonGlow(NmTheme.colors.accent, spread = 4.dp)
                        .clip(CircleShape)
                        .background(if (flat) NmTheme.colors.inverse else NmTheme.colors.accent)
                        .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                            haptics.tick()
                            onPlay()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(NmIcons.Play, "Play $title", tint = if (flat) NmTheme.colors.onInverse else NmTheme.colors.onAccent, modifier = Modifier.size(16.dp))
                }
            }
        }
        Spacer(Modifier.height(Spacing.s))
        Text(title, style = if (reggae) NmTheme.type.label.copy(fontSize = 13.sp) else titleStyle, color = NmTheme.colors.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(2.dp))
        Text(subtitle, style = NmTheme.type.caption, color = NmTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(Spacing.xs))
    }
}

@Composable
fun AlbumCard(album: Album, onClick: () -> Unit, modifier: Modifier = Modifier, onPlay: (() -> Unit)? = null) =
    CoverCard(
        album.cover, album.title, album.artist, onClick, modifier,
        titleStyle = NmTheme.type.label, onPlay = onPlay,
        artModifier = Modifier.sharedArt(albumArtKey(album.key)),
    )


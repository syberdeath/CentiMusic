package com.centimusic.player.ui.themes

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centimusic.player.data.media.formatDuration
import com.centimusic.player.ui.components.MarqueeText
import com.centimusic.player.ui.components.NmIconButton
import com.centimusic.player.ui.components.likeBurst
import com.centimusic.player.ui.player.NowPlayingModel
import com.centimusic.player.ui.theme.NmIcons

/*
 * Pieces the newer themes' Now Playing screens share: the title block, the seek line with its
 * times and the transport row. Each theme dresses them in its own colours, type and play button.
 */

/** Title and artist (sliding when the song changes) with the heart; [kicker] sits above the title. */
@Composable
internal fun PlayerTitle(
    model: NowPlayingModel,
    titleStyle: TextStyle,
    artistStyle: TextStyle,
    titleColor: Color,
    artistColor: Color,
    heartOn: Color,
    heartOff: Color,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    kicker: String? = null,
    kickerStyle: TextStyle = artistStyle,
    kickerColor: Color = artistColor,
    leading: (@Composable () -> Unit)? = null,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (leading != null) leading()
        AnimatedContent(
            model.song,
            transitionSpec = { (fadeIn() + slideInVertically { it / 3 }) togetherWith (fadeOut() + slideOutVertically { -it / 3 }) },
            contentKey = { it.id },
            label = "playerTitle",
            modifier = Modifier.weight(1f),
        ) { s ->
            Column(Modifier.fillMaxWidth(), horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
                if (kicker != null) {
                    Text(kicker, style = kickerStyle, color = kickerColor, maxLines = 1)
                    Spacer(Modifier.height(2.dp))
                }
                MarqueeText(s.title, style = if (centered) titleStyle.copy(textAlign = TextAlign.Center) else titleStyle, color = titleColor)
                Spacer(Modifier.height(2.dp))
                Text(s.artist, style = artistStyle, color = artistColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        NmIconButton(
            if (model.isLiked) NmIcons.HeartFilled else NmIcons.Heart,
            if (model.isLiked) "Remove from favorites" else "Add to favorites",
            model.actions.toggleLike,
            modifier = Modifier.likeBurst(model.isLiked, model.song.id),
            tint = if (model.isLiked) heartOn else heartOff,
            iconSize = 22.dp,
        )
    }
}

/** The seek line with elapsed and total time under it. */
@Composable
internal fun PlayerSeek(
    model: NowPlayingModel,
    track: Color,
    played: Color,
    thumb: Color,
    timeStyle: TextStyle,
    timeColor: Color,
    activeTime: Color,
    modifier: Modifier = Modifier,
    thickness: Dp = 3.dp,
    thumbRadius: Dp = 5.dp,
    playedBrush: Brush? = null,
    thumbRing: Color? = null,
) {
    Column(modifier) {
        LineSeekBar(model, track = track, played = played, thumb = thumb, thickness = thickness, thumbRadius = thumbRadius, playedBrush = playedBrush, thumbRing = thumbRing)
        Row(Modifier.fillMaxWidth()) {
            Text(model.shownPositionMs.formatDuration(), style = timeStyle, color = if (model.scrubbing) activeTime else timeColor)
            Spacer(Modifier.weight(1f))
            Text(model.playback.durationMs.formatDuration(), style = timeStyle, color = timeColor)
        }
    }
}

/** Shuffle, previous, the theme's [play] button, next and repeat. */
@Composable
internal fun PlayerTransport(
    model: NowPlayingModel,
    ink: Color,
    on: Color,
    off: Color,
    modifier: Modifier = Modifier,
    skipSize: Dp = 26.dp,
    play: @Composable () -> Unit,
) {
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NmIconButton(NmIcons.Shuffle, if (model.playback.shuffle) "Shuffle on" else "Shuffle off", model.actions.toggleShuffle, tint = if (model.playback.shuffle) on else off, iconSize = 20.dp)
        NmIconButton(NmIcons.Previous, "Previous track", model.actions.previous, tint = ink, iconSize = skipSize)
        play()
        NmIconButton(NmIcons.Next, "Next track", model.actions.next, tint = ink, iconSize = skipSize, enabled = model.playback.hasNext)
        NmIconButton(
            if (model.repeatOne) NmIcons.RepeatOne else NmIcons.Repeat,
            model.repeatLabel,
            model.actions.cycleRepeat,
            tint = if (model.repeatOn) on else off,
            iconSize = 20.dp,
        )
    }
}

/** The play / pause glyph for a theme's own play button. */
@Composable
internal fun PlayPauseGlyph(model: NowPlayingModel, tint: Color, size: Dp = 26.dp) {
    Icon(
        if (model.playback.isPlaying) NmIcons.Pause else NmIcons.Play,
        if (model.playback.isPlaying) "Pause" else "Play",
        tint = tint,
        modifier = Modifier.size(size),
    )
}

/** Top-bar actions every theme carries: output, queue and more. */
@Composable
internal fun PlayerTopActions(model: NowPlayingModel, tint: Color, dim: Color) {
    NmIconButton(outputIcon(model.output.kind), "Output: ${model.output.name}", model.actions.outputSettings, tint = dim, iconSize = 20.dp)
    NmIconButton(NmIcons.Queue, "Queue", model.actions.openQueue, tint = tint, iconSize = 20.dp)
    com.centimusic.player.ui.player.NowPlayingMoreButton(model, tint = tint)
}

/** Horizontal padding used by the newer themes' control area. */
internal val PlayerSide = 24.dp


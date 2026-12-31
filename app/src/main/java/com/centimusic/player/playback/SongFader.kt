package com.centimusic.player.playback

import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/**
 * "Blend between songs" (crossfade): over the last [fadeMs] of a track the next one already plays,
 * one getting quieter while the other gets louder.
 *
 * The main player, which the notification, lock screen and queue follow, moves on to the next song.
 * A second player made by [makeTail], used for nothing else, plays out the end of the previous one.
 * If that second player isn't ready in time, the songs simply follow each other as without blending.
 * Songs repeated on their own, and the last one before the sleep timer, are not blended.
 * With blending off there is no second player and ExoPlayer's gapless playback is untouched.
 */
class SongFader(private val player: Player, private val scope: CoroutineScope, private val makeTail: () -> ExoPlayer) : Player.Listener {
    var fadeMs: Long = 0
        set(value) {
            if (field == value) return
            field = value
            if (value <= 0) stop() else if (player.isPlaying) start()
        }

    private var job: Job? = null
    private var tail: ExoPlayer? = null
    /** The queue entry the second player is waiting to finish. */
    private var preparedFor: MediaItem? = null
    /** The end of the last song is playing over the start of this one. */
    private var blending = false
    /** The change of song is this class's own. */
    private var switching = false

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        if (isPlaying && fadeMs > 0) start()
    }

    // Pausing, a call or another app's sound silences both songs at once.
    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) = silenceIfStopped()
    override fun onPlaybackSuppressionReasonChanged(playbackSuppressionReason: Int) = silenceIfStopped()

    private fun silenceIfStopped() {
        if (!audible()) endBlend()
    }

    private fun audible() = player.playWhenReady && player.playbackSuppressionReason == Player.PLAYBACK_SUPPRESSION_REASON_NONE

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        // Skipping by hand starts the chosen song at once, at full volume.
        if (switching) switching = false else endBlend()
    }

    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
        if (reason == Player.DISCONTINUITY_REASON_SEEK && oldPosition.mediaItemIndex == newPosition.mediaItemIndex) endBlend()
    }

    fun release() {
        job?.cancel()
        tail?.release()
        tail = null
        preparedFor = null
    }

    private fun stop() {
        job?.cancel()
        endBlend()
        tail?.release()
        tail = null
    }

    private fun start() {
        if (job?.isActive == true) return
        job = scope.launch {
            while (isActive && fadeMs > 0 && audible()) {
                step()
                delay(TICK_MS)
            }
        }
    }

    /** One step of about [TICK_MS]: get the second player ready, hand over to it, or mix the two. */
    internal fun step() {
        val t = tail
        if (blending) {
            val left = t?.let { (it.duration - it.currentPosition).toFloat() / fadeMs } ?: 0f
            if (t == null || !t.isPlaying || left <= 0.01f) return endBlend()
            val (out, into) = mix(1f - left)
            t.volume = out
            player.volume = into
            return
        }
        val duration = player.duration
        if (duration == C.TIME_UNSET || !shouldBlend(duration)) {
            if (preparedFor != null) endBlend()
            return
        }
        val position = player.currentPosition
        val remaining = duration - position
        val item = player.currentMediaItem ?: return
        if (remaining <= fadeMs + PREPARE_MS && preparedFor != item) {
            // Too close to the end to get ready: leave this change alone.
            if (remaining < fadeMs) return
            val next = t ?: makeTail().also { tail = it }
            preparedFor = item
            next.volume = 0f
            next.playWhenReady = false
            next.playbackParameters = player.playbackParameters
            next.setMediaItem(item, duration - fadeMs)
            next.prepare()
            return
        }
        if (t == null || preparedFor != item || remaining > fadeMs) return
        if (t.playbackState != Player.STATE_READY) return
        if (!t.playWhenReady) {
            t.play()
        } else if (t.isPlaying && t.currentPosition > duration - fadeMs) {
            // Heard from now on: the old song goes on there, the new one starts here.
            blending = true
            switching = true
            t.volume = 1f
            player.volume = 0f
            player.seekToNextMediaItem()
        }
    }

    private fun shouldBlend(duration: Long) = !holdAtEnd && duration >= fadeMs * 3 &&
        player.repeatMode != Player.REPEAT_MODE_ONE && player.hasNextMediaItem()

    private fun endBlend() {
        if (blending) player.volume = 1f
        blending = false
        switching = false
        preparedFor = null
        tail?.let {
            it.volume = 0f
            it.stop()
            it.clearMediaItems()
        }
    }

    companion object {
        private const val TICK_MS = 40L
        /** How long before the blend the second player opens the file. */
        private const val PREPARE_MS = 4_000L

        /** Set while the sleep timer waits for the song to end: the next one must not start. */
        @Volatile var holdAtEnd = false

        /** Volumes of the old and the new song at [progress] 0–1; together they stay equally loud. */
        fun mix(progress: Float): Pair<Float, Float> {
            val angle = progress.coerceIn(0f, 1f) * (Math.PI / 2).toFloat()
            return cos(angle).coerceIn(0f, 1f) to sin(angle).coerceIn(0f, 1f)
        }
    }
}

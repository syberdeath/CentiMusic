package com.centimusic.player.playback

import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.lang.reflect.Proxy

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SongFaderTest {
    /** Just enough of a player: where it is, how loud, and what is on. */
    private class Fake {
        var position = 0L
        var length = 200_000L
        var volume = 1f
        var playing = true
        var song = 0
        var songs = 3
        var repeat = Player.REPEAT_MODE_OFF
        var item: MediaItem? = null
        val items = List(3) { MediaItem.Builder().setMediaId("$it").build() }
        val player = Proxy.newProxyInstance(ExoPlayer::class.java.classLoader, arrayOf(ExoPlayer::class.java)) { _, m, args ->
            when (m.name) {
                "getCurrentPosition" -> position
                "getDuration" -> length
                "getVolume" -> volume
                "setVolume" -> { volume = args[0] as Float; null }
                "isPlaying", "getPlayWhenReady" -> playing
                "setPlayWhenReady" -> { playing = args[0] as Boolean; null }
                "play" -> { playing = true; null }
                "stop", "clearMediaItems" -> { playing = false; item = null; null }
                "getPlaybackState" -> Player.STATE_READY
                "getPlaybackSuppressionReason" -> Player.PLAYBACK_SUPPRESSION_REASON_NONE
                "getRepeatMode" -> repeat
                "hasNextMediaItem" -> song < songs - 1
                "getCurrentMediaItem" -> item ?: items[song]
                "seekToNextMediaItem" -> { song++; position = 0; null }
                "getPlaybackParameters" -> PlaybackParameters.DEFAULT
                "setMediaItem" -> { item = args[0] as MediaItem; position = args[1] as Long; null }
                else -> null
            }
        } as ExoPlayer
    }

    private val main = Fake()
    private val tail = Fake().apply { playing = false }
    private val job = Job().apply { cancel() } // The test takes the steps itself.
    private val fader = SongFader(main.player, CoroutineScope(job)) { tail.player }.apply { fadeMs = 6_000 }

    @After fun release() { SongFader.holdAtEnd = false }

    private fun at(position: Long) { main.position = position; fader.step() }

    private fun blend() {
        at(191_000)
        assertEquals("0", tail.item?.mediaId)
        assertEquals(194_000L, tail.position)
        assertFalse(tail.playing)
        at(194_010)
        assertTrue(tail.playing)
        assertEquals(0, main.song)
        tail.position = 194_060
        at(194_060)
        fader.onMediaItemTransition(null, Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
    }

    @Test fun theNextSongStartsWhileTheLastOneFades() {
        at(100_000)
        assertNull(tail.item)
        blend()
        assertEquals(1, main.song)
        assertEquals(1f, tail.volume, 0f)
        assertEquals(0f, main.volume, 0f)
        tail.position = 197_000
        at(3_000)
        assertEquals(0.707f, tail.volume, 0.01f)
        assertEquals(0.707f, main.volume, 0.01f)
        tail.position = 200_000
        at(6_000)
        assertEquals(1f, main.volume, 0f)
        assertNull(tail.item)
    }

    @Test fun skippingOrPausingEndsTheBlendAtOnce() {
        blend()
        fader.onMediaItemTransition(null, Player.MEDIA_ITEM_TRANSITION_REASON_SEEK)
        assertEquals(1f, main.volume, 0f)
        assertFalse(tail.playing)

        main.song = 0
        blend()
        main.playing = false
        fader.onPlayWhenReadyChanged(false, Player.PLAY_WHEN_READY_CHANGE_REASON_USER_REQUEST)
        assertEquals(1f, main.volume, 0f)
        assertFalse(tail.playing)
    }

    @Test fun someSongsAreLeftAlone() {
        fun untouched() {
            at(191_000); at(194_010); at(196_000)
            assertNull(tail.item)
            assertEquals(1f, main.volume, 0f)
        }
        main.repeat = Player.REPEAT_MODE_ONE
        untouched()
        main.repeat = Player.REPEAT_MODE_OFF
        SongFader.holdAtEnd = true
        untouched()
        SongFader.holdAtEnd = false
        main.song = 2
        untouched()
        main.song = 0
        main.length = 10_000
        at(5_000)
        assertNull(tail.item)
    }
}

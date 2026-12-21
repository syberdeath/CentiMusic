package com.centikeys.keyboard

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.SystemClock

/**
 * Plays the key sounds ([KeySoundSynth]) with as little delay as the phone allows: each sound is
 * preloaded into a few low-latency audio tracks at the phone's own sample rate, and presses take
 * turns between them, so fast typing gets one sound per key, on time, overlapping instead of
 * cutting off or dropping. Silent while the phone is on silent or vibrate.
 */
class KeySounds(context: Context) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val rate = audio.getProperty(AudioManager.PROPERTY_OUTPUT_SAMPLE_RATE)?.toIntOrNull()
        ?.takeIf { it in 8_000..192_000 } ?: KeySoundSynth.RATE
    private var loaded: KeySound? = null
    private val tracks = HashMap<Boolean, Array<AudioTrack>>()
    private val next = HashMap<Boolean, Int>()

    private var ringerOk = true
    private var ringerCheckedMs = 0L

    /** Loads [sound] ahead of the first key press, releasing the previous one. */
    fun prepare(sound: KeySound) {
        if (sound == loaded) return
        releaseTracks()
        if (sound == KeySound.OFF) return
        runCatching {
            for (low in listOf(false, true)) {
                val pcm = KeySoundSynth.samples(sound, low, rate)
                tracks[low] = Array(if (low) 2 else VOICES) { track(pcm) }
            }
            loaded = sound
        }.onFailure { releaseTracks() }
    }

    /** [low]: the deeper variant for space, delete and enter. */
    fun play(sound: KeySound, low: Boolean) {
        if (sound == KeySound.OFF || !ringerAllows()) return
        if (sound != loaded) prepare(sound)
        val set = tracks[low] ?: return
        val i = next[low] ?: 0
        next[low] = (i + 1) % set.size
        val t = set[i]
        runCatching {
            if (t.playState != AudioTrack.PLAYSTATE_STOPPED) t.stop()
            t.reloadStaticData()
            t.play()
        }
    }

    fun release() = releaseTracks()

    private fun track(pcm: ShortArray): AudioTrack {
        val t = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build(),
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(rate)
                    .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                    .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                    .build(),
            )
            .setTransferMode(AudioTrack.MODE_STATIC)
            .setBufferSizeInBytes(pcm.size * 2)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .build()
        t.write(pcm, 0, pcm.size)
        t.setVolume(VOLUME)
        return t
    }

    /** The ringer mode, checked at most once a second (not on every key). */
    private fun ringerAllows(): Boolean {
        val now = SystemClock.uptimeMillis()
        if (now - ringerCheckedMs > 1_000L) {
            ringerOk = audio.ringerMode == AudioManager.RINGER_MODE_NORMAL
            ringerCheckedMs = now
        }
        return ringerOk
    }

    private fun releaseTracks() {
        tracks.values.forEach { set -> set.forEach { runCatching { it.release() } } }
        tracks.clear()
        next.clear()
        loaded = null
    }

    private companion object {
        /** How many presses can sound at once. */
        const val VOICES = 4
        const val VOLUME = 0.55f
    }
}

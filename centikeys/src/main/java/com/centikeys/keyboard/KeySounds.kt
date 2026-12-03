package com.centikeys.keyboard

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import java.io.File

/** Plays the key sounds ([KeySoundSynth]); silent while the phone is on silent or vibrate. */
class KeySounds(private val context: Context) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(4)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val ids = HashMap<String, Int>()

    /** Makes and loads [sound] ahead of the first key press (loading takes a moment). */
    fun prepare(sound: KeySound) {
        if (sound == KeySound.OFF) return
        for (low in listOf(false, true)) {
            val name = "${sound.name.lowercase()}${if (low) "_low" else ""}"
            if (name in ids) continue
            val dir = File(context.cacheDir, "sounds").apply { mkdirs() }
            val file = File(dir, "$name.wav")
            runCatching {
                if (!file.exists()) file.writeBytes(KeySoundSynth.wav(sound, low))
                ids[name] = pool.load(file.path, 1)
            }
        }
    }

    /** [low]: the deeper variant for space, delete and enter. */
    fun play(sound: KeySound, low: Boolean) {
        if (sound == KeySound.OFF || audio.ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        val id = ids["${sound.name.lowercase()}${if (low) "_low" else ""}"]
        if (id == null) {
            prepare(sound)
            return
        }
        pool.play(id, VOLUME, VOLUME, 1, 0, 1f)
    }

    fun release() = pool.release()

    private companion object {
        const val VOLUME = 0.55f
    }
}

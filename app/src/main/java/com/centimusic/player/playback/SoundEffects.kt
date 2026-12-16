package com.centimusic.player.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.Virtualizer
import android.util.Log
import com.centimusic.player.data.preferences.EqualizerSettings
import kotlin.math.abs
import kotlin.math.ln
import kotlin.math.roundToInt

/**
 * Equalizer, bass boost and virtualizer attached to the player's own audio session, so they shape
 * only CentiMusic's sound. Every call is guarded: a device without these effects (or one that
 * refuses them) simply plays without them, and playback itself is never affected.
 */
class SoundEffects {
    private var sessionId = 0
    private var equalizer: Equalizer? = null
    private var bass: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var settings = EqualizerSettings()

    /** Called with the player's audio session; re-creates the effects when the session changes. */
    fun attach(audioSessionId: Int) {
        if (audioSessionId <= 0 || audioSessionId == sessionId) return
        release()
        sessionId = audioSessionId
        apply(settings)
    }

    fun apply(new: EqualizerSettings) {
        settings = new
        if (sessionId <= 0) return
        if (!new.enabled) {
            // Turning the equalizer off frees the effects so the audio path is exactly as before.
            release(keepSession = true)
            return
        }
        applyEqualizer(new)
        applyBass(new)
        applyVirtualizer(new)
    }

    private fun applyEqualizer(s: EqualizerSettings) {
        val eq = equalizer ?: guard("equalizer") { Equalizer(0, sessionId) }?.also { equalizer = it } ?: return
        guard("equalizer bands") {
            val range = eq.bandLevelRange // millibels, e.g. [-1500, 1500]
            val min = range[0].toInt()
            val max = range[1].toInt()
            for (band in 0 until eq.numberOfBands) {
                val hz = eq.getCenterFreq(band.toShort()) / 1000f // milliHertz -> Hz
                val db = gainAt(hz, s.gains)
                eq.setBandLevel(band.toShort(), (db * 100).roundToInt().coerceIn(min, max).toShort())
            }
            eq.enabled = true
        }
    }

    private fun applyBass(s: EqualizerSettings) {
        if (s.bassBoost <= 0.001f) {
            bass?.let { guard("bass off") { it.enabled = false } }
            return
        }
        val b = bass ?: guard("bass boost") { BassBoost(0, sessionId) }?.also { bass = it } ?: return
        guard("bass strength") {
            if (b.strengthSupported) b.setStrength((s.bassBoost * 1000).roundToInt().coerceIn(0, 1000).toShort())
            b.enabled = true
        }
    }

    private fun applyVirtualizer(s: EqualizerSettings) {
        if (s.virtualizer <= 0.001f) {
            virtualizer?.let { guard("virtualizer off") { it.enabled = false } }
            return
        }
        val v = virtualizer ?: guard("virtualizer") { Virtualizer(0, sessionId) }?.also { virtualizer = it } ?: return
        guard("virtualizer strength") {
            if (v.strengthSupported) v.setStrength((s.virtualizer * 1000).roundToInt().coerceIn(0, 1000).toShort())
            v.enabled = true
        }
    }

    fun release(keepSession: Boolean = false) {
        equalizer?.let { guard("release eq") { it.release() } }
        bass?.let { guard("release bass") { it.release() } }
        virtualizer?.let { guard("release virtualizer") { it.release() } }
        equalizer = null
        bass = null
        virtualizer = null
        if (!keepSession) sessionId = 0
    }

    private inline fun <T> guard(what: String, block: () -> T): T? = try {
        block()
    } catch (t: Throwable) {
        Log.w(TAG, "Sound effect unavailable: $what", t)
        null
    }

    companion object {
        private const val TAG = "SoundEffects"

        /** Gain for a device band at [hz], interpolated between the app's bands on a log-frequency scale. */
        fun gainAt(hz: Float, gains: List<Float>): Float {
            val bands = EqualizerSettings.BAND_HZ
            if (hz <= bands.first()) return gains.first()
            if (hz >= bands.last()) return gains.last()
            val i = bands.indexOfLast { it <= hz }.coerceIn(0, bands.size - 2)
            val lo = ln(bands[i].toFloat())
            val hi = ln(bands[i + 1].toFloat())
            val t = ((ln(hz) - lo) / (hi - lo)).coerceIn(0f, 1f)
            val g = gains[i] + (gains[i + 1] - gains[i]) * t
            return if (abs(g) < 0.01f) 0f else g
        }
    }
}

package com.centikeys.keyboard

import java.io.ByteArrayOutputStream
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/** Makes the key sounds as tiny WAV files (16-bit mono), so the app ships no recordings. */
object KeySoundSynth {
    const val RATE = 48_000

    /** Two variants per sound: normal keys, and a lower one for space / delete / enter. */
    fun wav(sound: KeySound, low: Boolean): ByteArray = toWav(samples(sound, low))

    /** [rate]: the phone's own output rate, so the sound can take the fast, low-delay path. */
    fun samples(sound: KeySound, low: Boolean, rate: Int = RATE): ShortArray {
        val f = if (low) 0.7 else 1.0
        // Small fixed noise so clicks sound the same every time.
        val rnd = java.util.Random(7)
        return when (sound) {
            KeySound.OFF -> ShortArray(1)
            KeySound.TICK -> synth(rate, 0.028) { t -> sin(2 * PI * 3_400 * f * t) * exp(-t * 260) * 0.5 }
            KeySound.CLICK -> synth(rate, 0.045) { t ->
                val clack = (rnd.nextDouble() * 2 - 1) * exp(-t * 420) * 0.55
                val body = sin(2 * PI * 1_900 * f * t) * exp(-t * 140) * 0.35
                val thock = sin(2 * PI * 260 * f * t) * exp(-t * 90) * 0.3
                clack + body + thock
            }
            KeySound.POP -> synth(rate, 0.06) { t ->
                // A quick downward pitch bend.
                val freq = (900 - 5_000 * t).coerceAtLeast(380.0) * f
                sin(2 * PI * freq * t) * exp(-t * 70) * 0.55
            }
        }
    }

    private inline fun synth(rate: Int, seconds: Double, wave: (Double) -> Double): ShortArray {
        val n = (rate * seconds).toInt()
        return ShortArray(n) { i ->
            val t = i.toDouble() / rate
            // Fade the first and last few samples so nothing pops.
            val edge = minOf(1.0, i / 24.0, (n - i) / 48.0)
            (wave(t).coerceIn(-1.0, 1.0) * edge * Short.MAX_VALUE).toInt().toShort()
        }
    }

    fun toWav(pcm: ShortArray): ByteArray {
        val out = ByteArrayOutputStream()
        fun int(v: Int) = repeat(4) { out.write(v shr (8 * it) and 0xFF) }
        fun short(v: Int) = repeat(2) { out.write(v shr (8 * it) and 0xFF) }
        val dataSize = pcm.size * 2
        out.write("RIFF".toByteArray()); int(36 + dataSize); out.write("WAVE".toByteArray())
        out.write("fmt ".toByteArray()); int(16); short(1); short(1); int(RATE); int(RATE * 2); short(2); short(16)
        out.write("data".toByteArray()); int(dataSize)
        pcm.forEach { short(it.toInt()) }
        return out.toByteArray()
    }
}

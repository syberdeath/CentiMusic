package com.centimusic.player.data.preferences

/**
 * Equalizer presets for the five bands the app shows (60 Hz, 230 Hz, 910 Hz, 3.6 kHz, 14 kHz),
 * as gains in dB. The playback service maps these onto whatever bands the device's equalizer has.
 */
enum class EqPreset(val label: String, val gains: List<Float>) {
    CUSTOM("Custom", listOf(0f, 0f, 0f, 0f, 0f)),
    FLAT("Flat", listOf(0f, 0f, 0f, 0f, 0f)),
    ROCK("Rock", listOf(5f, 3f, -1f, 3f, 5f)),
    POP("Pop", listOf(-1f, 2f, 4f, 2f, -1f)),
    JAZZ("Jazz", listOf(3f, 2f, -1f, 2f, 4f)),
    BASS("Bass", listOf(7f, 4f, 0f, -1f, -1f)),
    CLASSICAL("Classical", listOf(4f, 2f, -2f, 2f, 4f)),
    VOCAL("Vocal", listOf(-2f, 0f, 4f, 3f, 0f)),
    ELECTRONIC("Electronic", listOf(5f, 2f, 0f, 2f, 5f));

    companion object {
        fun fromSaved(name: String?): EqPreset = entries.firstOrNull { it.name == name } ?: FLAT
    }
}

data class EqualizerSettings(
    val enabled: Boolean = false,
    val preset: EqPreset = EqPreset.FLAT,
    /** Gain in dB for each of [BAND_HZ]. */
    val gains: List<Float> = List(BAND_HZ.size) { 0f },
    /** Bass boost strength, 0..1. */
    val bassBoost: Float = 0f,
    /** Virtualizer (wider stereo) strength, 0..1. */
    val virtualizer: Float = 0f,
) {
    companion object {
        val BAND_HZ = listOf(60, 230, 910, 3_600, 14_000)
        const val MAX_DB = 12f

        fun label(hz: Int): String = if (hz >= 1000) {
            val k = hz / 1000f
            (if (k % 1f == 0f) "${k.toInt()}" else String.format(java.util.Locale.ROOT, "%.1f", k)) + "kHz"
        } else "${hz}Hz"

        fun parseGains(raw: String?): List<Float> {
            val parsed = raw?.split(',')?.mapNotNull { it.trim().toFloatOrNull() }.orEmpty()
            return List(BAND_HZ.size) { (parsed.getOrNull(it) ?: 0f).coerceIn(-MAX_DB, MAX_DB) }
        }

        fun formatGains(gains: List<Float>): String = gains.joinToString(",")
    }
}

package com.centimusic.player.data.preferences

/**
 * Selectable Now Playing visualizers. All of them are driven by the audio that is actually
 * playing: loudness history plus frequency bands measured inside the player's audio sink.
 * Enum names are persisted, so existing names are kept and renamed ones are mapped in [fromSaved].
 */
enum class PulseStyle(val label: String, val description: String) {
    HUD("JARVIS HUD", "Counter-rotating arcs, a tick ring and a radar sweep"),
    PARTICLES("Particle Spectrum", "Red frequency bars that throw particles on every beat"),
    NEON("Red Neon Ring", "Glowing neon ring that bends with the bass"),
    REACTOR("Mechanical Reactor", "Arc-reactor coils that charge and spark with the beat"),
    HALO("Minimal Nothing", "Thin red ring with rising dot columns"),
    WAVEFORM("Dynamic Waveform", "Circular frequency bars, mirrored inside and out"),
    GLASS("Glass HUD", "Frosted glass rings with a scanning readout"),
    VINYL("Rotating Vinyl", "Spinning record grooves with a tonearm level meter"),
    ENERGY("Energy Pulse", "Shockwaves and an energy field that surge on loud hits"),
    SPECTRUM("Advanced Spectrum", "Layered spectrum rings, peaks and orbiting particles");

    fun next(): PulseStyle = entries[(ordinal + 1) % entries.size]

    companion object {
        val DEFAULT = SPECTRUM

        /** Restores a saved style; styles from older versions map to their closest replacement. */
        fun fromSaved(name: String?): PulseStyle? = when (name) {
            null -> null
            "ORBIT" -> REACTOR
            "SONAR", "RADAR" -> GLASS
            "WAVE" -> WAVEFORM
            "GALAXY", "LOCK_ON" -> ENERGY
            else -> entries.firstOrNull { it.name == name }
        }
    }
}

package com.centimusic.player.data.preferences

/**
 * Every Now Playing visualizer, grouped by the theme it was designed for ([family]). Each theme
 * follows its own visualizers by default; the user can also pick any style from another theme.
 * All are driven by the audio that is actually playing (loudness history plus frequency bands
 * measured inside the player's audio sink). Enum names are persisted.
 */
enum class PulseStyle(val family: ThemeMode, val label: String, val description: String) {
    // Dark — Nothing OS minimalism.
    DOTS(ThemeMode.DARK, "Dot Spectrum", "White and grey dotted circular spectrum with drifting particles"),
    HALO(ThemeMode.DARK, "Minimal Nothing", "Thin ring with rising dot columns and a red reactive accent"),
    MONO_WAVE(ThemeMode.DARK, "Mono Wave", "A single monochrome waveform breathing around the cover"),

    // Light — premium minimalism.
    SOFT_SPECTRUM(ThemeMode.LIGHT, "Soft Spectrum", "Fine grey frequency bars with rounded ends"),
    ELEGANT_WAVE(ThemeMode.LIGHT, "Elegant Wave", "Layered soft waveforms that flow with the music"),
    GENTLE_PULSE(ThemeMode.LIGHT, "Gentle Pulse", "Calm concentric rings that swell on the beat"),

    // JARVIS — futuristic AI reactor.
    SPECTRUM(ThemeMode.JARVIS, "Advanced Spectrum", "Layered spectrum rings, peaks and orbiting particles"),
    REACTOR(ThemeMode.JARVIS, "Mechanical Reactor", "Arc-reactor coils that charge and spark with the beat"),
    HUD(ThemeMode.JARVIS, "JARVIS HUD", "Counter-rotating arcs, a tick ring and a radar sweep"),
    ENERGY(ThemeMode.JARVIS, "Energy Pulse", "Shockwaves and an energy field that surge on loud hits"),
    PARTICLES(ThemeMode.JARVIS, "Particle Spectrum", "Red frequency bars that throw particles on every beat"),
    NEON(ThemeMode.JARVIS, "Red Neon Ring", "Glowing neon ring that bends with the bass"),
    GLASS(ThemeMode.JARVIS, "Glass HUD", "Frosted glass rings with a scanning readout"),
    WAVEFORM(ThemeMode.JARVIS, "Dynamic Waveform", "Circular frequency bars, mirrored inside and out"),

    // Reggae — roots, dub and vinyl.
    ROOTS(ThemeMode.REGGAE, "Roots Equalizer", "Red, gold and green equalizer bars around the record"),
    DUB(ThemeMode.REGGAE, "Dub Echo", "Echoing rhythmic waves that repeat and fade like a dub delay"),
    VINYL(ThemeMode.REGGAE, "Sound System Vinyl", "Spinning grooves, colour rings and a bass-driven tonearm"),
    RIDDIM(ThemeMode.REGGAE, "Riddim Rings", "Pulsating coloured rings with organic particles");

    companion object {
        /** Saved value meaning "use the theme's own visualizer". */
        const val FOLLOW_THEME = "FOLLOW_THEME"

        /** The visualizer each theme starts with. */
        fun defaultFor(theme: ThemeMode): PulseStyle = when (theme) {
            ThemeMode.DARK -> DOTS
            ThemeMode.LIGHT -> SOFT_SPECTRUM
            ThemeMode.JARVIS -> SPECTRUM
            ThemeMode.REGGAE -> ROOTS
        }

        fun forTheme(theme: ThemeMode): List<PulseStyle> = entries.filter { it.family == theme }

        /**
         * Restores a saved style; null means follow the theme. Styles from older versions map to
         * their closest replacement.
         */
        fun fromSaved(name: String?): PulseStyle? = when (name) {
            null, FOLLOW_THEME -> null
            "ORBIT" -> REACTOR
            "SONAR", "RADAR" -> GLASS
            "WAVE" -> WAVEFORM
            "GALAXY", "LOCK_ON" -> ENERGY
            else -> entries.firstOrNull { it.name == name }
        }
    }
}

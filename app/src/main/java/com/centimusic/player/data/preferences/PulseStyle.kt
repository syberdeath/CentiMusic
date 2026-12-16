package com.centimusic.player.data.preferences

/**
 * Every Now Playing visualizer, grouped by the theme it was designed for ([family]). Each theme
 * has its own visualizers and its own saved choice.
 * All are driven by the audio that is actually playing (loudness history plus frequency bands
 * measured inside the player's audio sink). Enum names are persisted.
 */
enum class PulseStyle(val family: ThemeMode, val label: String, val description: String) {
    // Dark — Emo / Gothic: red moon, petals, glowing red.
    EMO_REACTOR(ThemeMode.DARK, "Emo Reactor", "A red circular spectrum around the cover with white and red particles"),
    BLOOD_MOON(ThemeMode.DARK, "Blood Moon", "Glowing red rings and drifting atmospheric embers"),
    GOTHIC_SPECTRUM(ThemeMode.DARK, "Gothic Spectrum", "White frequency bars tipped in red, like a gothic crown"),
    DARK_WAVE(ThemeMode.DARK, "Dark Wave", "A monochrome waveform with red highlights on the loud parts"),
    FALLING_PETALS(ThemeMode.DARK, "Falling Petals", "Red petals that drift down faster and brighter with the music"),
    RED_ENERGY(ThemeMode.DARK, "Red Energy", "Reactive red energy waves that surge on every beat"),

    // Light — Japanese minimalism: sakura, mountains, quiet lines.
    ZEN_DOTS(ThemeMode.LIGHT, "Zen Dots", "A minimalist dotted circular spectrum"),
    SAKURA_PULSE(ThemeMode.LIGHT, "Sakura Pulse", "Soft pink and grey circular waves with a few blossoms"),
    MINIMAL_SPECTRUM(ThemeMode.LIGHT, "Minimal Spectrum", "Fine monochrome frequency bars"),
    FLOATING_WAVE(ThemeMode.LIGHT, "Floating Wave", "A smooth waveform floating around the cover"),
    SUNSET_RING(ThemeMode.LIGHT, "Sunset Ring", "A subtle warm-coloured circular spectrum"),
    ZEN_REACTOR(ThemeMode.LIGHT, "Zen Reactor", "Thin concentric circles that react to the music"),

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
    ROOTS(ThemeMode.REGGAE, "Roots Spectrum", "Red, yellow and green frequency bars around the record"),
    REGGAE_REACTOR(ThemeMode.REGGAE, "Reggae Reactor", "Three glowing rings for bass, mids and treble, with reactive particles"),
    DUB(ThemeMode.REGGAE, "Dub Wave", "Horizontal red, yellow and green waves that swing with the bass"),
    VINYL(ThemeMode.REGGAE, "Vinyl Pulse", "A turning record with a circular spectrum around it"),
    TROPICAL(ThemeMode.REGGAE, "Tropical Energy", "Organic colour waves and rings that pulse outward with the beat"),
    RIDDIM(ThemeMode.REGGAE, "Riddim Rings", "Pulsating coloured rings with organic particles"),
    SUNRISE(ThemeMode.REGGAE, "Sunrise Rays", "Red, gold and green rays that stretch with each frequency"),
    STEPPERS(ThemeMode.REGGAE, "Steppers Drum", "Kick, snare and hi-hat pads that fire on the beat");

    companion object {
        /** Saved value meaning "use the theme's own visualizer". */
        const val FOLLOW_THEME = "FOLLOW_THEME"

        /** The visualizer each theme starts with. */
        fun defaultFor(theme: ThemeMode): PulseStyle = when (theme) {
            ThemeMode.DARK -> EMO_REACTOR
            ThemeMode.LIGHT -> ZEN_DOTS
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
            "SPEAKER" -> REGGAE_REACTOR
            "BASSLINE" -> TROPICAL
            "DOTS" -> EMO_REACTOR
            "HALO" -> BLOOD_MOON
            "MONO_WAVE" -> DARK_WAVE
            "GLYPH_MATRIX", "GLYPH_STRIPS", "SEGMENT_ARC" -> GOTHIC_SPECTRUM
            "RADIAL_SCOPE" -> RED_ENERGY
            "ORBIT_DOTS" -> FALLING_PETALS
            "SOFT_SPECTRUM", "LINE_SPECTRUM" -> MINIMAL_SPECTRUM
            "ELEGANT_WAVE" -> FLOATING_WAVE
            "GENTLE_PULSE", "INK_RIPPLE" -> ZEN_REACTOR
            "PETAL_BLOOM" -> SAKURA_PULSE
            "PEARL_HALO", "CONSTELLATION" -> ZEN_DOTS
            else -> entries.firstOrNull { it.name == name }
        }
    }
}

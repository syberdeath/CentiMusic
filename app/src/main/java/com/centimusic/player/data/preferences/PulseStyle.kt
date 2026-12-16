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
    GLYPH_MATRIX(ThemeMode.DARK, "Glyph Matrix", "A square dot-matrix field that lights outward with each frequency"),
    GLYPH_STRIPS(ThemeMode.DARK, "Glyph Strips", "Four light strips for bass, low mids, high mids and treble"),
    RADIAL_SCOPE(ThemeMode.DARK, "Radial Scope", "A sweeping trace that draws the loudness history around the cover"),
    ORBIT_DOTS(ThemeMode.DARK, "Orbit Dots", "Three dot orbits for bass, mids and treble"),
    SEGMENT_ARC(ThemeMode.DARK, "Segment Arc", "Sixteen hairline arcs, one per frequency band"),

    // Light — premium minimalism.
    SOFT_SPECTRUM(ThemeMode.LIGHT, "Soft Spectrum", "Fine grey frequency bars with rounded ends"),
    ELEGANT_WAVE(ThemeMode.LIGHT, "Elegant Wave", "Layered soft waveforms that flow with the music"),
    GENTLE_PULSE(ThemeMode.LIGHT, "Gentle Pulse", "Calm concentric rings that swell on the beat"),
    INK_RIPPLE(ThemeMode.LIGHT, "Ink Ripple", "Soft rings that carry the loudness history outward"),
    PETAL_BLOOM(ThemeMode.LIGHT, "Petal Bloom", "Translucent petals that open with each frequency"),
    LINE_SPECTRUM(ThemeMode.LIGHT, "Line Spectrum", "One fine closed line tracing the spectrum"),
    PEARL_HALO(ThemeMode.LIGHT, "Pearl Halo", "A string of pearls sized by frequency"),
    CONSTELLATION(ThemeMode.LIGHT, "Constellation", "Frequency stars joined by hairlines, a glint on each beat"),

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
            "SPEAKER" -> REGGAE_REACTOR
            "BASSLINE" -> TROPICAL
            else -> entries.firstOrNull { it.name == name }
        }
    }
}

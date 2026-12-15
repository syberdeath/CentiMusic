package com.centimusic.player.data.preferences

/** Selectable looks for the Now Playing pulse; all are driven by the same audio pulse. */
enum class PulseStyle(val label: String, val description: String) {
    HALO("Halo", "Red ring, rising dot columns and ripples"),
    HUD("HUD", "Heads-up display: spinning arcs, ticks and a radar sweep"),
    REACTOR("Reactor", "Arc-reactor coils that charge and spark with the beat"),
    RADAR("Radar", "A sweeping scan that lights up blips on loud beats"),
    SPECTRUM("Spectrum", "Dot-matrix equaliser ring with a scanning readout"),
    LOCK_ON("Lock-on", "Targeting reticle that tightens on every beat");

    fun next(): PulseStyle = entries[(ordinal + 1) % entries.size]

    companion object {
        /** Reads a saved style; the retired styles move to their closest new one. */
        fun fromSaved(name: String?): PulseStyle? = when (name) {
            null -> null
            "ORBIT" -> REACTOR
            "SONAR" -> RADAR
            "WAVE" -> SPECTRUM
            "GALAXY" -> LOCK_ON
            else -> entries.firstOrNull { it.name == name }
        }
    }
}

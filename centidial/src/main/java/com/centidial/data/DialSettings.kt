package com.centidial.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AvatarStyle(val label: String) { PHOTO("Photo"), INITIALS("Initials") }

enum class OrbitStyle(val label: String, val description: String) {
    THEME("Match theme", "Every theme has its own"),
    HUD("HUD", "Rings, radar sweep and pulses"),
    ARC("Arc reactor", "Reactor coils around a glowing core"),
    GLYPH("Glyph", "Light strips chasing round"),
    PULSE("Pulse", "Rings lighting outward"),
    SONAR("Sonar", "Ripples spreading out"),
    BARS("Sound bars", "A ring of dancing dot bars"),
    ATOM("Atom", "Dots orbiting on three paths"),
    VORTEX("Vortex", "Spiral arms turning"),
    RING("Ring", "One ring with a comet"),
    OFF("Off", "Just the picture"),
}

/** What an incoming call opens while the phone is in use. A locked phone always gets the call screen. */
enum class IncomingStyle(val label: String) { FULL_SCREEN("Full screen"), POP_UP("Pop-up at the top") }

enum class StartTab(val label: String) { DIALER("Dialer"), RECENTS("Recents") }

data class DialPrefs(
    val avatarStyle: AvatarStyle = AvatarStyle.PHOTO,
    val orbitStyle: OrbitStyle = OrbitStyle.THEME,
    val startTab: StartTab = StartTab.DIALER,
    /** Package of the separate Contacts app the Contacts button opens; null = detect it. */
    val contactsPackage: String? = null,
    val keypadTones: Boolean = true,
    val keypadHaptics: Boolean = true,
    val t9Search: Boolean = true,
    val incomingStyle: IncomingStyle = IncomingStyle.FULL_SCREEN,
    val flipToSilence: Boolean = false,
    val proximity: Boolean = true,
    val vibrateOnConnect: Boolean = true,
    val vibrateOnEnd: Boolean = false,
    val groupRecents: Boolean = true,
    val tapRecentToCall: Boolean = false,
)

/** App settings, kept in SharedPreferences so the call service can read them synchronously. */
object DialSettings {
    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow(DialPrefs())

    fun state(context: Context): StateFlow<DialPrefs> {
        ensure(context)
        return _state.asStateFlow()
    }

    fun current(context: Context): DialPrefs {
        ensure(context)
        return _state.value
    }

    fun update(context: Context, change: (DialPrefs) -> DialPrefs) {
        ensure(context)
        val next = change(_state.value)
        _state.value = next
        prefs?.edit()?.apply {
            putString("avatar", next.avatarStyle.name)
            putString("caller_animation", next.orbitStyle.name)
            putString("start_tab", next.startTab.name)
            putString("contacts_package", next.contactsPackage)
            putBoolean("keypad_tones", next.keypadTones)
            putBoolean("keypad_haptics", next.keypadHaptics)
            putBoolean("t9", next.t9Search)
            putString("incoming_style", next.incomingStyle.name)
            putBoolean("flip_silence", next.flipToSilence)
            putBoolean("proximity", next.proximity)
            putBoolean("vibrate_connect", next.vibrateOnConnect)
            putBoolean("vibrate_end", next.vibrateOnEnd)
            putBoolean("group_recents", next.groupRecents)
            putBoolean("tap_recent_call", next.tapRecentToCall)
            apply()
        }
    }

    @Synchronized
    private fun ensure(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("centidial_settings", Context.MODE_PRIVATE)
        prefs = p
        val d = DialPrefs()
        _state.value = DialPrefs(
            avatarStyle = enumOr(p.getString("avatar", null), d.avatarStyle),
            // Older builds had one look for every theme ("orbit_style"), and before that an on/off switch.
            // Only "off" is carried over; everyone else starts with the animation of their theme.
            orbitStyle = enumOr(
                p.getString("caller_animation", null),
                if (p.getString("orbit_style", null) == OrbitStyle.OFF.name || !p.getBoolean("orbit", true)) OrbitStyle.OFF else d.orbitStyle,
            ),
            startTab = when (p.getString("start_tab", null)) {
                "RECENTS", "FAVOURITES", "CONTACTS" -> StartTab.RECENTS
                else -> StartTab.DIALER
            },
            contactsPackage = p.getString("contacts_package", null)?.takeIf { it.isNotBlank() },
            keypadTones = p.getBoolean("keypad_tones", d.keypadTones),
            keypadHaptics = p.getBoolean("keypad_haptics", d.keypadHaptics),
            t9Search = p.getBoolean("t9", d.t9Search),
            incomingStyle = enumOr(p.getString("incoming_style", null), d.incomingStyle),
            flipToSilence = p.getBoolean("flip_silence", d.flipToSilence),
            proximity = p.getBoolean("proximity", d.proximity),
            vibrateOnConnect = p.getBoolean("vibrate_connect", d.vibrateOnConnect),
            vibrateOnEnd = p.getBoolean("vibrate_end", d.vibrateOnEnd),
            groupRecents = p.getBoolean("group_recents", d.groupRecents),
            tapRecentToCall = p.getBoolean("tap_recent_call", d.tapRecentToCall),
        )
    }

    /**
     * The theme older builds kept here, as a kit theme name; the look is now shared by all Centi
     * apps (centikit). Null when none was chosen.
     */
    fun legacyTheme(context: Context): String? {
        ensure(context)
        return when (val t = prefs?.getString("theme", null)) {
            "DARK" -> "NOTHING_DARK"
            "LIGHT" -> "NOTHING_LIGHT"
            "SYSTEM" -> "SYSTEM"
            else -> t
        }
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
        name?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: fallback
}

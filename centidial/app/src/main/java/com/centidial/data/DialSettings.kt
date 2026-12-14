package com.centidial.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode(val label: String, val description: String) {
    NOTHING_DARK("Nothing Dark", "Black, white and grey"),
    IRON_MAN("Iron Man", "Black, red and metallic gold"),
    NOTHING_LIGHT("Nothing Light", "White, grey and red"),
}

enum class AvatarStyle(val label: String) { PHOTO("Photo"), INITIALS("Initials") }

enum class OrbitStyle(val label: String, val description: String) {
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

enum class StartTab(val label: String) { DIALER("Dialer"), RECENTS("Recents") }

data class DialPrefs(
    val theme: ThemeMode = ThemeMode.IRON_MAN,
    val avatarStyle: AvatarStyle = AvatarStyle.PHOTO,
    val orbitStyle: OrbitStyle = OrbitStyle.HUD,
    val startTab: StartTab = StartTab.DIALER,
    /** Package of the separate Contacts app the Contacts button opens; null = detect it. */
    val contactsPackage: String? = null,
    val keypadTones: Boolean = true,
    val keypadHaptics: Boolean = true,
    val t9Search: Boolean = true,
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
            putString("theme", next.theme.name)
            putString("avatar", next.avatarStyle.name)
            putString("orbit_style", next.orbitStyle.name)
            putString("start_tab", next.startTab.name)
            putString("contacts_package", next.contactsPackage)
            putBoolean("keypad_tones", next.keypadTones)
            putBoolean("keypad_haptics", next.keypadHaptics)
            putBoolean("t9", next.t9Search)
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
            // Older builds stored System / Light / Dark.
            theme = when (val t = p.getString("theme", null)) {
                "DARK" -> ThemeMode.NOTHING_DARK
                "LIGHT" -> ThemeMode.NOTHING_LIGHT
                "SYSTEM", null -> d.theme
                else -> enumOr(t, d.theme)
            },
            avatarStyle = enumOr(p.getString("avatar", null), d.avatarStyle),
            // Older builds stored a plain on/off switch.
            orbitStyle = enumOr(p.getString("orbit_style", null), if (p.getBoolean("orbit", true)) d.orbitStyle else OrbitStyle.OFF),
            startTab = when (p.getString("start_tab", null)) {
                "RECENTS", "FAVOURITES", "CONTACTS" -> StartTab.RECENTS
                else -> StartTab.DIALER
            },
            contactsPackage = p.getString("contacts_package", null)?.takeIf { it.isNotBlank() },
            keypadTones = p.getBoolean("keypad_tones", d.keypadTones),
            keypadHaptics = p.getBoolean("keypad_haptics", d.keypadHaptics),
            t9Search = p.getBoolean("t9", d.t9Search),
            flipToSilence = p.getBoolean("flip_silence", d.flipToSilence),
            proximity = p.getBoolean("proximity", d.proximity),
            vibrateOnConnect = p.getBoolean("vibrate_connect", d.vibrateOnConnect),
            vibrateOnEnd = p.getBoolean("vibrate_end", d.vibrateOnEnd),
            groupRecents = p.getBoolean("group_recents", d.groupRecents),
            tapRecentToCall = p.getBoolean("tap_recent_call", d.tapRecentToCall),
        )
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
        name?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: fallback
}

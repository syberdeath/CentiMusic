package com.centi.contacts.data

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The same three themes as CentiDial, so the two apps look like one family. */
enum class ThemeMode(val label: String, val description: String) {
    NOTHING_DARK("Nothing Dark", "Black, white and grey"),
    IRON_MAN("Iron Man", "Black, red and metallic gold"),
    NOTHING_LIGHT("Nothing Light", "White, grey and red"),
}

enum class AvatarStyle(val label: String) { PHOTO("Photo"), INITIALS("Initials") }

enum class StartPage(val label: String) { CONTACTS("Contacts"), FAVOURITES("Favourites") }

/** What the call buttons do. */
enum class CallAction(val label: String, val description: String) {
    CALL("Call now", "Calls straight away through your phone app"),
    DIAL("Open in dialer", "Puts the number on the dialer's keypad first"),
}

@Immutable
data class Settings(
    val theme: ThemeMode = ThemeMode.IRON_MAN,
    val avatarStyle: AvatarStyle = AvatarStyle.PHOTO,
    val startPage: StartPage = StartPage.CONTACTS,
    val callAction: CallAction = CallAction.CALL,
    val sortByLastName: Boolean = false,
    val showNumbers: Boolean = true,
    val haptics: Boolean = true,
)

/** App settings, kept in SharedPreferences and exposed as a flow. */
class SettingsStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private fun read() = Settings(
        theme = enumOr(prefs.getString("theme2", null), ThemeMode.IRON_MAN),
        avatarStyle = enumOr(prefs.getString("avatar", null), AvatarStyle.PHOTO),
        startPage = enumOr(prefs.getString("start2", null), StartPage.CONTACTS),
        callAction = enumOr(prefs.getString("call", null), CallAction.CALL),
        sortByLastName = prefs.getBoolean("sort_last", false),
        showNumbers = prefs.getBoolean("numbers", true),
        haptics = prefs.getBoolean("haptics", true),
    )

    fun update(change: (Settings) -> Settings) {
        val next = change(_settings.value)
        prefs.edit()
            .putString("theme2", next.theme.name)
            .putString("avatar", next.avatarStyle.name)
            .putString("start2", next.startPage.name)
            .putString("call", next.callAction.name)
            .putBoolean("sort_last", next.sortByLastName)
            .putBoolean("numbers", next.showNumbers)
            .putBoolean("haptics", next.haptics)
            .apply()
        _settings.value = next
    }

    companion object {
        @Volatile private var instance: SettingsStore? = null
        fun get(context: Context): SettingsStore =
            instance ?: synchronized(this) { instance ?: SettingsStore(context).also { instance = it } }
    }
}

private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E {
    if (name == null) return fallback
    return runCatching { enumValueOf<E>(name) }.getOrDefault(fallback)
}

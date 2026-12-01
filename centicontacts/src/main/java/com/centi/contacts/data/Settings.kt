package com.centi.contacts.data

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class StartPage { PEOPLE, STARRED, KEYPAD }

@Immutable
data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val startPage: StartPage = StartPage.PEOPLE,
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
        theme = enumOr(prefs.getString("theme", null), ThemeMode.SYSTEM),
        startPage = enumOr(prefs.getString("start", null), StartPage.PEOPLE),
        sortByLastName = prefs.getBoolean("sort_last", false),
        showNumbers = prefs.getBoolean("numbers", true),
        haptics = prefs.getBoolean("haptics", true),
    )

    fun update(change: (Settings) -> Settings) {
        val next = change(_settings.value)
        prefs.edit()
            .putString("theme", next.theme.name)
            .putString("start", next.startPage.name)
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

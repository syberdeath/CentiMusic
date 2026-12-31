package com.centi.contacts.data

import android.content.Context
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class AvatarStyle(val label: String) { PHOTO("Photo"), INITIALS("Initials") }

enum class StartPage(val label: String) { CONTACTS("Contacts"), FAVOURITES("Favourites") }

/** What the call buttons do. */
enum class CallAction(val label: String, val description: String) {
    CALL("Call now", "Calls straight away through your phone app"),
    DIAL("Open in dialer", "Puts the number on the dialer's keypad first"),
}

@Immutable
data class Settings(
    val avatarStyle: AvatarStyle = AvatarStyle.PHOTO,
    val startPage: StartPage = StartPage.CONTACTS,
    val callAction: CallAction = CallAction.CALL,
    val sortByLastName: Boolean = false,
    val showNumbers: Boolean = true,
    val haptics: Boolean = true,
    val birthdayReminders: Boolean = true,
    val birthdayHour: Int = 9,
    val birthdayDayBefore: Boolean = false,
    /** Groups marked "Not the same person" (see DuplicateGroup.key). */
    val notDuplicates: Set<String> = emptySet(),
)

/** App settings, kept in SharedPreferences and exposed as a flow. */
class SettingsStore private constructor(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences("settings", Context.MODE_PRIVATE)
    private val _settings = MutableStateFlow(read())
    val settings: StateFlow<Settings> = _settings.asStateFlow()

    private fun read() = Settings(
        avatarStyle = enumOr(prefs.getString("avatar", null), AvatarStyle.PHOTO),
        startPage = enumOr(prefs.getString("start2", null), StartPage.CONTACTS),
        callAction = enumOr(prefs.getString("call", null), CallAction.CALL),
        sortByLastName = prefs.getBoolean("sort_last", false),
        showNumbers = prefs.getBoolean("numbers", true),
        haptics = prefs.getBoolean("haptics", true),
        birthdayReminders = prefs.getBoolean("birthdays", true),
        birthdayHour = prefs.getInt("birthday_hour", 9).coerceIn(0, 23),
        birthdayDayBefore = prefs.getBoolean("birthday_before", false),
        notDuplicates = prefs.getStringSet("not_duplicates", null).orEmpty().toSet(),
    )

    /** The theme older builds kept here; now the look is shared by all Centi apps (centikit). */
    val legacyTheme: String? get() = prefs.getString("theme2", null)

    /** Where the last new contact was saved (account name and type), offered again for the next. */
    var lastAccount: Pair<String?, String?>?
        get() = if (prefs.contains("account_set")) prefs.getString("account_name", null) to prefs.getString("account_type", null) else null
        set(value) {
            prefs.edit().putBoolean("account_set", true).putString("account_name", value?.first).putString("account_type", value?.second).apply()
        }

    fun update(change: (Settings) -> Settings) {
        val next = change(_settings.value)
        prefs.edit()
            .putString("avatar", next.avatarStyle.name)
            .putString("start2", next.startPage.name)
            .putString("call", next.callAction.name)
            .putBoolean("sort_last", next.sortByLastName)
            .putBoolean("numbers", next.showNumbers)
            .putBoolean("haptics", next.haptics)
            .putBoolean("birthdays", next.birthdayReminders)
            .putInt("birthday_hour", next.birthdayHour)
            .putBoolean("birthday_before", next.birthdayDayBefore)
            .putStringSet("not_duplicates", next.notDuplicates)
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

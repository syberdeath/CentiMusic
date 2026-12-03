package com.centimusic.messages.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode { SYSTEM, LIGHT, DARK }

enum class TextSize(val scale: Float, val label: String) { SMALL(0.9f, "Small"), DEFAULT(1f, "Default"), LARGE(1.15f, "Large") }

data class Settings(
    val theme: ThemeMode = ThemeMode.SYSTEM,
    val textSize: TextSize = TextSize.DEFAULT,
    /** Copy chips for recent codes in the inbox. */
    val codeChips: Boolean = true,
    /** −₹2,500 / +₹1,000 next to bank senders. */
    val bankAmounts: Boolean = true,
    val notifications: Boolean = true,
    /** "Copy 482913" button on code notifications. */
    val copyAction: Boolean = true,
    /** Remove code notifications after 10 minutes. */
    val autoClearCodes: Boolean = true,
    /** Show only the sender on the lock screen, never the text. */
    val hideOnLockScreen: Boolean = true,
)

/** Small preferences store shared by the UI and the SMS receiver. */
class AppSettings private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("centimessages_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<Settings> = _state.asStateFlow()
    val current: Settings get() = _state.value

    private fun read() = Settings(
        theme = enumOr(prefs.getString("theme", null), ThemeMode.SYSTEM),
        textSize = enumOr(prefs.getString("text_size", null), TextSize.DEFAULT),
        codeChips = prefs.getBoolean("code_chips", true),
        bankAmounts = prefs.getBoolean("bank_amounts", true),
        notifications = prefs.getBoolean("notifications", true),
        copyAction = prefs.getBoolean("copy_action", true),
        autoClearCodes = prefs.getBoolean("auto_clear_codes", true),
        hideOnLockScreen = prefs.getBoolean("hide_on_lock", true),
    )

    fun update(change: (Settings) -> Settings) {
        val s = change(_state.value)
        prefs.edit()
            .putString("theme", s.theme.name)
            .putString("text_size", s.textSize.name)
            .putBoolean("code_chips", s.codeChips)
            .putBoolean("bank_amounts", s.bankAmounts)
            .putBoolean("notifications", s.notifications)
            .putBoolean("copy_action", s.copyAction)
            .putBoolean("auto_clear_codes", s.autoClearCodes)
            .putBoolean("hide_on_lock", s.hideOnLockScreen)
            .apply()
        _state.value = s
    }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: fallback

    companion object {
        @Volatile private var instance: AppSettings? = null
        fun get(context: Context): AppSettings =
            instance ?: synchronized(this) { instance ?: AppSettings(context.applicationContext).also { instance = it } }
    }
}

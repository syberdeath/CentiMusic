package com.centimusic.messages.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The three looks, plus one that follows the phone's dark mode with the Nothing pair. */
enum class ThemeMode(val label: String) {
    IRON_MAN("Iron Man"),
    NOTHING_DARK("Nothing Dark"),
    NOTHING_LIGHT("Nothing Light"),
    SYSTEM("Follow system"),
}

/** Accent colours, as ARGB. MONO uses the text colour, so the app is pure black and white. */
enum class Accent(val label: String, val argb: Long, val darkText: Boolean = false, val lightArgb: Long = argb) {
    RED("Red", 0xFFFF2028, lightArgb = 0xFFE0141C),
    CYAN("Cyan", 0xFF2BD9FF, darkText = true, lightArgb = 0xFF0089A8),
    ORANGE("Orange", 0xFFFF6A1F),
    YELLOW("Yellow", 0xFFFFC414, darkText = true, lightArgb = 0xFFB07F00),
    GREEN("Green", 0xFF2BD46F, darkText = true, lightArgb = 0xFF128A43),
    BLUE("Blue", 0xFF3B7BFF),
    MONO("Mono", 0),
}

/** HOLO: dark bubble with an accent edge. SOLID: filled with the accent. */
enum class BubbleStyle(val label: String) { HOLO("Outline"), SOLID("Filled") }

enum class TextSize(val scale: Float, val label: String) { SMALL(0.9f, "Small"), DEFAULT(1f, "Default"), LARGE(1.15f, "Large") }

data class Settings(
    val theme: ThemeMode = ThemeMode.IRON_MAN,
    val textSize: TextSize = TextSize.DEFAULT,
    val accent: Accent = Accent.RED,
    /** True black in dark themes, for OLED screens. */
    val pureBlack: Boolean = false,
    val bubbles: BubbleStyle = BubbleStyle.HOLO,
    /** Copy chips for recent codes in the inbox. */
    val codeChips: Boolean = true,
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
        theme = enumOr(prefs.getString("look", null), ThemeMode.IRON_MAN),
        textSize = enumOr(prefs.getString("text_size", null), TextSize.DEFAULT),
        accent = enumOr(prefs.getString("accent_v2", null), Accent.RED),
        pureBlack = prefs.getBoolean("pure_black_v2", false),
        bubbles = enumOr(prefs.getString("bubbles", null), BubbleStyle.HOLO),
        codeChips = prefs.getBoolean("code_chips", true),
        notifications = prefs.getBoolean("notifications", true),
        copyAction = prefs.getBoolean("copy_action", true),
        autoClearCodes = prefs.getBoolean("auto_clear_codes", true),
        hideOnLockScreen = prefs.getBoolean("hide_on_lock", true),
    )

    fun update(change: (Settings) -> Settings) {
        val s = change(_state.value)
        prefs.edit()
            .putString("look", s.theme.name)
            .putString("text_size", s.textSize.name)
            .putString("accent_v2", s.accent.name)
            .putBoolean("pure_black_v2", s.pureBlack)
            .putString("bubbles", s.bubbles.name)
            .putBoolean("code_chips", s.codeChips)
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

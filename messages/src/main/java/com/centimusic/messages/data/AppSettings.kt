package com.centimusic.messages.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** HOLO: dark bubble with an accent edge. SOLID: filled with the accent. */
enum class BubbleStyle(val label: String) { HOLO("Outline"), SOLID("Filled") }

enum class TextSize(val scale: Float, val label: String) { SMALL(0.9f, "Small"), DEFAULT(1f, "Default"), LARGE(1.15f, "Large") }

data class Settings(
    val textSize: TextSize = TextSize.DEFAULT,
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
    /** Hold a text for a few seconds so it can be undone. */
    val undoSend: Boolean = true,
    /** Texts kept to send again with a tap. */
    val savedReplies: List<String> = DEFAULT_REPLIES,
)

val DEFAULT_REPLIES = listOf("On my way", "Running 10 minutes late", "Can't talk now. What's up?", "Thank you!")

/** Small preferences store shared by the UI and the SMS receiver. */
class AppSettings private constructor(context: Context) {
    private val prefs = context.getSharedPreferences("centimessages_settings", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(read())
    val state: StateFlow<Settings> = _state.asStateFlow()
    val current: Settings get() = _state.value

    private fun read() = Settings(
        textSize = enumOr(prefs.getString("text_size", null), TextSize.DEFAULT),
        bubbles = enumOr(prefs.getString("bubbles", null), BubbleStyle.HOLO),
        codeChips = prefs.getBoolean("code_chips", true),
        notifications = prefs.getBoolean("notifications", true),
        copyAction = prefs.getBoolean("copy_action", true),
        autoClearCodes = prefs.getBoolean("auto_clear_codes", true),
        hideOnLockScreen = prefs.getBoolean("hide_on_lock", true),
        undoSend = prefs.getBoolean("undo_send", true),
        savedReplies = prefs.getString("saved_replies", null)?.let { json ->
            runCatching { org.json.JSONArray(json).let { a -> List(a.length()) { a.getString(it) } } }.getOrNull()
        } ?: DEFAULT_REPLIES,
    )

    fun update(change: (Settings) -> Settings) {
        val s = change(_state.value)
        prefs.edit()
            .putString("text_size", s.textSize.name)
            .putString("bubbles", s.bubbles.name)
            .putBoolean("code_chips", s.codeChips)
            .putBoolean("notifications", s.notifications)
            .putBoolean("copy_action", s.copyAction)
            .putBoolean("auto_clear_codes", s.autoClearCodes)
            .putBoolean("hide_on_lock", s.hideOnLockScreen)
            .putBoolean("undo_send", s.undoSend)
            .putString("saved_replies", org.json.JSONArray(s.savedReplies).toString())
            .apply()
        _state.value = s
    }

    /**
     * The theme, accent and pure black chosen before the look was shared with CentiDial and
     * CentiContact, as kit names; null when never chosen.
     */
    val legacyLook: Triple<String, String?, Boolean>?
        get() = prefs.getString("look", null)?.let { Triple(it, prefs.getString("accent_v2", null), prefs.getBoolean("pure_black_v2", false)) }

    private inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
        enumValues<E>().firstOrNull { it.name == name } ?: fallback

    companion object {
        @Volatile private var instance: AppSettings? = null
        fun get(context: Context): AppSettings =
            instance ?: synchronized(this) { instance ?: AppSettings(context.applicationContext).also { instance = it } }
    }
}

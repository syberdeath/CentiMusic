package com.centikeys.keyboard

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.io.File

/** Words the user typed again after a correction was undone: they are never corrected any more. */
object KeptWords {
    private const val MAX = 1_000
    private var words: LinkedHashSet<String>? = null

    private fun prefs(context: Context) = context.applicationContext.getSharedPreferences("kept_words", Context.MODE_PRIVATE)

    fun get(context: Context): Set<String> =
        words ?: LinkedHashSet(prefs(context).getString("words", null).orEmpty().split(' ').filter { it.isNotEmpty() }).also { words = it }

    fun add(context: Context, word: String) {
        get(context)
        val all = words ?: return
        all += word.lowercase()
        while (all.size > MAX) all.remove(all.first())
        prefs(context).edit().putString("words", all.joinToString(" ")).apply()
    }

    fun clear(context: Context) {
        words = LinkedHashSet()
        prefs(context).edit().clear().apply()
    }
}

/** Short words that type a longer text, such as "addr" for an address. Kept on this phone only. */
object Shortcuts {
    const val MAX_NAME = 20
    const val MAX_TEXT = 500
    private var loaded = false
    private val _all = MutableStateFlow<Map<String, String>>(emptyMap())

    fun state(context: Context): StateFlow<Map<String, String>> {
        if (!loaded) {
            loaded = true
            _all.value = runCatching {
                val json = JSONObject(file(context).takeIf { it.exists() }?.readText() ?: "{}")
                json.keys().asSequence().associateWith(json::getString).toSortedMap()
            }.getOrDefault(emptyMap())
        }
        return _all
    }

    /** What [word] stands for, however it is capitalised; null when it is no shortcut. */
    fun expand(context: Context, word: String): String? = state(context).value[word.lowercase()]

    /** A shortcut is one word: spaces and other signs are dropped. */
    fun clean(name: String): String = name.filter { it.isLetterOrDigit() }.lowercase().take(MAX_NAME)

    fun put(context: Context, name: String, text: String) {
        val key = clean(name)
        if (key.isEmpty() || text.isBlank()) return
        save(context, state(context).value + (key to text.trim().take(MAX_TEXT)))
    }

    fun remove(context: Context, name: String) = save(context, state(context).value - name)

    private fun save(context: Context, all: Map<String, String>) {
        _all.value = all.toSortedMap()
        runCatching { file(context).writeText(JSONObject(all).toString()) }
    }

    // Addresses and the like are personal: phone backups skip this folder.
    private fun file(context: Context) = File(context.applicationContext.noBackupFilesDir, "shortcuts.json")
}

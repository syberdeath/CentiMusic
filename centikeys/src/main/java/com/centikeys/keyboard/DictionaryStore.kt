package com.centikeys.keyboard

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * The one [PersonalDictionary] for the app process (keyboard and settings share it), kept in the
 * app's private files. Used from the main thread; saving happens in the background.
 */
object DictionaryStore {
    private val dictionary = PersonalDictionary()
    private var loaded = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var saveJob: Job? = null
    private val _count = MutableStateFlow(0)

    /** How many words are remembered (for the settings screen). */
    val count: StateFlow<Int> get() = _count

    fun get(context: Context): PersonalDictionary {
        if (!loaded) {
            loaded = true
            runCatching { file(context).takeIf { it.exists() }?.readText() }.getOrNull()?.let(dictionary::load)
            _count.value = dictionary.size
        }
        return dictionary
    }

    fun learn(context: Context, word: String) {
        get(context).learn(word)
        _count.value = dictionary.size
        save(context)
    }

    fun clear(context: Context) {
        get(context).clear()
        _count.value = 0
        save(context, now = true)
    }

    private fun save(context: Context, now: Boolean = false) {
        val app = context.applicationContext
        saveJob?.cancel()
        saveJob = scope.launch {
            if (!now) delay(3_000)
            val text = dictionary.serialize()
            withContext(Dispatchers.IO) { runCatching { file(app).writeText(text) } }
        }
    }

    private fun file(context: Context) = File(context.applicationContext.filesDir, "dictionary.txt")
}

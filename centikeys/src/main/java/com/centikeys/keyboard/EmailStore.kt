package com.centikeys.keyboard

import android.content.Context
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.File

/**
 * The one [EmailMemory] for the app process (keyboard and settings share it), kept in a private file
 * that phone backups skip. Used from the main thread; saving happens in the background.
 */
object EmailStore {
    private val memory = EmailMemory()
    private var loaded = false
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val saving = Mutex()
    private val _emails = MutableStateFlow<List<String>>(emptyList())

    /** The remembered addresses, latest first (for the settings screen). */
    val emails: StateFlow<List<String>> get() = _emails

    fun get(context: Context): EmailMemory {
        if (!loaded) {
            loaded = true
            runCatching { file(context).takeIf { it.exists() }?.readText() }.getOrNull()?.let(memory::load)
            _emails.value = memory.all
        }
        return memory
    }

    fun learn(context: Context, address: String) = change(context) { learn(address) }

    fun remove(context: Context, address: String) = change(context) { remove(address) }

    fun clear(context: Context) = change(context) { clear() }

    private fun change(context: Context, edit: EmailMemory.() -> Unit) {
        get(context).edit()
        _emails.value = memory.all
        latest = memory.serialize()
        val target = file(context)
        // Each save writes the newest text, so the order they run in doesn't matter.
        scope.launch { saving.withLock { runCatching { target.writeText(latest) } } }
    }

    @Volatile private var latest = ""

    private fun file(context: Context) = File(context.applicationContext.noBackupFilesDir, "emails.txt")
}

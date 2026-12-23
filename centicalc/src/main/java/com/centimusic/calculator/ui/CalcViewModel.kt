package com.centimusic.calculator.ui

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.lifecycle.AndroidViewModel
import com.centimusic.calculator.engine.AngleMode
import com.centimusic.calculator.engine.CalcState
import com.centimusic.calculator.engine.Calculator
import com.centimusic.calculator.engine.HistoryEntry
import com.centimusic.calculator.engine.Key
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

enum class Mode(val label: String) { BASIC("Basic"), SCIENTIFIC("Scientific"), CONVERT("Convert"), TOOLS("Tools") }

enum class Page { CALCULATOR, HISTORY, SETTINGS }

data class Options(val mode: Mode = Mode.BASIC, val haptics: Boolean = true, val keepAwake: Boolean = false)

/** Holds the calculator state; everything but the sum being typed survives restarts. */
class CalcViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs: SharedPreferences = app.getSharedPreferences("centicalc", Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(
        CalcState(
            angle = if (prefs.getString(KEY_ANGLE, null) == AngleMode.RAD.name) AngleMode.RAD else AngleMode.DEG,
            history = loadHistory(),
            memory = prefs.getString(KEY_MEMORY, null)?.toDoubleOrNull(),
        ),
    )
    val state: StateFlow<CalcState> = _state.asStateFlow()

    private val _options = MutableStateFlow(
        Options(
            // The earlier version only remembered whether the scientific keys were open.
            mode = prefs.getString(KEY_MODE, null)?.let { saved -> Mode.entries.find { it.name == saved } }
                ?: if (prefs.getBoolean(KEY_SCI, false)) Mode.SCIENTIFIC else Mode.BASIC,
            haptics = prefs.getBoolean(KEY_HAPTICS, true),
            keepAwake = prefs.getBoolean(KEY_AWAKE, false),
        ),
    )
    val options: StateFlow<Options> = _options.asStateFlow()

    private val _page = MutableStateFlow(Page.CALCULATOR)
    val page: StateFlow<Page> = _page.asStateFlow()

    fun press(key: Key) {
        val before = _state.value
        val after = Calculator.reduce(before, key)
        _state.value = after
        if (after.history !== before.history) saveHistory(after.history)
        if (after.angle != before.angle) prefs.edit { putString(KEY_ANGLE, after.angle.name) }
        if (after.memory != before.memory) prefs.edit { putString(KEY_MEMORY, after.memory?.toString()) }
    }

    fun recall(entry: HistoryEntry) {
        _state.update { Calculator.recall(it, entry) }
        toCalculator()
    }

    /** Puts a number from the converter or a tool into the calculator and goes there. */
    fun use(token: String) {
        press(Key.Number(token))
        toCalculator()
    }

    private fun toCalculator() {
        open(Page.CALCULATOR)
        if (_options.value.mode.ordinal > Mode.SCIENTIFIC.ordinal) setOptions { it.copy(mode = Mode.BASIC) }
    }

    fun clearHistory() {
        _state.update { it.copy(history = emptyList()) }
        saveHistory(emptyList())
    }

    fun removeFromHistory(entry: HistoryEntry) {
        _state.update { s -> s.copy(history = s.history.filterNot { it === entry }) }
        saveHistory(_state.value.history)
    }

    fun setAngle(angle: AngleMode) { if (_state.value.angle != angle) press(Key.ToggleAngle) }

    fun setOptions(change: (Options) -> Options) {
        val o = change(_options.value)
        _options.value = o
        prefs.edit {
            putString(KEY_MODE, o.mode.name)
            putBoolean(KEY_HAPTICS, o.haptics)
            putBoolean(KEY_AWAKE, o.keepAwake)
        }
    }

    fun open(page: Page) { _page.value = page }

    /** What was typed last in the converter and tools, by name. */
    fun saved(name: String, default: String): String = prefs.getString("form_$name", null) ?: default
    fun save(name: String, value: String) = prefs.edit { putString("form_$name", value) }

    private fun loadHistory(): List<HistoryEntry> =
        prefs.getString(KEY_HISTORY, null).orEmpty().lines().mapNotNull { line ->
            val parts = line.split(SEP)
            if (parts.size == 3) HistoryEntry(parts[0], parts[1], parts[2]) else null
        }

    private fun saveHistory(history: List<HistoryEntry>) = prefs.edit {
        putString(KEY_HISTORY, history.joinToString("\n") { listOf(it.expression, it.result, it.resultToken).joinToString(SEP) })
    }

    private companion object {
        const val KEY_HISTORY = "history"
        const val KEY_ANGLE = "angle"
        const val KEY_SCI = "scientific"
        const val KEY_MODE = "mode"
        const val KEY_MEMORY = "memory"
        const val KEY_HAPTICS = "haptics"
        const val KEY_AWAKE = "keep_awake"
        const val SEP = "\u001F" // unit separator: never typed on the keypad
    }
}

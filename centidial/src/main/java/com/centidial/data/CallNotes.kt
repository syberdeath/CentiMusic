package com.centidial.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

data class CallNote(val at: Long, val text: String)

/** What was written down after calls, by number. Kept only on this phone. */
object CallNotes {
    private const val MAX_PER_NUMBER = 20
    private var prefs: SharedPreferences? = null
    private val _state = MutableStateFlow<Map<String, List<CallNote>>>(emptyMap())

    /** The same person whether the number is written with or without the country code. */
    fun key(number: String): String = PhoneText.normalize(number).let { if (it.length >= 7) it.takeLast(9) else it }

    /** Notes by [key], newest first. */
    fun state(context: Context): StateFlow<Map<String, List<CallNote>>> {
        ensure(context)
        return _state.asStateFlow()
    }

    fun latest(context: Context, number: String): CallNote? = state(context).value[key(number)]?.firstOrNull()

    fun add(context: Context, number: String, text: String, at: Long = System.currentTimeMillis()) {
        val clean = text.trim()
        if (clean.isEmpty() || key(number).isEmpty()) return
        change(context, number) { (listOf(CallNote(at, clean)) + it).take(MAX_PER_NUMBER) }
    }

    fun remove(context: Context, number: String, note: CallNote) = change(context, number) { it - note }

    private fun change(context: Context, number: String, edit: (List<CallNote>) -> List<CallNote>) {
        ensure(context)
        val next = _state.value.toMutableMap()
        val notes = edit(next[key(number)].orEmpty())
        if (notes.isEmpty()) next -= key(number) else next[key(number)] = notes
        _state.value = next
        val json = JSONObject()
        next.forEach { (k, list) -> json.put(k, JSONArray(list.map { JSONObject().put("at", it.at).put("text", it.text) })) }
        prefs?.edit()?.putString("notes", json.toString())?.apply()
    }

    @Synchronized
    private fun ensure(context: Context) {
        if (prefs != null) return
        val p = context.applicationContext.getSharedPreferences("call_notes", Context.MODE_PRIVATE)
        prefs = p
        _state.value = runCatching {
            val json = JSONObject(p.getString("notes", null) ?: "{}")
            json.keys().asSequence().associateWith { k ->
                val list = json.getJSONArray(k)
                List(list.length()) { i -> list.getJSONObject(i).let { CallNote(it.getLong("at"), it.getString("text")) } }
            }
        }.getOrDefault(emptyMap())
    }
}

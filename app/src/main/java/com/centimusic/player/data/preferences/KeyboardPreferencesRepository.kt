package com.centimusic.player.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.centimusic.player.keyboard.KeyboardPalette
import com.centimusic.player.keyboard.KeyboardPalettes
import com.centimusic.player.keyboard.KeyboardSettings
import com.centimusic.player.keyboard.KeyboardThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.keyboardDataStore: DataStore<Preferences> by preferencesDataStore(name = "keyboard")

/**
 * Keyboard (CentiKeys) settings in their own DataStore file. The keyboard service and the app run in
 * the same process and share one instance through [com.centimusic.player.AppContainer], so a theme
 * applied in settings reaches an open keyboard at once.
 */
class KeyboardPreferencesRepository(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme")
        val background = intPreferencesKey("custom_background")
        val key = intPreferencesKey("custom_key")
        val text = intPreferencesKey("custom_text")
        val accent = intPreferencesKey("custom_accent")
        val border = intPreferencesKey("custom_border")
        val haptics = booleanPreferencesKey("haptics")
        val numberRow = booleanPreferencesKey("number_row")
        val suggestions = booleanPreferencesKey("suggestions")
    }

    val settings: Flow<KeyboardSettings> = context.keyboardDataStore.data.map { p ->
        val d = KeyboardPalettes.CustomDefault
        KeyboardSettings(
            theme = p[Keys.theme]?.let { runCatching { KeyboardThemeId.valueOf(it) }.getOrNull() } ?: KeyboardThemeId.NOTHING,
            custom = KeyboardPalette(
                background = p[Keys.background] ?: d.background,
                key = p[Keys.key] ?: d.key,
                keyText = p[Keys.text] ?: d.keyText,
                accent = p[Keys.accent] ?: d.accent,
                border = p[Keys.border] ?: d.border,
            ),
            haptics = p[Keys.haptics] ?: true,
            numberRow = p[Keys.numberRow] ?: false,
            suggestions = p[Keys.suggestions] ?: true,
        )
    }.distinctUntilChanged()

    /** Saves the chosen theme and, together with it, the custom colours. */
    suspend fun applyTheme(theme: KeyboardThemeId, custom: KeyboardPalette) = context.keyboardDataStore.edit {
        it[Keys.theme] = theme.name
        it[Keys.background] = custom.background
        it[Keys.key] = custom.key
        it[Keys.text] = custom.keyText
        it[Keys.accent] = custom.accent
        it[Keys.border] = custom.border
    }

    suspend fun setHaptics(value: Boolean) = context.keyboardDataStore.edit { it[Keys.haptics] = value }
    suspend fun setNumberRow(value: Boolean) = context.keyboardDataStore.edit { it[Keys.numberRow] = value }
    suspend fun setSuggestions(value: Boolean) = context.keyboardDataStore.edit { it[Keys.suggestions] = value }
}

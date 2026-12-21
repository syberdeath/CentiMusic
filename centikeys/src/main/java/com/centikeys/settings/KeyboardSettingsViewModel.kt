package com.centikeys.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.centikeys.keyboard.ColorSlot
import com.centikeys.keyboard.KeyboardPalette
import com.centikeys.keyboard.KeyboardPalettes
import com.centikeys.keyboard.KeyboardPreferencesRepository
import com.centikeys.keyboard.KeyboardSettings
import com.centikeys.keyboard.KeyboardThemeId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class KeyboardSettingsUi(
    val loaded: Boolean = false,
    /** What the keyboard uses now. */
    val saved: KeyboardSettings = KeyboardSettings(),
    /** Theme picked on this screen, shown in the preview until applied. */
    val selected: KeyboardThemeId = saved.theme,
    /** Custom colours being edited. */
    val custom: KeyboardPalette = saved.custom,
) {
    val palette: KeyboardPalette get() = selected.palette(custom)

    /** Something differs from what's saved, so "Apply theme" has work to do. */
    val dirty: Boolean get() = loaded && (selected != saved.theme || custom != saved.custom)
}

class KeyboardSettingsViewModel(private val repo: KeyboardPreferencesRepository) : ViewModel() {
    private val selection = MutableStateFlow<KeyboardThemeId?>(null)
    private val customDraft = MutableStateFlow<KeyboardPalette?>(null)

    val state: StateFlow<KeyboardSettingsUi> = combine(repo.settings, selection, customDraft) { saved, sel, custom ->
        KeyboardSettingsUi(loaded = true, saved = saved, selected = sel ?: saved.theme, custom = custom ?: saved.custom)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KeyboardSettingsUi())

    init {
        // When the saved theme changes (applied here, or picked from the keyboard's theme panel),
        // drop the unapplied pick so the screen shows what the keyboard actually uses.
        viewModelScope.launch {
            repo.settings
                .map { it.theme to it.custom }
                .distinctUntilChanged()
                .drop(1)
                .collect {
                    selection.value = null
                    customDraft.value = null
                }
        }
    }

    fun select(theme: KeyboardThemeId) {
        selection.value = theme
    }

    /**
     * Changes one colour. Editing while a built-in theme is selected starts a custom theme from that
     * theme's colours, so "tweak Nothing's accent" is one tap.
     */
    fun setColor(slot: ColorSlot, color: Int) {
        val current = state.value
        val base = if (current.selected == KeyboardThemeId.CUSTOM) current.custom else current.palette.copy(glow = false, dotted = false, multicolor = false, edgeGlow = false, armorFrame = false, coreColor = 0, plated = false, glint = 0)
        customDraft.value = base.with(slot, color)
        selection.value = KeyboardThemeId.CUSTOM
    }

    fun resetCustom() {
        customDraft.value = KeyboardPalettes.CustomDefault
    }

    /** Saves the selected theme; the keyboard picks it up immediately. */
    fun apply(onDone: () -> Unit) {
        val s = state.value
        viewModelScope.launch {
            repo.applyTheme(s.selected, s.custom)
            selection.value = null
            customDraft.value = null
            onDone()
        }
    }

    fun setKeySound(v: com.centikeys.keyboard.KeySound) {
        viewModelScope.launch { repo.setKeySound(v) }
    }
    fun setPressStyle(v: com.centikeys.keyboard.PressStyle) {
        viewModelScope.launch { repo.setPressStyle(v) }
    }
    fun setKeyFont(v: com.centikeys.keyboard.KeyFont) {
        viewModelScope.launch { repo.setKeyFont(v) }
    }
    fun setLearnWords(v: Boolean) {
        viewModelScope.launch { repo.setLearnWords(v) }
    }
    fun setHaptics(v: Boolean) {
        viewModelScope.launch { repo.setHaptics(v) }
    }
    fun setNumberRow(v: Boolean) {
        viewModelScope.launch { repo.setNumberRow(v) }
    }
    fun setPlateText(title: String, tag: String, tagline: String, spaceLabel: String) {
        viewModelScope.launch { repo.setPlateText(title, tag, tagline, spaceLabel) }
    }
    fun markUpdatesSeen(count: Int) {
        viewModelScope.launch { repo.setSeenUpdates(count) }
    }
    fun setHudEffects(v: com.centikeys.keyboard.HudEffects) {
        viewModelScope.launch { repo.setHudEffects(v) }
    }
    fun setBootAnimation(v: Boolean) {
        viewModelScope.launch { repo.setBootAnimation(v) }
    }
    fun setKeyboardMode(v: com.centikeys.keyboard.KeyboardMode) {
        viewModelScope.launch { repo.setKeyboardMode(v) }
    }
    fun setOneHandedRight(v: Boolean) {
        viewModelScope.launch { repo.setOneHandedRight(v) }
    }
    fun setKeyShape(v: com.centikeys.keyboard.KeyShape) {
        viewModelScope.launch { repo.setKeyShape(v) }
    }
    fun setGlyphStyle(v: com.centikeys.keyboard.GlyphStyle) {
        viewModelScope.launch { repo.setGlyphStyle(v) }
    }
    fun setBorderStyle(v: com.centikeys.keyboard.BorderStyle) {
        viewModelScope.launch { repo.setBorderStyle(v) }
    }
    fun setNumberPad(v: Boolean) {
        viewModelScope.launch { repo.setNumberPad(v) }
    }
    fun setLayout(v: com.centikeys.keyboard.LetterLayout) {
        viewModelScope.launch { repo.setLayout(v) }
    }
    fun setToolbarText(v: String) {
        viewModelScope.launch { repo.setToolbarText(v) }
    }
    fun setGlyphLight(v: Boolean) {
        viewModelScope.launch { repo.setGlyphLight(v) }
    }
    fun setBackgroundImage(v: Boolean) {
        viewModelScope.launch { repo.setBackgroundImage(v) }
    }
    fun setBackgroundDim(v: Int) {
        viewModelScope.launch { repo.setBackgroundDim(v) }
    }
    fun setBackgroundBlur(v: Boolean) {
        viewModelScope.launch { repo.setBackgroundBlur(v) }
    }
    fun setBottomSpace(v: Int) {
        viewModelScope.launch { repo.setBottomSpace(v) }
    }
    fun setKeyPopup(v: Boolean) {
        viewModelScope.launch { repo.setKeyPopup(v) }
    }
    fun setHeightPercent(v: Int) {
        viewModelScope.launch { repo.setHeightPercent(v) }
    }
    fun setSuggestions(v: Boolean) {
        viewModelScope.launch { repo.setSuggestions(v) }
    }
}

package com.centikeys.keyboard

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.centikeys.keyboard.KeyboardPalette
import com.centikeys.keyboard.KeyboardPalettes
import com.centikeys.keyboard.KeyboardSettings
import com.centikeys.keyboard.KeyboardThemeId
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

private val Context.keyboardDataStore: DataStore<Preferences> by preferencesDataStore(name = "keyboard")

/**
 * Keyboard settings in DataStore. The keyboard service and the settings screen run in the same
 * process and share one DataStore, so a theme applied in settings reaches an open keyboard at once.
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
        val heightPercent = intPreferencesKey("height_percent")
        val keyPopup = booleanPreferencesKey("key_popup")
        val bottomSpace = intPreferencesKey("bottom_space")
        val glyphLight = booleanPreferencesKey("glyph_light")
        val backgroundImage = booleanPreferencesKey("background_image")
        val backgroundVersion = longPreferencesKey("background_version")
        val backgroundDim = intPreferencesKey("background_dim")
        val backgroundBlur = booleanPreferencesKey("background_blur")
        val toolbarText = stringPreferencesKey("toolbar_text")
        val layout = stringPreferencesKey("letter_layout")
        val numberPad = booleanPreferencesKey("number_pad")
        // Key shape and borders are kept per theme; the custom theme's are part of the theme itself.
        fun shapeOf(theme: KeyboardThemeId) = stringPreferencesKey("key_shape_${theme.name}")
        fun bordersOf(theme: KeyboardThemeId) = stringPreferencesKey("key_borders_${theme.name}")
        val bootAnimation = booleanPreferencesKey("boot_animation")
        val hudFrame = booleanPreferencesKey("hud_frame")
        val seenUpdates = intPreferencesKey("seen_updates")
        val headerTitle = stringPreferencesKey("header_title")
        val headerTag = stringPreferencesKey("header_tag")
        val headerTagline = stringPreferencesKey("header_tagline")
        val spaceLabel = stringPreferencesKey("space_label")
        val hudReactor = booleanPreferencesKey("hud_reactor")
        val hudShockwave = booleanPreferencesKey("hud_shockwave")
        val hudTrail = booleanPreferencesKey("hud_trail")
        val hudTerminal = booleanPreferencesKey("hud_terminal")
        val hudGlitch = booleanPreferencesKey("hud_glitch")
        val hudCurved = booleanPreferencesKey("hud_curved")
        val keyboardMode = stringPreferencesKey("keyboard_mode")
        val oneHandedRight = booleanPreferencesKey("one_handed_right")
        val floatX = androidx.datastore.preferences.core.floatPreferencesKey("float_x")
        val floatY = androidx.datastore.preferences.core.floatPreferencesKey("float_y")
        val glyphStyle = stringPreferencesKey("glyph_style")
        val recentEmoji = stringPreferencesKey("recent_emoji")
        val keySound = stringPreferencesKey("key_sound")
        val pressStyle = stringPreferencesKey("press_style")
        val keyFont = stringPreferencesKey("key_font")
        val learnWords = booleanPreferencesKey("learn_words")
        val autocorrect = booleanPreferencesKey("autocorrect")
        val swipeTyping = booleanPreferencesKey("swipe_typing")
        val rememberEmails = booleanPreferencesKey("remember_emails")
    }

    private val styledThemes = KeyboardThemeId.entries - KeyboardThemeId.CUSTOM

    val settings: Flow<KeyboardSettings> = context.keyboardDataStore.data.map { p ->
        val d = KeyboardPalettes.CustomDefault
        KeyboardSettings(
            theme = p[Keys.theme]?.let { runCatching { KeyboardThemeId.valueOf(it) }.getOrNull() } ?: KeyboardThemeId.CENTIMUSIC,
            custom = KeyboardPalette(
                background = p[Keys.background] ?: d.background,
                key = p[Keys.key] ?: d.key,
                keyText = p[Keys.text] ?: d.keyText,
                accent = p[Keys.accent] ?: d.accent,
                border = p[Keys.border] ?: d.border,
                shape = shapeOrNull(p[Keys.shapeOf(KeyboardThemeId.CUSTOM)]) ?: d.shape,
                borders = bordersOrNull(p[Keys.bordersOf(KeyboardThemeId.CUSTOM)]) ?: d.borders,
            ),
            haptics = p[Keys.haptics] ?: true,
            numberRow = p[Keys.numberRow] ?: false,
            suggestions = p[Keys.suggestions] ?: true,
            keyPopup = p[Keys.keyPopup] ?: true,
            glyphLight = p[Keys.glyphLight] ?: true,
            backgroundImage = p[Keys.backgroundImage] ?: false,
            backgroundVersion = p[Keys.backgroundVersion] ?: 0L,
            backgroundDim = (p[Keys.backgroundDim] ?: 45).coerceIn(0, 90),
            backgroundBlur = p[Keys.backgroundBlur] ?: true,
            toolbarText = p[Keys.toolbarText] ?: KeyboardSettings.DEFAULT_TOOLBAR_TEXT,
            numberPad = p[Keys.numberPad] ?: true,
            bootAnimation = p[Keys.bootAnimation] ?: true,
            headerTitle = p[Keys.headerTitle] ?: "CENTI",
            headerTag = p[Keys.headerTag] ?: "CORE",
            headerTagline = p[Keys.headerTagline] ?: "BUILT DIFFERENT. TYPED FASTER.",
            spaceLabel = p[Keys.spaceLabel] ?: "CENTI SYSTEMS",
            seenUpdates = p[Keys.seenUpdates] ?: 0,
            hudEffects = HudEffects(
                frame = p[Keys.hudFrame] ?: true,
                reactor = p[Keys.hudReactor] ?: true,
                shockwave = p[Keys.hudShockwave] ?: true,
                trail = p[Keys.hudTrail] ?: true,
                terminal = p[Keys.hudTerminal] ?: true,
                glitch = p[Keys.hudGlitch] ?: true,
                curved = p[Keys.hudCurved] ?: true,
            ),
            keyboardMode = p[Keys.keyboardMode]?.let { runCatching { KeyboardMode.valueOf(it) }.getOrNull() } ?: KeyboardMode.FULL,
            oneHandedRight = p[Keys.oneHandedRight] ?: true,
            keySound = p[Keys.keySound]?.let { runCatching { KeySound.valueOf(it) }.getOrNull() } ?: KeySound.OFF,
            pressStyle = p[Keys.pressStyle]?.let { runCatching { PressStyle.valueOf(it) }.getOrNull() } ?: PressStyle.SINK,
            keyFont = p[Keys.keyFont]?.let { runCatching { KeyFont.valueOf(it) }.getOrNull() } ?: KeyFont.DOT,
            learnWords = p[Keys.learnWords] ?: true,
            autocorrect = p[Keys.autocorrect] ?: true,
            swipeTyping = p[Keys.swipeTyping] ?: true,
            rememberEmails = p[Keys.rememberEmails] ?: true,
            floatX = (p[Keys.floatX] ?: 0.08f).coerceIn(0f, 1f),
            floatY = (p[Keys.floatY] ?: 0.25f).coerceIn(0f, 1f),
            shapes = styledThemes.mapNotNull { id -> shapeOrNull(p[Keys.shapeOf(id)])?.let { id to it } }.toMap(),
            borders = styledThemes.mapNotNull { id -> bordersOrNull(p[Keys.bordersOf(id)])?.let { id to it } }.toMap(),
            glyphStyle = p[Keys.glyphStyle]?.let { runCatching { GlyphStyle.valueOf(it) }.getOrNull() } ?: GlyphStyle.RIPPLE,
            layout = p[Keys.layout]?.let { runCatching { LetterLayout.valueOf(it) }.getOrNull() } ?: LetterLayout.QWERTY,
            bottomSpace = (p[Keys.bottomSpace] ?: KeyboardSettings.AUTO_BOTTOM_SPACE)
                .coerceIn(KeyboardSettings.AUTO_BOTTOM_SPACE, KeyboardSettings.MAX_BOTTOM_SPACE),
            heightPercent = (p[Keys.heightPercent] ?: KeyboardSettings.DEFAULT_HEIGHT)
                .coerceIn(KeyboardSettings.MIN_HEIGHT, KeyboardSettings.MAX_HEIGHT),
            recentEmoji = p[Keys.recentEmoji]?.split(' ')?.filter { it.isNotEmpty() } ?: emptyList(),
        )
    }.distinctUntilChanged()

    private fun shapeOrNull(name: String?) = KeyShape.entries.firstOrNull { it.name == name }
    private fun bordersOrNull(name: String?) = BorderStyle.entries.firstOrNull { it.name == name }

    /** Saves the chosen theme and, together with it, the custom colours. */
    suspend fun applyTheme(theme: KeyboardThemeId, custom: KeyboardPalette) = context.keyboardDataStore.edit {
        it[Keys.theme] = theme.name
        it[Keys.background] = custom.background
        it[Keys.key] = custom.key
        it[Keys.text] = custom.keyText
        it[Keys.accent] = custom.accent
        it[Keys.border] = custom.border
        it[Keys.shapeOf(KeyboardThemeId.CUSTOM)] = custom.shape.name
        it[Keys.bordersOf(KeyboardThemeId.CUSTOM)] = custom.borders.name
    }

    suspend fun setHaptics(value: Boolean) = context.keyboardDataStore.edit { it[Keys.haptics] = value }
    suspend fun setNumberRow(value: Boolean) = context.keyboardDataStore.edit { it[Keys.numberRow] = value }
    suspend fun setSuggestions(value: Boolean) = context.keyboardDataStore.edit { it[Keys.suggestions] = value }
    suspend fun setBottomSpace(value: Int) = context.keyboardDataStore.edit {
        it[Keys.bottomSpace] = value.coerceIn(KeyboardSettings.AUTO_BOTTOM_SPACE, KeyboardSettings.MAX_BOTTOM_SPACE)
    }
    suspend fun setPlateText(title: String, tag: String, tagline: String, spaceLabel: String) = context.keyboardDataStore.edit {
        it[Keys.headerTitle] = title.take(16)
        it[Keys.headerTag] = tag.take(12)
        it[Keys.headerTagline] = tagline.take(40)
        it[Keys.spaceLabel] = spaceLabel.take(18)
    }
    suspend fun setSeenUpdates(count: Int) = context.keyboardDataStore.edit { it[Keys.seenUpdates] = count }
    suspend fun setHudEffects(value: HudEffects) = context.keyboardDataStore.edit {
        it[Keys.hudFrame] = value.frame
        it[Keys.hudReactor] = value.reactor
        it[Keys.hudShockwave] = value.shockwave
        it[Keys.hudTrail] = value.trail
        it[Keys.hudTerminal] = value.terminal
        it[Keys.hudGlitch] = value.glitch
        it[Keys.hudCurved] = value.curved
    }
    suspend fun setBootAnimation(value: Boolean) = context.keyboardDataStore.edit { it[Keys.bootAnimation] = value }
    suspend fun setKeyboardMode(value: KeyboardMode) = context.keyboardDataStore.edit { it[Keys.keyboardMode] = value.name }
    suspend fun setOneHandedRight(value: Boolean) = context.keyboardDataStore.edit { it[Keys.oneHandedRight] = value }
    suspend fun setFloatPosition(x: Float, y: Float) = context.keyboardDataStore.edit {
        it[Keys.floatX] = x.coerceIn(0f, 1f)
        it[Keys.floatY] = y.coerceIn(0f, 1f)
    }
    suspend fun setKeyShape(theme: KeyboardThemeId, value: KeyShape) = context.keyboardDataStore.edit { it[Keys.shapeOf(theme)] = value.name }
    suspend fun setGlyphStyle(value: GlyphStyle) = context.keyboardDataStore.edit { it[Keys.glyphStyle] = value.name }
    suspend fun setBorderStyle(theme: KeyboardThemeId, value: BorderStyle) = context.keyboardDataStore.edit { it[Keys.bordersOf(theme)] = value.name }

    /** Back to the shape and borders [theme] was designed with. */
    suspend fun resetKeyStyle(theme: KeyboardThemeId) = context.keyboardDataStore.edit {
        it.remove(Keys.shapeOf(theme))
        it.remove(Keys.bordersOf(theme))
    }
    suspend fun setNumberPad(value: Boolean) = context.keyboardDataStore.edit { it[Keys.numberPad] = value }
    suspend fun setLayout(value: LetterLayout) = context.keyboardDataStore.edit { it[Keys.layout] = value.name }
    suspend fun setToolbarText(value: String) = context.keyboardDataStore.edit {
        it[Keys.toolbarText] = value.replace('\n', ' ').take(KeyboardSettings.MAX_TOOLBAR_TEXT)
    }
    suspend fun setKeySound(value: KeySound) = context.keyboardDataStore.edit { it[Keys.keySound] = value.name }
    suspend fun setPressStyle(value: PressStyle) = context.keyboardDataStore.edit { it[Keys.pressStyle] = value.name }
    suspend fun setKeyFont(value: KeyFont) = context.keyboardDataStore.edit { it[Keys.keyFont] = value.name }
    suspend fun setAutocorrect(value: Boolean) = context.keyboardDataStore.edit { it[Keys.autocorrect] = value }
    suspend fun setSwipeTyping(value: Boolean) = context.keyboardDataStore.edit { it[Keys.swipeTyping] = value }
    suspend fun setRememberEmails(value: Boolean) = context.keyboardDataStore.edit { it[Keys.rememberEmails] = value }
    suspend fun setLearnWords(value: Boolean) = context.keyboardDataStore.edit { it[Keys.learnWords] = value }
    suspend fun setGlyphLight(value: Boolean) = context.keyboardDataStore.edit { it[Keys.glyphLight] = value }

    /** Turns the photo background on (after a new photo was saved) or off. */
    suspend fun setBackgroundImage(enabled: Boolean) = context.keyboardDataStore.edit {
        it[Keys.backgroundImage] = enabled
        if (enabled) it[Keys.backgroundVersion] = System.currentTimeMillis()
    }
    suspend fun setBackgroundDim(value: Int) = context.keyboardDataStore.edit { it[Keys.backgroundDim] = value.coerceIn(0, 90) }
    suspend fun setBackgroundBlur(value: Boolean) = context.keyboardDataStore.edit { it[Keys.backgroundBlur] = value }

    suspend fun setKeyPopup(value: Boolean) = context.keyboardDataStore.edit { it[Keys.keyPopup] = value }
    suspend fun setHeightPercent(value: Int) = context.keyboardDataStore.edit {
        it[Keys.heightPercent] = value.coerceIn(KeyboardSettings.MIN_HEIGHT, KeyboardSettings.MAX_HEIGHT)
    }
    suspend fun addRecentEmoji(emoji: String) = context.keyboardDataStore.edit {
        val current = it[Keys.recentEmoji]?.split(' ')?.filter { e -> e.isNotEmpty() } ?: emptyList()
        it[Keys.recentEmoji] = EmojiData.addRecent(current, emoji).joinToString(" ")
    }
}

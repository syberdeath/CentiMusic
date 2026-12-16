package com.centimusic.player.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.centimusic.player.data.media.SongSort
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The four CentiMusic personalities. Each has its own UI, layouts and visualizers. */
enum class ThemeMode(val label: String, val description: String) {
    DARK("Dark", "Nothing OS minimalism: black, white and dots"),
    LIGHT("Light", "Elegant premium minimalism in warm white"),
    JARVIS("JARVIS", "Futuristic AI reactor with red neon HUD"),
    REGGAE("Reggae", "Roots, dub and vinyl in red, gold and green");

    companion object {
        val DEFAULT = JARVIS

        /** Older versions saved SYSTEM/DARK/LIGHT; SYSTEM showed the red HUD look, now JARVIS. */
        fun fromSaved(name: String?): ThemeMode = when (name) {
            null, "SYSTEM" -> DEFAULT
            else -> entries.firstOrNull { it.name == name } ?: DEFAULT
        }
    }
}

data class UserPreferences(
    val themeMode: ThemeMode = ThemeMode.DEFAULT,
    val songSort: SongSort = SongSort.TITLE,
    /** Restore shuffle/repeat between sessions; otherwise start every session with both off. */
    val rememberPlaybackModes: Boolean = true,
    val shuffleEnabled: Boolean = false,
    val repeatMode: Int = 0,
    val resumeLastQueue: Boolean = true,
    val pauseOnDisconnect: Boolean = true,
    val skipSilence: Boolean = false,
    /** Fade between songs, in seconds; 0 = off (gapless). */
    val fadeSeconds: Int = 0,
    val ignoreShortTracks: Boolean = true,
    /** Collapse the same song stored more than once into a single entry. */
    val hideDuplicates: Boolean = true,
    /**
     * Visualizer picked for each theme (only that theme's own styles); a theme missing here uses
     * its default visualizer.
     */
    val pulseStyles: Map<ThemeMode, PulseStyle> = emptyMap(),
    val pulseEnabled: Boolean = true,
    /** Animation intensity, 0.5..1.5 (speed and size of motion). */
    val pulseIntensity: Float = 1f,
    /** How strongly the visualizer reacts to the audio, 0.5..2. */
    val pulseSensitivity: Float = 1f,
    /** Battery-friendly mode: 30 fps and lighter particle effects. */
    val pulseBatterySaver: Boolean = false,
    /** Folders (relative paths) left out of the library, e.g. WhatsApp audio or recordings. */
    val hiddenFolders: Set<String> = emptySet(),
    val splashChoice: SplashChoice = SplashChoice.SURPRISE,
    /** Name used in the launch greeting ("Good evening, Vincent"). */
    val greetingName: String = "Vincent",
    /** Day (yyyy-DDD) the full launch animation last played; later launches that day are quick. */
    val lastFullSplashDay: String = "",
    /** Play the full launch animation every time instead of the quick one after the first launch of the day. */
    val alwaysFullSplash: Boolean = false,
    /** Now Playing shows the artwork as a round Glyph-style dot matrix instead of the photo. */
    val glyphArtwork: Boolean = false,
    /** Nothing (Dark) theme: show artwork in black and white. */
    val monochromeArt: Boolean = false,
) {
    /** The current theme's chosen visualizer, or null for its default. */
    val pulseStyle: PulseStyle? get() = pulseStyles[themeMode]
}

/** Playback position bookkeeping for queue restoration. */
data class ResumePoint(val index: Int, val positionMs: Long)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class PreferencesRepository(private val context: Context) {
    private object Keys {
        val theme = stringPreferencesKey("theme_mode")
        val sort = stringPreferencesKey("song_sort")
        val rememberModes = booleanPreferencesKey("remember_playback_modes")
        val shuffle = booleanPreferencesKey("shuffle")
        val repeat = intPreferencesKey("repeat_mode")
        val resume = booleanPreferencesKey("resume_last_queue")
        val pauseOnDisconnect = booleanPreferencesKey("pause_on_disconnect")
        val skipSilence = booleanPreferencesKey("skip_silence")
        val fadeSeconds = intPreferencesKey("fade_seconds")
        val ignoreShort = booleanPreferencesKey("ignore_short_tracks")
        val hideDuplicates = booleanPreferencesKey("hide_duplicates")
        val pulseStyle = stringPreferencesKey("pulse_style")
        fun pulseStyleFor(theme: ThemeMode) = stringPreferencesKey("pulse_style_${theme.name}")
        val pulseEnabled = booleanPreferencesKey("pulse_enabled")
        val pulseIntensity = floatPreferencesKey("pulse_intensity")
        val pulseSensitivity = floatPreferencesKey("pulse_sensitivity")
        val pulseBattery = booleanPreferencesKey("pulse_battery_saver")
        val hiddenFolders = stringSetPreferencesKey("hidden_folders")
        val splashChoice = stringPreferencesKey("splash_choice")
        val greetingName = stringPreferencesKey("greeting_name")
        val lastFullSplashDay = stringPreferencesKey("last_full_splash_day")
        val alwaysFullSplash = booleanPreferencesKey("always_full_splash")
        val glyphArtwork = booleanPreferencesKey("glyph_artwork")
        val monochromeArt = booleanPreferencesKey("monochrome_art")
        val resumeIndex = intPreferencesKey("resume_index")
        val resumePosition = longPreferencesKey("resume_position")
    }

    val preferences: Flow<UserPreferences> = context.dataStore.data.map { p ->
        UserPreferences(
            themeMode = ThemeMode.fromSaved(p[Keys.theme]),
            songSort = p[Keys.sort]?.let { runCatching { SongSort.valueOf(it) }.getOrNull() } ?: SongSort.TITLE,
            rememberPlaybackModes = p[Keys.rememberModes] ?: true,
            shuffleEnabled = p[Keys.shuffle] ?: false,
            repeatMode = p[Keys.repeat] ?: 0,
            resumeLastQueue = p[Keys.resume] ?: true,
            pauseOnDisconnect = p[Keys.pauseOnDisconnect] ?: true,
            skipSilence = p[Keys.skipSilence] ?: false,
            fadeSeconds = p[Keys.fadeSeconds] ?: 0,
            ignoreShortTracks = p[Keys.ignoreShort] ?: true,
            hideDuplicates = p[Keys.hideDuplicates] ?: true,
            pulseStyles = ThemeMode.entries.mapNotNull { theme ->
                val raw = p[Keys.pulseStyleFor(theme)]
                // Before per-theme choices there was one shared one: keep it for its own theme.
                val style = if (raw != null) PulseStyle.fromSaved(raw) else PulseStyle.fromSaved(p[Keys.pulseStyle])
                style?.takeIf { it.family == theme }?.let { theme to it }
            }.toMap(),
            pulseEnabled = p[Keys.pulseEnabled] ?: true,
            pulseIntensity = p[Keys.pulseIntensity] ?: 1f,
            pulseSensitivity = p[Keys.pulseSensitivity] ?: 1f,
            pulseBatterySaver = p[Keys.pulseBattery] ?: false,
            hiddenFolders = p[Keys.hiddenFolders] ?: emptySet(),
            splashChoice = p[Keys.splashChoice]?.let { runCatching { SplashChoice.valueOf(it) }.getOrNull() } ?: SplashChoice.SURPRISE,
            greetingName = p[Keys.greetingName] ?: "Vincent",
            lastFullSplashDay = p[Keys.lastFullSplashDay] ?: "",
            alwaysFullSplash = p[Keys.alwaysFullSplash] ?: false,
            glyphArtwork = p[Keys.glyphArtwork] ?: false,
            monochromeArt = p[Keys.monochromeArt] ?: false,
        )
    }

    suspend fun current(): UserPreferences = preferences.first()

    suspend fun setThemeMode(mode: ThemeMode) = context.dataStore.edit { it[Keys.theme] = mode.name }
    suspend fun setSongSort(sort: SongSort) = context.dataStore.edit { it[Keys.sort] = sort.name }
    suspend fun setRememberPlaybackModes(value: Boolean) = context.dataStore.edit { it[Keys.rememberModes] = value }
    suspend fun setResumeLastQueue(value: Boolean) = context.dataStore.edit { it[Keys.resume] = value }
    suspend fun setPauseOnDisconnect(value: Boolean) = context.dataStore.edit { it[Keys.pauseOnDisconnect] = value }
    suspend fun setSkipSilence(value: Boolean) = context.dataStore.edit { it[Keys.skipSilence] = value }
    suspend fun setFadeSeconds(value: Int) = context.dataStore.edit { it[Keys.fadeSeconds] = value }
    suspend fun setIgnoreShortTracks(value: Boolean) = context.dataStore.edit { it[Keys.ignoreShort] = value }
    suspend fun setHideDuplicates(value: Boolean) = context.dataStore.edit { it[Keys.hideDuplicates] = value }
    /** null = follow the theme. */
    /** Saves [theme]'s visualizer; null (or a style from another theme) means the theme's default. */
    suspend fun setPulseStyle(theme: ThemeMode, style: PulseStyle?) = context.dataStore.edit {
        it[Keys.pulseStyleFor(theme)] = style?.takeIf { s -> s.family == theme }?.name ?: PulseStyle.FOLLOW_THEME
    }
    suspend fun setPulseEnabled(value: Boolean) = context.dataStore.edit { it[Keys.pulseEnabled] = value }
    suspend fun setPulseIntensity(value: Float) = context.dataStore.edit { it[Keys.pulseIntensity] = value.coerceIn(0.5f, 1.5f) }
    suspend fun setPulseSensitivity(value: Float) = context.dataStore.edit { it[Keys.pulseSensitivity] = value.coerceIn(0.5f, 2f) }
    suspend fun setPulseBatterySaver(value: Boolean) = context.dataStore.edit { it[Keys.pulseBattery] = value }
    suspend fun setSplashChoice(value: SplashChoice) = context.dataStore.edit { it[Keys.splashChoice] = value.name }
    suspend fun setGreetingName(value: String) = context.dataStore.edit { it[Keys.greetingName] = value.trim() }
    suspend fun setLastFullSplashDay(value: String) = context.dataStore.edit { it[Keys.lastFullSplashDay] = value }
    suspend fun setAlwaysFullSplash(value: Boolean) = context.dataStore.edit { it[Keys.alwaysFullSplash] = value }
    suspend fun setGlyphArtwork(value: Boolean) = context.dataStore.edit { it[Keys.glyphArtwork] = value }
    suspend fun setMonochromeArt(value: Boolean) = context.dataStore.edit { it[Keys.monochromeArt] = value }
    suspend fun setFolderHidden(folder: String, hidden: Boolean) = context.dataStore.edit {
        val current = it[Keys.hiddenFolders] ?: emptySet()
        it[Keys.hiddenFolders] = if (hidden) current + folder else current - folder
    }

    suspend fun savePlaybackModes(shuffle: Boolean, repeatMode: Int) = context.dataStore.edit {
        it[Keys.shuffle] = shuffle
        it[Keys.repeat] = repeatMode
    }

    suspend fun saveResumePoint(point: ResumePoint) = context.dataStore.edit {
        it[Keys.resumeIndex] = point.index
        it[Keys.resumePosition] = point.positionMs
    }

    suspend fun resumePoint(): ResumePoint {
        val p = context.dataStore.data.first()
        return ResumePoint(p[Keys.resumeIndex] ?: 0, p[Keys.resumePosition] ?: 0L)
    }
}

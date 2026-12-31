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
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/** The twenty-three CentiMusic personalities, Nothing first. Each has its own UI, layouts and visualizers. */
enum class ThemeMode(val label: String, val description: String) {
    NOTHING_DARK("Nothing Dark", "Dot-matrix type, pure black, white dots and one red light"),
    NOTHING_LIGHT("Nothing Light", "Dot-matrix type on clean white paper with a red dot"),
    CLOVER("Clover", "A lucky clover in fine sage lines on deep leaf green"),
    WALLPAPER("Wallpaper", "Material You: colors taken from your wallpaper, light or dark with your phone"),
    DARK("Dark", "Emo / Gothic: a red moon, falling petals and glowing red"),
    LIGHT("Light", "Japanese minimalism: sakura, mountains and calm white"),
    JARVIS("JARVIS", "Futuristic AI reactor with red neon HUD"),
    REGGAE("Reggae", "Roots, dub and vinyl in red, gold and green"),
    NEON("Neon", "Synthwave nights: magenta and cyan glow over a retro grid"),
    CAFE("Lo-fi Café", "Coffee browns and cream, a rainy window and a steaming mug"),
    GALAXY("Galaxy", "Nebula purples and star blues, planets and orbiting moons"),
    JAZZ("Jazz Noir", "A smoky club in black, gold and deep wine, spinning vinyl"),
    OCEAN("Ocean", "Teal sea and sand, waves that move with the music"),
    ARCADE("Retro Arcade", "8-bit pixels, CRT glow and a cabinet screen for your cover"),
    SYNTH("Synthwave Sunset", "An 80s dusk: striped sun, palms and a glowing grid"),
    FOREST("Enchanted Forest", "Moss, pines, fireflies and a hollow tree for your cover"),
    WINTER("Winter Wonderland", "Icy blue and snow, a cosy cabin and a snow globe"),
    CASSETTE("Cassette Walkman", "90s beige plastic, spinning reels and chunky keys"),
    ROCK("Rock Stage", "Black and red, amp stacks, spotlights and lightning"),
    GRAFFITI("Street Graffiti", "A brick wall, spray paint, drips and a boombox"),
    KAWAII("Kawaii Pastel", "Candy pink and mint, clouds, rainbows and hearts"),
    WESTERN("Desert Western", "Dusk over the mesas, cacti and a wanted poster"),
    CLASSICAL("Classical Concert Hall", "Velvet and gilt, a chandelier and a framed painting");

    companion object {
        /** New installs start on Nothing Dark; saved choices are kept. */
        val DEFAULT = NOTHING_DARK

        /** Older versions saved SYSTEM/DARK/LIGHT; SYSTEM showed the red HUD look, now JARVIS. */
        fun fromSaved(name: String?): ThemeMode = when (name) {
            null -> DEFAULT
            "SYSTEM" -> JARVIS
            else -> entries.firstOrNull { it.name == name } ?: DEFAULT
        }
    }
}

/** Where the lock screen pulse sits, as a share of the screen's height. */
/** [y] is where the top of the player sits, as a share of the screen's height. */
enum class LockPulsePosition(val label: String, val y: Float) {
    TOP("Top", 0.25f),
    /** Clear of the media card above it, on the lock screens that show one. */
    MIDDLE("Middle", 0.435f),
    /** As low as the fingerprint button lets it. */
    BOTTOM("Bottom", 1f),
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
    /** Pulse on/off for each theme; a theme missing here has it on. */
    val pulseEnabledBy: Map<ThemeMode, Boolean> = emptyMap(),
    /** Animation intensity for each theme, 0.5..1.5 (speed and size of motion); default 1. */
    val pulseIntensityBy: Map<ThemeMode, Float> = emptyMap(),
    /** How strongly each theme's visualizer reacts to the audio, 0.5..2; default 1. */
    val pulseSensitivityBy: Map<ThemeMode, Float> = emptyMap(),
    /** Battery-friendly mode for each theme: 30 fps and lighter particle effects; default off. */
    val pulseBatterySaverBy: Map<ThemeMode, Boolean> = emptyMap(),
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
    /** Sound settings applied by the playback service to the player's own audio session. */
    val equalizer: EqualizerSettings = EqualizerSettings(),
    /** Folder of .lrc files (a system folder permission), or empty. */
    val lyricsFolder: String = "",
    val lockPulsePosition: LockPulsePosition = LockPulsePosition.MIDDLE,
    /** Hide Android's own player while CentiMusic's is on the lock screen (needs root). */
    val lockHidesSystemPlayer: Boolean = true,
) {
    /** The current theme's chosen visualizer, or null for its default. */
    val pulseStyle: PulseStyle? get() = pulseStyles[themeMode]

    /** The current theme's own Pulse settings: changing them never touches another theme's. */
    val pulseEnabled: Boolean get() = pulseEnabledBy[themeMode] ?: true
    val pulseIntensity: Float get() = pulseIntensityBy[themeMode] ?: 1f
    val pulseSensitivity: Float get() = pulseSensitivityBy[themeMode] ?: 1f
    val pulseBatterySaver: Boolean get() = pulseBatterySaverBy[themeMode] ?: false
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
        // Shared settings from before each theme had its own; read only as the starting value.
        val pulseEnabled = booleanPreferencesKey("pulse_enabled")
        val pulseIntensity = floatPreferencesKey("pulse_intensity")
        val pulseSensitivity = floatPreferencesKey("pulse_sensitivity")
        val pulseBattery = booleanPreferencesKey("pulse_battery_saver")
        fun pulseEnabledFor(theme: ThemeMode) = booleanPreferencesKey("pulse_enabled_${theme.name}")
        fun pulseIntensityFor(theme: ThemeMode) = floatPreferencesKey("pulse_intensity_${theme.name}")
        fun pulseSensitivityFor(theme: ThemeMode) = floatPreferencesKey("pulse_sensitivity_${theme.name}")
        fun pulseBatteryFor(theme: ThemeMode) = booleanPreferencesKey("pulse_battery_saver_${theme.name}")
        val hiddenFolders = stringSetPreferencesKey("hidden_folders")
        val splashChoice = stringPreferencesKey("splash_choice")
        val greetingName = stringPreferencesKey("greeting_name")
        val lastFullSplashDay = stringPreferencesKey("last_full_splash_day")
        val alwaysFullSplash = booleanPreferencesKey("always_full_splash")
        val glyphArtwork = booleanPreferencesKey("glyph_artwork")
        val monochromeArt = booleanPreferencesKey("monochrome_art")
        val eqEnabled = booleanPreferencesKey("eq_enabled")
        val eqPreset = stringPreferencesKey("eq_preset")
        val eqGains = stringPreferencesKey("eq_gains")
        val eqBass = floatPreferencesKey("eq_bass_boost")
        val eqVirtualizer = floatPreferencesKey("eq_virtualizer")
        val lyricsFolder = stringPreferencesKey("lyrics_folder")
        val lockPulsePosition = stringPreferencesKey("lock_pulse_position")
        val lockHidesSystem = booleanPreferencesKey("lock_hides_system_player")
        val resumeIndex = intPreferencesKey("resume_index")
        val resumePosition = longPreferencesKey("resume_position")
    }

    /** What was chosen, with the day's or the night's theme on top when those take turns. */
    val preferences: Flow<UserPreferences> = com.centi.kit.look.LookStore.get(context).let { store ->
        combine(chosen, store.look, store.dayNight) { p, look, auto -> if (auto.on) p.copy(themeMode = look.theme.music() ?: p.themeMode) else p }
    }

    private val chosen: Flow<UserPreferences> get() = context.dataStore.data.map { p ->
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
            pulseEnabledBy = ThemeMode.entries.associateWith { p[Keys.pulseEnabledFor(it)] ?: p[Keys.pulseEnabled] ?: true },
            pulseIntensityBy = ThemeMode.entries.associateWith { p[Keys.pulseIntensityFor(it)] ?: p[Keys.pulseIntensity] ?: 1f },
            pulseSensitivityBy = ThemeMode.entries.associateWith { p[Keys.pulseSensitivityFor(it)] ?: p[Keys.pulseSensitivity] ?: 1f },
            pulseBatterySaverBy = ThemeMode.entries.associateWith { p[Keys.pulseBatteryFor(it)] ?: p[Keys.pulseBattery] ?: false },
            hiddenFolders = p[Keys.hiddenFolders] ?: emptySet(),
            splashChoice = p[Keys.splashChoice]?.let { runCatching { SplashChoice.valueOf(it) }.getOrNull() } ?: SplashChoice.SURPRISE,
            greetingName = p[Keys.greetingName] ?: "Vincent",
            lastFullSplashDay = p[Keys.lastFullSplashDay] ?: "",
            alwaysFullSplash = p[Keys.alwaysFullSplash] ?: false,
            glyphArtwork = p[Keys.glyphArtwork] ?: false,
            monochromeArt = p[Keys.monochromeArt] ?: false,
            equalizer = EqualizerSettings(
                enabled = p[Keys.eqEnabled] ?: false,
                preset = EqPreset.fromSaved(p[Keys.eqPreset]),
                gains = EqualizerSettings.parseGains(p[Keys.eqGains]),
                bassBoost = p[Keys.eqBass] ?: 0f,
                virtualizer = p[Keys.eqVirtualizer] ?: 0f,
            ),
            lyricsFolder = p[Keys.lyricsFolder] ?: "",
            lockHidesSystemPlayer = p[Keys.lockHidesSystem] ?: true,
            lockPulsePosition = LockPulsePosition.entries.firstOrNull { it.name == p[Keys.lockPulsePosition] } ?: LockPulsePosition.MIDDLE,
        )
    }

    suspend fun current(): UserPreferences = preferences.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        val look = com.centi.kit.look.LookStore.get(context)
        if (look.dayNight.value.on) {
            look.update { it.copy(theme = mode.kit()) }
            return
        }
        context.dataStore.edit { it[Keys.theme] = mode.name }
        shareTheme(mode)
    }

    /**
     * Hands CentiMusic's theme to CentiDial, CentiContact and CentiMessage, which wear the same
     * four themes. Only a change (or the first share) is stamped, so a theme picked later in one
     * of those apps stands until CentiMusic's theme changes again.
     */
    fun shareTheme(mode: ThemeMode) {
        runCatching {
            val store = com.centi.kit.look.LookStore.get(context)
            // Day and night themes are shared as such, not as whichever is worn now.
            if (store.dayNight.value.on) return@runCatching
            store.share(mode.kit())
        }
    }
    suspend fun setSongSort(sort: SongSort) = context.dataStore.edit { it[Keys.sort] = sort.name }
    suspend fun setRememberPlaybackModes(value: Boolean) = context.dataStore.edit { it[Keys.rememberModes] = value }
    suspend fun setResumeLastQueue(value: Boolean) = context.dataStore.edit { it[Keys.resume] = value }
    suspend fun setPauseOnDisconnect(value: Boolean) = context.dataStore.edit { it[Keys.pauseOnDisconnect] = value }
    suspend fun setSkipSilence(value: Boolean) = context.dataStore.edit { it[Keys.skipSilence] = value }
    suspend fun setFadeSeconds(value: Int) = context.dataStore.edit { it[Keys.fadeSeconds] = value }
    suspend fun setIgnoreShortTracks(value: Boolean) = context.dataStore.edit { it[Keys.ignoreShort] = value }
    suspend fun setHideDuplicates(value: Boolean) = context.dataStore.edit { it[Keys.hideDuplicates] = value }
    /** Saves [theme]'s visualizer; null (or a style from another theme) means the theme's default. */
    suspend fun setPulseStyle(theme: ThemeMode, style: PulseStyle?) = context.dataStore.edit {
        it[Keys.pulseStyleFor(theme)] = style?.takeIf { s -> s.family == theme }?.name ?: PulseStyle.FOLLOW_THEME
    }
    suspend fun setPulseEnabled(theme: ThemeMode, value: Boolean) = context.dataStore.edit { it[Keys.pulseEnabledFor(theme)] = value }
    suspend fun setPulseIntensity(theme: ThemeMode, value: Float) = context.dataStore.edit { it[Keys.pulseIntensityFor(theme)] = value.coerceIn(0.5f, 1.5f) }
    suspend fun setPulseSensitivity(theme: ThemeMode, value: Float) = context.dataStore.edit { it[Keys.pulseSensitivityFor(theme)] = value.coerceIn(0.5f, 2f) }
    suspend fun setPulseBatterySaver(theme: ThemeMode, value: Boolean) = context.dataStore.edit { it[Keys.pulseBatteryFor(theme)] = value }
    suspend fun setSplashChoice(value: SplashChoice) = context.dataStore.edit { it[Keys.splashChoice] = value.name }
    suspend fun setGreetingName(value: String) = context.dataStore.edit { it[Keys.greetingName] = value.trim() }
    suspend fun setLastFullSplashDay(value: String) = context.dataStore.edit { it[Keys.lastFullSplashDay] = value }
    suspend fun setAlwaysFullSplash(value: Boolean) = context.dataStore.edit { it[Keys.alwaysFullSplash] = value }
    suspend fun setGlyphArtwork(value: Boolean) = context.dataStore.edit { it[Keys.glyphArtwork] = value }
    suspend fun setLyricsFolder(value: String) = context.dataStore.edit { it[Keys.lyricsFolder] = value }
    suspend fun setLockHidesSystemPlayer(value: Boolean) = context.dataStore.edit { it[Keys.lockHidesSystem] = value }
    suspend fun setLockPulsePosition(value: LockPulsePosition) = context.dataStore.edit { it[Keys.lockPulsePosition] = value.name }
    suspend fun setMonochromeArt(value: Boolean) = context.dataStore.edit { it[Keys.monochromeArt] = value }
    suspend fun setFolderHidden(folder: String, hidden: Boolean) = context.dataStore.edit {
        val current = it[Keys.hiddenFolders] ?: emptySet()
        it[Keys.hiddenFolders] = if (hidden) current + folder else current - folder
    }

    suspend fun setEqualizerEnabled(value: Boolean) = context.dataStore.edit { it[Keys.eqEnabled] = value }

    /** Picks a preset and loads its band gains. */
    suspend fun setEqualizerPreset(preset: EqPreset) = context.dataStore.edit {
        it[Keys.eqPreset] = preset.name
        if (preset != EqPreset.CUSTOM) it[Keys.eqGains] = EqualizerSettings.formatGains(preset.gains)
    }

    /** Moves one band; the sound becomes the Custom preset. */
    suspend fun setEqualizerBand(band: Int, db: Float) = context.dataStore.edit {
        val gains = EqualizerSettings.parseGains(it[Keys.eqGains]).toMutableList()
        if (band in gains.indices) gains[band] = db.coerceIn(-EqualizerSettings.MAX_DB, EqualizerSettings.MAX_DB)
        it[Keys.eqGains] = EqualizerSettings.formatGains(gains)
        it[Keys.eqPreset] = EqPreset.CUSTOM.name
    }

    suspend fun setBassBoost(value: Float) = context.dataStore.edit { it[Keys.eqBass] = value.coerceIn(0f, 1f) }
    suspend fun setVirtualizer(value: Float) = context.dataStore.edit { it[Keys.eqVirtualizer] = value.coerceIn(0f, 1f) }

    /** The settings that belong in a backup, by kind. What only makes sense on this phone is left out. */
    private object BackedUp {
        val flags = with(Keys) {
            listOf(
                rememberModes, shuffle, resume, pauseOnDisconnect, skipSilence, ignoreShort, hideDuplicates,
                pulseEnabled, pulseBattery, alwaysFullSplash, glyphArtwork, monochromeArt, eqEnabled,
            ) + ThemeMode.entries.flatMap { listOf(pulseEnabledFor(it), pulseBatteryFor(it)) }
        }.associateBy { it.name }
        val numbers = mapOf(Keys.repeat to 0..2, Keys.fadeSeconds to 0..8).mapKeys { it.key.name }
        val levels = with(Keys) {
            listOf(eqBass, eqVirtualizer).associate { it.name to 0f..1f } +
                (listOf(pulseIntensity) + ThemeMode.entries.map { pulseIntensityFor(it) }).associate { it.name to 0.5f..1.5f } +
                (listOf(pulseSensitivity) + ThemeMode.entries.map { pulseSensitivityFor(it) }).associate { it.name to 0.5f..2f }
        }
        val words = with(Keys) {
            listOf(theme, sort, pulseStyle, splashChoice, greetingName, eqPreset, eqGains, lockPulsePosition) + ThemeMode.entries.map { pulseStyleFor(it) }
        }.associateBy { it.name }
        val names: Set<String> = flags.keys + numbers.keys + levels.keys + words.keys + Keys.hiddenFolders.name
    }

    suspend fun exportSettings(): Map<String, Any> =
        context.dataStore.data.first().asMap().entries.filter { it.key.name in BackedUp.names }.associate { it.key.name to it.value }

    /**
     * Puts settings from a backup back. Only known names with the right kind of value are used, and
     * numbers are kept in range, so a damaged file can't leave settings the app can't read.
     */
    suspend fun importSettings(values: Map<String, Any>) {
        context.dataStore.edit { p ->
            values.forEach { (name, value) ->
                when (value) {
                    is Boolean -> BackedUp.flags[name]?.let { p[it] = value }
                    is Int -> BackedUp.numbers[name]?.let { p[intPreferencesKey(name)] = value.coerceIn(it) }
                    is Float -> BackedUp.levels[name]?.let { p[floatPreferencesKey(name)] = value.coerceIn(it) }
                    is String -> BackedUp.words[name]?.let { p[it] = value }
                    is Set<*> -> if (name == Keys.hiddenFolders.name) p[Keys.hiddenFolders] = value.filterIsInstance<String>().toSet()
                }
            }
        }
        shareTheme(current().themeMode)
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

/** The same theme by the name the other Centi apps use. */
fun ThemeMode.kit(): com.centi.kit.look.ThemeMode = when (this) {
    ThemeMode.DARK -> com.centi.kit.look.ThemeMode.EMO
    ThemeMode.LIGHT -> com.centi.kit.look.ThemeMode.ZEN
    ThemeMode.JARVIS -> com.centi.kit.look.ThemeMode.IRON_MAN
    ThemeMode.REGGAE -> com.centi.kit.look.ThemeMode.REGGAE
    ThemeMode.NOTHING_DARK -> com.centi.kit.look.ThemeMode.NOTHING_DARK
    ThemeMode.NOTHING_LIGHT -> com.centi.kit.look.ThemeMode.NOTHING_LIGHT
    ThemeMode.NEON -> com.centi.kit.look.ThemeMode.NEON
    ThemeMode.CAFE -> com.centi.kit.look.ThemeMode.CAFE
    ThemeMode.GALAXY -> com.centi.kit.look.ThemeMode.GALAXY
    ThemeMode.JAZZ -> com.centi.kit.look.ThemeMode.JAZZ
    ThemeMode.OCEAN -> com.centi.kit.look.ThemeMode.OCEAN
    ThemeMode.ARCADE -> com.centi.kit.look.ThemeMode.ARCADE
    ThemeMode.SYNTH -> com.centi.kit.look.ThemeMode.SYNTH
    ThemeMode.FOREST -> com.centi.kit.look.ThemeMode.FOREST
    ThemeMode.WINTER -> com.centi.kit.look.ThemeMode.WINTER
    ThemeMode.CASSETTE -> com.centi.kit.look.ThemeMode.CASSETTE
    ThemeMode.ROCK -> com.centi.kit.look.ThemeMode.ROCK
    ThemeMode.GRAFFITI -> com.centi.kit.look.ThemeMode.GRAFFITI
    ThemeMode.KAWAII -> com.centi.kit.look.ThemeMode.KAWAII
    ThemeMode.WESTERN -> com.centi.kit.look.ThemeMode.WESTERN
    ThemeMode.CLASSICAL -> com.centi.kit.look.ThemeMode.CLASSICAL
    ThemeMode.CLOVER -> com.centi.kit.look.ThemeMode.CLOVER
    ThemeMode.WALLPAPER -> com.centi.kit.look.ThemeMode.WALLPAPER
}

/** CentiMusic's own name for a shared theme; null for "Follow system", which it doesn't have. */
fun com.centi.kit.look.ThemeMode.music(): ThemeMode? = ThemeMode.entries.firstOrNull { it.kit() == this }

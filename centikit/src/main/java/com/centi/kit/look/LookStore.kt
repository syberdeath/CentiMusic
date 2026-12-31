package com.centi.kit.look

import android.app.AlarmManager
import android.app.PendingIntent
import android.os.Handler
import android.os.Looper
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.centi.kit.theme.CentiFont
import com.centi.kit.theme.FontChoice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

/**
 * The look shared by CentiDial, CentiContact and CentiMessage.
 *
 * Each app keeps its own copy with the time it was last changed. When an app comes to the front it
 * asks the other two (through their [LookProvider]) for theirs and takes the newest, so changing the
 * theme in one app changes it in all three. The provider is protected by a signature permission:
 * only apps signed with the same key can read it.
 */
class LookStore private constructor(context: Context) {
    private val app = context.applicationContext
    private val prefs = app.getSharedPreferences("centi_look", Context.MODE_PRIVATE)
    /** The look chosen here, whatever the hour. */
    private var chosen = read().also { CentiFont.choice = it.font }
    private val _dayNight = MutableStateFlow(readDayNight())
    private val _look = MutableStateFlow(worn())
    private val main = Handler(Looper.getMainLooper())
    private val turn = Runnable { tick(); arrangeNextTurn() }

    init { arrangeNextTurn() }

    /** The look to wear now: the chosen one, with the day's or the night's theme when those take turns. */
    val look: StateFlow<Look> = _look.asStateFlow()
    val current: Look get() { tick(); return _look.value }

    /** The day and night themes, shared by all the Centi apps. */
    val dayNight: StateFlow<DayNight> = _dayNight.asStateFlow()
    val dayNightStamp: Long get() = prefs.getLong(KEY_AUTO_STAMP, 0L)

    private fun minuteNow(): Int = java.time.LocalTime.now().let { it.hour * 60 + it.minute }

    private fun worn(): Look = _dayNight.value.let { if (it.on) chosen.copy(theme = it.themeAt(minuteNow())) else chosen }

    /** Changes to the theme whose turn it is, if that isn't worn yet. */
    fun tick() {
        val next = worn()
        if (next == _look.value) return
        _look.value = next
        arrangeNextTurn()
        announce(listOf(app.packageName))
    }

    /** An open app changes on the minute; widgets are woken by an alarm that may be a little late. */
    private fun arrangeNextTurn() {
        main.removeCallbacks(turn)
        val alarms = app.getSystemService(AlarmManager::class.java) ?: return
        val wake = PendingIntent.getBroadcast(
            app, 0x0D47, Intent(ACTION_LOOK_CHANGED).setPackage(app.packageName), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        if (!_dayNight.value.on) return alarms.cancel(wake)
        val wait = _dayNight.value.untilChange(minuteNow()) * 60_000L
        main.postDelayed(turn, wait)
        runCatching { alarms.set(AlarmManager.RTC, System.currentTimeMillis() + wait, wake) }
    }

    fun setDayNight(change: (DayNight) -> DayNight) {
        val next = change(_dayNight.value)
        if (next == _dayNight.value) return
        writeDayNight(next, System.currentTimeMillis())
        announce(PACKAGES)
    }

    private fun writeDayNight(next: DayNight, stamp: Long) {
        prefs.edit().putBoolean(KEY_AUTO, next.on).putString(KEY_DAY, next.day.name).putString(KEY_NIGHT, next.night.name)
            .putInt(KEY_DAY_FROM, next.dayFrom).putInt(KEY_NIGHT_FROM, next.nightFrom).putLong(KEY_AUTO_STAMP, stamp).apply()
        _dayNight.value = next
        _look.value = worn()
        arrangeNextTurn()
    }

    private fun readDayNight() = DayNight().let { d ->
        DayNight(
            prefs.getBoolean(KEY_AUTO, false), enumOr(prefs.getString(KEY_DAY, null), d.day), enumOr(prefs.getString(KEY_NIGHT, null), d.night),
            prefs.getInt(KEY_DAY_FROM, d.dayFrom), prefs.getInt(KEY_NIGHT_FROM, d.nightFrom),
        )
    }

    /** What the other apps are told: the theme chosen here, not the one the hour asks for. */
    internal val own: Look get() = chosen

    /** True once a look has been chosen here (not just the default). */
    val hasChoice: Boolean get() = prefs.contains(KEY_THEME) && stamp > 0L

    /** When the look was last chosen, in ms since the epoch; 0 = never chosen (a default). */
    val stamp: Long get() = prefs.getLong(KEY_STAMP, 0L)

    /** When the font was last chosen. Separate from [stamp], as CentiMusic keeps its own theme but shares the font. */
    val fontStamp: Long get() = prefs.getLong(KEY_FONT_STAMP, 0L)

    private fun read() = Look(
        theme = enumOr(prefs.getString(KEY_THEME, null), Look().theme).suiteTheme(),
        accent = enumOr(prefs.getString(KEY_ACCENT, null), Look().accent),
        pureBlack = prefs.getBoolean(KEY_PURE_BLACK, false),
        font = enumOr(prefs.getString(KEY_FONT, null), FontChoice.THEME),
    )

    /** Changes the look here; the other apps pick it up the next time they come to the front. */
    fun update(change: (Look) -> Look) {
        val before = current
        var next = change(before)
        if (next == before) return
        if (_dayNight.value.on) {
            // Picking a theme changes the one for this half of the day.
            if (next.theme != before.theme) setDayNight { it.with(next.theme.suiteTheme(), minuteNow()) }
            next = next.copy(theme = chosen.theme)
            if (next == chosen) return
        }
        val now = System.currentTimeMillis()
        val styled = next.copy(font = chosen.font) != chosen
        write(next, if (styled) now else stamp, if (next.font != chosen.font) now else fontStamp)
        announce(PACKAGES)
    }

    /** Tells the Centi apps in [packages] that the look changed, so widgets on the home screen follow. */
    private fun announce(packages: List<String>) = packages.forEach { pkg ->
        runCatching { app.sendBroadcast(Intent(ACTION_LOOK_CHANGED).setPackage(pkg)) }
    }

    /** Redraws this app's widgets when they wear the Wallpaper theme; the wallpaper may have changed while the app slept. */
    fun wallpaperChanged() {
        if (current.theme == ThemeMode.WALLPAPER) announce(listOf(app.packageName))
    }

    /**
     * Seeds the look from an app's own older setting, once, without beating a look chosen in one
     * of the other apps (stamp 0 loses to any real choice).
     */
    /**
     * Makes this app's look [theme] and stamps it now when it differs, or when nothing was ever
     * chosen here, so the other Centi apps take it on their next sync.
     */
    fun share(theme: ThemeMode) {
        val next = chosen.copy(theme = theme.suiteTheme())
        if (next == chosen && stamp > 0L) return
        write(next, System.currentTimeMillis())
        announce(PACKAGES)
    }

    fun seedIfUnset(look: Look) {
        if (prefs.contains(KEY_THEME)) return
        write(look, 0L)
    }

    private fun write(raw: Look, stamp: Long, fontStamp: Long = this.fontStamp) {
        val look = raw.copy(theme = raw.theme.suiteTheme())
        prefs.edit()
            .putString(KEY_THEME, look.theme.name)
            .putString(KEY_ACCENT, look.accent.name)
            .putBoolean(KEY_PURE_BLACK, look.pureBlack)
            .putLong(KEY_STAMP, stamp)
            .putString(KEY_FONT, look.font.name)
            .putLong(KEY_FONT_STAMP, fontStamp)
            .apply()
        CentiFont.choice = look.font
        chosen = look
        _look.value = worn()
    }

    /**
     * Takes the newest look, and the newest font, from the other Centi apps that are installed.
     * [fontOnly] leaves the theme alone (CentiMusic, which keeps its own).
     */
    suspend fun sync(fontOnly: Boolean = false) = withContext(Dispatchers.IO) {
        var best: Theirs? = null
        var font: Theirs? = null
        var auto: Theirs? = null
        for (pkg in PACKAGES) {
            if (pkg == app.packageName) continue
            val theirs = query(pkg) ?: continue
            if (!fontOnly && theirs.stamp > (best?.stamp ?: stamp)) best = theirs
            if (theirs.fontStamp > (font?.fontStamp ?: fontStamp)) font = theirs
            if (theirs.autoStamp > (auto?.autoStamp ?: dayNightStamp)) auto = theirs
        }
        auto?.let { writeDayNight(it.auto, it.autoStamp) }
        tick()
        if (best == null && font == null) {
            if (auto != null) announce(listOf(app.packageName))
            return@withContext
        }
        write(
            (best?.look ?: chosen).copy(font = font?.look?.font ?: chosen.font),
            best?.stamp ?: stamp,
            font?.fontStamp ?: fontStamp,
        )
        announce(listOf(app.packageName))
    }

    /** The look CentiMusic is wearing now, or null when it isn't installed or can't be read. */
    suspend fun centiMusic(): Look? = withContext(Dispatchers.IO) { query(MUSIC)?.look }

    private class Theirs(val look: Look, val stamp: Long, val fontStamp: Long, val auto: DayNight, val autoStamp: Long)

    private fun query(pkg: String): Theirs? = runCatching {
        app.contentResolver.query(uriFor(pkg), null, null, null, null)?.use { c ->
            if (!c.moveToFirst()) return@use null
            val look = Look(
                theme = enumOr(c.getString(c.getColumnIndexOrThrow(COL_THEME)), Look().theme).suiteTheme(),
                accent = enumOr(c.getString(c.getColumnIndexOrThrow(COL_ACCENT)), Look().accent),
                pureBlack = c.getInt(c.getColumnIndexOrThrow(COL_PURE_BLACK)) != 0,
                font = c.getColumnIndex(COL_FONT).let { if (it < 0) FontChoice.THEME else enumOr(c.getString(it), FontChoice.THEME) },
            )
            // Builds from before fonts have no font columns; they never win.
            val fontAt = c.getColumnIndex(COL_FONT_STAMP)
            // Nor do those from before day and night themes.
            val autoAt = c.getColumnIndex(COL_AUTO_STAMP)
            val d = DayNight()
            val auto = if (autoAt < 0) d else DayNight(
                c.getInt(c.getColumnIndexOrThrow(COL_AUTO)) != 0,
                enumOr(c.getString(c.getColumnIndexOrThrow(COL_DAY)), d.day), enumOr(c.getString(c.getColumnIndexOrThrow(COL_NIGHT)), d.night),
                c.getInt(c.getColumnIndexOrThrow(COL_DAY_FROM)), c.getInt(c.getColumnIndexOrThrow(COL_NIGHT_FROM)),
            )
            Theirs(look, c.getLong(c.getColumnIndexOrThrow(COL_STAMP)), if (fontAt < 0) 0L else c.getLong(fontAt), auto, if (autoAt < 0) 0L else c.getLong(autoAt))
        }
    }.getOrNull() // Not installed, older build without the provider, or a different signing key.

    companion object {
        /** The apps that share the look. CentiMusic shares the theme it is wearing. */
        val PACKAGES = listOf(
            "com.centidial", "com.centi.contacts", "com.centimusic.messages", "com.centimusic.player",
            "com.centimusic.files", "com.centimusic.calculator", "com.centikeys",
        )

        /** Sent to each Centi app when the look changes; its home screen widgets listen for it. */
        const val ACTION_LOOK_CHANGED = "com.centi.kit.LOOK_CHANGED"

        const val MUSIC = "com.centimusic.player"

        internal const val COL_THEME = "theme"
        internal const val COL_ACCENT = "accent"
        internal const val COL_PURE_BLACK = "pure_black"
        internal const val COL_STAMP = "stamp"
        internal const val COL_FONT = "font"
        internal const val COL_FONT_STAMP = "font_stamp"
        internal const val COL_AUTO = "auto"
        internal const val COL_DAY = "day"
        internal const val COL_NIGHT = "night"
        internal const val COL_DAY_FROM = "day_from"
        internal const val COL_NIGHT_FROM = "night_from"
        internal const val COL_AUTO_STAMP = "auto_stamp"

        private const val KEY_AUTO = "auto"
        private const val KEY_DAY = "day"
        private const val KEY_NIGHT = "night"
        private const val KEY_DAY_FROM = "day_from"
        private const val KEY_NIGHT_FROM = "night_from"
        private const val KEY_AUTO_STAMP = "auto_stamp"

        private const val KEY_THEME = "theme"
        private const val KEY_ACCENT = "accent"
        private const val KEY_PURE_BLACK = "pure_black"
        private const val KEY_STAMP = "stamp"
        private const val KEY_FONT = "font"
        private const val KEY_FONT_STAMP = "font_stamp"

        fun uriFor(pkg: String): Uri = Uri.parse("content://$pkg.centilook/look")

        @Volatile private var instance: LookStore? = null

        fun get(context: Context): LookStore =
            instance ?: synchronized(this) { instance ?: LookStore(context).also { instance = it } }

        internal inline fun <reified E : Enum<E>> enumOr(name: String?, fallback: E): E =
            name?.let { n -> enumValues<E>().firstOrNull { it.name == n } } ?: fallback
    }
}

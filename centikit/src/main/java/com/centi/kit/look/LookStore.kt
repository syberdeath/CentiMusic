package com.centi.kit.look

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
    private val _look = MutableStateFlow(read().also { CentiFont.choice = it.font })

    val look: StateFlow<Look> = _look.asStateFlow()
    val current: Look get() = _look.value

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
        val next = change(_look.value)
        if (next == _look.value) return
        val now = System.currentTimeMillis()
        val styled = next.copy(font = current.font) != current
        write(next, if (styled) now else stamp, if (next.font != current.font) now else fontStamp)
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
        val next = _look.value.copy(theme = theme.suiteTheme())
        if (next == _look.value && stamp > 0L) return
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
        _look.value = look
    }

    /**
     * Takes the newest look, and the newest font, from the other Centi apps that are installed.
     * [fontOnly] leaves the theme alone (CentiMusic, which keeps its own).
     */
    suspend fun sync(fontOnly: Boolean = false) = withContext(Dispatchers.IO) {
        var best: Theirs? = null
        var font: Theirs? = null
        for (pkg in PACKAGES) {
            if (pkg == app.packageName) continue
            val theirs = query(pkg) ?: continue
            if (!fontOnly && theirs.stamp > (best?.stamp ?: stamp)) best = theirs
            if (theirs.fontStamp > (font?.fontStamp ?: fontStamp)) font = theirs
        }
        if (best == null && font == null) return@withContext
        write(
            (best?.look ?: current).copy(font = font?.look?.font ?: current.font),
            best?.stamp ?: stamp,
            font?.fontStamp ?: fontStamp,
        )
        announce(listOf(app.packageName))
    }

    /** The look CentiMusic is wearing now, or null when it isn't installed or can't be read. */
    suspend fun centiMusic(): Look? = withContext(Dispatchers.IO) { query(MUSIC)?.look }

    private class Theirs(val look: Look, val stamp: Long, val fontStamp: Long)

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
            Theirs(look, c.getLong(c.getColumnIndexOrThrow(COL_STAMP)), if (fontAt < 0) 0L else c.getLong(fontAt))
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

package com.centimusic.player.lockscreen

import android.content.ComponentName
import android.content.Context
import com.centimusic.player.data.media.Song as Track
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.concurrent.TimeUnit

/** Links the player, the lock screen overlay ([LockPulseService]) and its switch in the settings. */
object LockPulse {
    data class Song(
        val track: Track? = null,
        val playing: Boolean = false,
        /** Paused by the user, so the player stays on the lock screen to carry on from. */
        val paused: Boolean = false,
        val positionMs: Long = 0,
        val durationMs: Long = 0,
        /** When [positionMs] was read, by the clock that also runs while the phone sleeps. */
        val atMs: Long = 0,
        val speed: Float = 1f,
    ) {
        fun positionAt(nowMs: Long): Long {
            val at = if (playing) positionMs + ((nowMs - atMs) * speed).toLong() else positionMs
            return at.coerceIn(0L, maxOf(durationMs, 0L))
        }
    }

    /** What the lock screen's buttons do; set while the player runs. */
    class Controls(val previous: () -> Unit, val playPause: () -> Unit, val next: () -> Unit)

    var controls: Controls? = null

    /** How long a paused song keeps its player on the lock screen. */
    const val PAUSED_MS = 10 * 60_000L

    /** What the player is playing; the playback service keeps it up to date. */
    val song = MutableStateFlow(Song())

    /** True while Android is running the overlay service, which is the same as it being turned on. */
    val on = MutableStateFlow(false)

    /** Turns the service off; set while it runs. */
    internal var stop: (() -> Unit)? = null

    fun turnOff() {
        stop?.invoke()
    }

    fun hasSong(song: Song, nowMs: Long) = song.playing || (song.paused && song.track != null && nowMs - song.atMs < PAUSED_MS)

    fun shouldShow(playing: Boolean, screenOn: Boolean, locked: Boolean, covered: Boolean, pulseOn: Boolean) =
        playing && screenOn && locked && !covered && pulseOn

    /**
     * Adds the service to Android's list of enabled accessibility services and keeps the others.
     * Taking it out first makes Android start it again if it had stopped.
     */
    internal fun rootScript(packageName: String, service: String) = """
        list=${'$'}(settings get secure enabled_accessibility_services)
        rest=${'$'}(echo "${'$'}list" | tr ':' '\n' | grep -v -e '^null${'$'}' -e '^${'$'}' -e '^$packageName/' | tr '\n' ':')
        settings put secure enabled_accessibility_services "${'$'}{rest%:}"
        settings put secure enabled_accessibility_services "${'$'}{rest}$service"
        settings put secure accessibility_enabled 1
    """.trimIndent()

    /** True once root has let CentiMusic change the setting that hides Android's own lock screen player. */
    val canHide = MutableStateFlow(false)

    private fun mayWrite(context: Context) =
        context.checkSelfPermission(android.Manifest.permission.WRITE_SECURE_SETTINGS) == android.content.pm.PackageManager.PERMISSION_GRANTED

    private fun notes(context: Context) = context.getSharedPreferences("lock_player", Context.MODE_PRIVATE)

    fun checkCanHide(context: Context) {
        canHide.value = android.os.Build.VERSION.SDK_INT >= 33 && mayWrite(context)
    }

    /**
     * Hides Android's own player on the lock screen, or brings it back. The setting counts for every
     * app, so it is only off while CentiMusic has a song, and only put back if it was CentiMusic that hid it.
     */
    fun hideSystemPlayer(context: Context, hide: Boolean) {
        if (!mayWrite(context) || notes(context).getBoolean("hidden", false) == hide) return
        // Noted first: if the app is stopped half way, the next start still knows to put it back.
        if (hide) notes(context).edit().putBoolean("hidden", true).commit()
        val done = runCatching { android.provider.Settings.Secure.putInt(context.contentResolver, SYSTEM_PLAYER, if (hide) 0 else 1) }.getOrDefault(false)
        if (done != hide) notes(context).edit().putBoolean("hidden", false).commit()
    }

    internal const val SYSTEM_PLAYER = "media_controls_lock_screen"

    /** Asks root, once, for what [hideSystemPlayer] needs. False when it was refused. */
    suspend fun allowHiding(context: Context): Boolean {
        val ok = asRoot(grantScript(context.packageName))
        checkCanHide(context)
        return ok && canHide.value
    }

    /** The setting starts from "shown", which also undoes the earlier version's switch. */
    private fun grantScript(packageName: String) =
        "pm grant $packageName android.permission.WRITE_SECURE_SETTINGS && settings put secure $SYSTEM_PLAYER 1"

    /** On opening the app: puts back what a stopped service left behind, and asks root for the permission a single time. */
    suspend fun onAppOpened(context: Context, wantsHidden: Boolean) {
        checkCanHide(context)
        // Android may start the service a moment after the app, for one right after an update.
        withTimeoutOrNull(4_000) { on.first { it } }
        if (!on.value) hideSystemPlayer(context, false)
        else if (wantsHidden && !canHide.value && !notes(context).getBoolean("asked", false)) {
            notes(context).edit().putBoolean("asked", true).apply()
            allowHiding(context)
        }
    }

    private suspend fun asRoot(command: String): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val p = ProcessBuilder("su", "-c", command).redirectErrorStream(true).start()
            p.outputStream.close()
            // The root app may first ask the user for permission.
            val done = p.waitFor(60, TimeUnit.SECONDS)
            if (!done) p.destroy()
            done && p.exitValue() == 0
        }.getOrDefault(false)
    }

    /** Turns the service on with root access. False when root was refused or it didn't start. */
    suspend fun turnOnWithRoot(context: Context): Boolean {
        val service = ComponentName(context, LockPulseService::class.java).flattenToString()
        val ran = asRoot(rootScript(context.packageName, service))
        if (ran) allowHiding(context)
        return ran && withTimeoutOrNull(6_000) { on.first { it } } == true
    }
}

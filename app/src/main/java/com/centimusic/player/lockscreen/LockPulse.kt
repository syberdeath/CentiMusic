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

    /**
     * Hides Android's own player on the lock screen, or brings it back (Android 13 and later). It is
     * one setting for every app, not only CentiMusic. False when root was refused.
     */
    suspend fun hideSystemPlayer(hide: Boolean): Boolean = asRoot("settings put secure media_controls_lock_screen ${if (hide) 0 else 1}")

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
        return ran && withTimeoutOrNull(6_000) { on.first { it } } == true
    }
}

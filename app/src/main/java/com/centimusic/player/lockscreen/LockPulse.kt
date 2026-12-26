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
    data class Song(val track: Track? = null, val playing: Boolean = false)

    /** What the player is playing; the playback service keeps it up to date. */
    val song = MutableStateFlow(Song())

    /** True while Android is running the overlay service, which is the same as it being turned on. */
    val on = MutableStateFlow(false)

    /** Turns the service off; set while it runs. */
    internal var stop: (() -> Unit)? = null

    fun turnOff() {
        stop?.invoke()
    }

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

    /** Turns the service on with root access. False when root was refused or it didn't start. */
    suspend fun turnOnWithRoot(context: Context): Boolean {
        val service = ComponentName(context, LockPulseService::class.java).flattenToString()
        val ran = withContext(Dispatchers.IO) {
            runCatching {
                val p = ProcessBuilder("su", "-c", rootScript(context.packageName, service)).redirectErrorStream(true).start()
                p.outputStream.close()
                // The root app may first ask the user for permission.
                val done = p.waitFor(60, TimeUnit.SECONDS)
                if (!done) p.destroy()
                done && p.exitValue() == 0
            }.getOrDefault(false)
        }
        return ran && withTimeoutOrNull(6_000) { on.first { it } } == true
    }
}

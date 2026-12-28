package com.centimusic.player.lockscreen

import android.accessibilityservice.AccessibilityService
import android.app.KeyguardManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.graphics.PixelFormat
import android.os.Build
import android.os.PowerManager
import android.util.Log
import android.view.Gravity
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.centimusic.player.CentiMusicApp
import com.centimusic.player.data.media.ArtworkLoader
import com.centimusic.player.data.preferences.UserPreferences
import com.centimusic.player.ui.themes.WallpaperTheme
import com.centimusic.player.data.media.Song
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

/**
 * Shows the pulse over the lock screen while music plays. Android keeps ordinary overlays below the
 * lock screen; an accessibility overlay is the one kind an app may draw above it. The service reads
 * nothing from the screen, and touches pass through its window.
 */
class LockPulseService : AccessibilityService() {
    private val container by lazy { (application as CentiMusicApp).container }
    private val windows by lazy { getSystemService(WindowManager::class.java) }
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }
    private val power by lazy { getSystemService(PowerManager::class.java) }

    private var scope: CoroutineScope? = null
    private var view: LockPulseView? = null
    private var coverJob: Job? = null
    private var prefs = UserPreferences()

    /** Another app is in front of the lock screen: a call, an alarm or the camera. */
    private var covered = false

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            covered = false
            if (intent.action == Intent.ACTION_SCREEN_OFF) remove() else update()
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        if (scope != null) return
        val s = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate).also { scope = it }
        val events = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
        }
        ContextCompat.registerReceiver(this, screen, events, ContextCompat.RECEIVER_NOT_EXPORTED)
        LockPulse.stop = { disableSelf() }
        LockPulse.on.value = true
        s.launch {
            container.preferences.preferences.collect {
                prefs = it
                view?.apply(it)
                place()
                update()
            }
        }
        s.launch { LockPulse.song.collect { update() } }
        s.launch { LockPulse.song.map { it.track }.distinctUntilChanged().collect { track -> view?.let { showCover(it, track) } } }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || !keyguard.isKeyguardLocked) return
        val from = event.packageName?.toString() ?: return
        covered = from != SYSTEM_UI && from != "android" && from != packageName
        update()
    }

    override fun onInterrupt() = Unit

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        WallpaperTheme.refresh(this)
        view?.apply(prefs)
        place()
    }

    override fun onUnbind(intent: Intent?): Boolean {
        close()
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        close()
        super.onDestroy()
    }

    private fun close() {
        val s = scope ?: return
        scope = null
        s.cancel()
        remove()
        runCatching { unregisterReceiver(screen) }
        LockPulse.stop = null
        LockPulse.on.value = false
    }

    private fun wanted() = LockPulse.shouldShow(
        playing = LockPulse.song.value.playing,
        screenOn = power.isInteractive,
        locked = keyguard.isKeyguardLocked,
        covered = covered,
        pulseOn = prefs.pulseEnabled,
    )

    private fun update() {
        if (scope == null) return
        if (!wanted()) {
            view?.fadeOut()
            return
        }
        view?.let { it.fadeIn(); return }
        WallpaperTheme.refresh(this)
        val v = LockPulseView(this, stillWanted = ::wanted, onGone = ::remove)
        v.apply(prefs)
        val added = runCatching { windows.addView(v, layout()) }.onFailure { Log.w(TAG, "Couldn't show the lock screen pulse", it) }
        if (added.isFailure) return
        view = v
        runCatching { windows.addView(v.bars, barsLayout()) }.onFailure { Log.w(TAG, "Couldn't show the lock screen bars", it) }
        showCover(v, LockPulse.song.value.track)
    }

    private fun remove() {
        val v = view ?: return
        view = null
        coverJob?.cancel()
        runCatching { windows.removeViewImmediate(v) }
        runCatching { windows.removeViewImmediate(v.bars) }
    }

    /** Loads the cover the media card shows. A slow load for the song before is dropped, so it can't land last. */
    private fun showCover(v: LockPulseView, track: Song?) {
        coverJob?.cancel()
        v.newSong()
        coverJob = scope?.launch { v.cover = track?.let { ArtworkLoader.load(this@LockPulseService, it, 512) } }
    }

    private fun place() {
        val v = view ?: return
        runCatching { windows.updateViewLayout(v, layout()) }
        runCatching { windows.updateViewLayout(v.bars, barsLayout()) }
    }

    private fun layout(): WindowManager.LayoutParams {
        val m = resources.displayMetrics
        val side = (minOf(m.widthPixels, m.heightPixels) * LOCK_PULSE).toInt()
        return overlay(side, side).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            y = (m.heightPixels * prefs.lockPulsePosition.y - side / 2f).toInt().coerceIn(0, maxOf(0, m.heightPixels - side))
            title = "CentiMusic pulse"
        }
    }

    /** The whole width of the screen, down to its very edge behind the navigation bar. */
    private fun barsLayout(): WindowManager.LayoutParams {
        val m = resources.displayMetrics
        return overlay(WindowManager.LayoutParams.MATCH_PARENT, (minOf(m.widthPixels, m.heightPixels) * LOCK_BARS).toInt()).apply {
            gravity = Gravity.BOTTOM
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                fitInsetsTypes = 0
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            }
            title = "CentiMusic bars"
        }
    }

    private fun overlay(width: Int, height: Int) =
        WindowManager.LayoutParams(
            width, height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            // Touches go to the lock screen; the window only hears that there was one, so it can step aside.
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT,
        )

    private companion object {
        const val TAG = "LockPulse"
        const val SYSTEM_UI = "com.android.systemui"
    }
}

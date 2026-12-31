package com.centimusic.player.lockscreen

import androidx.compose.ui.geometry.Size
import android.widget.LinearLayout
import android.view.View
import android.view.MotionEvent
import android.os.SystemClock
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
import com.centi.kit.theme.WallpaperColors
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
 * nothing from the screen. Touches pass through its windows, except on the three buttons.
 */
class LockPulseService : AccessibilityService() {
    private val container by lazy { (application as CentiMusicApp).container }
    private val windows by lazy { getSystemService(WindowManager::class.java) }
    private val keyguard by lazy { getSystemService(KeyguardManager::class.java) }
    private val power by lazy { getSystemService(PowerManager::class.java) }

    private var scope: CoroutineScope? = null
    private var view: LockPulseView? = null
    private var buttons: LinearLayout? = null
    private var buttonsOn = false
    private var coverJob: Job? = null
    private var prefs = UserPreferences()

    /** Another app is in front of the lock screen: a call, an alarm or the camera. */
    private var covered = false

    private val screen = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            covered = false
            if (intent.action == Intent.ACTION_SCREEN_OFF) { remove(); hideSystemPlayer() } else update()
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
        LockPulse.checkCanHide(this)
        s.launch {
            container.preferences.preferences.collect {
                prefs = it
                view?.apply(it, compact())
                place()
                update()
            }
        }
        s.launch {
            LockPulse.canHide.collect {
                view?.apply(prefs, compact())
                place()
                update()
            }
        }
        s.launch { LockPulse.song.collect { view?.show(it); update() } }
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
        WallpaperColors.refresh(this)
        view?.apply(prefs, compact())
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
        LockPulse.hideSystemPlayer(this, false)
        runCatching { unregisterReceiver(screen) }
        LockPulse.stop = null
        LockPulse.on.value = false
    }

    private fun compact() = !(prefs.lockHidesSystemPlayer && LockPulse.canHide.value)

    /** Whether or not the screen is on, so Android's player is already gone when it lights up. */
    private fun hideSystemPlayer() = LockPulse.hideSystemPlayer(
        this, prefs.lockHidesSystemPlayer && prefs.pulseEnabled && LockPulse.hasSong(LockPulse.song.value, SystemClock.elapsedRealtime()),
    )

    private fun wanted() = LockPulse.shouldShow(
        playing = LockPulse.hasSong(LockPulse.song.value, SystemClock.elapsedRealtime()),
        screenOn = power.isInteractive,
        locked = keyguard.isKeyguardLocked,
        covered = covered,
        pulseOn = prefs.pulseEnabled,
    )

    private fun update() {
        if (scope == null) return
        hideSystemPlayer()
        if (!wanted()) {
            view?.fadeOut()
            return
        }
        view?.let { it.fadeIn(); return }
        WallpaperColors.refresh(this)
        val v = LockPulseView(this, stillWanted = ::wanted, onGone = ::remove)
        v.apply(prefs, compact())
        v.show(LockPulse.song.value)
        val added = runCatching { windows.addView(v, layout(v)) }.onFailure { Log.w(TAG, "Couldn't show the lock screen pulse", it) }
        if (added.isFailure) return
        view = v
        runCatching { windows.addView(v.bars, barsLayout()) }.onFailure { Log.w(TAG, "Couldn't show the lock screen bars", it) }
        buttonsOn = false
        val b = lockButtons(this) { which, down ->
            v.press(if (down) which else -1)
        }
        v.onButtons = { on -> buttonsOn = on; place() }
        runCatching { windows.addView(b, buttonsLayout(v)) }.onSuccess { buttons = b }.onFailure { Log.w(TAG, "Couldn't show the lock screen buttons", it) }
        showCover(v, LockPulse.song.value.track)
    }

    private fun remove() {
        val v = view ?: return
        view = null
        coverJob?.cancel()
        runCatching { windows.removeViewImmediate(v) }
        runCatching { windows.removeViewImmediate(v.bars) }
        buttons?.let { b -> runCatching { windows.removeViewImmediate(b) } }
        buttons = null
    }

    /** Loads the cover the media card shows. A slow load for the song before is dropped, so it can't land last. */
    private fun showCover(v: LockPulseView, track: Song?) {
        coverJob?.cancel()
        v.newSong()
        coverJob = scope?.launch { v.cover = track?.let { ArtworkLoader.load(this@LockPulseService, it, 512) } }
    }

    private fun place() {
        val v = view ?: return
        runCatching { windows.updateViewLayout(v, layout(v)) }
        runCatching { windows.updateViewLayout(v.bars, barsLayout()) }
        buttons?.let { b -> runCatching { windows.updateViewLayout(b, buttonsLayout(v)) } }
    }

    /** Left, top, width and height of the player on the screen. */
    private fun box(v: LockPulseView): android.graphics.Rect {
        val m = resources.displayMetrics
        val short = minOf(m.widthPixels, m.heightPixels)
        return lockBox(m.widthPixels, m.heightPixels, (short * LOCK_WIDTH).toInt(), v.layout.height, if (compact()) 1f else prefs.lockPulsePosition.y, (short * LOCK_FOOT).toInt())
    }

    private fun layout(v: LockPulseView): WindowManager.LayoutParams {
        val b = box(v)
        return overlay(b.width(), b.height()).apply {
            gravity = Gravity.TOP or Gravity.START
            x = b.left
            y = b.top
            title = "CentiMusic player"
        }
    }

    /** Only the three buttons take touches, so a swipe anywhere else still unlocks the phone. */
    private fun buttonsLayout(v: LockPulseView): WindowManager.LayoutParams {
        val b = box(v)
        val t = LockPlaces(v.layout, Size(b.width().toFloat(), b.height().toFloat())).touch
        return overlay(t.width.toInt(), t.height.toInt()).apply {
            gravity = Gravity.TOP or Gravity.START
            x = b.left + t.left.toInt()
            y = b.top + t.top.toInt()
            flags = flags and WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH.inv()
            if (buttonsOn) flags = flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
            title = "CentiMusic buttons"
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

/** Where the player goes: its top at [y] of the screen, but always clear of the [foot] at the bottom. */
internal fun lockBox(screenW: Int, screenH: Int, width: Int, height: Float, y: Float, foot: Int): android.graphics.Rect {
    val h = (width * height).toInt()
    val top = (screenH * y).toInt().coerceAtMost(screenH - foot - h).coerceAtLeast(0)
    val left = (screenW - width) / 2
    return android.graphics.Rect(left, top, left + width, top + h)
}

/** Three see-through buttons laid over the drawn ones. [onPress] hears a finger go down and up. */
@android.annotation.SuppressLint("ClickableViewAccessibility")
internal fun lockButtons(context: Context, onPress: (which: Int, down: Boolean) -> Unit): LinearLayout = LinearLayout(context).apply {
    listOf("Previous", "Play or pause", "Next").forEachIndexed { i, name ->
        addView(
            View(context).apply {
                contentDescription = name
                setOnClickListener {
                    val c = LockPulse.controls ?: return@setOnClickListener
                    when (i) { 0 -> c.previous(); 1 -> c.playPause(); else -> c.next() }
                }
                setOnTouchListener { _, e ->
                    when (e.actionMasked) {
                        MotionEvent.ACTION_DOWN -> onPress(i, true)
                        MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> onPress(i, false)
                    }
                    false
                }
            },
            LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f),
        )
    }
}

package com.centimusic.player.lockscreen

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ClipOp
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.font.createFontFamilyResolver
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.media3.common.C
import com.centimusic.player.data.preferences.PulseStyle
import com.centimusic.player.data.preferences.UserPreferences
import com.centimusic.player.playback.AudioLevelMeter
import com.centimusic.player.ui.player.SpectrumLook
import com.centimusic.player.ui.player.spectrumBars
import com.centimusic.player.ui.player.spectrumLook
import com.centimusic.player.ui.pulse.PulseEngine
import com.centimusic.player.ui.pulse.drawPulse
import com.centimusic.player.ui.theme.NmColors
import com.centimusic.player.ui.themes.noteMark
import com.centimusic.player.ui.themes.themeUi
import kotlin.math.roundToInt

/** Cover size as a share of the overlay. */
private const val ART = 0.5f

/** The cover with the theme's pulse round it, on a soft patch of the theme's colour so it reads on any wallpaper. */
internal fun DrawScope.lockPulse(
    style: PulseStyle, colors: NmColors, cover: ImageBitmap?, level: Float, history: FloatArray, bands: FloatArray,
    time: Float, sensitivity: Float = 1f, detail: Float = 1f, patch: Boolean = true,
) {
    val half = size.minDimension / 2f
    if (patch) drawCircle(Brush.radialGradient(0f to colors.background.copy(alpha = 0.8f), 0.55f to colors.background.copy(alpha = 0.55f), 1f to Color.Transparent, center = center, radius = half), half)
    drawPulse(style, 1f, level, history, bands, ART, time, colors.textPrimary, colors.accent, colors.textPrimary, colors.accent2, sensitivity, detail)
    val r = half * ART
    if (cover == null) {
        drawCircle(colors.surfaceHigh, r)
        noteMark(Offset(center.x - r * 0.12f, center.y + r * 0.32f), r * 0.42f, colors.accent)
    } else {
        // Fills the circle; a cover that isn't square loses its edges.
        val scale = r * 2f / minOf(cover.width, cover.height)
        val w = (cover.width * scale).roundToInt()
        val h = (cover.height * scale).roundToInt()
        clipPath(Path().apply { addOval(Rect(center, r)) }) {
            drawImage(cover, dstOffset = IntOffset((center.x - w / 2f).roundToInt(), (center.y - h / 2f).roundToInt()), dstSize = IntSize(w, h))
        }
    }
    drawCircle(colors.accent, r, style = Stroke(1.5f * density), alpha = 0.8f)
}

/** The player's width and the height of the bars, as shares of the short side of the screen. */
internal const val LOCK_WIDTH = 0.92f

/** Kept free above the bottom edge for the fingerprint button and the charging text over it. */
internal const val LOCK_FOOT = 0.38f
internal const val LOCK_BARS = 0.4f

/**
 * The theme's bars along the bottom edge of the lock screen. Overlays draw above the lock screen's
 * own buttons, so gaps are left where the fingerprint, torch and camera buttons sit.
 */
internal fun DrawScope.lockBars(look: SpectrumLook, colors: NmColors, bands: FloatArray, sensitivity: Float = 1f) {
    val w = size.width
    val buttons = Path().apply {
        fun button(x: Float, up: Float, r: Float) = addOval(Rect(Offset(w * x, size.height - w * up), w * r))
        button(0.5f, 0.192f, 0.096f)
        button(0.0856f, 0.12f, 0.062f)
        button(1f - 0.0856f, 0.12f, 0.062f)
    }
    clipPath(buttons, ClipOp.Difference) { spectrumBars(look, bands, 1f, sensitivity, backing = colors.background, grounded = true) }
}

/** The player with its pulse, drawn from the sound that is playing. It also drives the [bars], only while its window is up. */
@SuppressLint("ViewConstructor")
internal class LockPulseView(
    context: Context,
    /** False once the phone is unlocked or the music stops. */
    private val stillWanted: () -> Boolean,
    private val onGone: () -> Unit,
) : View(context) {
    private val engine = PulseEngine(72)
    private val scope = CanvasDrawScope()
    private var prefs = UserPreferences()
    private val measurer = TextMeasurer(createFontFamilyResolver(context), Density(context), LayoutDirection.Ltr, 0)
    private var player = LockPlayer(prefs.themeMode, Density(context), measurer)
    private val colors get() = player.colors
    private var look = spectrumLook(prefs.themeMode, colors)
    private var image: ImageBitmap? = null
    private var notBeforeUs = Long.MIN_VALUE

    private var leaving = false
    private var quietUntil = 0L
    private var lastTouch = Long.MIN_VALUE / 2
    private var lastPress = Long.MIN_VALUE / 2
    private var fade = 0f
    private var time = 0f
    private var last = 0L
    private var nextCheck = 0L

    /** The bars along the bottom, in a window of their own; they fade and move with the pulse. */
    val bars: View = object : View(context) {
        private val scope = CanvasDrawScope()

        init {
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
            alpha = 0f
        }

        override fun onDraw(canvas: Canvas) {
            scope.draw(Density(context), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(canvas), Size(width.toFloat(), height.toFloat())) {
                lockBars(look, colors, engine.bands, prefs.pulseSensitivity)
            }
        }
    }

    var cover: Bitmap? = null
        set(value) {
            field = value
            image = value?.asImageBitmap()
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        alpha = 0f
    }

    val layout: LockLayout get() = player.layout

    /** Told when the buttons may take touches, or must let them through. */
    var onButtons: (Boolean) -> Unit = {}
    private var buttonsOn = false
    private var song = LockPulse.Song()
    private var pressed = -1

    fun show(next: LockPulse.Song) {
        song = next
        player.setSong(next.track?.title.orEmpty(), next.track?.artist.orEmpty())
    }

    /** A finger went down on button [which], or up again (-1). It isn't a touch elsewhere on the lock screen. */
    fun press(which: Int) {
        pressed = which
        if (which >= 0) {
            lastPress = SystemClock.uptimeMillis()
            quietUntil = 0L
            lastTouch = Long.MIN_VALUE / 2
        }
    }

    /** Android's own player is showing too, so this one keeps to the room below it. */
    private var compact = false

    fun apply(p: UserPreferences, compact: Boolean = false) {
        prefs = p
        this.compact = compact
        player = LockPlayer(p.themeMode, Density(context), measurer, compact).also { it.setSong(song.track?.title.orEmpty(), song.track?.artist.orEmpty()) }
        look = spectrumLook(p.themeMode, colors)
    }

    fun newSong() {
        engine.reset()
        notBeforeUs = AudioLevelMeter.audibleUs.takeIf { it != C.TIME_UNSET } ?: Long.MIN_VALUE
    }

    fun fadeIn() {
        leaving = false
    }

    fun fadeOut() {
        leaving = true
    }

    private val frame = object : Runnable {
        override fun run() {
            if (isAttachedToWindow && tick(SystemClock.uptimeMillis())) postOnAnimation(this)
        }
    }

    /** One screen refresh at [now] (ms). False once the pulse has faded out for good. */
    internal fun tick(now: Long): Boolean {
        // 60 pictures a second at most, or 30 in battery-friendly mode, whatever the screen can do.
        if (now - last < if (prefs.pulseBatterySaver) 30 else 14) return true
        val dt = ((now - last) / 1000f).coerceIn(0f, 0.1f)
        last = now
        if (now >= nextCheck) {
            nextCheck = now + 300
            if (!stillWanted()) leaving = true
        }
        step(dt, now)
        if (!leaving || fade > 0f) return true
        onGone()
        return false
    }

    private fun step(dt: Float, now: Long) {
        engine.step(dt, { out -> AudioLevelMeter.snapshotBands(out, notBeforeUs) }) { out -> AudioLevelMeter.snapshot(out, notBeforeUs) }
        time += dt
        val show = !leaving && now >= quietUntil
        fade = (fade + if (show) dt / 0.5f else -dt / 0.2f).coerceIn(0f, 1f)
        alpha = fade
        bars.alpha = fade
        // After a touch elsewhere a PIN pad may be opening under the player, so its buttons let touches through for a moment.
        val takes = show && fade > 0.9f && now - lastTouch > 2_000
        if (takes != buttonsOn) {
            buttonsOn = takes
            onButtons(takes)
        }
        if (fade > 0f) {
            invalidate()
            bars.invalidate()
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        AudioLevelMeter.acquire()
        last = SystemClock.uptimeMillis()
        postOnAnimation(frame)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(frame)
        AudioLevelMeter.release()
        super.onDetachedFromWindow()
    }

    /** The screen was touched somewhere; where isn't told. */
    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_OUTSIDE) touched(SystemClock.uptimeMillis())
        return false
    }

    /**
     * One tap leaves the pulse where it is. Touches in quick succession are a PIN being typed or
     * notifications being scrolled, so it steps aside until they stop.
     */
    internal fun touched(now: Long) {
        if (now - lastPress < 400) return
        if (now - lastTouch < 1_200) quietUntil = now + 1_200
        lastTouch = now
    }

    override fun onDraw(canvas: Canvas) {
        scope.draw(Density(context), LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(canvas), Size(width.toFloat(), height.toFloat())) {
            val at = song.positionAt(SystemClock.elapsedRealtime())
            player.draw(
                this, prefs.pulseStyle ?: PulseStyle.defaultFor(prefs.themeMode),
                LockFrameState(
                    image, song.playing, if (song.durationMs > 0) at / song.durationMs.toFloat() else 0f, clock(at), clock(song.durationMs),
                    engine.level, engine.history, engine.bands, time * prefs.pulseIntensity, prefs.pulseSensitivity,
                    if (prefs.pulseBatterySaver) 0.5f else 1f, pressed,
                ),
            )
        }
    }
}

private fun clock(ms: Long): String = (ms / 1000).coerceAtLeast(0).let { "%d:%02d".format(java.util.Locale.ROOT, it / 60, it % 60) }

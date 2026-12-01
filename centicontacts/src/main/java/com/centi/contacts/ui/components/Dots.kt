package com.centi.contacts.ui.components

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centi.contacts.data.ContactsRepository
import com.centi.contacts.ui.theme.C
import com.centi.contacts.ui.theme.LocalHapticsEnabled
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

/** Light haptic ticks. Respects the system "touch feedback" setting. */
@Stable
class Haptics(private val view: View, private val enabled: Boolean) {
    fun tick() {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun confirm() {
        if (enabled) view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK,
        )
    }

    fun gesture() {
        if (enabled) view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    val enabled = LocalHapticsEnabled.current
    return remember(view, enabled) { Haptics(view, enabled) }
}

/** Loads a contact photo off the main thread; null while loading or when there is none. */
@Composable
fun rememberContactPhoto(uri: String?, size: Dp): Bitmap? {
    val context = LocalContext.current
    val px = with(LocalDensity.current) { size.roundToPx() }
    val bitmap by produceState<Bitmap?>(initialValue = null, uri, px) {
        value = if (uri == null) null else ContactsRepository(context).loadPhoto(uri, px)
    }
    return bitmap
}

/**
 * The contact's portrait as a round dot-matrix display. A photo becomes a halftone, dots sized by
 * brightness; without one, the initials are lit on the matrix. One red pixel marks the top right.
 */
@Composable
fun DotPortrait(initials: String, photo: Bitmap?, modifier: Modifier = Modifier, size: Dp = 200.dp, grid: Int = 27) {
    val colors = C.colors
    val dark = colors.isDark
    val cells = remember(initials, photo, grid, dark) {
        if (photo != null) halftone(photo, grid, dark) else litInitials(initials, grid)
    }
    Canvas(modifier.size(size)) {
        val step = this.size.width / grid
        val half = grid / 2f
        for (y in 0 until grid) {
            for (x in 0 until grid) {
                val dx = x + 0.5f - half
                val dy = y + 0.5f - half
                if (hypot(dx, dy) > half) continue
                val v = cells[y * grid + x]
                val center = Offset(step * (x + 0.5f), step * (y + 0.5f))
                if (v < 0.08f) {
                    drawCircle(colors.text, radius = step * 0.14f, center = center, alpha = 0.16f)
                } else {
                    drawCircle(colors.text, radius = step * (0.16f + 0.30f * v), center = center, alpha = 0.35f + 0.65f * v)
                }
            }
        }
        // The signal pixel.
        val rx = (grid * 0.80f).toInt()
        val ry = (grid * 0.20f).toInt()
        drawCircle(colors.red, radius = step * 0.42f, center = Offset(step * (rx + 0.5f), step * (ry + 0.5f)))
    }
}

private fun halftone(photo: Bitmap, grid: Int, dark: Boolean): FloatArray {
    val side = minOf(photo.width, photo.height)
    val square = Bitmap.createBitmap(photo, (photo.width - side) / 2, (photo.height - side) / 2, side, side)
    val small = Bitmap.createScaledBitmap(square, grid, grid, true)
    val px = IntArray(grid * grid)
    small.getPixels(px, 0, grid, 0, 0, grid, grid)
    val lum = FloatArray(px.size) { i ->
        val c = px[i]
        val l = (0.299f * ((c shr 16) and 0xFF) + 0.587f * ((c shr 8) and 0xFF) + 0.114f * (c and 0xFF)) / 255f
        if (dark) l else 1f - l // dots are light on black, dark on paper
    }
    val lo = lum.minOrNull() ?: 0f
    val hi = lum.maxOrNull() ?: 1f
    val span = (hi - lo).coerceAtLeast(0.05f)
    return FloatArray(lum.size) { ((lum[it] - lo) / span).coerceIn(0f, 1f) }
}

private fun litInitials(initials: String, grid: Int): FloatArray {
    val scale = 4
    val res = grid * scale
    val bitmap = Bitmap.createBitmap(res, res, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)
    val text = initials.take(2)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        textSize = res * if (text.length > 1) 0.40f else 0.52f
        textAlign = Paint.Align.CENTER
        color = android.graphics.Color.BLACK
    }
    val fm = paint.fontMetrics
    canvas.drawText(text, res / 2f, res / 2f - (fm.ascent + fm.descent) / 2f, paint)
    val px = IntArray(res * res)
    bitmap.getPixels(px, 0, res, 0, 0, res, res)
    return FloatArray(grid * grid) { cell ->
        val cx = cell % grid
        val cy = cell / grid
        var sum = 0
        for (y in cy * scale until (cy + 1) * scale) for (x in cx * scale until (cx + 1) * scale) sum += px[y * res + x] ushr 24
        if (sum / (scale * scale) > 70) 1f else 0f
    }
}

/** A row of fine dots, used as a divider inside cards. */
@Composable
fun DotLine(modifier: Modifier = Modifier, color: Color = C.colors.text) {
    Canvas(
        modifier
            .fillMaxWidth()
            .height(1.dp),
    ) {
        val step = 4.dp.toPx()
        val r = 0.55.dp.toPx()
        var x = r
        while (x < size.width) {
            drawCircle(color, radius = r, center = Offset(x, size.height / 2), alpha = 0.25f)
            x += step
        }
    }
}

/** Loader: a 7-dot bar with a pulse running across it, like a status LED strip. */
@Composable
fun DotLoader(modifier: Modifier = Modifier) {
    val colors = C.colors
    val phase by rememberInfiniteTransition(label = "loader").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_200, easing = LinearEasing)),
        label = "phase",
    )
    Canvas(modifier.size(width = 84.dp, height = 12.dp)) {
        val n = 7
        val step = size.width / n
        for (i in 0 until n) {
            val wave = (0.5f + 0.5f * sin(2f * PI.toFloat() * (phase - i / n.toFloat()))).let { it * it * it }
            val c = if (i == n / 2 && wave > 0.6f) colors.red else colors.text
            drawCircle(c, radius = step * 0.22f, center = Offset(step * (i + 0.5f), size.height / 2), alpha = 0.15f + 0.85f * wave)
        }
    }
}

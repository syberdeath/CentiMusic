package com.centimusic.messages.ui.components

import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Scene
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.hypot

private val photoCache = ConcurrentHashMap<String, ImageBitmap>()

/** Loads a contact photo thumbnail off the main thread; null while loading or if there is none. */
@Composable
fun rememberContactPhoto(uri: String?): ImageBitmap? {
    val context = LocalContext.current
    val photo by produceState(uri?.let { photoCache[it] }, uri) {
        if (uri == null || value != null) return@produceState
        value = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openInputStream(Uri.parse(uri))?.use { BitmapFactory.decodeStream(it) }
                    ?.asImageBitmap()?.also { photoCache[uri] = it }
            } catch (_: Exception) {
                null
            }
        }
    }
    return photo
}

/**
 * A contact's photo, or their initials in dot-matrix over a faint dot panel. [active] (unread)
 * adds an accent ring that keeps spinning.
 */
@Composable
fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    photoUri: String? = null,
    active: Boolean = false,
) {
    val c = NmTheme.colors
    val photo = rememberContactPhoto(photoUri)
    val words = name.split(' ', '-', '_').filter { w -> w.firstOrNull()?.isLetter() == true }
    val initials = if (words.isEmpty()) "#" else words.take(2).joinToString("") { it.first().uppercase() }
    val cells = 7 + (name.hashCode().mod(3))
    // Only JARVIS keeps the spinning HUD ring; the other themes show a still ring.
    val motion = LocalMotion.current && c.scene == Scene.SUITE
    val spin by if (active && motion) {
        rememberInfiniteTransition(label = "ring").animateFloat(
            0f, 360f, infiniteRepeatable(tween(2_400, easing = LinearEasing), RepeatMode.Restart), label = "spin",
        )
    } else {
        remember { mutableFloatStateOf(-90f) }
    }
    // Leave room for the ring when active.
    val inset = if (active) size * 0.09f else 0.dp

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        val inner = size - inset * 2
        if (photo != null) {
            Image(photo, null, contentScale = ContentScale.Crop, modifier = Modifier.size(inner).clip(CircleShape))
        } else {
            Canvas(Modifier.size(inner).clip(CircleShape)) {
                drawCircle(c.surfaceHigh)
                val step = this.size.width / cells
                val r = step * 0.15f
                val center = Offset(this.size.width / 2, this.size.height / 2)
                for (x in 0 until cells) for (y in 0 until cells) {
                    val p = Offset(step * (x + 0.5f), step * (y + 0.5f))
                    val d = hypot(p.x - center.x, p.y - center.y) / (this.size.width / 2)
                    if (d < 0.9f) drawCircle(c.textTertiary.copy(alpha = 0.3f * (1f - d * 0.7f)), r, p)
                }
            }
            val fs = (inner.value * 0.36f).sp
            Text(initials, style = NmTheme.type.avatar.copy(fontSize = fs, lineHeight = fs), color = c.textPrimary)
        }
        if (active) {
            Canvas(Modifier.size(size)) {
                val w = 2.2.dp.toPx()
                val r = this.size.minDimension / 2 - w
                val tl = Offset(this.size.width / 2 - r, this.size.height / 2 - r)
                val s = Size(r * 2, r * 2)
                when (c.scene) {
                    Scene.SUITE -> {
                        drawCircle(c.accent.copy(alpha = 0.18f), r, style = Stroke(w))
                        drawArc(c.accent, spin, 220f, false, tl, s, style = Stroke(w, cap = StrokeCap.Round))
                    }
                    Scene.REGGAE -> drawCircle(Brush.sweepGradient(listOf(RgRed, RgGold, RgGreen, RgRed)), r, style = Stroke(w))
                    Scene.NEON -> drawCircle(Brush.sweepGradient(listOf(Color(0xFFFF2BD6), Color(0xFF8A5CFF), Color(0xFF21E6FF), Color(0xFFFF2BD6))), r, style = Stroke(w))
                    else -> drawCircle(c.accent, r, style = Stroke(w))
                }
            }
        }
    }
}

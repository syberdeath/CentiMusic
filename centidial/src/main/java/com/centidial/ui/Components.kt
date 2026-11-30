package com.centidial.ui

import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material3.Icon
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centidial.data.ContactsRepository
import com.centidial.data.PhoneText
import com.centidial.ui.theme.Dial
import com.centidial.ui.theme.DialType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

@Composable
fun Txt(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    maxLines: Int = 1,
    align: TextAlign? = null,
) {
    var s = if (color != Color.Unspecified) style.copy(color = color) else style
    if (align != null) s = s.copy(textAlign = align)
    BasicText(text = text, modifier = modifier, style = s, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

// ---- Contact photos ----

private val photoCache = LruCache<String, Bitmap>(48)

@Composable
fun rememberContactPhoto(uri: String?): Bitmap? {
    val context = LocalContext.current
    val photo by produceState(initialValue = uri?.let { photoCache.get(it) }, uri) {
        if (uri.isNullOrBlank()) {
            value = null
            return@produceState
        }
        photoCache.get(uri)?.let { value = it; return@produceState }
        val loaded = withContext(Dispatchers.IO) { ContactsRepository(context.applicationContext).loadPhoto(uri) }
        if (loaded != null) photoCache.put(uri, loaded)
        value = loaded
    }
    return photo
}

// ---- Dot-matrix avatar ----

/** Brightness 0..1 for each cell of an [n]×[n] grid: a head-and-shoulders silhouette. */
private fun silhouetteGrid(n: Int): FloatArray = FloatArray(n * n) { k ->
    val x = (k % n + 0.5f) / n
    val y = (k / n + 0.5f) / n
    val head = hypot(x - 0.5f, (y - 0.37f) * 1.02f) < 0.165f
    val bx = (x - 0.5f) / 0.33f
    val by = (y - 0.99f) / 0.36f
    val body = bx * bx + by * by < 1f && y > 0.62f
    val r = hypot(x - 0.5f, y - 0.5f) * 2f
    when {
        // Vertical scan lines through the head, like a dot display.
        head -> if ((k % n) % 2 == 0) 1f else 0.72f
        body -> 0.92f
        else -> 0.16f + 0.12f * (1f - r)
    }
}

/** The photo, centre-cropped and sampled to [n]×[n] luminance values. */
private fun photoGrid(bitmap: Bitmap, n: Int): FloatArray {
    val side = minOf(bitmap.width, bitmap.height)
    val cropped = Bitmap.createBitmap(bitmap, (bitmap.width - side) / 2, (bitmap.height - side) / 2, side, side)
    val small = Bitmap.createScaledBitmap(cropped, n, n, true)
    val px = IntArray(n * n)
    small.getPixels(px, 0, n, 0, 0, n, n)
    val lum = FloatArray(n * n) { i ->
        val c = px[i]
        val r = (c shr 16 and 0xFF) / 255f
        val g = (c shr 8 and 0xFF) / 255f
        val b = (c and 0xFF) / 255f
        0.2126f * r + 0.7152f * g + 0.0722f * b
    }
    // Stretch contrast so dark and pale photos both read.
    val lo = lum.minOrNull() ?: 0f
    val hi = lum.maxOrNull() ?: 1f
    val span = (hi - lo).coerceAtLeast(0.08f)
    return FloatArray(n * n) { i -> (0.1f + 0.9f * ((lum[i] - lo) / span)).coerceIn(0f, 1f) }
}

/** A round avatar drawn entirely in dots: the contact photo when there is one, else a silhouette. */
@Composable
fun DotAvatar(photo: Bitmap?, size: Dp, modifier: Modifier = Modifier, resolution: Int = 36) {
    val grid = remember(photo, resolution) { photo?.let { photoGrid(it, resolution) } ?: silhouetteGrid(resolution) }
    Canvas(modifier.size(size)) {
        val n = resolution
        val cell = this.size.minDimension / n
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        for (j in 0 until n) for (i in 0 until n) {
            val p = Offset((i + 0.5f) * cell, (j + 0.5f) * cell)
            if ((p - center).getDistance() > radius - cell * 0.3f) continue
            val v = grid[j * n + i]
            drawCircle(
                color = Color.White.copy(alpha = 0.22f + 0.78f * v),
                radius = cell * 0.5f * (0.28f + 0.62f * v),
                center = p,
            )
        }
    }
}

/**
 * The call screen's centrepiece: the dot avatar with two dotted arcs that orbit while the call is
 * connecting or ringing, and settle once it's answered.
 */
@Composable
fun CallerOrb(photo: Bitmap?, animate: Boolean, modifier: Modifier = Modifier, size: Dp = 300.dp) {
    val transition = rememberInfiniteTransition(label = "orb")
    val spin by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(9000, easing = LinearEasing)),
        label = "spin",
    )
    val pulse by transition.animateFloat(
        initialValue = 0.45f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val r = this.size.minDimension * 0.47f
            val c = Offset(this.size.width / 2f, this.size.height / 2f)
            val rotation = if (animate) spin else 0f
            val strength = if (animate) pulse else 0.5f
            val dot = 1.7.dp.toPx()
            // Two arcs, left and right, fading towards their ends.
            listOf(105f to 150f, -68f to 112f).forEach { (start, sweep) ->
                val steps = (sweep / 4.2f).toInt()
                for (s in 0..steps) {
                    val t = s / steps.toFloat()
                    val a = ((start + rotation + sweep * t) * PI / 180.0)
                    val fade = sin(t * PI).toFloat()
                    drawCircle(
                        color = Color.White.copy(alpha = (0.15f + 0.75f * fade) * strength),
                        radius = dot * (0.6f + 0.5f * fade),
                        center = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat()),
                    )
                }
            }
        }
        DotAvatar(photo = photo, size = size * 0.74f)
    }
}

/** Initials in a dark circle, for list rows. */
@Composable
fun Monogram(name: String?, size: Dp = 44.dp, photoUri: String? = null) {
    val photo = rememberContactPhoto(photoUri)
    if (photo != null) {
        DotAvatar(photo = photo, size = size, resolution = 18)
        return
    }
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Dial.Button),
        contentAlignment = Alignment.Center,
    ) {
        val initials = name?.let(PhoneText::initials).orEmpty()
        if (initials.isNotEmpty()) {
            Txt(initials, DialType.dotLabel.copy(fontSize = (size.value * 0.38f).sp))
        } else {
            Icon(com.centidial.ui.theme.DialIcons.Person, null, tint = Dial.TextSecondary, modifier = Modifier.size(size * 0.5f))
        }
    }
}

/**
 * The round call-screen button: dark circle, light icon; turns white with a black icon when [active].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoundButton(
    icon: ImageVector,
    label: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    size: Dp = 78.dp,
    background: Color = Dial.Button,
    iconTint: Color = Dial.Text,
    iconSize: Dp = 28.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val bg by animateColorAsState(
        when {
            active -> Dial.White
            pressed -> if (background == Dial.Button) Dial.ButtonPressed else background.copy(alpha = 0.85f)
            else -> background
        },
        label = "bg",
    )
    val tint by animateColorAsState(if (active) Dial.Black else iconTint, label = "tint")
    Column(
        modifier.alpha(if (enabled) 1f else 0.38f),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,
    ) {
        Box(
            Modifier
                .size(size)
                .clip(CircleShape)
                .background(bg)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = ripple(),
                    enabled = enabled,
                    role = Role.Button,
                    onClickLabel = label,
                    onClick = onClick,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(iconSize))
        }
        if (label != null) {
            Spacer(Modifier.height(10.dp))
            Txt(label, DialType.buttonLabel)
        }
    }
}

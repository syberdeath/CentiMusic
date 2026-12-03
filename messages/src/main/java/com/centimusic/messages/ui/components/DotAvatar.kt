package com.centimusic.messages.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centimusic.messages.ui.theme.NmTheme
import kotlin.math.hypot

/**
 * A round avatar filled with a faint dot grid, with initials in dot-matrix type. Each person gets
 * their own grid density from their name, so avatars differ without colour. Numbers get "#".
 */
@Composable
fun DotAvatar(name: String, modifier: Modifier = Modifier, size: Dp = 48.dp) {
    val c = NmTheme.colors
    val words = name.split(' ', '-', '_').filter { w -> w.firstOrNull()?.isLetter() == true }
    val initials = if (words.isEmpty()) "#" else words.take(2).joinToString("") { it.first().uppercase() }
    val cells = 7 + (name.hashCode().mod(3))

    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size).clip(CircleShape)) {
            drawCircle(c.surfaceHigh)
            val step = this.size.width / cells
            val r = step * 0.15f
            val center = Offset(this.size.width / 2, this.size.height / 2)
            for (x in 0 until cells) for (y in 0 until cells) {
                val p = Offset(step * (x + 0.5f), step * (y + 0.5f))
                val d = hypot(p.x - center.x, p.y - center.y) / (this.size.width / 2)
                if (d < 0.9f) drawCircle(c.textTertiary.copy(alpha = 0.32f * (1f - d * 0.7f)), r, p)
            }
        }
        val fs = (size.value * 0.36f).sp
        Text(initials, style = NmTheme.type.avatar.copy(fontSize = fs, lineHeight = fs), color = c.textPrimary)
    }
}

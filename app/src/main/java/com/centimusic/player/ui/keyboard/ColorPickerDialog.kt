package com.centimusic.player.ui.keyboard

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.centimusic.player.keyboard.KeyboardPalette
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.Spacing

private val presetSwatches = listOf(
    0xFFD71921, 0xFFFF2B2B, 0xFF3B0B0E, 0xFFFF9F0A, 0xFFFFD60A, 0xFF30D158, 0xFF0A84FF, 0xFFBF5AF2,
    0xFF000000, 0xFF111113, 0xFF1D1D1D, 0xFF2B2B2E, 0xFF46464A, 0xFF8E8E93, 0xFFD5D4CF, 0xFFFFFFFF,
).map { it.toInt() }

/** HSV colour picker: saturation/brightness panel, hue bar, hex entry and quick swatches. */
@Composable
fun ColorPickerDialog(title: String, initial: Int, onConfirm: (Int) -> Unit, onDismiss: () -> Unit) {
    val colors = NmTheme.colors
    val start = remember(initial) { FloatArray(3).also { android.graphics.Color.colorToHSV(initial, it) } }
    var hue by remember { mutableFloatStateOf(start[0]) }
    var sat by remember { mutableFloatStateOf(start[1]) }
    var value by remember { mutableFloatStateOf(start[2]) }
    var hexText by remember { mutableStateOf(KeyboardPalette.toHex(initial)) }
    val argb = android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value))

    fun setFromArgb(c: Int, updateText: Boolean = true) {
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(c, hsv)
        // Grays have no hue: keep the bar where it was.
        if (hsv[1] > 0f) hue = hsv[0]
        sat = hsv[1]
        value = hsv[2]
        if (updateText) hexText = KeyboardPalette.toHex(c)
    }
    fun syncText() {
        hexText = KeyboardPalette.toHex(android.graphics.Color.HSVToColor(floatArrayOf(hue, sat, value)))
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surface)
                .padding(Spacing.xl),
        ) {
            Text(title, style = NmTheme.type.sectionTitle, color = colors.textPrimary)
            Spacer(Modifier.height(Spacing.l))

            // Saturation (x) and brightness (y) for the current hue.
            val hueColor = Color.hsv(hue, 1f, 1f)
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1.6f)
                    .clip(RoundedCornerShape(16.dp))
                    .semantics { contentDescription = "Saturation and brightness" }
                    .drawWithContent {
                        drawRect(Brush.horizontalGradient(listOf(Color.White, hueColor)))
                        drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
                        val c = Offset(sat * size.width, (1f - value) * size.height)
                        drawCircle(Color.White, 11.dp.toPx(), c, style = Stroke(2.5.dp.toPx()))
                        drawCircle(Color.Black.copy(alpha = 0.35f), 12.5.dp.toPx(), c, style = Stroke(1.dp.toPx()))
                    }
                    .trackPointer { pos, size ->
                        sat = (pos.x / size.width).coerceIn(0f, 1f)
                        value = 1f - (pos.y / size.height).coerceIn(0f, 1f)
                        syncText()
                    },
            )
            Spacer(Modifier.height(Spacing.l))

            // Hue.
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(28.dp)
                    .clip(RoundedCornerShape(50))
                    .semantics { contentDescription = "Hue" }
                    .drawWithContent {
                        drawRect(Brush.horizontalGradient((0..6).map { Color.hsv(minOf(it * 60f, 359.9f), 1f, 1f) }))
                        val x = (hue / 360f) * size.width
                        val r = size.height / 2 - 2.dp.toPx()
                        drawCircle(Color.White, r, Offset(x.coerceIn(r, size.width - r), size.height / 2), style = Stroke(3.dp.toPx()))
                    }
                    .trackPointer { pos, size ->
                        hue = ((pos.x / size.width).coerceIn(0f, 1f) * 360f).coerceAtMost(359.9f)
                        syncText()
                    },
            )
            Spacer(Modifier.height(Spacing.l))

            Row(verticalAlignment = Alignment.CenterVertically) {
                // Before / after.
                Row(
                    Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .border(1.dp, colors.divider, RoundedCornerShape(12.dp)),
                ) {
                    Box(Modifier.size(width = 36.dp, height = 44.dp).background(Color(initial)))
                    Box(Modifier.size(width = 36.dp, height = 44.dp).background(Color(argb)))
                }
                Spacer(Modifier.width(Spacing.m))
                BasicTextField(
                    value = hexText,
                    onValueChange = { text ->
                        val cleaned = text.uppercase().filter { it == '#' || it.digitToIntOrNull(16) != null }.take(7)
                        hexText = cleaned
                        val digits = cleaned.removePrefix("#")
                        if (digits.length == 6) KeyboardPalette.parseHex(digits)?.let { setFromArgb(it, updateText = false) }
                    },
                    singleLine = true,
                    textStyle = NmTheme.type.title.copy(color = colors.textPrimary),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters, imeAction = ImeAction.Done),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.surfaceHigh)
                        .padding(horizontal = Spacing.m, vertical = Spacing.m)
                        .semantics { contentDescription = "Hex colour" },
                )
            }
            Spacer(Modifier.height(Spacing.l))

            presetSwatches.chunked(8).forEach { row ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    row.forEach { c ->
                        val chosen = (c and 0xFFFFFF) == (argb and 0xFFFFFF)
                        Box(
                            Modifier
                                .padding(vertical = 4.dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(if (chosen) 2.dp else 1.dp, if (chosen) colors.textPrimary else colors.divider, CircleShape)
                                .clickable { setFromArgb(c) }
                                .semantics { contentDescription = KeyboardPalette.toHex(c) },
                        )
                    }
                }
            }
            Spacer(Modifier.height(Spacing.m))

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = onDismiss) { Text("Cancel", color = colors.textSecondary) }
                TextButton(onClick = { onConfirm(argb or (0xFF shl 24)) }) { Text("Select", color = colors.accent) }
            }
        }
    }
}

/** Reports the finger position while it is down: on touch and while dragging. */
private fun Modifier.trackPointer(onPosition: (Offset, IntSize) -> Unit): Modifier = this.then(
    Modifier.pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown()
            onPosition(down.position, size)
            down.consume()
            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break
                onPosition(change.position, size)
                change.consume()
            }
        }
    },
)

package com.centidial.ui.components

import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.Settings
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centidial.data.PhoneText
import com.centidial.ui.theme.NmTheme

private val ROWS = listOf("123", "456", "789", "*0#")

/** Keypad DTMF tones; on when the app setting and the phone's "dial pad tones" are both on. */
class KeyTones(private val generator: ToneGenerator?) {
    fun play(key: Char) {
        generator ?: return
        val tone = when (key) {
            in '0'..'9' -> ToneGenerator.TONE_DTMF_0 + (key - '0')
            '*' -> ToneGenerator.TONE_DTMF_S
            '#' -> ToneGenerator.TONE_DTMF_P
            else -> return
        }
        generator.startTone(tone, 120)
    }

    fun release() {
        runCatching { generator?.release() }
    }
}

@Composable
fun rememberKeyTones(): KeyTones {
    val context = LocalContext.current
    val appSetting = LocalPrefs.current.keypadTones
    val tones = remember(appSetting) {
        val system = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.DTMF_TONE_WHEN_DIALING, 1) == 1
        }.getOrDefault(true)
        KeyTones(if (appSetting && system) runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 70) }.getOrNull() else null)
    }
    DisposableEffect(tones) { onDispose { tones.release() } }
    return tones
}

/** The 4×3 dot-matrix keypad. */
@Composable
fun Keypad(
    onDigit: (Char) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: ((Char) -> Boolean)? = null,
    keySize: Dp = 74.dp,
    rowGap: Dp = 12.dp,
    tones: KeyTones? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(rowGap)) {
        ROWS.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(keySize * 0.36f)) {
                row.forEach { key ->
                    Key(
                        key = key,
                        size = keySize,
                        onClick = { tones?.play(key); onDigit(key) },
                        onLongClick = onLongPress?.let { handler -> { handler(key) } },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Key(key: Char, size: Dp, onClick: () -> Unit, onLongClick: (() -> Boolean)?) {
    val colors = NmTheme.colors
    val haptics = LocalHapticFeedback.current
    val hapticsOn = LocalPrefs.current.keypadHaptics
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(if (pressed) colors.surfaceHigh else Color.Transparent)
            .drawBehind {
                // A ring of faint dots around each key, like a dot display.
                val r = this.size.minDimension / 2f - 1.5.dp.toPx()
                val c = Offset(this.size.width / 2f, this.size.height / 2f)
                val count = 40
                for (k in 0 until count) {
                    val a = 2f * PI.toFloat() * k / count
                    drawCircle(colors.textPrimary, radius = 0.9.dp.toPx(), center = Offset(c.x + r * cos(a), c.y + r * sin(a)), alpha = 0.22f)
                }
            }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = key.toString(),
                onLongClick = onLongClick?.let { lc ->
                    {
                        if (lc() && hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                onClick = {
                    if (hapticsOn) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val scale = size.value / 74f
            Text(
                key.toString(),
                style = NmTheme.type.keyDigit.copy(fontSize = NmTheme.type.keyDigit.fontSize * scale),
                color = colors.textPrimary,
            )
            val letters = PhoneText.keyLetters(key)
            if (letters.isNotEmpty()) {
                Text(letters, style = NmTheme.type.dotCaption.copy(fontSize = 10.sp, lineHeight = 12.sp), color = colors.textTertiary)
            } else {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

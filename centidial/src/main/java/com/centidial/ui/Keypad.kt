package com.centidial.ui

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
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.centidial.data.PhoneText
import com.centidial.ui.theme.Dial
import com.centidial.ui.theme.DialType

private val ROWS = listOf("123", "456", "789", "*0#")

/** Plays the keypad's DTMF tones when the phone's "dial pad tones" setting is on. */
class KeyTones(private val generator: ToneGenerator?, private val enabled: Boolean) {
    fun play(key: Char) {
        if (!enabled || generator == null) return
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
    val tones = remember {
        val enabled = runCatching {
            Settings.System.getInt(context.contentResolver, Settings.System.DTMF_TONE_WHEN_DIALING, 1) == 1
        }.getOrDefault(true)
        val generator = if (enabled) runCatching { ToneGenerator(AudioManager.STREAM_DTMF, 70) }.getOrNull() else null
        KeyTones(generator, enabled)
    }
    DisposableEffect(tones) {
        onDispose { tones.release() }
    }
    return tones
}

/** The 4×3 dot-matrix keypad. */
@Composable
fun Keypad(
    onDigit: (Char) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: ((Char) -> Boolean)? = null,
    keySize: Dp = 76.dp,
    rowGap: Dp = 14.dp,
    tones: KeyTones? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(rowGap)) {
        ROWS.forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(keySize * 0.42f)) {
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
    val haptics = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .background(Dial.Surface)
            .combinedClickable(
                interactionSource = interaction,
                indication = ripple(color = Dial.White),
                role = Role.Button,
                onClickLabel = key.toString(),
                onLongClick = onLongClick?.let { lc ->
                    {
                        if (lc()) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    }
                },
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onClick()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            val letters = PhoneText.keyLetters(key)
            Txt(key.toString(), DialType.keyDigit.copy(fontSize = DialType.keyDigit.fontSize * (size.value / 76f)))
            if (letters.isNotEmpty()) {
                Txt(letters, DialType.keyLetters)
            } else if (key == '1') {
                // Voicemail hint, like a printed keypad.
                Txt("◦◦", DialType.keyLetters)
            } else {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

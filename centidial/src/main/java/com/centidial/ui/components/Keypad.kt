package com.centidial.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.em
import com.centi.kit.theme.DialIcons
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
import com.centi.kit.theme.NmTheme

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

/** The 4×3 keypad: large light digits, letters under them, a red-lit press. */
@Composable
fun Keypad(
    onDigit: (Char) -> Unit,
    modifier: Modifier = Modifier,
    onLongPress: ((Char) -> Boolean)? = null,
    keySize: Dp = 74.dp,
    rowGap: Dp = 12.dp,
    tones: KeyTones? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(rowGap), horizontalAlignment = Alignment.CenterHorizontally) {
        ROWS.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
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
    val lit by animateFloatAsState(if (pressed) 1f else 0f, tween(if (pressed) 60 else 320), label = "lit")
    Box(
        Modifier
            .size(width = size * 1.45f, height = size)
            .clip(RoundedCornerShape(50))
            .drawBehind {
                if (lit > 0f) {
                    // Pressed: a red glow and a charcoal pill behind the digit.
                    drawRoundRect(colors.surfaceHigh.copy(alpha = lit), cornerRadius = CornerRadius(this.size.height / 2))
                    drawRoundRect(
                        Brush.radialGradient(listOf(colors.accent.copy(alpha = 0.28f * lit), Color.Transparent), radius = this.size.width / 1.6f),
                        cornerRadius = CornerRadius(this.size.height / 2),
                    )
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
            val scale = (size.value / 66f).coerceAtMost(1.1f)
            Text(
                key.toString(),
                style = NmTheme.type.keyDigit.copy(fontSize = NmTheme.type.keyDigit.fontSize * scale, lineHeight = NmTheme.type.keyDigit.fontSize * scale * 1.05f),
                color = lerp(colors.textPrimary, colors.accent, lit),
            )
            val letters = PhoneText.keyLetters(key)
            when {
                letters.isNotEmpty() -> Text(letters, style = NmTheme.type.caption.copy(fontSize = 10.sp, lineHeight = 12.sp, letterSpacing = 0.1.em), color = colors.textSecondary)
                key == '1' -> Icon(DialIcons.Voicemail, "Voicemail", tint = colors.textSecondary, modifier = Modifier.size(12.dp))
                key == '0' -> Text("+", style = NmTheme.type.caption.copy(fontSize = 10.sp, lineHeight = 12.sp), color = colors.textSecondary)
                else -> Spacer(Modifier.height(12.dp))
            }
        }
    }
}

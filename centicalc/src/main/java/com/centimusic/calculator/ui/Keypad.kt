package com.centimusic.calculator.ui

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.min
import com.centi.kit.theme.NmTheme

/** Whether keys buzz, from Settings. */
val LocalHaptics = staticCompositionLocalOf { true }

/** One key of any keypad; [press] says what it does, so the converter can share these keys. */
class Pad(
    val label: String,
    val role: KeyRole,
    val description: String = label,
    val icon: ImageVector? = null,
    val active: Boolean = false,
    val onHold: (() -> Unit)? = null,
    val press: () -> Unit,
)

@Composable
fun KeyGrid(rows: List<List<Pad>>, keyHeight: Dp, gap: Dp, modifier: Modifier = Modifier) {
    val scene = NmTheme.colors.scene
    val dark = NmTheme.colors.isDark
    val look = remember(scene, dark) { keyLook(scene, dark) }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(gap)) {
        rows.forEachIndexed { row, pads ->
            Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
                pads.forEach { CalcKey(it, look, row, keyHeight, Modifier.weight(1f)) }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CalcKey(pad: Pad, look: KeyLook, row: Int, height: Dp, modifier: Modifier) {
    val c = NmTheme.colors
    val view = LocalView.current
    val haptics = LocalHaptics.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    // Down at once, back with a little spring.
    val press by animateFloatAsState(if (pressed) 1f else 0f, spring(0.55f, if (pressed) Spring.StiffnessHigh else Spring.StiffnessMediumLow), label = "press")
    val (fill, content) = keyColors(pad.role, c, look, row, pad.active)
    val tap = { if (haptics) view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP) }

    // Labels follow the key, not the system text size, so they always fit it.
    val density = LocalDensity.current
    val labelSize = when {
        pad.role == KeyRole.SCIENCE -> min(height * 0.4f, 19.dp)
        pad.label.length > 1 -> min(height * 0.32f, 24.dp)
        pad.role == KeyRole.DIGIT -> min(height * 0.44f, 34.dp)
        else -> min(height * 0.48f, 36.dp)
    }
    Box(
        modifier
            .height(height)
            .graphicsLayer {
                val s = 1f - 0.05f * press
                scaleX = s; scaleY = s
            }
            .drawBehind {
                val t = press.coerceIn(0f, 1f)
                drawKey(look, c, lerp(fill, content.copy(alpha = fill.alpha), 0.16f * t), pad.role, t)
            }
            .combinedClickable(
                interactionSource = interaction,
                indication = null,
                onLongClick = pad.onHold?.let { hold -> { tap(); hold() } },
                onClick = { tap(); pad.press() },
            )
            .semantics { contentDescription = pad.description; role = Role.Button },
        contentAlignment = Alignment.Center,
    ) {
        if (pad.icon != null) {
            Icon(pad.icon, null, tint = content, modifier = Modifier.size(min(height * 0.42f, 27.dp)))
        } else {
            val size = with(density) { labelSize.toSp() }
            Text(
                pad.label,
                style = NmTheme.type.keyDigit.copy(
                    fontSize = size, lineHeight = size * 1.1f, letterSpacing = 0.em,
                    fontWeight = if (pad.role == KeyRole.DIGIT || pad.role == KeyRole.SCIENCE) FontWeight.Normal else FontWeight.Medium,
                ),
                color = content, maxLines = 1, softWrap = false,
            )
        }
    }
}

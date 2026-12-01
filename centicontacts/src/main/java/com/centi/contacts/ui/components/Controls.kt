package com.centi.contacts.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.centi.contacts.ui.theme.C
import com.centi.contacts.ui.theme.CIcons
import kotlin.math.roundToInt

/** Round icon button on a card-coloured disc. */
@Composable
fun RoundButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    background: Color = C.colors.card,
    tint: Color = C.colors.text,
    enabled: Boolean = true,
) {
    val haptics = rememberHaptics()
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(background)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.tick()
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = if (enabled) tint else tint.copy(alpha = 0.3f), modifier = Modifier.size(size * 0.45f))
    }
}

/** The red call capsule: the one loud element on any screen. */
@Composable
fun CallPill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, height: Dp = 56.dp) {
    val colors = C.colors
    val haptics = rememberHaptics()
    Row(
        modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(if (enabled) colors.red else colors.cardHigh)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.confirm()
                onClick()
            }
            .padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val fg = if (enabled) colors.onRed else colors.textFaint
        Icon(CIcons.CallFilled, contentDescription = null, tint = fg, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(label.uppercase(), style = C.type.mono.copy(fontSize = 13.sp), color = fg)
    }
}

/** Outline capsule for quiet actions. */
@Composable
fun OutlinePill(label: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null) {
    val colors = C.colors
    Row(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .border(1.dp, colors.line, RoundedCornerShape(50))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = colors.text, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
        }
        Text(label.uppercase(), style = C.type.mono, color = colors.text)
    }
}

/**
 * Three-way switch with a sliding filled thumb that follows the pager as you swipe.
 * [position] is the page plus the swipe fraction.
 */
@Composable
fun SegmentedSwitch(
    labels: List<String>,
    position: Float,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    track: Color = C.colors.card,
) {
    val colors = C.colors
    val haptics = rememberHaptics()
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(track)
            .padding(4.dp),
    ) {
        val segment = maxWidth / labels.size
        val segmentPx = with(LocalDensity.current) { segment.toPx() }
        Box(
            Modifier
                .offset { IntOffset((segmentPx * position).roundToInt(), 0) }
                .width(segment)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(colors.text),
        )
        Row(Modifier.fillMaxWidth().fillMaxHeight()) {
            labels.forEachIndexed { i, label ->
                val active = (position + 0.5f).toInt() == i
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .clickable(role = Role.Tab) {
                            if (!active) haptics.tick()
                            onSelect(i)
                        }
                        .semantics { selected = active },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        label.uppercase(),
                        style = C.type.mono.copy(letterSpacing = 0.08.em),
                        color = if (active) colors.bg else colors.textDim,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** Search capsule with a mono placeholder. */
@Composable
fun SearchPill(value: String, onValueChange: (String) -> Unit, placeholder: String, modifier: Modifier = Modifier) {
    val colors = C.colors
    Row(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.card)
            .padding(start = 16.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(CIcons.Search, contentDescription = null, tint = colors.textDim, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(12.dp))
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder.uppercase(), style = C.type.mono, color = colors.textFaint)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = C.type.body.copy(color = colors.text),
                cursorBrush = SolidColor(colors.red),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                modifier = Modifier.fillMaxWidth(),
            )
        }
        if (value.isNotEmpty()) {
            RoundButton(CIcons.Close, "Clear search", { onValueChange("") }, size = 40.dp, background = Color.Transparent, tint = colors.textDim)
        }
    }
}

/** Small round avatar: photo, or initials in dot-matrix type. */
@Composable
fun Avatar(initials: String, photoUri: String?, size: Dp, modifier: Modifier = Modifier) {
    val colors = C.colors
    val photo = rememberContactPhoto(photoUri, size)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.cardHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(photo.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.size(size))
        } else {
            val fs = (size.value * 0.38f).sp
            Text(initials, style = C.type.dot.copy(fontSize = fs, lineHeight = fs), color = colors.text, maxLines = 1)
        }
    }
}

/** Mono uppercase label: "MOBILE", "248 PEOPLE". */
@Composable
fun Label(text: String, modifier: Modifier = Modifier, color: Color = C.colors.textFaint) {
    Text(text.uppercase(), style = C.type.mono, color = color, modifier = modifier)
}

/** Centered notice for permission, empty and error states, headed by a dot portrait icon. */
@Composable
fun Notice(
    code: String,
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val colors = C.colors
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DotPortrait(code, photo = null, size = 112.dp, grid = 15)
        Spacer(Modifier.height(24.dp))
        Text(title.uppercase(), style = C.type.dot, color = colors.text, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        Text(message, style = C.type.bodySmall, color = colors.textDim, textAlign = TextAlign.Center)
        if (action != null && onAction != null) {
            Spacer(Modifier.height(24.dp))
            Box(
                Modifier
                    .height(44.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.text)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(action.uppercase(), style = C.type.mono, color = colors.bg)
            }
        }
    }
}

/** Nothing-style switch: a capsule with a sliding dot; on = filled track, red dot. */
@Composable
fun DotToggle(checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val colors = C.colors
    val haptics = rememberHaptics()
    val x by androidx.compose.animation.core.animateDpAsState(if (checked) 22.dp else 0.dp, label = "toggle")
    Box(
        modifier
            .size(width = 52.dp, height = 30.dp)
            .clip(RoundedCornerShape(50))
            .background(if (checked) colors.text else colors.cardHigh)
            .clickable(role = Role.Switch) {
                haptics.tick()
                onChange(!checked)
            }
            .semantics { selected = checked }
            .padding(4.dp),
    ) {
        Box(
            Modifier
                .offset(x = x)
                .size(22.dp)
                .clip(CircleShape)
                .background(if (checked) colors.red else colors.textFaint),
        )
    }
}

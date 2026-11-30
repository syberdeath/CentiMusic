package com.centimusic.contacts.ui

import android.graphics.Bitmap
import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centimusic.contacts.data.Contact
import com.centimusic.contacts.data.ContactsRepository
import kotlin.math.PI
import kotlin.math.sin

/** Light, Nothing-style haptic ticks. Respects the system "touch feedback" setting. */
@Stable
class Haptics(private val view: View) {
    fun tick() {
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
    }

    fun confirm() {
        view.performHapticFeedback(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.CONTEXT_CLICK,
        )
    }

    fun gesture() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }
}

@Composable
fun rememberHaptics(): Haptics {
    val view = LocalView.current
    return remember(view) { Haptics(view) }
}

/** 48dp touch target around a 24dp icon. */
@Composable
fun NmIconButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = NmTheme.colors.textPrimary,
    iconSize: Dp = 24.dp,
) {
    Box(
        modifier
            .size(Spacing.touchTarget)
            .clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription, tint = tint, modifier = Modifier.size(iconSize))
    }
}

/** A round action disc: red for the primary action (call), soft grey for the rest. */
@Composable
fun ActionDisc(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
    primary: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = NmTheme.colors
    val haptics = rememberHaptics()
    val bg = when {
        !enabled -> colors.surface
        primary -> colors.accent
        else -> colors.surfaceHigh
    }
    val fg = when {
        !enabled -> colors.textTertiary.copy(alpha = 0.5f)
        primary -> colors.onAccent
        else -> colors.textPrimary
    }
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(bg)
            .clickable(enabled = enabled, role = Role.Button) {
                haptics.tick()
                onClick()
            }
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(size * 0.42f))
    }
}

/** Compact pill used for secondary actions. */
@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    filled: Boolean = false,
) {
    val colors = NmTheme.colors
    Row(
        modifier
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .background(if (filled) colors.inverse else colors.surfaceHigh)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        val content = if (filled) colors.onInverse else colors.textPrimary
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.s))
        }
        Text(text, style = NmTheme.type.label, color = content)
    }
}

/** Nothing OS-style dotted rule. */
@Composable
fun NmDivider(modifier: Modifier = Modifier, startIndent: Dp = 0.dp) {
    val color = NmTheme.colors.textPrimary
    Canvas(
        modifier
            .padding(start = startIndent)
            .fillMaxWidth()
            .height(2.dp),
    ) {
        val step = 5.dp.toPx()
        val r = 0.7.dp.toPx()
        var x = r
        while (x < size.width) {
            drawCircle(color, radius = r, center = Offset(x, size.height / 2), alpha = 0.22f)
            x += step
        }
    }
}

/** Faint dot lattice drawn behind content, like Nothing OS wallpapers. */
fun Modifier.dotGrid(color: Color, spacing: Dp = 18.dp, alpha: Float = 0.07f): Modifier =
    this.then(
        Modifier.drawBehind {
            val step = spacing.toPx()
            val r = 0.9.dp.toPx()
            var y = step / 2
            while (y < size.height) {
                var x = step / 2
                while (x < size.width) {
                    drawCircle(color, radius = r, center = Offset(x, y), alpha = alpha)
                    x += step
                }
                y += step
            }
        },
    )

/** "Favourites ........ See all", with optional spec-sheet numbering. */
@Composable
fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: (() -> Unit)? = null,
    number: Int? = null,
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.gutter),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (number != null) {
            Text(
                number.toString().padStart(2, '0'),
                style = NmTheme.type.dotCaption,
                color = NmTheme.colors.textTertiary,
                modifier = Modifier.padding(end = Spacing.s),
            )
        }
        Text(title, style = NmTheme.type.sectionTitle, color = NmTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        if (action != null && onAction != null) {
            Text(
                action,
                style = NmTheme.type.dotCaption,
                color = NmTheme.colors.textSecondary,
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = Spacing.xs, vertical = Spacing.s),
            )
        }
    }
}

/** Large dot-matrix screen title with trailing actions. */
@Composable
fun ScreenTitle(title: String, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = Spacing.gutter, end = Spacing.s, top = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = NmTheme.type.screenTitle, color = NmTheme.colors.textPrimary, modifier = Modifier.weight(1f))
        actions()
    }
}

/** Back arrow + actions, for the contact page. */
@Composable
fun TopBar(onBack: () -> Unit, modifier: Modifier = Modifier, actions: @Composable RowScope.() -> Unit = {}) {
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = Spacing.xs, vertical = Spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NmIconButton(NmIcons.Back, "Back", onBack)
        Spacer(Modifier.weight(1f))
        actions()
    }
}

/** Nothing-style widget tile: icon in a circle, a big dot-matrix value and a small label. */
@Composable
fun StatTile(
    icon: ImageVector,
    value: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconTint: Color = NmTheme.colors.textPrimary,
) {
    val colors = NmTheme.colors
    Column(
        modifier
            .height(118.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(Spacing.l),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(colors.surfaceHigh),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(17.dp))
        }
        Column {
            Text(value, style = NmTheme.type.screenTitle.copy(fontSize = 34.sp, lineHeight = 36.sp), color = colors.textPrimary, maxLines = 1)
            Text(label.uppercase(), style = NmTheme.type.dotCaption.copy(fontSize = 11.sp), color = colors.textSecondary, maxLines = 1)
        }
    }
}

/**
 * An icon redrawn as a dot-matrix display: the vector is rasterised onto a small grid, lit cells
 * become dots and unlit cells stay as a faint matrix.
 */
@Composable
fun DotMatrixIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    grid: Int = 16,
    color: Color = NmTheme.colors.textPrimary,
) {
    val painter = rememberVectorPainter(icon)
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val lit = remember(icon, grid) {
        val scale = 4
        val res = grid * scale
        val bitmap = ImageBitmap(res, res)
        val canvas = androidx.compose.ui.graphics.Canvas(bitmap)
        val inset = scale.toFloat()
        CanvasDrawScope().draw(density, direction, canvas, Size(res.toFloat(), res.toFloat())) {
            drawContext.transform.translate(inset, inset)
            with(painter) { draw(Size(res - 2 * inset, res - 2 * inset)) }
        }
        val pixels = IntArray(res * res)
        bitmap.readPixels(pixels)
        BooleanArray(grid * grid) { cell ->
            val cx = cell % grid
            val cy = cell / grid
            var hit = false
            for (y in cy * scale until (cy + 1) * scale) {
                for (x in cx * scale until (cx + 1) * scale) {
                    if ((pixels[y * res + x] ushr 24) > 110) hit = true
                }
            }
            hit
        }
    }
    Canvas(modifier.size(size)) {
        val step = this.size.width / grid
        val r = step * 0.34f
        for (cell in 0 until grid * grid) {
            val center = Offset(step * (cell % grid + 0.5f), step * (cell / grid + 0.5f))
            if (lit[cell]) drawCircle(color, radius = r, center = center, alpha = 0.9f)
            else drawCircle(color, radius = r * 0.7f, center = center, alpha = 0.07f)
        }
    }
}

/** Dot-matrix loader: a 5×5 grid of dots bouncing like a tiny equalizer. */
@Composable
fun DotLoader(modifier: Modifier = Modifier) {
    val color = NmTheme.colors.textPrimary
    val phase by rememberInfiniteTransition(label = "loader").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1_100, easing = LinearEasing)),
        label = "phase",
    )
    Canvas(modifier.size(width = 40.dp, height = 28.dp)) {
        val cols = 5
        val rows = 5
        val sx = size.width / cols
        val sy = size.height / rows
        val r = minOf(sx, sy) * 0.3f
        for (c in 0 until cols) {
            val wave = 0.5f + 0.5f * sin(2f * PI.toFloat() * (phase + c * 0.19f))
            val lit = 1 + (wave * (rows - 1)).toInt()
            for (row in 0 until rows) {
                drawCircle(
                    color,
                    radius = r,
                    center = Offset(sx * (c + 0.5f), size.height - sy * (row + 0.5f)),
                    alpha = if (row < lit) 0.95f else 0.12f,
                )
            }
        }
    }
}

@Composable
fun LoadingState(label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(Spacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DotLoader()
        Spacer(Modifier.height(Spacing.l))
        Text(label, style = NmTheme.type.bodySmall, color = NmTheme.colors.textSecondary)
    }
}

/** Centered message with optional actions, for empty, permission and error states. */
@Composable
fun EmptyState(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = NmIcons.Person,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
) {
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.xxxl, vertical = Spacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        DotMatrixIcon(icon)
        Spacer(Modifier.height(Spacing.xl))
        Text(title, style = NmTheme.type.sectionTitle, color = NmTheme.colors.textPrimary, textAlign = TextAlign.Center)
        Spacer(Modifier.height(Spacing.s))
        Text(message, style = NmTheme.type.body, color = NmTheme.colors.textSecondary, textAlign = TextAlign.Center)
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(Spacing.xl))
            PillButton(actionLabel, onAction, filled = true)
        }
        if (secondaryLabel != null && onSecondary != null) {
            Spacer(Modifier.height(Spacing.s))
            PillButton(secondaryLabel, onSecondary)
        }
    }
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
 * Round avatar: the contact photo when there is one, otherwise their initials in dot-matrix type
 * on a soft disc. Monochrome on purpose: red is kept for actions.
 */
@Composable
fun Avatar(name: String, initials: String, photoUri: String?, size: Dp, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val photo = rememberContactPhoto(photoUri, size)
    Box(
        modifier
            .size(size)
            .clip(CircleShape)
            .background(colors.surfaceHigh),
        contentAlignment = Alignment.Center,
    ) {
        if (photo != null) {
            Image(
                photo.asImageBitmap(),
                contentDescription = name,
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(size),
            )
        } else {
            val fontSize = (size.value * 0.36f).sp
            Text(
                initials,
                style = NmTheme.type.screenTitle.copy(fontSize = fontSize, lineHeight = fontSize),
                color = colors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun ContactAvatar(contact: Contact, size: Dp, modifier: Modifier = Modifier) =
    Avatar(contact.name, contact.initials, contact.photoThumbUri, size, modifier)

/** One contact in a list: avatar, name, number; a quick-call disc on the right. */
@Composable
fun ContactRow(
    contact: Contact,
    onClick: () -> Unit,
    onCall: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val colors = NmTheme.colors
    Row(
        modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(start = Spacing.gutter, end = Spacing.xs, top = Spacing.s, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ContactAvatar(contact, 44.dp)
        Spacer(Modifier.width(Spacing.l))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    contact.name,
                    style = NmTheme.type.title,
                    color = colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (contact.starred) {
                    Spacer(Modifier.width(Spacing.s))
                    Icon(ContactIcons.StarFilled, contentDescription = "Favourite", tint = colors.textTertiary, modifier = Modifier.size(12.dp))
                }
            }
            if (contact.phone != null) {
                Spacer(Modifier.height(Spacing.xxs))
                Text(contact.phone, style = NmTheme.type.bodySmall, color = colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        if (onCall != null) {
            NmIconButton(ContactIcons.Call, "Call ${contact.name}", onCall, tint = colors.textSecondary, iconSize = 20.dp)
        }
    }
}

enum class Tab(val route: String, val label: String) { HOME("home", "Contacts"), SEARCH("search", "Search"), FAVOURITES("favourites", "Favourites") }

/** Floating Nothing-style dock: a rounded capsule of icons, the active tab marked by a dot. */
@Composable
fun BottomDock(selected: Tab?, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val colors = NmTheme.colors
    val haptics = rememberHaptics()
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(top = 6.dp, bottom = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier
                .width(232.dp)
                .height(60.dp)
                .clip(RoundedCornerShape(30.dp))
                .background(colors.surface),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Tab.entries.forEach { tab ->
                val isSelected = tab == selected
                val icon = when (tab) {
                    Tab.HOME -> NmIcons.Person
                    Tab.SEARCH -> NmIcons.Search
                    Tab.FAVOURITES -> ContactIcons.Star
                }
                Column(
                    Modifier
                        .weight(1f)
                        .height(60.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = ripple(bounded = false, radius = 30.dp),
                            role = Role.Tab,
                        ) {
                            if (!isSelected) haptics.tick()
                            onSelect(tab)
                        }
                        .semantics { contentDescription = tab.label; this.selected = isSelected },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = if (isSelected) colors.textPrimary else colors.textTertiary, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(6.dp))
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (isSelected) colors.textPrimary else Color.Transparent),
                    )
                }
            }
        }
    }
}

/** Space the floating dock takes at the bottom of tab screens. */
val DockPadding = 96.dp

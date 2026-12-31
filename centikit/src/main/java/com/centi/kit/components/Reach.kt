package com.centi.kit.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.centi.kit.theme.DialIcons
import com.centi.kit.theme.NmTheme
import com.centi.kit.theme.Spacing

/** The height [ReachBar] adds above whatever it sits on; leave it under scrolling content. */
val ReachBarHeight: Dp = 66.dp

private val Field = RoundedCornerShape(18.dp)

/** Lifts a bar above [resting], or above the keyboard while that is open. */
@Composable
fun reachBottom(resting: Dp): Dp {
    val keyboard = with(LocalDensity.current) { WindowInsets.ime.getBottom(this).toDp() }
    return maxOf(resting, keyboard + Spacing.s)
}

/**
 * Search and the main button at the bottom, under the thumb. Sits above the bottom bar ([resting] from
 * the edge) and rises with the keyboard.
 */
@Composable
fun ReachBar(
    query: String,
    onChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    resting: Dp = SuiteDockClearance - Spacing.xs,
    autoFocus: Boolean = false,
    action: (@Composable () -> Unit)? = null,
) = ReachRow(modifier, resting, action) {
    SearchField(query, onChange, it, placeholder = placeholder, autoFocus = autoFocus)
}

/** [ReachBar] for apps whose search has a page of its own: the field is a button that opens it. */
@Composable
fun ReachSearchButton(
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    resting: Dp = SuiteDockClearance - Spacing.xs,
) = ReachRow(modifier, resting, null) {
    val c = NmTheme.colors
    Row(
        it.fillMaxWidth().height(50.dp).border(1.dp, c.divider, Field).clip(Field).background(c.surface)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = Spacing.l),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Icon(DialIcons.Search, null, tint = c.textSecondary, modifier = Modifier.size(20.dp))
        Text(placeholder, style = NmTheme.type.body.copy(fontSize = 15.sp), color = c.textSecondary, maxLines = 1)
    }
}

@Composable
private fun ReachRow(modifier: Modifier, resting: Dp, action: (@Composable () -> Unit)?, field: @Composable (Modifier) -> Unit) {
    val back = NmTheme.colors.background
    Box(modifier.fillMaxWidth()) {
        // Lists fade out behind the field and down to the bottom bar.
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0f to Color.Transparent, 0.35f to back.copy(alpha = 0.9f), 1f to back.copy(alpha = 0.96f))))
        Row(
            Modifier.align(Alignment.BottomCenter).padding(start = Spacing.l, end = Spacing.l, top = Spacing.l, bottom = reachBottom(resting)).widthIn(max = 520.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            // Solid behind the field, so names passing under it don't show through.
            Box(
                Modifier.weight(1f).shadow(10.dp, Field, ambientColor = Color.Black.copy(alpha = 0.35f), spotColor = Color.Black.copy(alpha = 0.35f))
                    .clip(Field).background(back.copy(alpha = 1f)),
            ) { field(Modifier) }
            action?.invoke()
        }
    }
}

/** The main button beside the search field. */
@Composable
fun ReachAction(icon: ImageVector, contentDescription: String, onClick: () -> Unit) =
    SuiteFab(icon, contentDescription, onClick, size = 52.dp)

/** One row's part of a card that runs over many list rows: round at the top of the [first] and the bottom of the [last]. */
fun Modifier.cardSlice(first: Boolean, last: Boolean): Modifier = composed {
    val c = NmTheme.colors
    val edge = if (c.cardBorder.alpha > 0.05f) c.cardBorder else c.divider
    padding(horizontal = Spacing.m)
        .fillMaxWidth()
        .drawWithCache {
            val r = 22.dp.toPx()
            val line = 1.dp.toPx()
            // The parts that are cut off reach past this row, so the sides stay straight.
            val top = if (first) line / 2 else -2 * r
            val bottom = if (last) size.height - line / 2 else size.height + 2 * r
            onDrawBehind {
                clipRect {
                    val at = Offset(line / 2, top)
                    val box = Size(size.width - line, bottom - top)
                    drawRoundRect(c.surface, at, box, CornerRadius(r))
                    drawRoundRect(edge, at, box, CornerRadius(r), style = Stroke(line))
                }
            }
        }
        .clip(
            RoundedCornerShape(
                topStart = if (first) 22.dp else 0.dp, topEnd = if (first) 22.dp else 0.dp,
                bottomStart = if (last) 22.dp else 0.dp, bottomEnd = if (last) 22.dp else 0.dp,
            ),
        )
}

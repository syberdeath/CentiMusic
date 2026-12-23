package com.centimusic.player.ui.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import com.centimusic.player.ui.theme.NmTheme
import com.centimusic.player.ui.theme.isWideScreen

/** Children of [PlayerColumn]; the one with [weight] is the stage (cover and visualizer). */
interface PlayerColumnScope {
    fun Modifier.weight(weight: Float): Modifier
}

private class Upright(private val column: ColumnScope) : PlayerColumnScope {
    override fun Modifier.weight(weight: Float): Modifier = with(column) { this@weight.weight(weight) }
}

private object Sideways : PlayerColumnScope {
    override fun Modifier.weight(weight: Float): Modifier = layoutId(STAGE)
}

private const val STAGE = "stage"

private fun stageWidth(w: Float, h: Float) = minOf(h, w * 0.48f)

/**
 * The frame of every theme's Now Playing. Upright it is a plain column. On a wide screen the stage
 * (the child with weight) takes the left half at full height and everything else stacks, centred,
 * on the right, so the cover stays large and every control stays on screen. When the stack is
 * still too tall (large text on a small phone) it is scaled down to fit rather than cut off.
 */
@Composable
internal fun PlayerColumn(modifier: Modifier = Modifier, content: @Composable PlayerColumnScope.() -> Unit) {
    if (!isWideScreen) {
        Column(modifier) { Upright(this).content() }
        return
    }
    val page = NmTheme.colors.background
    // The scenery is drawn for an upright screen; sideways its sun or trees land behind the title,
    // so it fades out under the controls. The fade runs past the insets to the edge of the screen.
    val veil = Modifier.drawBehind {
        val stage = stageWidth(size.width, size.height)
        val start = (size.width - stage - minOf(size.width - stage, 560.dp.toPx())) / 2f + stage - 56.dp.toPx()
        val end = start + 96.dp.toPx()
        val over = 240.dp.toPx()
        drawRect(
            Brush.horizontalGradient(listOf(page.copy(alpha = 0f), page.copy(alpha = 0.76f)), start, end),
            topLeft = Offset(start, -over),
            size = Size(size.width - start + over, size.height + 2 * over),
        )
    }
    Layout({ Sideways.content() }, modifier.fillMaxSize().then(veil)) { measurables, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val stageWidth = stageWidth(w.toFloat(), h.toFloat()).toInt()
        val stackWidth = minOf(w - stageWidth, 560.dp.roundToPx())
        // Controls are drawn for a phone's width: a tablet shows them larger, and a very small phone
        // shrinks them a little instead of cutting the last button off.
        val zoom = if (h >= 600.dp.roundToPx()) 1.35f else minOf(1f, stackWidth / 360.dp.toPx())
        val stage = measurables.filter { it.layoutId == STAGE }.map { it.measure(Constraints.fixed(stageWidth, h)) }
        val stack = measurables.filter { it.layoutId != STAGE }.map { it.measure(Constraints(maxWidth = (stackWidth / zoom).toInt())) }
        val tall = stack.sumOf { it.height }
        val fit = if (tall * zoom > h) h.toFloat() / tall else zoom
        // The stage and the stack sit together in the middle of a very wide screen.
        val left = (w - stageWidth - stackWidth) / 2
        layout(w, h) {
            stage.forEach { it.place(left, 0) }
            var y = (h - tall * fit) / 2f
            stack.forEach { child ->
                child.placeWithLayer(left + stageWidth + (stackWidth - child.width) / 2, y.toInt()) {
                    transformOrigin = TransformOrigin(0.5f, 0f)
                    scaleX = fit
                    scaleY = fit
                }
                y += child.height * fit
            }
        }
    }
}

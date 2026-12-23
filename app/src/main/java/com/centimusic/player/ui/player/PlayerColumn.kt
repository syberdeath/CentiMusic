package com.centimusic.player.ui.player

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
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
    Layout({ Sideways.content() }, modifier.fillMaxSize()) { measurables, constraints ->
        val w = constraints.maxWidth
        val h = constraints.maxHeight
        val stageWidth = minOf(h, (w * 0.48f).toInt())
        val stackWidth = minOf(w - stageWidth, 560.dp.roundToPx())
        val stage = measurables.filter { it.layoutId == STAGE }.map { it.measure(Constraints.fixed(stageWidth, h)) }
        val stack = measurables.filter { it.layoutId != STAGE }.map { it.measure(Constraints(maxWidth = stackWidth)) }
        val tall = stack.sumOf { it.height }
        val fit = if (tall > h && tall > 0) h.toFloat() / tall else 1f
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

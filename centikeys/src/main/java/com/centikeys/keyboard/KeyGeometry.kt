package com.centikeys.keyboard

import kotlin.math.roundToInt

/** One key across the keyboard, in px: [left]..[right] takes touches, [keyLeft]..[keyRight] is drawn. */
data class KeyCell(val left: Int, val right: Int, val keyLeft: Int, val keyRight: Int)

/**
 * Where a row's keys are drawn and where they can be touched. The touch areas meet halfway between
 * keys and reach the screen edges (A and L also take the space beside them), so nothing is dead.
 */
object KeyGeometry {
    /**
     * How much of the gap between two rows belongs to the lower one. Less than half, as fingers tend
     * to land a little below the key they aim for.
     */
    const val GAP_ABOVE = 0.3f

    fun cells(row: List<KeySpec>, width: Int, side: Float, gap: Float): List<KeyCell> {
        // Every key owns half a gap on each side, so equal weights line up from row to row.
        val unit = (width - side * 2 + gap) / row.sumOf { it.weight.toDouble() }.toFloat()
        val cells = ArrayList<KeyCell>(row.size)
        var x = side - gap / 2
        for (spec in row) {
            val end = x + spec.weight * unit
            if (spec.kind != KeyKind.GAP) {
                cells += KeyCell(x.roundToInt(), end.roundToInt(), (x + gap / 2).roundToInt(), (end - gap / 2).roundToInt())
            }
            x = end
        }
        if (cells.isNotEmpty()) {
            cells[0] = cells[0].copy(left = 0)
            cells[cells.lastIndex] = cells.last().copy(right = width)
        }
        return cells
    }
}

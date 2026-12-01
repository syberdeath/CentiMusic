package com.centi.contacts.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** CentiContacts glyphs: thin 1.4 strokes, square-ish geometry, on a 24-unit grid. Original artwork. */
object CIcons {
    private fun icon(name: String, filled: Boolean = false, width: Float = 1.4f, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = width,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

    private fun PathBuilder.ring(cx: Float, cy: Float, r: Float) {
        moveTo(cx - r, cy)
        arcTo(r, r, 0f, false, true, cx + r, cy)
        arcTo(r, r, 0f, false, true, cx - r, cy)
        close()
    }

    private fun PathBuilder.handset() {
        moveTo(6.6f, 4f); lineTo(9.2f, 4f); lineTo(10.6f, 8.2f); lineTo(8.6f, 9.6f)
        curveTo(9.6f, 11.8f, 12.2f, 14.4f, 14.4f, 15.4f); lineTo(15.8f, 13.4f); lineTo(20f, 14.8f); lineTo(20f, 17.4f)
        curveTo(20f, 18.9f, 18.8f, 20f, 17.4f, 20f)
        curveTo(10.5f, 19.6f, 4.4f, 13.5f, 4f, 6.6f)
        curveTo(4f, 5.2f, 5.1f, 4f, 6.6f, 4f); close()
    }

    private fun PathBuilder.star() {
        moveTo(12f, 3.8f); lineTo(14.5f, 9f); lineTo(20.2f, 9.7f); lineTo(16f, 13.6f); lineTo(17.1f, 19.3f)
        lineTo(12f, 16.5f); lineTo(6.9f, 19.3f); lineTo(8f, 13.6f); lineTo(3.8f, 9.7f); lineTo(9.5f, 9f); close()
    }

    val Back by lazy { icon("Back") { moveTo(19f, 12f); lineTo(5f, 12f); moveTo(11f, 6f); lineTo(5f, 12f); lineTo(11f, 18f) } }
    val Plus by lazy { icon("Plus") { moveTo(12f, 5f); lineTo(12f, 19f); moveTo(5f, 12f); lineTo(19f, 12f) } }
    val Close by lazy { icon("Close") { moveTo(6.5f, 6.5f); lineTo(17.5f, 17.5f); moveTo(17.5f, 6.5f); lineTo(6.5f, 17.5f) } }
    val Search by lazy { icon("Search") { ring(10.5f, 10.5f, 6f); moveTo(15f, 15f); lineTo(20f, 20f) } }
    val Call by lazy { icon("Call") { handset() } }
    val CallFilled by lazy { icon("CallFilled", filled = true, width = 1.1f) { handset() } }
    val Star by lazy { icon("Star") { star() } }
    val StarFilled by lazy { icon("StarFilled", filled = true, width = 1.1f) { star() } }

    val Message by lazy {
        icon("Message") {
            moveTo(4f, 5f); lineTo(20f, 5f); lineTo(20f, 16f); lineTo(10f, 16f); lineTo(6f, 19.5f); lineTo(6f, 16f); lineTo(4f, 16f); close()
        }
    }

    val Mail by lazy {
        icon("Mail") {
            moveTo(4f, 6f); lineTo(20f, 6f); lineTo(20f, 18f); lineTo(4f, 18f); close()
            moveTo(4f, 6.5f); lineTo(12f, 12.8f); lineTo(20f, 6.5f)
        }
    }

    val Edit by lazy {
        icon("Edit") {
            moveTo(4.5f, 19.5f); lineTo(5.3f, 15.6f); lineTo(15.6f, 5.3f); lineTo(18.7f, 8.4f); lineTo(8.4f, 18.7f); close()
            moveTo(13.4f, 7.5f); lineTo(16.5f, 10.6f)
        }
    }

    val Share by lazy {
        icon("Share") {
            ring(17.5f, 6f, 2.2f); ring(6.5f, 12f, 2.2f); ring(17.5f, 18f, 2.2f)
            moveTo(8.5f, 11f); lineTo(15.5f, 7f)
            moveTo(8.5f, 13f); lineTo(15.5f, 17f)
        }
    }

    val Pin by lazy {
        icon("Pin") {
            moveTo(12f, 20.5f); curveTo(12f, 20.5f, 5.5f, 14.6f, 5.5f, 9.8f); curveTo(5.5f, 6.2f, 8.4f, 3.5f, 12f, 3.5f)
            curveTo(15.6f, 3.5f, 18.5f, 6.2f, 18.5f, 9.8f); curveTo(18.5f, 14.6f, 12f, 20.5f, 12f, 20.5f); close()
            ring(12f, 9.8f, 2.3f)
        }
    }

    val Backspace by lazy {
        icon("Backspace") {
            moveTo(8.5f, 5.5f); lineTo(20f, 5.5f); lineTo(20f, 18.5f); lineTo(8.5f, 18.5f); lineTo(3.5f, 12f); close()
            moveTo(11f, 9.5f); lineTo(16f, 14.5f); moveTo(16f, 9.5f); lineTo(11f, 14.5f)
        }
    }

    val PersonAdd by lazy {
        icon("PersonAdd") {
            ring(9.5f, 8.5f, 3.5f)
            moveTo(3f, 19.5f); curveTo(3.5f, 16f, 6.2f, 14.2f, 9.5f, 14.2f); curveTo(12.8f, 14.2f, 15.5f, 16f, 16f, 19.5f)
            moveTo(18.5f, 7.5f); lineTo(18.5f, 12.5f); moveTo(16f, 10f); lineTo(21f, 10f)
        }
    }

    val Person by lazy {
        icon("Person") {
            ring(12f, 8.5f, 3.6f)
            moveTo(5f, 19.5f); curveTo(5.5f, 16f, 8.4f, 14.2f, 12f, 14.2f); curveTo(15.6f, 14.2f, 18.5f, 16f, 19f, 19.5f)
        }
    }

    val Lock by lazy {
        icon("Lock") {
            moveTo(5.5f, 10.5f); lineTo(18.5f, 10.5f); lineTo(18.5f, 20f); lineTo(5.5f, 20f); close()
            moveTo(8.5f, 10.5f); lineTo(8.5f, 7.5f); curveTo(8.5f, 5.6f, 10.1f, 4f, 12f, 4f); curveTo(13.9f, 4f, 15.5f, 5.6f, 15.5f, 7.5f); lineTo(15.5f, 10.5f)
        }
    }

    val ArrowOut by lazy { icon("ArrowOut") { moveTo(7f, 17f); lineTo(17f, 7f); moveTo(9f, 7f); lineTo(17f, 7f); lineTo(17f, 15f) } }
}

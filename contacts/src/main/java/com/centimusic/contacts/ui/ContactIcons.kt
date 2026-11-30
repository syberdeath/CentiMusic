package com.centimusic.contacts.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathBuilder
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/** Contacts-specific glyphs, drawn on the same 24-unit grid and 1.6 stroke as [NmIcons]. */
object ContactIcons {
    private fun icon(name: String, filled: Boolean = false, block: PathBuilder.() -> Unit): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = if (filled) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black),
                strokeLineWidth = if (filled) 1.2f else 1.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round,
                pathBuilder = block,
            )
        }.build()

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

    val Call by lazy { icon("Call") { handset() } }
    val CallFilled by lazy { icon("CallFilled", filled = true) { handset() } }
    val Star by lazy { icon("Star") { star() } }
    val StarFilled by lazy { icon("StarFilled", filled = true) { star() } }

    val Message by lazy {
        icon("Message") {
            moveTo(5.5f, 5f); lineTo(18.5f, 5f); curveTo(19.3f, 5f, 20f, 5.7f, 20f, 6.5f); lineTo(20f, 15f)
            curveTo(20f, 15.8f, 19.3f, 16.5f, 18.5f, 16.5f); lineTo(10f, 16.5f); lineTo(6f, 19.8f); lineTo(6f, 16.5f)
            lineTo(5.5f, 16.5f); curveTo(4.7f, 16.5f, 4f, 15.8f, 4f, 15f); lineTo(4f, 6.5f); curveTo(4f, 5.7f, 4.7f, 5f, 5.5f, 5f); close()
        }
    }

    val Mail by lazy {
        icon("Mail") {
            moveTo(5f, 6f); lineTo(19f, 6f); curveTo(19.6f, 6f, 20f, 6.4f, 20f, 7f); lineTo(20f, 17f)
            curveTo(20f, 17.6f, 19.6f, 18f, 19f, 18f); lineTo(5f, 18f); curveTo(4.4f, 18f, 4f, 17.6f, 4f, 17f)
            lineTo(4f, 7f); curveTo(4f, 6.4f, 4.4f, 6f, 5f, 6f); close()
            moveTo(4.5f, 7f); lineTo(12f, 12.8f); lineTo(19.5f, 7f)
        }
    }

    val PersonAdd by lazy {
        icon("PersonAdd") {
            moveTo(6f, 8.3f); arcTo(3.6f, 3.6f, 0f, false, true, 13.2f, 8.3f); arcTo(3.6f, 3.6f, 0f, false, true, 6f, 8.3f); close()
            moveTo(3f, 19.6f); curveTo(3.4f, 16f, 6.2f, 14.2f, 9.6f, 14.2f); curveTo(13f, 14.2f, 15.8f, 16f, 16.2f, 19.6f)
            moveTo(18.5f, 7.5f); lineTo(18.5f, 12.5f)
            moveTo(16f, 10f); lineTo(21f, 10f)
        }
    }

    val Share by lazy {
        icon("Share") {
            moveTo(12f, 15f); lineTo(12f, 4f)
            moveTo(8f, 8f); lineTo(12f, 4f); lineTo(16f, 8f)
            moveTo(8.5f, 11f); lineTo(6.5f, 11f); curveTo(5.7f, 11f, 5f, 11.7f, 5f, 12.5f); lineTo(5f, 18.5f)
            curveTo(5f, 19.3f, 5.7f, 20f, 6.5f, 20f); lineTo(17.5f, 20f); curveTo(18.3f, 20f, 19f, 19.3f, 19f, 18.5f)
            lineTo(19f, 12.5f); curveTo(19f, 11.7f, 18.3f, 11f, 17.5f, 11f); lineTo(15.5f, 11f)
        }
    }

    val Pin by lazy {
        icon("Pin") {
            moveTo(12f, 20.5f); curveTo(12f, 20.5f, 5.5f, 14.6f, 5.5f, 9.8f); curveTo(5.5f, 6.2f, 8.4f, 3.5f, 12f, 3.5f)
            curveTo(15.6f, 3.5f, 18.5f, 6.2f, 18.5f, 9.8f); curveTo(18.5f, 14.6f, 12f, 20.5f, 12f, 20.5f); close()
            moveTo(9.6f, 9.8f); arcTo(2.4f, 2.4f, 0f, false, true, 14.4f, 9.8f); arcTo(2.4f, 2.4f, 0f, false, true, 9.6f, 9.8f); close()
        }
    }

    val Building by lazy {
        icon("Building") {
            moveTo(5f, 20f); lineTo(5f, 5.5f); curveTo(5f, 4.7f, 5.7f, 4f, 6.5f, 4f); lineTo(13.5f, 4f)
            curveTo(14.3f, 4f, 15f, 4.7f, 15f, 5.5f); lineTo(15f, 20f)
            moveTo(15f, 9.5f); lineTo(17.5f, 9.5f); curveTo(18.3f, 9.5f, 19f, 10.2f, 19f, 11f); lineTo(19f, 20f)
            moveTo(3.5f, 20f); lineTo(20.5f, 20f)
            moveTo(8.5f, 8f); lineTo(11.5f, 8f)
            moveTo(8.5f, 11.5f); lineTo(11.5f, 11.5f)
            moveTo(8.5f, 15f); lineTo(11.5f, 15f)
        }
    }

    val Cake by lazy {
        icon("Cake") {
            moveTo(5f, 20f); lineTo(5f, 13f); curveTo(5f, 12.2f, 5.7f, 11.5f, 6.5f, 11.5f); lineTo(17.5f, 11.5f)
            curveTo(18.3f, 11.5f, 19f, 12.2f, 19f, 13f); lineTo(19f, 20f)
            moveTo(3.5f, 20f); lineTo(20.5f, 20f)
            moveTo(5f, 15.5f); curveTo(7f, 17f, 9f, 14f, 12f, 15.5f); curveTo(15f, 17f, 17f, 14f, 19f, 15.5f)
            moveTo(12f, 11.5f); lineTo(12f, 8f)
            moveTo(12f, 4f); curveTo(12.8f, 5f, 12.8f, 6f, 12f, 6.4f); curveTo(11.2f, 6f, 11.2f, 5f, 12f, 4f); close()
        }
    }
}

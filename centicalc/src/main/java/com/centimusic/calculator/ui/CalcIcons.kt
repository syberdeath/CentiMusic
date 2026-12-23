package com.centimusic.calculator.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.unit.dp

/** The few icons the shared kit doesn't have, in the same 24-unit, 1.6-stroke style. */
object CalcIcons {
    private fun icon(name: String, vararg paths: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
            paths.forEach {
                addPath(
                    PathParser().parsePathString(it).toNodes(), stroke = SolidColor(Color.Black), strokeLineWidth = 1.6f,
                    strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
                )
            }
        }.build()

    val Copy by lazy { icon("Copy", "M9,9h10v11h-10z", "M15,9v-5h-10v11h4") }
    val Paste by lazy { icon("Paste", "M9,5h-3v15h12v-15h-3", "M9,3.5h6v3.5h-6z", "M9,12h6M9,15.5h4") }
    val Minus by lazy { icon("Minus", "M5,12h14") }
    val Down by lazy { icon("Down", "M6,9.5l6,6l6,-6") }
    val Angle by lazy { icon("Angle", "M19,19h-14l11,-14", "M12.5,19a8,8 0 0,0 -2.6,-6") }
    val Sun by lazy { icon("Screen", "M7,3.5h10v17h-10z", "M10.5,17.5h3") }
}

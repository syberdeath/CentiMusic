package com.centimusic.messages.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.centimusic.messages.R

/** Doto (SIL OFL): a dot-matrix display face, bundled as static round-dot instances. */
val DotFamily = FontFamily(
    Font(R.font.doto_semibold, FontWeight.SemiBold),
    Font(R.font.doto_bold, FontWeight.Bold),
)

val SansFamily: FontFamily = FontFamily.SansSerif

@Immutable
data class NmType(
    val screenTitle: TextStyle,
    val chatTitle: TextStyle,
    val avatar: TextStyle,
    /** Small dot-matrix label: times, kickers, status. */
    val dotCaption: TextStyle,
    val label: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val caption: TextStyle,
)

val DefaultNmType = NmType(
    screenTitle = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = 0.02.em),
    chatTitle = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 22.sp, letterSpacing = 0.03.em),
    avatar = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 18.sp, letterSpacing = 0.04.em),
    dotCaption = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 15.sp, letterSpacing = 0.05.em),
    label = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.04.em),
    title = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 21.sp),
    body = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    caption = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.02.em),
)

val LocalNmType = staticCompositionLocalOf { DefaultNmType }

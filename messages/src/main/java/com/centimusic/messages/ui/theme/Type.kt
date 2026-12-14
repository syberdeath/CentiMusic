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
val MonoFamily: FontFamily = FontFamily.Monospace

/**
 * Three voices, as in Nothing OS: dot-matrix for display (titles, names, codes), a small uppercase
 * monospace for labels and metadata, and a plain sans for reading.
 */
@Immutable
data class NmType(
    val display: TextStyle,
    val headline: TextStyle,
    val avatar: TextStyle,
    val code: TextStyle,
    /** Small uppercase metadata: times, section labels, status. */
    val mono: TextStyle,
    val monoStrong: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
)

val DefaultNmType = NmType(
    display = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.SemiBold, fontSize = 36.sp, lineHeight = 42.sp, letterSpacing = 0.02.em),
    headline = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.SemiBold, fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = 0.02.em),
    avatar = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, lineHeight = 18.sp, letterSpacing = 0.04.em),
    code = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = 0.16.em),
    mono = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.06.em),
    monoStrong = TextStyle(fontFamily = MonoFamily, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 15.sp, letterSpacing = 0.06.em),
    title = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 17.sp, lineHeight = 22.sp),
    body = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
)

val LocalNmType = staticCompositionLocalOf { DefaultNmType }

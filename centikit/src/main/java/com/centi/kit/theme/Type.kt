package com.centi.kit.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.centi.kit.R

/** Doto (SIL OFL): a dot-matrix display face, bundled as static round-dot instances. */
val DotFamily = FontFamily(
    Font(R.font.doto_semibold, FontWeight.SemiBold),
    Font(R.font.doto_bold, FontWeight.Bold),
)

val SansFamily: FontFamily = FontFamily.SansSerif

/**
 * One type scale for every Centi app: dot-matrix for display (titles, names, numbers, labels) and a
 * plain sans for reading.
 */
@Immutable
data class NmType(
    /** Screen titles: "Phone", "Contacts", "Messages", "Settings". */
    val screenTitle: TextStyle,
    /** A person's name on their page or the call screen. */
    val callerName: TextStyle,
    val number: TextStyle,
    val keyDigit: TextStyle,
    val brand: TextStyle,
    val sectionTitle: TextStyle,
    /** Small dot-matrix label: kickers, tab labels, times, pills. */
    val dotCaption: TextStyle,
    /** Initials inside avatars. */
    val avatar: TextStyle,
    /** One-time codes. */
    val code: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
    /** The dot-matrix wordmark: "CentiDial", "CentiContact", "CentiMessage". */
    val wordmark: TextStyle,
) {
    // CentiMessage' older names, kept so its screens read naturally.
    val display: TextStyle get() = screenTitle
    val headline: TextStyle get() = sectionTitle.copy(fontSize = 28.sp, lineHeight = 32.sp)
    val mono: TextStyle get() = dotCaption.copy(fontSize = 11.sp, lineHeight = 14.sp)
    val monoStrong: TextStyle get() = dotCaption

    /** The same scale in the chosen [font]. */
    fun inFont(font: FontChoice): NmType = if (font == FontChoice.THEME) this else copy(
        screenTitle = screenTitle.inFont(font),
        callerName = callerName.inFont(font),
        number = number.inFont(font),
        keyDigit = keyDigit.inFont(font),
        brand = brand.inFont(font),
        sectionTitle = sectionTitle.inFont(font),
        dotCaption = dotCaption.inFont(font),
        avatar = avatar.inFont(font),
        title = title.inFont(font),
        body = body.inFont(font),
        bodySmall = bodySmall.inFont(font),
        label = label.inFont(font),
        caption = caption.inFont(font),
        wordmark = wordmark.inFont(font),
        // Codes keep their wide spacing, so digits read one by one.
        code = code.inFont(font).copy(letterSpacing = code.letterSpacing),
    )
}

val DefaultNmType = NmType(
    // Sans for the interface; Doto dot-matrix only where it is the identity: wordmarks, the typed
    // number, caller names and one-time codes.
    screenTitle = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.SemiBold, fontSize = 28.sp, lineHeight = 34.sp, letterSpacing = (-0.01).em),
    callerName = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = 0.02.em),
    number = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 38.sp, lineHeight = 44.sp, letterSpacing = 0.04.em),
    keyDigit = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Light, fontSize = 32.sp, lineHeight = 34.sp),
    brand = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = 0.em),
    sectionTitle = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.SemiBold, fontSize = 18.sp, lineHeight = 22.sp),
    dotCaption = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.12.em),
    avatar = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Medium, fontSize = 18.sp, lineHeight = 20.sp),
    code = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 40.sp, lineHeight = 44.sp, letterSpacing = 0.16.em),
    title = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Medium, fontSize = 16.sp, lineHeight = 21.sp),
    body = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp),
    label = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.08.em),
    caption = TextStyle(fontFamily = SansFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.02.em),
    wordmark = TextStyle(fontFamily = DotFamily, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 48.sp, letterSpacing = 0.03.em),
)

val LocalNmType = staticCompositionLocalOf { DefaultNmType }

package com.centikeys.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.centi.kit.theme.CentiFont
import com.centi.kit.theme.FontChoice
import com.centi.kit.theme.inFont
import com.centikeys.R

/** Doto (SIL OFL) — a dot-matrix display face, bundled as static round-dot instances. */
private val DotMatrix = FontFamily(
    Font(R.font.doto_semibold, FontWeight.SemiBold),
    Font(R.font.doto_bold, FontWeight.Bold),
)

/** The dot-matrix face, or the font chosen in Settings. */
val DotFamily: FontFamily get() = CentiFont.choice.family ?: DotMatrix

/** The plain reading face, or the font chosen in Settings. */
val SansFamily: FontFamily get() = CentiFont.choice.family ?: FontFamily.SansSerif

@Immutable
data class NmType(
    /** Hero headline: "MUSIC FOR A CLEARER MIND". */
    val hero: TextStyle,
    /** Screen titles: Library, Search, Settings. */
    val screenTitle: TextStyle,
    /** Now Playing track title. */
    val trackTitle: TextStyle,
    /** Small dot-matrix branding. */
    val brand: TextStyle,
    val sectionTitle: TextStyle,
    /** Small dot-matrix label: navigation, times, section kickers. */
    val dotCaption: TextStyle,
    val title: TextStyle,
    val body: TextStyle,
    val bodySmall: TextStyle,
    val label: TextStyle,
    val caption: TextStyle,
) {
    /** The same scale in the chosen [font]. */
    fun inFont(font: FontChoice): NmType = if (font == FontChoice.THEME) this else copy(
        hero = hero.inFont(font),
        screenTitle = screenTitle.inFont(font),
        trackTitle = trackTitle.inFont(font),
        brand = brand.inFont(font),
        sectionTitle = sectionTitle.inFont(font),
        dotCaption = dotCaption.inFont(font),
        title = title.inFont(font),
        body = body.inFont(font),
        bodySmall = bodySmall.inFont(font),
        label = label.inFont(font),
        caption = caption.inFont(font),
    )
}

val DefaultNmType = NmType(
    hero = TextStyle(fontFamily = DotMatrix, fontWeight = FontWeight.Bold, fontSize = 44.sp, lineHeight = 46.sp, letterSpacing = 0.02.em),
    screenTitle = TextStyle(fontFamily = DotMatrix, fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 36.sp, letterSpacing = 0.02.em),
    trackTitle = TextStyle(fontFamily = DotMatrix, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = 0.03.em),
    brand = TextStyle(fontFamily = DotMatrix, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 21.sp, letterSpacing = 0.06.em),
    sectionTitle = TextStyle(fontFamily = DotMatrix, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp, letterSpacing = 0.03.em),
    dotCaption = TextStyle(fontFamily = DotMatrix, fontWeight = FontWeight.Bold, fontSize = 12.sp, lineHeight = 15.sp, letterSpacing = 0.05.em),
    title = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 21.sp),
    body = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 19.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 17.sp),
    label = TextStyle(fontFamily = DotMatrix, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 16.sp, letterSpacing = 0.04.em),
    caption = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.02.em),
)

val LocalNmType = staticCompositionLocalOf { DefaultNmType }

/** Inter (SIL OFL): the reading face of the settings. */
val InterFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
)

private fun inter(size: Int, line: Int, weight: FontWeight = FontWeight.Normal) =
    TextStyle(fontFamily = InterFamily, fontWeight = weight, fontSize = size.sp, lineHeight = line.sp)

/** Type for the settings pages: Inter throughout, with the dot-matrix face kept for page titles. */
val SettingsNmType = DefaultNmType.copy(
    screenTitle = DefaultNmType.screenTitle.copy(fontSize = 36.sp, lineHeight = 42.sp),
    sectionTitle = inter(18, 24, FontWeight.SemiBold),
    dotCaption = inter(13, 18, FontWeight.Medium),
    title = inter(16, 22, FontWeight.Medium),
    body = inter(15, 21),
    bodySmall = inter(14, 20),
    label = inter(14, 20, FontWeight.SemiBold),
    caption = inter(13, 18),
)

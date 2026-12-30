package com.centi.kit.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.centi.kit.R

/**
 * The fonts a person can pick in Settings. [THEME] keeps the ones each theme was designed with.
 *
 * @param scale evens out the faces: wide ones are drawn a little smaller so nothing is cut off,
 * and small handwriting a little larger.
 */
enum class FontChoice(val label: String, val note: String, internal val scale: Float = 1f) {
    THEME("Theme font", "The font made for each theme"),
    PHONE("Phone font", "The font set on your phone"),
    INTER("Inter", "Clean and easy to read"),
    POPPINS("Poppins", "Round and modern", 0.94f),
    NUNITO("Nunito", "Soft and friendly"),
    COMFORTAA("Comfortaa", "Smooth and curvy", 0.92f),
    FREDOKA("Fredoka", "Bubbly and playful"),
    LORA("Lora", "Classic book letters"),
    MONO("Space Mono", "Typewriter", 0.88f),
    DOTO("Doto", "Dot matrix"),
    ORBITRON("Orbitron", "Futuristic", 0.84f),
    CAVEAT("Caveat", "Handwritten", 1.18f);

    /** The typeface, or null for [THEME]. */
    val family: FontFamily? by lazy {
        when (this) {
            THEME -> null
            PHONE -> FontFamily.Default
            INTER -> faces(R.font.inter_regular to 400, R.font.inter_medium to 500, R.font.inter_semibold to 600)
            POPPINS -> faces(R.font.poppins_regular to 400, R.font.poppins_medium to 500, R.font.poppins_semibold to 600)
            NUNITO -> faces(R.font.nunito_regular to 400, R.font.nunito_semibold to 600, R.font.nunito_bold to 700)
            COMFORTAA -> faces(R.font.comfortaa_medium to 500, R.font.comfortaa_bold to 700)
            FREDOKA -> faces(R.font.fredoka_semibold to 600)
            LORA -> faces(R.font.lora_regular to 400, R.font.lora_semibold to 600)
            MONO -> faces(R.font.space_mono_regular to 400, R.font.space_mono_bold to 700)
            DOTO -> DotFamily
            ORBITRON -> faces(R.font.orbitron_medium to 500, R.font.orbitron_bold to 700)
            CAVEAT -> faces(R.font.caveat_semibold to 600, R.font.caveat_bold to 700)
        }
    }

    /** [size] evened out for this face. Small text never shrinks below 11sp. */
    fun sized(size: TextUnit): TextUnit =
        if (this == THEME || !size.isSp) size else fitted(size.value, scale).sp

    private fun faces(vararg fonts: Pair<Int, Int>) = FontFamily(fonts.map { (id, weight) -> Font(id, FontWeight(weight)) })
}

internal fun fitted(size: Float, scale: Float): Float = maxOf(size * scale, minOf(size, 11f))

/**
 * This style in [font]. [atLeast] is the smallest size to start from, for themes whose own display
 * face is drawn small because it is very wide.
 */
fun TextStyle.inFont(font: FontChoice, atLeast: Float = 0f): TextStyle {
    val family = font.family ?: return this
    val size = if (fontSize.isSp) font.sized(maxOf(fontSize.value, atLeast).sp) else fontSize
    return copy(
        fontFamily = family,
        fontSize = size,
        lineHeight = if (size.isSp && lineHeight.isSp) maxOf(lineHeight.value, size.value * 1.2f).sp else lineHeight,
        letterSpacing = if (letterSpacing.isEm) letterSpacing.value.coerceIn(0f, 0.06f).em else letterSpacing,
    )
}

/** The font chosen for the Centi apps, for code that isn't handed a look. Kept by the look store. */
object CentiFont {
    var choice: FontChoice by mutableStateOf(FontChoice.THEME)
}

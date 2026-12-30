package com.centi.kit.theme

import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class FontsTest {
    @Test fun themeFontLeavesTextAlone() {
        val style = TextStyle(fontSize = 16.sp)
        assertSame(style, style.inFont(FontChoice.THEME))
        assertSame(DefaultNmType, DefaultNmType.inFont(FontChoice.THEME))
    }

    @Test fun everyOtherFontHasAFace() =
        FontChoice.entries.filter { it != FontChoice.THEME }.forEach { assertNotNull(it.name, it.family) }

    @Test fun smallTextNeverShrinksBelowElevenSp() = FontChoice.entries.forEach { font ->
        with(DefaultNmType.inFont(font)) {
            listOf(screenTitle, title, body, bodySmall, label, caption, dotCaption).forEach { assertTrue("$font $it", it.fontSize.value >= 11f) }
        }
    }

    @Test fun lettersFitTheirLine() = FontChoice.entries.filter { it != FontChoice.THEME }.forEach { font ->
        with(DefaultNmType.inFont(font)) {
            listOf(screenTitle, callerName, number, keyDigit, title, body, caption).forEach { assertTrue("$font $it", it.lineHeight.value >= it.fontSize.value * 1.19f) }
        }
    }

    @Test fun displaySizesStartFromAnOrdinaryFace() {
        // Retro Arcade's own pixel face is drawn small; another font must not be.
        assertEquals(28f, TextStyle(fontSize = 17.sp).inFont(FontChoice.INTER, atLeast = 28f).fontSize.value, 0.01f)
    }

    @Test fun codesKeepTheirSpacing() = assertEquals(0.16.em, DefaultNmType.inFont(FontChoice.LORA).code.letterSpacing)
}

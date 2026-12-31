package com.centimusic.calculator.ui

import androidx.compose.runtime.CompositionLocalProvider
import com.centi.kit.components.LocalArcMotion
import com.centi.kit.components.LocalSuiteApp
import com.centi.kit.components.SuiteApp
import com.centi.kit.look.Look
import com.centi.kit.look.ThemeMode
import com.centi.kit.theme.CentiTheme
import com.centimusic.calculator.engine.Key
import com.centimusic.calculator.engine.Tok
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Renders the calculator to build/screenshots/ so the design can be checked without a phone. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w400dp-h880dp-xxhdpi")
class ScreenshotTest {
    private lateinit var vm: CalcViewModel

    @Before fun setUp() { vm = CalcViewModel(RuntimeEnvironment.getApplication()) }

    private fun shot(name: String, theme: ThemeMode = ThemeMode.NOTHING_DARK, textScale: Float = 1f, font: com.centi.kit.theme.FontChoice = com.centi.kit.theme.FontChoice.THEME) {
        captureRoboImage("build/screenshots/$name.png") {
            CentiTheme(Look(theme = theme, font = font), textScale) {
                CompositionLocalProvider(LocalSuiteApp provides SuiteApp.CALC, LocalArcMotion provides false) { CalcApp(vm) }
            }
        }
    }

    private fun mode(mode: Mode) = vm.setOptions { it.copy(mode = mode) }

    private fun type(keys: String) = keys.forEach {
        vm.press(
            when (it) {
                '+' -> Key.Operator(Tok.PLUS); '-' -> Key.Operator(Tok.MINUS); '*' -> Key.Operator(Tok.TIMES); '/' -> Key.Operator(Tok.DIVIDE)
                '.' -> Key.Dot; '=' -> Key.Equals; '%' -> Key.Postfix(Tok.PERCENT)
                else -> Key.Digit(it)
            },
        )
    }

    /** Every theme has its own keys, so every theme gets a picture. */
    @Test fun everyTheme() {
        type("1280*15%+36.5")
        ThemeMode.entries.filter { it != ThemeMode.SYSTEM }.forEach { shot("calc_theme_${it.name.lowercase()}", it) }
    }

    @Test fun answer() { type("98765*4321="); vm.press(Key.MemoryAdd); shot("calc_answer_dark") }
    @Test fun longSum() { type("123456789.25+987654321-55555*3333"); shot("calc_long_light", ThemeMode.NOTHING_LIGHT) }
    @Test fun error() { type("5/0="); shot("calc_error") }

    @Test fun scientific() { mode(Mode.SCIENTIFIC); vm.press(Key.Function("sin(")); type("30"); shot("calc_scientific_dark") }
    @Test fun scientificJarvis() { mode(Mode.SCIENTIFIC); vm.press(Key.ToggleInverse); type("2*8"); shot("calc_scientific_jarvis", ThemeMode.IRON_MAN) }

    @Test fun convert() { mode(Mode.CONVERT); vm.save("amount", "42.5"); shot("calc_convert_dark") }
    @Test fun convertCafe() { mode(Mode.CONVERT); vm.save("group", "TEMPERATURE"); vm.save("amount", "-40"); shot("calc_convert_cafe", ThemeMode.CAFE) }

    @Test fun tip() { mode(Mode.TOOLS); vm.save("tip_bill", "86.40"); vm.save("tip_people", "3"); shot("calc_tip_dark") }
    @Test fun split() {
        mode(Mode.TOOLS); vm.save("tool", "SPLIT"); vm.save("split_people", "Ana\u001F24.50\nBen\u001F18\n\u001F31.20"); vm.save("split_shared", "12"); vm.save("split_percent", "10")
        shot("calc_split_reggae", ThemeMode.REGGAE)
    }
    @Test fun currency() {
        mode(Mode.TOOLS); vm.save("tool", "CURRENCY"); vm.save("currency_from", "USD"); vm.save("currency_to", "PHP"); vm.save("currency_amount", "250"); vm.save("rate_USD_PHP", "58.5"); vm.save("rate_date_USD_PHP", "1767200000000")
        shot("calc_currency_dark")
    }
    @Test fun currencyWithoutARate() { mode(Mode.TOOLS); vm.save("tool", "CURRENCY"); vm.save("currency_from", "EUR"); vm.save("currency_to", "AED"); shot("calc_currency_empty", ThemeMode.NOTHING_LIGHT) }

    @Test fun percent() { mode(Mode.TOOLS); vm.save("tool", "PERCENT"); shot("calc_percent_light", ThemeMode.NOTHING_LIGHT) }
    @Test fun loan() { mode(Mode.TOOLS); vm.save("tool", "LOAN"); vm.save("loan_amount", "250000"); vm.save("loan_years", "25"); shot("calc_loan_galaxy", ThemeMode.GALAXY) }

    @Test fun history() { listOf("12*8=", "1500/12=", "99.9+0.1=").forEach { type(it) }; vm.open(Page.HISTORY); shot("calc_history") }
    @Test fun fontMono() { type("1284.5*12"); shot("calc_font_mono", ThemeMode.OCEAN, font = com.centi.kit.theme.FontChoice.MONO) }
    @Test fun fontComfortaa() { type("1284.5*12"); shot("calc_font_comfortaa", ThemeMode.CLOVER, font = com.centi.kit.theme.FontChoice.COMFORTAA) }
    @Test fun settings() { vm.open(Page.SETTINGS); shot("calc_settings") }

    @Test @Config(qualifiers = "w340dp-h620dp-xhdpi") fun small() { mode(Mode.SCIENTIFIC); type("12*8"); shot("calc_small_scientific", textScale = 1.3f) }
    @Test @Config(qualifiers = "w340dp-h620dp-xhdpi") fun smallConvert() { mode(Mode.CONVERT); shot("calc_small_convert", ThemeMode.NOTHING_LIGHT, 1.3f) }
    @Test @Config(qualifiers = "w340dp-h620dp-xhdpi") fun smallTools() { mode(Mode.TOOLS); shot("calc_small_tools", textScale = 1.3f) }
    @Test @Config(qualifiers = "w780dp-h360dp-land-xhdpi") fun sideways() { type("12*8"); shot("calc_sideways") }
    @Test @Config(qualifiers = "w780dp-h360dp-land-xhdpi") fun sidewaysConvert() { mode(Mode.CONVERT); shot("calc_sideways_convert") }
    @Test @Config(qualifiers = "w800dp-h1280dp-xhdpi") fun tablet() { type("12*8"); shot("calc_tablet", ThemeMode.OCEAN) }
}

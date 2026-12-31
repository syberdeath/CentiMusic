package com.centikeys

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.centikeys.keyboard.KeyAction
import com.centikeys.keyboard.KeyboardPalettes
import com.centikeys.keyboard.KeyboardState
import com.centikeys.keyboard.KeyboardThemeId
import com.centikeys.keyboard.Lexicon
import com.centikeys.keyboard.ShiftState
import com.centikeys.keyboard.SwipeDecoder
import com.centikeys.keyboard.ui.NothingKeyboard
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Real touches on the real keyboard. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-night-xhdpi")
class KeyTouchTest {
    @get:Rule
    val rule = createAndroidComposeRule<ComponentActivity>()

    private val typed = mutableListOf<KeyAction>()
    private var state by mutableStateOf(KeyboardState())
    private val text get() = typed.joinToString("") { (it as? KeyAction.Text)?.text ?: "[$it]" }

    private fun show() {
        rule.mainClock.autoAdvance = false
        rule.setContent {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
                NothingKeyboard(
                    palette = KeyboardThemeId.DARK.palette(KeyboardPalettes.CustomDefault),
                    state = state,
                    onKey = {
                        typed += it
                        // As the keyboard service does.
                        state = if (it == KeyAction.Shift) state.onShift(10_000L) else state.afterCharacter()
                    },
                    haptics = false,
                    bootAnimation = false,
                    swipeTyping = true,
                )
            }
        }
        rule.mainClock.advanceTimeBy(500)
    }

    private fun area(key: String): Rect = rule.onNodeWithContentDescription(key).fetchSemanticsNode().boundsInRoot

    private fun tap(at: Offset) {
        rule.onRoot().performTouchInput {
            down(at)
            advanceEventTime(30)
            up()
        }
        rule.mainClock.advanceTimeBy(100)
    }

    @Test fun everyTouchTypesExactlyOneKey() {
        show()
        val q = area("q")
        val a = area("a")
        val z = area("z")
        val right = area("p").right
        // Straight down through the gaps between the rows, and along the seams between keys.
        var y = q.top + 1
        while (y < z.bottom - 1) {
            for (x in listOf(1f, q.right, q.right + 1f, q.center.x, right / 2, right - 2f)) {
                typed.clear()
                tap(Offset(x, y))
                assertEquals("at $x, $y", 1, typed.size)
            }
            y += 9f
        }
        // Beside A, out to the screen edge.
        typed.clear()
        tap(Offset(2f, a.center.y))
        assertEquals("a", text)
    }

    @Test fun overlappingThumbsKeepTheOrderOfTouching() {
        show()
        val t = area("t").center
        val h = area("h").center
        rule.onRoot().performTouchInput {
            down(0, t)
            advanceEventTime(40)
            down(1, h)
            advanceEventTime(40)
            up(1)
            advanceEventTime(40)
            up(0)
        }
        rule.mainClock.advanceTimeBy(100)
        assertEquals("th", text)
    }

    @Test fun onlyTheFirstLetterIsCapitalWhenTypingFast() {
        state = KeyboardState(shift = ShiftState.ONCE)
        show()
        val t = area("T").center
        val h = area("H").center
        rule.onRoot().performTouchInput {
            down(0, t)
            advanceEventTime(30)
            down(1, h)
        }
        rule.mainClock.advanceTimeBy(50)
        rule.onRoot().performTouchInput {
            up(0)
            up(1)
        }
        rule.mainClock.advanceTimeBy(100)
        assertEquals("Th", text)
    }

    private fun slide(word: String) {
        val stops = word.map { area(it.toString()).center }
        rule.onRoot().performTouchInput {
            down(stops.first())
            for (i in 1 until stops.size) for (s in 1..8) {
                advanceEventTime(12)
                moveTo(stops[i - 1] + (stops[i] - stops[i - 1]) * (s / 8f))
            }
            advanceEventTime(12)
            up()
        }
        rule.mainClock.advanceTimeBy(300)
    }

    @Test fun slidingOverLettersDrawsAWord() {
        show()
        val decoder = SwipeDecoder(Lexicon(java.io.File("src/main/assets/words_en.txt").readLines().asSequence()))
        for (word in listOf("hello", "music", "thanks", "today")) {
            typed.clear()
            slide(word)
            val swipe = typed.single() as KeyAction.Swipe
            assertEquals(word, decoder.decode(swipe.path, swipe.keys).first())
        }
    }

    @Test fun aFingerThatDriftsStillTypesItsKey() {
        show()
        val g = area("g")
        rule.onRoot().performTouchInput {
            down(g.center)
            advanceEventTime(20)
            moveTo(g.center + Offset(g.width, 0f))
            advanceEventTime(20)
            up()
        }
        rule.mainClock.advanceTimeBy(100)
        assertEquals("g", text)
    }
}

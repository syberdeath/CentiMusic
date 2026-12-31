package com.centikeys.keyboard

import android.app.Application
import android.text.Editable
import android.text.Selection
import android.view.View
import android.view.inputmethod.BaseInputConnection
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.util.Random
import kotlinx.coroutines.runBlocking

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TypingHelpTest {
    private val app: Application = RuntimeEnvironment.getApplication()
    private val lexicon = Lexicon(File("src/main/assets/words_en.txt").readLines().asSequence())
    private val fixer = Autocorrect(lexicon)

    @After fun clear() {
        KeptWords.clear(app)
        DictionaryStore.clear(app)
        Shortcuts.state(app).value.keys.forEach { Shortcuts.remove(app, it) }
    }

    @Test fun fixesTypos() {
        val typos = mapOf(
            "teh" to "the", "adn" to "and", "dont" to "don't", "im" to "I'm", "i" to "I", "recieve" to "receive", "seperate" to "separate",
            "definately" to "definitely", "tommorow" to "tomorrow", "becuase" to "because", "freind" to "friend", "thier" to "their",
            "wierd" to "weird", "jsut" to "just", "helllo" to "hello", "tomorow" to "tomorrow", "wprking" to "working", "peopel" to "people",
            "beleive" to "believe", "untill" to "until", "goverment" to "government",
        )
        val wrong = typos.filter { (typo, word) -> fixer.fix(typo, false) != word }.keys.associateWith { fixer.fix(it, false) }
        assertEquals(emptyMap<String, String?>(), wrong)
        assertEquals("The", fixer.fix("Teh", true))
    }

    @Test fun leavesOtherWordsAlone() {
        // Right words, names, codes, slang and other languages.
        val fine = "the hello its were well app ok lol naman kasi kung yung lang ang mga sana dito talaga salamat maganda bakit pero hindi " +
            "amigo gracias hola bonjour merci habibi inshallah yalla iPhone OTP btw omg shit fuck ako siya kayo tayo wala meron gusto sige"
        val changed = fine.split(' ').associateWith { fixer.fix(it, false) }.filterValues { it != null }
        assertEquals(emptyMap<String, String?>(), changed)
        // A capital in the middle of a sentence is a name.
        assertNull(fixer.fix("Jsut", false))
        assertNull(fixer.fix("teh", false, keep = { it == "teh" }))
        assertNull(fixer.fix("wprking", false, usual = { true }))
    }

    @Test fun neverSuggestsRudeWords() {
        assertTrue("shitt" !in lexicon.complete("shi", 50) && "shit" !in lexicon.complete("shi", 50))
        assertTrue(lexicon.knows("shit"))
    }

    /** Letters of a QWERTY keyboard, one key width apart; rows are a little taller than keys are wide. */
    private val keys = buildMap {
        listOf("qwertyuiop", "asdfghjkl", "zxcvbnm").forEachIndexed { y, row -> row.forEachIndexed { x, c -> put(c, SwipePoint(x + (10 - row.length) / 2f, y * 1.45f)) } }
    }

    private fun stroke(word: String, random: Random, wobble: Float): List<SwipePoint> {
        val stops = word.map { keys.getValue(it) }.map { SwipePoint(it.x + random.nextGaussian().toFloat() * wobble, it.y + random.nextGaussian().toFloat() * wobble) }
        return stops.zipWithNext().flatMap { (a, b) -> List(8) { val t = it / 8f; SwipePoint(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t) } } + stops.last()
    }

    @Test fun decodesSlidWords() {
        val words = "the and you that this have with from they what your when there their about would which people know time could hello thanks please good morning tomorrow music phone message keyboard dinner beautiful birthday maybe because right work home meeting call later sorry love friend".split(' ')
        val decoder = SwipeDecoder(lexicon)
        val random = Random(7)
        var first = 0
        var among = 0
        val missed = ArrayList<String>()
        for (word in words) repeat(5) {
            val found = decoder.decode(stroke(word, random, 0.22f), keys)
            if (found.firstOrNull() == word) first++ else missed += "$word:$found"
            if (word in found) among++
        }
        val total = words.size * 5
        assertTrue("first $first, among $among of $total; $missed", first >= total * 0.85 && among >= total * 0.95)
        assertEquals(emptyList<String>(), decoder.decode(listOf(SwipePoint(0f, 0f)), keys))
        assertEquals("kumusta", decoder.decode(stroke("kumusta", random, 0.1f), keys, own = listOf("kumusta")).first())
    }

    /** A real text field behind the real keyboard service. */
    private inner class Typing {
        val service: CentiKeyboardService = Robolectric.buildService(CentiKeyboardService::class.java).create().get()
        val field = object : BaseInputConnection(View(app), true) {
            private val text = Editable.Factory.getInstance().newEditable("")
            override fun getEditable(): Editable = text
        }
        val text get() = field.editable.toString()

        init {
            runBlocking { Lexicon.load(app) }
            Selection.setSelection(field.editable, 0)
            service.connectionForTest = field
        }

        fun type(s: String) = s.forEach { service.handleKey(if (it == ' ') KeyAction.Space else KeyAction.Text(it.toString())) }
        fun swipe(word: String) = service.handleKey(KeyAction.Swipe(stroke(word, Random(1), 0.05f), keys))
        fun delete() = service.handleKey(KeyAction.Backspace)
    }

    @Test fun deleteBringsBackWhatWasTyped() {
        val t = Typing()
        t.type("and teh ")
        assertEquals("and the ", t.text)
        t.delete()
        assertEquals("and teh", t.text)
        // From now on it is left alone.
        t.type(" teh ")
        assertEquals("and teh teh ", t.text)
        t.type("jsut, ")
        assertEquals("and teh teh just, ", t.text)
    }

    @Test fun shortcutsTypeTheirText() {
        Shortcuts.put(app, "Addr!", "12 Palm Street, Flat 4")
        assertEquals(setOf("addr"), Shortcuts.state(app).value.keys)
        val t = Typing()
        t.type("at addr ")
        assertEquals("at 12 Palm Street, Flat 4 ", t.text)
        t.delete()
        assertEquals("at addr", t.text)
        t.type("ess ")
        assertEquals("at address ", t.text)
    }

    @Test fun slidWordsGetTheirSpaces() {
        val t = Typing()
        t.swipe("hello")
        t.swipe("there")
        assertEquals("hello there", t.text)
        t.delete()
        assertEquals("hello ", t.text)
        t.swipe("music")
        t.type(",")
        t.swipe("thanks")
        t.type("ok")
        assertEquals("hello music, thanks ok", t.text)
    }

    @Test fun addressesAndLinksAreNotTouched() {
        val t = Typing()
        t.type("www.teh.com/adn me@teh.com jsut2 ")
        assertEquals("www.teh.com/adn me@teh.com jsut2 ", t.text)
    }
}

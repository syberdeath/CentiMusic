package com.centimusic.player

import com.centimusic.player.data.lyrics.ArraySource
import com.centimusic.player.data.lyrics.EmbeddedLyrics
import com.centimusic.player.data.lyrics.LrcParser
import com.centimusic.player.data.lyrics.LyricsNames
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream

class LyricsTest {
    private fun bytes(vararg parts: Any): ByteArray = ByteArrayOutputStream().apply {
        parts.forEach { if (it is Int) write(it) else write(it as ByteArray) }
    }.toByteArray()

    private fun be32(n: Int) = byteArrayOf((n shr 24).toByte(), (n shr 16).toByte(), (n shr 8).toByte(), n.toByte())
    private fun le32(n: Int) = be32(n).reversedArray()
    private fun safe(n: Int) = byteArrayOf((n shr 21 and 0x7F).toByte(), (n shr 14 and 0x7F).toByte(), (n shr 7 and 0x7F).toByte(), (n and 0x7F).toByte())
    private fun String.raw() = toByteArray(Charsets.ISO_8859_1)

    private fun frame(id: String, body: ByteArray, version: Int = 3) = bytes(id.raw(), if (version == 4) safe(body.size) else be32(body.size), 0, 0, body)
    private fun mp3(version: Int, vararg frames: ByteArray): ByteArray {
        val all = bytes(*frames, ByteArray(20))
        return bytes("ID3".raw(), version, 0, 0, safe(all.size), all, ByteArray(400) { 0x55 })
    }

    private val lrc = "[ar:Nova Reyes]\n[00:12.50]First light\n[00:16.2]Second line\n[01:02.345]Third"

    @Test fun timedLines() {
        val l = LrcParser.parse(lrc)!!
        assertTrue(l.synced)
        assertEquals(listOf(12_500L, 16_200L, 62_345L), l.lines.map { it.timeMs })
        assertEquals("First light", l.lines[0].text)
    }

    @Test fun repeatedChorusIsSortedAndOffsetApplied() {
        val l = LrcParser.parse("\uFEFF[offset:+500]\r\n[00:30.00][00:10.00]Chorus\r\n[00:20.00]<00:20.00>Verse <00:21.00>one")!!
        assertEquals(listOf(9_500L to "Chorus", 19_500L to "Verse one", 29_500L to "Chorus"), l.lines.map { it.timeMs to it.text })
    }

    @Test fun plainWordsKeepVerses() {
        val l = LrcParser.parse("\n\nOne\nTwo\n\nThree\n\n")!!
        assertFalse(l.synced)
        assertEquals(listOf("One", "Two", "", "Three"), l.lines.map { it.text })
        assertNull(LrcParser.parse(" \n \n"))
        assertNull(LrcParser.parse("[ar:Only tags]"))
    }

    @Test fun findsTheLineBeingSung() {
        val l = LrcParser.parse(lrc)!!
        assertEquals(-1, l.lineAt(0))
        assertEquals(0, l.lineAt(12_500))
        assertEquals(0, l.lineAt(16_199))
        assertEquals(1, l.lineAt(20_000))
        assertEquals(2, l.lineAt(999_999))
    }

    @Test fun id3PlainLyricsInUtf16() {
        val text = byteArrayOf(0xFF.toByte(), 0xFE.toByte()) + "Héllo\nworld".toByteArray(Charsets.UTF_16LE)
        val body = bytes(1, "eng".raw(), byteArrayOf(0xFF.toByte(), 0xFE.toByte(), 0, 0), text)
        val l = EmbeddedLyrics.read(ArraySource(mp3(3, frame("TIT2", bytes(0, "Song".raw())), frame("USLT", body))))!!
        assertEquals(listOf("Héllo", "world"), l.lines.map { it.text })
    }

    @Test fun id3TimesInsidePlainFrame() {
        val l = EmbeddedLyrics.read(ArraySource(mp3(4, frame("USLT", bytes(3, "eng".raw(), 0, lrc.toByteArray()), 4))))!!
        assertTrue(l.synced)
        assertEquals(3, l.lines.size)
    }

    @Test fun id3SyncedFrameBeatsPlain() {
        fun part(t: String, ms: Int) = bytes(t.raw(), 0, be32(ms))
        val sylt = bytes(0, "eng".raw(), 2, 1, 0, part("Hel", 1000), part("lo", 1200), part("\nAgain", 3000))
        val l = EmbeddedLyrics.read(ArraySource(mp3(3, frame("USLT", bytes(0, "eng".raw(), 0, "Plain".raw())), frame("SYLT", sylt))))!!
        assertEquals(listOf(1000L to "Hello", 3000L to "Again"), l.lines.map { it.timeMs to it.text })
    }

    private fun vorbis(vararg c: String) = bytes(le32(3), "ref".raw(), le32(c.size), *c.map { val b = it.toByteArray(); bytes(le32(b.size), b) }.toTypedArray())

    @Test fun flacComments() {
        val block = vorbis("TITLE=Song", "LYRICS=$lrc")
        val file = bytes("fLaC".raw(), 0, 0, 0, 34, ByteArray(34), 0x84, block.size shr 16, block.size shr 8 and 0xFF, block.size and 0xFF, block)
        assertTrue(EmbeddedLyrics.read(ArraySource(file))!!.synced)
    }

    @Test fun oggCommentsAcrossPages() {
        val long = "Words ".repeat(60).trim()
        val packet = bytes("OpusTags".raw(), vorbis("lyrics=$long"))
        fun page(table: IntArray, body: ByteArray) = bytes("OggS".raw(), ByteArray(22), table.size, *table.toTypedArray(), body)
        val file = bytes(page(intArrayOf(19), ByteArray(19)), page(intArrayOf(255), packet.copyOfRange(0, 255)), page(intArrayOf(packet.size - 255), packet.copyOfRange(255, packet.size)))
        assertEquals(long, EmbeddedLyrics.read(ArraySource(file))!!.lines.single().text)
    }

    @Test fun mp4Lyrics() {
        fun atom(name: String, body: ByteArray) = bytes(be32(body.size + 8), name.raw(), body)
        val data = atom("data", bytes(be32(1), be32(0), "Première\nligne".toByteArray()))
        val meta = atom("meta", bytes(be32(0), atom("hdlr", ByteArray(8)), atom("ilst", atom("\u00A9lyr", data))))
        val file = bytes(atom("ftyp", "M4A 0000".raw()), atom("mdat", ByteArray(50)), atom("moov", bytes(atom("mvhd", ByteArray(20)), atom("udta", meta))))
        assertEquals(listOf("Première", "ligne"), EmbeddedLyrics.read(ArraySource(file))!!.lines.map { it.text })
    }

    @Test fun damagedFilesGiveNothing() {
        val good = mp3(3, frame("USLT", bytes(0, "eng".raw(), 0, "Words".raw())))
        for (n in 0..good.size step 3) EmbeddedLyrics.read(ArraySource(good.copyOf(n)))
        assertNull(EmbeddedLyrics.read(ArraySource(ByteArray(0))))
        assertNull(EmbeddedLyrics.read(ArraySource("ID3".raw() + ByteArray(20) { 0xFF.toByte() })))
        assertNull(EmbeddedLyrics.read(ArraySource("OggS".raw() + ByteArray(40) { 0xFF.toByte() })))
    }

    @Test fun matchesFileNames() {
        assertEquals("beyonce halo", LyricsNames.normal("Beyoncé – Halo"))
        assertEquals(listOf("01 halo", "beyonce halo", "halo beyonce", "halo"), LyricsNames.candidates("01_Halo.mp3", "Halo", "Beyoncé"))
    }
}

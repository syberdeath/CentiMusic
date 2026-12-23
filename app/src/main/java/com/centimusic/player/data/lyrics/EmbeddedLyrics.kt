package com.centimusic.player.data.lyrics

import java.nio.charset.Charset

/** Random access to a song file, so reading its lyrics never loads the audio. */
interface ByteSource {
    val size: Long
    /** Up to [length] bytes from [at]; fewer at the end of the file. */
    fun read(at: Long, length: Int): ByteArray
}

class ArraySource(private val bytes: ByteArray) : ByteSource {
    override val size get() = bytes.size.toLong()
    override fun read(at: Long, length: Int): ByteArray {
        if (at < 0 || at >= bytes.size || length <= 0) return ByteArray(0)
        return bytes.copyOfRange(at.toInt(), minOf(bytes.size.toLong(), at + length).toInt())
    }
}

/**
 * Reads lyrics stored inside a song: ID3v2 (MP3: SYLT with times, USLT), Vorbis comments (FLAC, Ogg
 * Vorbis, Opus) and MP4 / M4A (©lyr). Damaged files give null, never an error.
 */
object EmbeddedLyrics {
    private const val MAX_TAG = 24 * 1024 * 1024
    private const val MAX_TEXT = 1024 * 1024

    fun read(src: ByteSource): Lyrics? = runCatching {
        val head = src.read(0, 12)
        when {
            head.size < 12 -> null
            head.ascii(0, 3) == "ID3" -> id3(src) ?: afterId3(src)
            head.ascii(0, 4) == "fLaC" -> flac(src, 0)
            head.ascii(0, 4) == "OggS" -> ogg(src)
            head.ascii(4, 4) == "ftyp" -> mp4(src)
            else -> null
        }
    }.getOrNull()

    private fun ByteArray.u(i: Int) = this[i].toInt() and 0xFF
    private fun ByteArray.be32(i: Int) = (u(i).toLong() shl 24) or (u(i + 1).toLong() shl 16) or (u(i + 2).toLong() shl 8) or u(i + 3).toLong()
    private fun ByteArray.le32(i: Int) = u(i).toLong() or (u(i + 1).toLong() shl 8) or (u(i + 2).toLong() shl 16) or (u(i + 3).toLong() shl 24)
    private fun ByteArray.be24(i: Int) = (u(i) shl 16) or (u(i + 1) shl 8) or u(i + 2)
    private fun ByteArray.synchsafe(i: Int) = (u(i) shl 21) or (u(i + 1) shl 14) or (u(i + 2) shl 7) or u(i + 3)
    private fun ByteArray.ascii(at: Int, n: Int) = if (at + n <= size) String(this, at, n, Charsets.ISO_8859_1) else ""

    // ---- ID3v2 -----------------------------------------------------------------------------------

    /** A FLAC file can carry an ID3 tag in front. */
    private fun afterId3(src: ByteSource): Lyrics? {
        val at = 10L + src.read(0, 10).synchsafe(6)
        return if (src.read(at, 4).ascii(0, 4) == "fLaC") flac(src, at) else null
    }

    private fun id3(src: ByteSource): Lyrics? {
        val head = src.read(0, 10)
        val version = head.u(3)
        val flags = head.u(5)
        val length = head.synchsafe(6)
        if (version !in 2..4 || length <= 0 || length > MAX_TAG) return null
        var tag = src.read(10, length)
        // Before v2.4 the whole tag is unsynchronised at once.
        if (flags and 0x80 != 0 && version < 4) tag = tag.resync()
        var p = 0
        if (flags and 0x40 != 0 && version >= 3 && tag.size > 4) p = if (version == 4) tag.synchsafe(0) else tag.be32(0).toInt() + 4
        val idSize = if (version == 2) 3 else 4
        val headSize = if (version == 2) 6 else 10
        var synced: Lyrics? = null
        var words: Lyrics? = null
        while (p >= 0 && p + headSize <= tag.size) {
            val id = tag.ascii(p, idSize)
            if (id.isEmpty() || !id[0].isLetterOrDigit()) break
            val size = when (version) {
                2 -> tag.be24(p + 3)
                4 -> tag.synchsafe(p + 4)
                else -> tag.be32(p + 4).toInt()
            }
            val body = p + headSize
            if (size <= 0 || size > tag.size - body) break
            if (id == "SYLT" || id == "SLT" || id == "USLT" || id == "ULT") {
                var data = tag.copyOfRange(body, body + size)
                val f = if (version == 2) 0 else tag.u(p + 9)
                if (version == 4) {
                    if (f and 0x01 != 0 && data.size > 4) data = data.copyOfRange(4, data.size)
                    if (f and 0x02 != 0) data = data.resync()
                }
                val packed = if (version == 4) f and 0x0C != 0 else f and 0xC0 != 0
                if (!packed) {
                    if (id == "SYLT" || id == "SLT") synced = synced ?: sylt(data) else words = better(words, uslt(data))
                }
            }
            p = body + size
        }
        return synced ?: words
    }

    /** Lyrics with times beat lyrics without. */
    private fun better(a: Lyrics?, b: Lyrics?): Lyrics? = if (a == null || (b != null && b.synced && !a.synced)) b else a

    private fun ByteArray.resync(): ByteArray {
        val out = java.io.ByteArrayOutputStream(size)
        var i = 0
        while (i < size) {
            out.write(this[i].toInt())
            if (u(i) == 0xFF && i + 1 < size && this[i + 1].toInt() == 0) i++
            i++
        }
        return out.toByteArray()
    }

    private fun charset(code: Int): Charset = when (code) {
        1 -> Charsets.UTF_16
        2 -> Charsets.UTF_16BE
        3 -> Charsets.UTF_8
        else -> Charsets.ISO_8859_1
    }

    /** The end of the zero-terminated text starting at [from]: (where it ends, where the next begins). */
    private fun ByteArray.textEnd(from: Int, wide: Boolean): Pair<Int, Int> {
        var i = from
        if (wide) {
            while (i + 1 < size) { if (this[i].toInt() == 0 && this[i + 1].toInt() == 0) return i to i + 2; i += 2 }
        } else {
            while (i < size) { if (this[i].toInt() == 0) return i to i + 1; i++ }
        }
        return size to size
    }

    private fun ByteArray.text(from: Int, to: Int, code: Int): String {
        if (to <= from) return ""
        // UTF-16 without a byte order mark is little-endian in practice (that's what taggers on Windows write).
        val bom = to - from >= 2 && ((u(from) == 0xFF && u(from + 1) == 0xFE) || (u(from) == 0xFE && u(from + 1) == 0xFF))
        val set = if (code == 1 && !bom) Charsets.UTF_16LE else charset(code)
        return String(this, from, to - from, set).removePrefix("\uFEFF")
    }

    private fun uslt(d: ByteArray): Lyrics? {
        if (d.size < 5) return null
        val code = d.u(0)
        val wide = code == 1 || code == 2
        val (_, start) = d.textEnd(4, wide)
        val (end, _) = d.textEnd(start, wide)
        return LrcParser.parse(d.text(start, end, code))
    }

    private fun sylt(d: ByteArray): Lyrics? {
        if (d.size < 7) return null
        val code = d.u(0)
        val wide = code == 1 || code == 2
        // Only times in milliseconds; MPEG frame counts can't be placed without decoding.
        if (d.u(4) != 2) return null
        var (_, p) = d.textEnd(6, wide)
        val parts = ArrayList<LyricLine>()
        while (p < d.size) {
            val (end, next) = d.textEnd(p, wide)
            if (next + 4 > d.size) break
            parts += LyricLine(d.be32(next), d.text(p, end, code))
            p = next + 4
        }
        // Some files time every syllable; a part that doesn't start a new line belongs to the last one.
        val byLine = parts.drop(1).any { it.text.startsWith("\n") || it.text.startsWith("\r") }
        if (!byLine) return LrcParser.timed(parts.map { it.copy(text = it.text.trim()) })
        val lines = ArrayList<LyricLine>()
        for (part in parts) {
            val text = part.text.replace("\r\n", "\n").replace('\r', '\n')
            if (lines.isEmpty() || text.startsWith("\n")) lines += LyricLine(part.timeMs, text.trimStart('\n'))
            else lines[lines.lastIndex] = lines.last().let { it.copy(text = it.text + text) }
        }
        return LrcParser.timed(lines.map { it.copy(text = it.text.trim()) })
    }

    // ---- Vorbis comments -------------------------------------------------------------------------

    private fun flac(src: ByteSource, start: Long): Lyrics? {
        var p = start + 4
        while (true) {
            val head = src.read(p, 4)
            if (head.size < 4) return null
            val length = head.be24(1)
            if (head.u(0) and 0x7F == 4) return vorbis(src.read(p + 4, minOf(length, MAX_TAG)), 0)
            if (head.u(0) and 0x80 != 0) return null
            p += 4 + length
        }
    }

    /** The second packet of an Ogg stream holds the comments; put it back together from its pages. */
    private fun ogg(src: ByteSource): Lyrics? {
        var p = 0L
        var packet = 0
        val out = java.io.ByteArrayOutputStream()
        while (out.size() < MAX_TAG) {
            val head = src.read(p, 27)
            if (head.size < 27 || head.ascii(0, 4) != "OggS") return null
            val table = src.read(p + 27, head.u(26))
            if (table.size < head.u(26)) return null
            var at = p + 27 + table.size
            for (i in table.indices) {
                val n = table.u(i)
                if (packet == 1 && n > 0) out.write(src.read(at, n))
                at += n
                if (n < 255) {
                    if (packet == 1) return comments(out.toByteArray())
                    packet++
                }
            }
            p = at
        }
        return null
    }

    private fun comments(d: ByteArray): Lyrics? = when {
        d.ascii(0, 8) == "OpusTags" -> vorbis(d, 8)
        d.ascii(1, 6) == "vorbis" -> vorbis(d, 7)
        else -> null
    }

    private fun vorbis(d: ByteArray, from: Int): Lyrics? {
        var p = from
        fun int(): Int {
            val n = d.le32(p)
            p += 4
            require(n in 0..MAX_TAG.toLong())
            return n.toInt()
        }
        // The name of the program that wrote the file comes first; skip it.
        val writer = int()
        p += writer
        var best: Lyrics? = null
        repeat(int()) {
            if (p + 4 > d.size) return best
            val n = int()
            if (n > d.size - p) return best
            // Only decode the comments that can be lyrics: covers can be stored here too.
            val key = String(d, p, minOf(n, 24), Charsets.UTF_8).substringBefore('=').uppercase()
            if (key in LYRIC_KEYS && n <= MAX_TEXT) best = better(best, LrcParser.parse(String(d, p, n, Charsets.UTF_8).substringAfter('=')))
            p += n
        }
        return best
    }

    private val LYRIC_KEYS = setOf("LYRICS", "SYNCEDLYRICS", "UNSYNCEDLYRICS", "UNSYNCED LYRICS", "LYRIC")

    // ---- MP4 -------------------------------------------------------------------------------------

    private class Atom(val body: Long, val end: Long)

    private fun atoms(src: ByteSource, from: Long, to: Long, name: String): Atom? {
        var p = from
        while (p + 8 <= to) {
            val head = src.read(p, 16)
            if (head.size < 8) return null
            var size = head.be32(0)
            var header = 8
            if (size == 1L && head.size >= 16) { size = (head.be32(8) shl 32) or head.be32(12); header = 16 }
            if (size == 0L) size = to - p
            if (size < header) return null
            if (head.ascii(4, 4) == name) return Atom(p + header, minOf(p + size, to))
            p += size
        }
        return null
    }

    private fun mp4(src: ByteSource): Lyrics? {
        val moov = atoms(src, 0, src.size, "moov") ?: return null
        val udta = atoms(src, moov.body, moov.end, "udta") ?: return null
        val meta = atoms(src, udta.body, udta.end, "meta") ?: return null
        // "meta" has four extra bytes (version and flags) before its children.
        val ilst = atoms(src, meta.body + 4, meta.end, "ilst") ?: return null
        val lyr = atoms(src, ilst.body, ilst.end, "\u00A9lyr") ?: return null
        val data = atoms(src, lyr.body, lyr.end, "data") ?: return null
        val length = (data.end - data.body - 8).coerceIn(0, MAX_TEXT.toLong()).toInt()
        return LrcParser.parse(String(src.read(data.body + 8, length), Charsets.UTF_8))
    }
}

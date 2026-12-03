package com.centikeys.keyboard.stickers

/** One built-in dot sticker. */
data class DotSticker(val id: String, val label: String)

/**
 * Original animated dot-matrix stickers, drawn on the phone: blinking words, a beating heart, typing
 * dots, and any text scrolling like a dot display. Plain Kotlin (renders palette indices for [GifEncoder]).
 */
object DotStickers {
    val all = listOf(
        DotSticker("lol", "LOL"), DotSticker("ok", "OK"), DotSticker("haha", "HAHA"), DotSticker("gg", "GG"),
        DotSticker("brb", "BRB"), DotSticker("omg", "OMG"), DotSticker("heart", "♥"), DotSticker("typing", "…"),
        DotSticker("yes", "YES"), DotSticker("no", "NO"), DotSticker("wow", "WOW"), DotSticker("hi", "HI"),
    )

    const val GRID = 24
    private const val CELL = 10
    const val SIZE = GRID * CELL

    // Palette: background, unlit dot, white dot, accent dot.
    const val BG = 0
    const val DIM = 1
    const val WHITE = 2
    const val ACCENT = 3

    fun palette(accent: Int): IntArray = intArrayOf(0x000000, 0x1C1C1C, 0xF2F2F2, accent and 0xFFFFFF)

    /** The frames of sticker [id] (or of [text] scrolling, for id "scroll"), as GIF pixels. */
    fun frames(id: String, text: String = ""): List<ByteArray> = grids(id, text).map(::render)

    /** Each frame as [GRID]×[GRID] dot colours (palette indices), for drawing a preview. */
    fun grids(id: String, text: String = ""): List<IntArray> = when (id) {
        "heart" -> heart()
        "typing" -> typing()
        "scroll" -> scroll(text.ifBlank { "HELLO" })
        else -> blink(all.firstOrNull { it.id == id }?.label ?: id.uppercase())
    }

    /** Frame time for [id], in hundredths of a second. */
    fun delay(id: String): Int = when (id) {
        "scroll" -> 8
        "typing" -> 18
        else -> 35
    }

    // ---- animations -------------------------------------------------------------------------------

    private fun blink(word: String): List<IntArray> {
        val text = word.take(4)
        val lit = Grid().apply { drawText(text, centerX(text), 8, WHITE); set(GRID - 3, 2, ACCENT) }
        val dim = Grid().apply { drawText(text, centerX(text), 8, WHITE); set(GRID - 3, 2, DIM) }
        val glow = Grid().apply { drawText(text, centerX(text), 8, ACCENT); set(GRID - 3, 2, ACCENT) }
        return listOf(lit, dim, lit, glow).map { it.cells }
    }

    private fun heart(): List<IntArray> {
        val small = listOf(".X.X.", "XXXXX", "XXXXX", ".XXX.", "..X..")
        val big = listOf(".XX.XX.", "XXXXXXX", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X...")
        fun grid(shape: List<String>, scale: Int) = Grid().apply {
            val w = shape[0].length * scale
            val h = shape.size * scale
            val ox = (GRID - w) / 2
            val oy = (GRID - h) / 2
            shape.forEachIndexed { y, row -> row.forEachIndexed { x, c ->
                if (c == 'X') for (dy in 0 until scale) for (dx in 0 until scale) set(ox + x * scale + dx, oy + y * scale + dy, ACCENT)
            } }
        }
        val a = grid(small, 3).cells
        val b = grid(big, 3).cells
        return listOf(a, b, a, a)
    }

    private fun typing(): List<IntArray> = (0 until 4).map { f ->
        Grid().apply {
            for (i in 0 until 3) {
                val x = 6 + i * 5
                val up = if (f == i) 2 else 0
                for (dy in 0..1) for (dx in 0..1) set(x + dx, 11 - up + dy, if (f == i) ACCENT else WHITE)
            }
        }.cells
    }

    private fun scroll(raw: String): List<IntArray> {
        val text = DotFont.clean(raw).ifEmpty { "HI" }.take(24)
        val width = textWidth(text)
        return (0..width + GRID step 1).map { step ->
            Grid().apply { drawText(text, GRID - step, 8, WHITE); set(GRID - 3, 2, ACCENT) }.cells
        }
    }

    private fun centerX(text: String) = (GRID - textWidth(text)) / 2
    private fun textWidth(text: String) = text.length * 6 - 1

    /** [GRID]×[GRID] dot colours → [SIZE]×[SIZE] palette pixels with round dots. */
    private fun render(cells: IntArray): ByteArray {
        val px = ByteArray(SIZE * SIZE) { BG.toByte() }
        val r = CELL * 0.36f
        for (gy in 0 until GRID) for (gx in 0 until GRID) {
            val v = cells[gy * GRID + gx]
            val cx = gx * CELL + CELL / 2f
            val cy = gy * CELL + CELL / 2f
            for (y in (cy - r).toInt()..(cy + r).toInt()) for (x in (cx - r).toInt()..(cx + r).toInt()) {
                val dx = x + 0.5f - cx
                val dy = y + 0.5f - cy
                if (dx * dx + dy * dy <= r * r) px[y * SIZE + x] = v.toByte()
            }
        }
        return px
    }

    /** A [GRID]×[GRID] board of dots. */
    private class Grid {
        val cells = IntArray(GRID * GRID) { DIM }
        fun set(x: Int, y: Int, v: Int) {
            if (x in 0 until GRID && y in 0 until GRID) cells[y * GRID + x] = v
        }
        fun drawText(text: String, startX: Int, y: Int, color: Int) {
            var x = startX
            for (ch in text) {
                DotFont.glyph(ch).forEachIndexed { gy, row -> row.forEachIndexed { gx, c -> if (c == '#') set(x + gx, y + gy, color) } }
                x += 6
            }
        }
    }
}

/** A 5×7 dot-matrix font for A–Z, 0–9 and a few marks (original glyphs). */
object DotFont {
    private val glyphs: Map<Char, List<String>> = mapOf(
        'A' to ".###.|#...#|#...#|#####|#...#|#...#|#...#", 'B' to "####.|#...#|#...#|####.|#...#|#...#|####.",
        'C' to ".####|#....|#....|#....|#....|#....|.####", 'D' to "####.|#...#|#...#|#...#|#...#|#...#|####.",
        'E' to "#####|#....|#....|####.|#....|#....|#####", 'F' to "#####|#....|#....|####.|#....|#....|#....",
        'G' to ".####|#....|#....|#.###|#...#|#...#|.####", 'H' to "#...#|#...#|#...#|#####|#...#|#...#|#...#",
        'I' to "#####|..#..|..#..|..#..|..#..|..#..|#####", 'J' to "..###|...#.|...#.|...#.|...#.|#..#.|.##..",
        'K' to "#...#|#..#.|#.#..|##...|#.#..|#..#.|#...#", 'L' to "#....|#....|#....|#....|#....|#....|#####",
        'M' to "#...#|##.##|#.#.#|#.#.#|#...#|#...#|#...#", 'N' to "#...#|##..#|#.#.#|#..##|#...#|#...#|#...#",
        'O' to ".###.|#...#|#...#|#...#|#...#|#...#|.###.", 'P' to "####.|#...#|#...#|####.|#....|#....|#....",
        'Q' to ".###.|#...#|#...#|#...#|#.#.#|#..#.|.##.#", 'R' to "####.|#...#|#...#|####.|#.#..|#..#.|#...#",
        'S' to ".####|#....|#....|.###.|....#|....#|####.", 'T' to "#####|..#..|..#..|..#..|..#..|..#..|..#..",
        'U' to "#...#|#...#|#...#|#...#|#...#|#...#|.###.", 'V' to "#...#|#...#|#...#|#...#|#...#|.#.#.|..#..",
        'W' to "#...#|#...#|#...#|#.#.#|#.#.#|##.##|#...#", 'X' to "#...#|#...#|.#.#.|..#..|.#.#.|#...#|#...#",
        'Y' to "#...#|#...#|.#.#.|..#..|..#..|..#..|..#..", 'Z' to "#####|....#|...#.|..#..|.#...|#....|#####",
        '0' to ".###.|#..##|#.#.#|#.#.#|##..#|#...#|.###.", '1' to "..#..|.##..|..#..|..#..|..#..|..#..|.###.",
        '2' to ".###.|#...#|....#|...#.|..#..|.#...|#####", '3' to "####.|....#|....#|.###.|....#|....#|####.",
        '4' to "#...#|#...#|#...#|#####|....#|....#|....#", '5' to "#####|#....|#....|####.|....#|....#|####.",
        '6' to ".###.|#....|#....|####.|#...#|#...#|.###.", '7' to "#####|....#|...#.|..#..|..#..|..#..|..#..",
        '8' to ".###.|#...#|#...#|.###.|#...#|#...#|.###.", '9' to ".###.|#...#|#...#|.####|....#|....#|.###.",
        '!' to "..#..|..#..|..#..|..#..|..#..|.....|..#..", '?' to ".###.|#...#|....#|...#.|..#..|.....|..#..",
        '.' to ".....|.....|.....|.....|.....|.....|..#..", '-' to ".....|.....|.....|.###.|.....|.....|.....",
        '\'' to "..#..|..#..|.....|.....|.....|.....|.....", '♥' to ".....|.#.#.|#####|#####|.###.|..#..|.....",
        '…' to ".....|.....|.....|.....|.....|.....|#.#.#", ' ' to ".....|.....|.....|.....|.....|.....|.....",
    ).mapValues { it.value.split('|') }

    /**
     * [text] made drawable: uppercase, accents removed (É → E), and anything without a glyph
     * (emoji, other scripts) dropped, with runs of spaces collapsed.
     */
    fun clean(text: String): String {
        val plain = java.text.Normalizer.normalize(text.uppercase(), java.text.Normalizer.Form.NFD)
            .replace(Regex("\\p{M}+"), "")
        return plain.filter { it in glyphs }.replace(Regex(" +"), " ").trim()
    }

    /** The glyph for [c] (uppercased); unknown characters show as a small block. */
    fun glyph(c: Char): List<String> = glyphs[c.uppercaseChar()] ?: glyphs[c] ?: listOf(".....", ".....", ".###.", ".###.", ".###.", ".....", ".....")
}

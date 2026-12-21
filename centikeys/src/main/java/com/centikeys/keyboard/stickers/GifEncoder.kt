package com.centikeys.keyboard.stickers

import java.io.ByteArrayOutputStream

/** A minimal animated GIF writer: palette-indexed frames, LZW-compressed, looping. */
object GifEncoder {
    /**
     * [frames] are palette indices, [width] × [height] each; [palette] is 0xRRGGBB colours (its size
     * a power of two, 2..256); [delayCs] is each frame's time in hundredths of a second.
     */
    fun encode(width: Int, height: Int, frames: List<ByteArray>, palette: IntArray, delayCs: Int): ByteArray {
        require(frames.isNotEmpty() && palette.size in 2..256 && palette.size and (palette.size - 1) == 0)
        val bits = Integer.numberOfTrailingZeros(palette.size)
        val out = ByteArrayOutputStream()
        out.write("GIF89a".toByteArray())
        short(out, width)
        short(out, height)
        out.write(0x80 or ((bits - 1) shl 4) or (bits - 1)) // global colour table
        out.write(0)
        out.write(0)
        palette.forEach { out.write(it shr 16 and 0xFF); out.write(it shr 8 and 0xFF); out.write(it and 0xFF) }
        // Loop forever (NETSCAPE2.0 block).
        out.write(byteArrayOf(0x21, 0xFF.toByte(), 0x0B))
        out.write("NETSCAPE2.0".toByteArray())
        out.write(byteArrayOf(0x03, 0x01, 0x00, 0x00, 0x00))
        for (frame in frames) {
            out.write(byteArrayOf(0x21, 0xF9.toByte(), 0x04, 0x04))
            short(out, delayCs)
            out.write(0)
            out.write(0)
            out.write(0x2C)
            short(out, 0); short(out, 0); short(out, width); short(out, height)
            out.write(0)
            val minCode = maxOf(2, bits)
            out.write(minCode)
            val data = lzw(frame, minCode)
            var i = 0
            while (i < data.size) {
                val n = minOf(255, data.size - i)
                out.write(n)
                out.write(data, i, n)
                i += n
            }
            out.write(0)
        }
        out.write(0x3B)
        return out.toByteArray()
    }

    private fun short(out: ByteArrayOutputStream, v: Int) {
        out.write(v and 0xFF)
        out.write(v shr 8 and 0xFF)
    }

    private fun lzw(pixels: ByteArray, minCode: Int): ByteArray {
        val clear = 1 shl minCode
        val end = clear + 1
        val out = ByteArrayOutputStream()
        var bitBuf = 0
        var bitCount = 0
        var codeSize = minCode + 1
        fun emit(code: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                out.write(bitBuf and 0xFF)
                bitBuf = bitBuf ushr 8
                bitCount -= 8
            }
        }
        val table = HashMap<Long, Int>()
        var next = end + 1
        emit(clear)
        var prefix = pixels[0].toInt() and 0xFF
        for (i in 1 until pixels.size) {
            val c = pixels[i].toInt() and 0xFF
            val key = (prefix.toLong() shl 8) or c.toLong()
            val found = table[key]
            if (found != null) {
                prefix = found
                continue
            }
            emit(prefix)
            if (next < 4096) {
                table[key] = next++
                if (next > (1 shl codeSize) && codeSize < 12) codeSize++
            } else {
                emit(clear)
                table.clear()
                next = end + 1
                codeSize = minCode + 1
            }
            prefix = c
        }
        emit(prefix)
        emit(end)
        if (bitCount > 0) out.write(bitBuf and 0xFF)
        return out.toByteArray()
    }
}

package com.centikeys.keyboard

import com.centikeys.keyboard.stickers.DotStickers
import com.centikeys.keyboard.stickers.GifEncoder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StickersAndVoiceTest {
    @Test fun stickersEncodeAsAnimatedGifs() {
        for (s in DotStickers.all + listOf(com.centikeys.keyboard.stickers.DotSticker("scroll", ""))) {
            val frames = DotStickers.frames(s.id, "hi")
            assertTrue(frames.isNotEmpty())
            assertTrue(frames.all { it.size == DotStickers.SIZE * DotStickers.SIZE })
            val gif = GifEncoder.encode(DotStickers.SIZE, DotStickers.SIZE, frames, DotStickers.palette(0xD71921), DotStickers.delay(s.id))
            assertEquals("GIF89a", String(gif.copyOfRange(0, 6)))
            assertEquals(0x3B.toByte(), gif.last())
        }
    }

    @Test fun stickerTextIsCleaned() {
        assertEquals("CAFE GG!", com.centikeys.keyboard.stickers.DotFont.clean("café  \uD83D\uDE00 gg!"))
        assertTrue(DotStickers.frames("scroll", "\uD83D\uDE00").isNotEmpty())
    }

    @Test fun voiceCommandsAndPunctuation() {
        assertEquals(VoiceResult.NewLine, VoiceCommands.interpret("New line"))
        assertEquals(VoiceResult.Send, VoiceCommands.interpret("send."))
        assertEquals(VoiceResult.DeleteThat, VoiceCommands.interpret("delete that"))
        assertEquals(VoiceResult.Type("are you there?"), VoiceCommands.interpret("are you there question mark"))
        assertEquals(VoiceResult.Type("hello, world."), VoiceCommands.interpret("hello comma world period"))
    }
}

class KeySoundSynthTest {
    @Test fun soundsAreShortValidWavs() {
        for (s in KeySound.entries.filter { it != KeySound.OFF }) for (low in listOf(false, true)) {
            val wav = KeySoundSynth.wav(s, low)
            assertEquals("RIFF", String(wav.copyOfRange(0, 4)))
            assertEquals("WAVE", String(wav.copyOfRange(8, 12)))
            assertTrue(wav.size in 1_000..8_000)
            assertTrue(KeySoundSynth.samples(s, low, 44_100).size < KeySoundSynth.samples(s, low, 48_000).size)
            assertTrue(KeySoundSynth.samples(s, low).any { kotlin.math.abs(it.toInt()) > 5_000 })
        }
    }
}

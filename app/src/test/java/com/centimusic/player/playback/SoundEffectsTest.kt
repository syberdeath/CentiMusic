package com.centimusic.player.playback

import com.centimusic.player.data.preferences.EqPreset
import com.centimusic.player.data.preferences.EqualizerSettings
import org.junit.Assert.assertEquals
import org.junit.Test

class SoundEffectsTest {
    private val gains = listOf(6f, 3f, 0f, -3f, -6f)

    @Test fun bandCentresGetTheirOwnGain() {
        EqualizerSettings.BAND_HZ.forEachIndexed { i, hz -> assertEquals(gains[i], SoundEffects.gainAt(hz.toFloat(), gains), 0.001f) }
    }

    @Test fun outsideTheRangeUsesTheEdgeBands() {
        assertEquals(6f, SoundEffects.gainAt(20f, gains), 0.001f)
        assertEquals(-6f, SoundEffects.gainAt(20_000f, gains), 0.001f)
    }

    @Test fun betweenBandsInterpolatesOnLogScale() {
        val g = SoundEffects.gainAt(kotlin.math.sqrt(60f * 230f), gains) // geometric middle
        assertEquals(4.5f, g, 0.01f)
    }

    @Test fun gainsRoundTripAndClamp() {
        assertEquals(listOf(12f, -12f, 0f, 1.5f, 0f), EqualizerSettings.parseGains("40,-40,x,1.5"))
        assertEquals(EqPreset.ROCK.gains, EqualizerSettings.parseGains(EqualizerSettings.formatGains(EqPreset.ROCK.gains)))
        assertEquals("3.6kHz", EqualizerSettings.label(3_600))
        assertEquals("14kHz", EqualizerSettings.label(14_000))
    }
}

package dev.astra.siri.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AudioMeterTest {
    @Test fun silenceAndNoiseGate() {
        assertEquals(0f, pcmLevel(shortArrayOf(), 0), 0f)
        assertEquals(0f, pcmLevel(ShortArray(320), 320), 0f)
        assertEquals(0f, pcmLevel(ShortArray(320) { 31 }, 320), 0f)
    }

    @Test fun unreadTailAndPolarityDoNotAffectRms() {
        val a = shortArrayOf(1024, -1024, 32767)
        val b = shortArrayOf(-1024, -1024)
        assertEquals(pcmLevel(a, 2), pcmLevel(b, 2), .00001f)
        assertEquals(.569f, pcmLevel(b, 2), .001f)
        assertTrue(pcmLevel(a, 3) > pcmLevel(a, 2))
    }

    @Test fun fullScaleNegativePcmDoesNotOverflow() {
        assertEquals(1f, pcmLevel(ShortArray(48000) { Short.MIN_VALUE }, 48000), 0f)
    }
}

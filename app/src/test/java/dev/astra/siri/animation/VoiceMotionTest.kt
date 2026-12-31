package dev.astra.siri.animation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class VoiceMotionTest {
    private fun VoiceMotion.tick(
        signal: Float? = null,
        step: Float = 1f / 60f,
        speed: Float = 1f,
        thinking: Boolean? = null,
        gain: Float = 1f,
    ) = this.step(step, speed, signal, thinking, gain)

    @Test fun liveSoundHasFastAttackAndSlowerRelease() {
        val clock = VoiceMotion()
        val onset = clock.tick(1f, .035f).level
        assertEquals(.6321f, onset, .001f)
        val falling = clock.tick(0f, .035f).level
        assertTrue(falling > onset / 2f && falling < onset)
        repeat(60) { clock.tick(0f) }
        assertTrue(clock.tick(0f).level < .001f)
    }

    @Test fun recreatingDuringProcessingPreservesTheExactFrameAndRecovery() {
        val original = VoiceMotion()
        repeat(30) { original.tick(.85f, thinking = true) }
        val restored = VoiceMotion.restore(original.snapshot())
        assertEquals(original.current(), restored.current())
        repeat(40) {
            assertEquals(original.tick(.12f, thinking = false), restored.tick(.12f, thinking = false))
        }
    }

    @Test fun badSpeedOrElapsedTimeCannotPoisonFutureFrames() {
        val clock = VoiceMotion()
        assertEquals(0f, clock.tick(step = Float.NaN).seconds, 0f)
        assertEquals(.05f, clock.tick(step = .05f, speed = Float.NaN).seconds, .0001f)
        assertTrue(clock.tick(1f).level > 0f)
    }

    @Test fun invalidExternalKeyframesAreClampedBeforeDrawing() {
        val invalid = SiriFrame(Float.NaN, 4f, -1f, Float.POSITIVE_INFINITY, -3f, Float.NaN)
        assertEquals(SiriFrame(0f, 1f, 0f, 0f, 0f), invalid.bounded())
        assertEquals(1f, SiriFrame(0f, 0f, responding = 2f).bounded().responding, 0f)
        val valid = SiriFrame(3f, .6f)
        assertTrue(valid === valid.bounded())
    }

    @Test fun demoHandsOffDirectlyFromProcessingToReply() {
        for (hz in listOf(30, 60, 90, 120)) {
            val clock = VoiceMotion()
            var sawProcessing = false
            var sawReply = false
            repeat(9 * hz) {
                val f = clock.tick(step = 1f / hz)
                assertTrue(f.thinking + f.responding <= 1.00001f)
                if (f.seconds in 3.95f..4.65f) assertTrue(f.thinking + f.responding > .994f)
                if (f.thinking > .99f) sawProcessing = true
                if (f.responding > .99f && f.level > .55f) {
                    assertTrue(sawProcessing)
                    sawReply = true
                }
            }
            assertTrue(sawReply)
            assertTrue(clock.current().responding < .001f)
        }
    }

    @Test fun liveSilenceNeverAdvancesTheAssistantAndThinkingTakesPrecedence() {
        val clock = VoiceMotion()
        repeat(540) {
            val f = clock.tick(if (it < 30) .75f else 0f)
            assertEquals(0f, f.thinking + f.responding, 0f)
        }
        repeat(36) { clock.step(1f / 60f, 1f, .8f, true, 1f, responding = true) }
        assertEquals(0f, clock.current().responding, 0f)
        assertTrue(clock.current().thinking > .99f)
        repeat(36) { clock.step(1f / 60f, 1f, .8f, false, 1f, responding = true) }
        assertTrue(clock.current().responding > .99f && clock.current().level > .79f)
        val restored = VoiceMotion.restore(clock.snapshot())
        assertEquals(clock.current(), restored.current())
        assertEquals(clock.tick(.2f), restored.tick(.2f))
        assertEquals(0f, VoiceMotion.restore(doubleArrayOf(1.0, .5, 0.0, .2)).current().responding, 0f)
    }

    @Test fun pearlOpensInTwelveFramesAtSixtyHertz() {
        val clock = VoiceMotion()
        repeat(102) { clock.tick() }
        assertEquals(0f, clock.current().expansion, .0001f)
        repeat(6) { clock.tick() }
        assertEquals(.5f, clock.current().expansion, .0001f)
        repeat(6) { clock.tick() }
        assertEquals(1f, clock.current().expansion, .0001f)
    }

    @Test fun whiteWaveNodesKeepTheirSpacingAsThePhaseChanges() {
        val contour = FloatArray(1001)
        for (i in 0..60) {
            monochromeContour(contour, i / 60f, 1f)
            assertTrue(abs(contour.first()) == 0f && abs(contour.last()) == 0f)
            val nodes = (1 until contour.lastIndex).filter {
                contour[it] * contour[it - 1] < 0f || contour[it] == 0f
            }
            assertTrue(nodes.size in 2..3)
            for ((left, right) in nodes.zipWithNext()) assertTrue(right - left in 348..350)
        }
    }

    @Test fun smoothingIsIndependentOfRefreshRateAndAnimationSpeed() {
        for (hz in listOf(30, 60, 90, 120)) {
            for (speed in listOf(.25f, 1f, 2f)) {
                val clock = VoiceMotion()
                repeat(hz / 2) { clock.tick(1f, 1f / hz, speed) }
                var end = SiriFrame(0f, 0f)
                repeat(hz / 2) { end = clock.tick(0f, 1f / hz, speed) }
                assertEquals(speed, end.seconds, .0001f)
                assertEquals(.0183f, end.level, .0002f)
                assertEquals(0f, end.thinking, 0f)
            }
        }
    }

    @Test fun demoIsBoundedPeriodicAndHasSilenceDuringProcessing() {
        var peak = 0f
        var loading = false
        for (sample in 0..839) {
            val t = sample * .01f
            val level = DemoSpeech.level(t)
            assertTrue(level in 0f..1f)
            assertEquals(level, DemoSpeech.level(t + DemoSpeech.PERIOD), .00002f)
            peak = maxOf(peak, level)
            if (DemoSpeech.thinking(t) > .01f) {
                assertEquals(0f, level, 0f)
                loading = true
            }
        }
        assertTrue(peak > .82f && loading)
    }

    @Test fun explicitThinkingOverridesMeterAndRecovers() {
        val clock = VoiceMotion()
        repeat(40) { clock.tick(1f, thinking = true) }
        val waiting = clock.tick(1f, thinking = true)
        assertTrue(waiting.level < .001f && waiting.thinking > .999f)
        repeat(40) { clock.tick(1f, thinking = false) }
        assertTrue(clock.tick(1f).level > .999f)
    }

    @Test fun inputIsNormalizedAndLongFrameCannotSkipAnEntirePhrase() {
        val clock = VoiceMotion()
        assertEquals(0f, clock.tick(-2f).level, 0f)
        assertEquals(0f, clock.tick(Float.NaN).level, 0f)
        assertTrue(clock.tick(2f, step = 1800f).seconds < .15f)
        repeat(40) { clock.tick(.2f, gain = 1.5f) }
        assertEquals(.30f, clock.tick(.2f, gain = 1.5f).level, .005f)
        repeat(40) { clock.tick(5f) }
        assertTrue(clock.tick(5f).level in .999f..1f)
    }

    @Test fun contoursHaveZeroEndpointsAndDistinctProfiles() {
        val a = FloatArray(241)
        val b = FloatArray(241)
        for (channel in 0..2) {
            for (tick in 0..420) {
                val time = tick / 50f
                val energy = DemoSpeech.level(time)
                spectrum(a, channel, time, energy)
                ribbon(b, channel, time, energy)
                assertEquals(0f, a.first() + b.first() + a.last() + b.last(), 0f)
                var error = 0f
                for (i in a.indices) {
                    assertTrue(a[i] in 0f..1f && b[i] in 0f..1.36f)
                    error += abs(a[i] - b[i])
                }
                assertTrue(error > 1f)
            }
        }
    }
}

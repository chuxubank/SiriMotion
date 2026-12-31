package dev.astra.siri.animation

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class OpticalMotionTest {
    @Test fun orbHasNoSeamAtPoseBoundariesAndNoSingularProjections() {
        val orb = OrbMotion()
        for (i in 0..864) {
            orb.update(SiriFrame(i / 120f, DemoSpeech.level(i / 120f)))
            assertTrue(orb.scale in 0.28f..0.4f)
            assertTrue(orb.lights.all { it in 0f..1f })
            for (panel in listOf(orb.rose, orb.mint, orb.azure)) {
                assertEquals(1f, panel[0] * panel[0] + panel[1] * panel[1], .00001f)
                assertTrue(panel[2] > .05f)
            }
        }
        for (k in 0..12) {
            val t = k * OrbMotion.PERIOD / 12
            orb.update(SiriFrame(t - .0001f, .5f))
            val before = orb.lights + orb.focus + orb.rose + orb.mint + orb.azure
            orb.update(SiriFrame(t + .0001f, .5f))
            val after = orb.lights + orb.focus + orb.rose + orb.mint + orb.azure
            assertTrue(before.indices.all { abs(before[it] - after[it]) < .004f })
        }
    }

    @Test fun slowerOrbKeepsTheEntranceAndVolumeResponsive() {
        val orb = OrbMotion()
        orb.update(SiriFrame(3.6f, 0f))
        assertEquals(.5f, orb.phase, .00001f)
        assertEquals(1.8f, orb.lightTime, .00001f)
        val quiet = orb.scale
        orb.update(SiriFrame(3.6f, 1f, reveal = .62f))
        assertTrue(orb.scale - quiet > .08f)
        val loud = orb.scale
        orb.update(SiriFrame(3.6f, 1f, responding = 1f))
        assertTrue(orb.scale < .66f * loud)
        val speakingPower = orb.focus[2]
        val speakingScale = orb.scale
        orb.update(SiriFrame(3.6f, 0f, responding = 1f))
        assertTrue(speakingPower - orb.focus[2] > .7f)
        assertTrue(abs(speakingScale - orb.scale) < .02f)
    }

    @Test fun sixDiscsFlipInPlaceAndStayInsideTheProcessingSphere() {
        val orb = OrbMotion()
        val min = FloatArray(6) { 1f }
        val max = FloatArray(6)
        for (frame in 0..360) {
            orb.update(SiriFrame(frame / 120f, 0f, thinking = 1f))
            assertEquals(1f, orb.discOpacity, 0f)
            assertEquals(6, orb.discs.size)
            orb.discs.forEachIndexed { i, d ->
                assertEquals(.57f * .57f, d.x * d.x + d.y * d.y, .0001f)
                val next = orb.discs[(i + 1) % 6]
                assertEquals(.5f * .57f * .57f, d.x * next.x + d.y * next.y, .0001f)
                val tilt = d.minor / d.major
                min[i] = minOf(min[i], tilt)
                max[i] = maxOf(max[i], tilt)
                assertTrue(d.major < .23f && d.minor > 0f)
            }
        }
        assertTrue(min.all { it < .13f } && max.all { it > .99f })
        for (i in 0..100) {
            val reply = i / 100f
            orb.update(SiriFrame(3.94f, .9f, thinking = 1f - reply, responding = reply))
            assertTrue(orb.scale in 0.21f..0.28f)
            assertTrue(orb.focus[2] <= 1.45f)
        }
        orb.update(SiriFrame(4.34f, 0f, thinking = .25f, responding = .75f))
        assertTrue(orb.focus[2] > 1f)
    }

    @Test fun reducedMotionKeepsTheDiscsStillAndRetainsVoiceFeedback() {
        val orb = OrbMotion()
        fun discsAt(time: Float): List<Float> {
            orb.update(SiriFrame(time, 0f, thinking = 1f), reducedMotion = true)
            return orb.discs.flatMap { listOf(it.x, it.y, it.angle, it.minor) }
        }
        assertEquals(discsAt(0f), discsAt(3.5f))
        orb.update(SiriFrame(3f, 0f), reducedMotion = true)
        val power = orb.focus[2]
        orb.update(SiriFrame(4f, 1f), reducedMotion = true)
        assertTrue(orb.focus[2] > power)
    }

    @Test fun capsuleKeepsItsTopAndSeparatesBeadsFromTheWave() {
        val island = LensMotion(island = true)
        for (i in 0..100) {
            val progress = i / 100f
            for (sample in listOf(SiriFrame(.2f, .3f, reveal = progress), SiriFrame(3.6f, .1f, thinking = progress))) {
                island.update(sample, 412f, 290f)
                assertEquals(412f * .232f, island.rise + island.radius, .0001f)
                assertTrue(island.span in 1f..206f)
                assertTrue(island.glass * island.beads < .025f)
            }
        }
        island.update(SiriFrame(1f, .5f), 412f, 290f)
        assertEquals(1.37f, island.span / island.radius, .0001f)
    }

    @Test fun pearlShellMovesPastTheRayAndFadesWithoutReversing() {
        val pearl = LensMotion(island = false)
        var lastSpan = 0f
        var lastOpacity = 1f
        for (i in 0..100) {
            pearl.update(SiriFrame(1.8f, .5f, expansion = i / 100f), 390f, 230f)
            assertTrue(pearl.span >= lastSpan && pearl.radius >= pearl.span - .001f)
            assertTrue(pearl.glass in 0f..lastOpacity)
            lastSpan = pearl.span
            lastOpacity = pearl.glass
        }
        assertEquals(0f, lastOpacity, 0f)
        assertEquals(390f * .502f, lastSpan, .0001f)
    }
}

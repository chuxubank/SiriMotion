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

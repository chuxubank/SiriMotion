package dev.astra.siri

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import dev.astra.siri.animation.SiriFrame
import dev.astra.siri.animation.SiriStyle
import dev.astra.siri.animation.SiriVisualizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/** Geometry invariants shared by AGSL and Canvas. Compare regions, not exact driver colors. */
class OpticalTest {
    @get:Rule val compose = createComposeRule()

    private var frame by mutableStateOf(SiriFrame(0f, 0f))

    private fun mount(style: SiriStyle) {
        compose.setContent {
            Box(Modifier.size(240.dp).background(Color(0xFF303030)).testTag("lens")) {
                SiriVisualizer(style, Modifier.fillMaxSize(), 28.dp) { frame }
            }
        }
    }

    private fun capture(sample: SiriFrame): PixelMap {
        compose.runOnIdle { frame = sample }
        return compose.onNodeWithTag("lens").captureToImage().toPixelMap()
    }

    private fun PixelMap.pixel(x: Float, y: Float) = get((width*x).toInt(), (height*y).toInt())

    @Test fun orbGrowsFromItsCenterAndKeepsTheOuterCornersClear() {
        mount(SiriStyle.Orb)
        val start = capture(SiriFrame(.82f, .74f, reveal = .04f))
        val full = capture(SiriFrame(.82f, .74f))
        assertEquals(start.pixel(.5f, .20f), start.pixel(.03f, .03f))
        assertEquals(start.pixel(.03f, .03f), full.pixel(.03f, .03f))
        assertTrue(full.pixel(.5f, .20f) != start.pixel(.5f, .20f))
        assertTrue(full.pixel(.5f, .5f).red > .58f)
    }

    @Test fun orbSeparatesIntoSixDiscsAndAnswersInsideASmallerShell() {
        mount(SiriStyle.Orb)
        val listening = capture(SiriFrame(3.94f, .85f))
        val thinking = capture(SiriFrame(3.94f, 0f, thinking = 1f))
        val answering = capture(SiriFrame(3.94f, .85f, responding = 1f))
        val quiet = capture(SiriFrame(3.94f, 0f, responding = 1f))
        assertTrue(thinking.pixel(.5f, .5f).red < .22f)
        assertTrue(answering.pixel(.5f, .5f).red > .72f)
        assertEquals(quiet.pixel(.01f, .01f), answering.pixel(.5f, .135f))
        assertTrue(listening.pixel(.5f, .135f) != quiet.pixel(.01f, .01f))
        val ring = BooleanArray(720) { i ->
            val angle = 2.0 * PI * i / 720
            // Probe a thin annulus so a nearly edge-on disc still registers.
            (150..165).any { r ->
                thinking.pixel(.5f + r * .001f * cos(angle).toFloat(),
                    .5f + r * .001f * sin(angle).toFloat()).red > .7f
            }
        }
        assertEquals(6, ring.indices.count { ring[it] && !ring[(it + 1) % ring.size] })
        fun brightArea(map: PixelMap) = (30..70).sumOf { y ->
            (30..70).count { x -> map.pixel(x * .01f, y * .01f).red > .8f }
        }
        assertTrue(brightArea(answering) > brightArea(quiet) + 20)
    }

    @Test fun ribbonKeepsTheEarlyOrbVisibleThroughTheReply() {
        mount(SiriStyle.Ribbon)
        val listening = capture(SiriFrame(1.2f, .83f))
        val waiting = capture(SiriFrame(3.8f, 0f, thinking = 1f))
        val answering = capture(SiriFrame(5.4f, .83f, responding = 1f))
        val blank = listening.pixel(.05f, .05f)
        assertTrue(listening.pixel(.27f, .5f) != blank)
        for (map in listOf(waiting, answering)) {
            assertEquals(blank, map.pixel(.27f, .5f))
            assertTrue(map.pixel(.5f, .5f).red > .7f)
        }
    }

    @Test fun edgeStartsAtTheKeyAndLeavesTheCenterTransparent() {
        mount(SiriStyle.Edge)
        val first = capture(SiriFrame(.06f, .06f, reveal = .11f))
        val full = capture(SiriFrame(.85f, .76f))
        val blank = first.pixel(.01f, .355f)
        assertTrue(first.pixel(.995f, .355f) != blank)
        assertTrue(full.pixel(.005f, .355f) != blank)
        assertEquals(blank, full.pixel(.5f, .5f))
        assertEquals(blank, full.pixel(.002f, .002f))
    }

    @Test fun islandStaysAnchoredAndFormsSixPointsInTheLeadingCap() {
        mount(SiriStyle.Island)
        val initial = capture(SiriFrame(0f, 0f, reveal = 0f))
        val listening = capture(SiriFrame(1f, .84f))
        val thinking = capture(SiriFrame(3.82f, 0f, thinking = 1f))
        val blank = initial.pixel(.1f, .1f)
        for (state in listOf(initial, listening, thinking)) {
            assertEquals(blank, state.pixel(.5f, .24f))
            assertTrue(state.pixel(.5f, .30f) != blank)
        }
        assertEquals(blank, initial.pixel(.5f, .66f))
        assertTrue(listening.pixel(.5f, .66f) != blank)
        assertEquals(blank, thinking.pixel(.5f, .66f))
        val ring = BooleanArray(120) { i ->
            val angle = 2.0 * PI * i / 120
            thinking.pixel(.157f + .0475f * cos(angle).toFloat(), .3724f + .0475f * sin(angle).toFloat()).red > .67f
        }
        assertEquals(6, ring.indices.count { ring[it] && !ring[(it + 1) % ring.size] })
    }

    @Test fun pearlLosesTheShellAndSpreadsLightHorizontally() {
        mount(SiriStyle.Pearl)
        val sphere = capture(SiriFrame(1.2f, .5f, expansion = 0f))
        val split = capture(SiriFrame(2.2f, .5f, expansion = 1f))
        val blank = sphere.pixel(.05f, .05f)
        assertTrue(sphere.pixel(.5f, .36f).red < blank.red)
        fun brightnessAtSide(map: PixelMap) = (40..60).maxOf {
            val p = map.pixel(.275f, it / 100f)
            abs(p.red - blank.red) + abs(p.green - blank.green) + abs(p.blue - blank.blue)
        }
        assertTrue(brightnessAtSide(split) > brightnessAtSide(sphere) + .06f)
        assertEquals(blank, split.pixel(.5f, .04f))
    }
}

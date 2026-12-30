package dev.astra.siri

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import dev.astra.siri.animation.SiriFrame
import dev.astra.siri.animation.SiriStyle
import dev.astra.siri.animation.SiriVisualizer
import dev.astra.siri.animation.rememberSiriFrame
import dev.astra.siri.ui.Gallery
import dev.astra.siri.ui.title
import dev.astra.siri.ui.version
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import kotlin.math.abs

class VisualizerTest {
    @get:Rule val compose = createComposeRule()

    @Test fun pausedClockRestoresTheSameFrame() {
        val restoration = StateRestorationTester(compose)
        var playing by mutableStateOf(true)
        lateinit var clock: State<SiriFrame>
        compose.mainClock.autoAdvance = false
        restoration.setContent {
            clock = rememberSiriFrame(playing = playing)
            SiriVisualizer(SiriStyle.Orb, Modifier.size(180.dp)) { clock.value }
        }
        compose.mainClock.advanceTimeBy(640)
        compose.runOnIdle { playing = false }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.autoAdvance = true
        val paused = compose.runOnIdle { clock.value }
        assertTrue(paused.seconds > .1f && paused.level > 0f)
        restoration.emulateSavedInstanceStateRestore()
        compose.runOnIdle { assertEquals(paused, clock.value) }
    }

    @Test fun everyRendererRespondsToLevelAndTime() {
        var style by mutableStateOf(SiriStyle.Orb)
        var sample by mutableStateOf(SiriFrame(1.1f, 0f))
        compose.setContent {
            Box(Modifier.size(240.dp).background(Color.Black).testTag("surface")) {
                SiriVisualizer(style, Modifier.fillMaxSize()) { sample }
            }
        }

        fun pixels(frame: SiriFrame): FloatArray {
            compose.runOnIdle { sample = frame }
            val map = compose.onNodeWithTag("surface").captureToImage().toPixelMap()
            return FloatArray(96 * 96) { i ->
                val pixel = map[(i % 96) * map.width / 96, (i / 96) * map.height / 96]
                pixel.red + pixel.green + pixel.blue
            }
        }

        for (item in SiriStyle.entries) {
            compose.runOnIdle { style = item }
            val quiet = pixels(SiriFrame(1.1f, .01f))
            val loud = pixels(SiriFrame(1.1f, .91f))
            val next = pixels(SiriFrame(1.62f, .91f))
            val waiting = pixels(SiriFrame(3.8f, .01f, 1f))
            assertTrue("$item must draw", loud.count { it > .65f } > 12)
            assertTrue("$item should respond to energy", loud.indices.count { abs(loud[it]-quiet[it]) > .08f } > 12)
            assertTrue("$item should animate", loud.indices.count { abs(loud[it]-next[it]) > .06f } > 8)
            assertTrue("$item must remain visible during processing", waiting.any { it > .75f })
        }
    }

    @Test fun everyTabCanBeSelectedWhilePausedAndStepsWrap() {
        compose.setContent { Gallery(false, null, false, {}, {}, {}) }
        for (item in SiriStyle.entries) {
            val tab = compose.onNodeWithContentDescription("${item.title}，${item.version}")
            tab.performClick().assertIsSelected()
            compose.onNodeWithText(item.version).assertIsDisplayed()
            compose.onNodeWithContentDescription("继续").assertIsDisplayed()
        }
        compose.onNodeWithContentDescription("下一款").performClick()
        compose.onNodeWithText(SiriStyle.Microphone.version).assertIsDisplayed()
        compose.onNodeWithContentDescription("上一款").performClick()
        compose.onNodeWithText(SiriStyle.Pearl.version).assertIsDisplayed()
    }
}

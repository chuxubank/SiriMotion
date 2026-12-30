package dev.astra.siri

import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.test.platform.app.InstrumentationRegistry
import dev.astra.siri.animation.SiriFrame
import dev.astra.siri.animation.SiriStyle
import dev.astra.siri.animation.SiriVisualizer
import dev.astra.siri.animation.VoiceMotion
import dev.astra.siri.ui.title
import dev.astra.siri.ui.version
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import java.io.File

/** Render all styles against exactly the same signal, using the device's graphics stack. */
class ComparisonTest {
    @get:Rule val compose = createComposeRule()

    @Test fun compareFrames() {
        var sample by mutableStateOf(SiriFrame(1.06f, .72f))
        compose.setContent { Comparison { sample } }
        val surface = compose.onNodeWithTag("comparison")
        val before = surface.captureToImage().asAndroidBitmap()
        compose.runOnIdle { sample = SiriFrame(3.86f, 0f, 1f) }
        val after = surface.captureToImage().asAndroidBitmap()
        assertFalse(before.sameAs(after))

        // Optional developer export. No files are created in normal test runs.
        val count = InstrumentationRegistry.getArguments().getString("frames")?.toInt() ?: return
        val device = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = File(device.cacheDir, "comparison").apply { mkdirs() }
        val clock = VoiceMotion()
        repeat(count) { index ->
            val frame = clock.step(1f / 60f, 1f, null, null, 1f)
            compose.runOnIdle { sample = frame }
            val bitmap = surface.captureToImage().asAndroidBitmap()
            File(dir, "${index.toString().padStart(4, '0')}.png").outputStream().buffered().use {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }
            bitmap.recycle()
        }
    }
}

@Composable
private fun Comparison(frame: () -> SiriFrame) {
    Column(
        Modifier.fillMaxWidth().aspectRatio(9f / 16f).background(Color(0xFF06070B))
            .testTag("comparison").padding(horizontal = 9.dp, vertical = 14.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("Siri", fontSize = 29.sp, fontWeight = FontWeight.SemiBold,
                color = Color.White, letterSpacing = (-1).sp)
            Spacer(Modifier.weight(1f))
            Text("语音动效", fontSize = 14.sp, color = Color(0xFFAFB4C3), letterSpacing = 1.sp)
        }
        Spacer(Modifier.height(4.dp))
        for (row in 0..3) {
            Row(Modifier.weight(1f)) {
                repeat(2) { col ->
                    val item = SiriStyle.entries[row * 2 + col]
                    Column(
                        Modifier.weight(1f).padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                            val bounds = if (item == SiriStyle.Edge) {
                                Modifier.padding(vertical = 9.dp).aspectRatio(.65f, matchHeightConstraintsFirst = true)
                            } else Modifier.fillMaxSize()
                            SiriVisualizer(item, bounds, 14.dp, frame)
                        }
                        Text(item.title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(item.version, color = Color(0xFFA6A8B5), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

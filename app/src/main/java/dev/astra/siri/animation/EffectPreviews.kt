package dev.astra.siri.animation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp

@Preview(name = "Listening", widthDp = 660, heightDp = 880)
@Composable
private fun Listening() = ContactSheet(SiriFrame(1.06f, .72f))

@Preview(name = "Processing", widthDp = 660, heightDp = 880)
@Composable
private fun Processing() = ContactSheet(SiriFrame(3.86f, .025f, 1f))

@Preview(name = "Canvas", widthDp = 660, heightDp = 880)
@Composable
private fun Compatibility() = ContactSheet(SiriFrame(1.06f, .72f), true)

@Preview(name = "Orb phases", widthDp = 780, heightDp = 540)
@Composable
private fun OrbPhases() {
    Column(Modifier.fillMaxSize().background(Color(0xFF07080C))) {
        for (row in 0..2) {
            Row(Modifier.weight(1f)) {
                for (sample in listOf(
                    SiriFrame(1.7f, .81f), SiriFrame(3.94f, 0f, thinking = 1f),
                    SiriFrame(5.36f, .79f, responding = 1f), SiriFrame(6.3f, .03f, responding = 1f),
                )) {
                    val cell = Modifier.weight(1f).fillMaxSize()
                    when (row) {
                        0 -> SiriVisualizer(SiriStyle.Orb, cell) { sample }
                        1 -> Box(cell.canvasOptics(SiriStyle.Orb, 0.dp) { sample })
                        else -> SiriVisualizer(SiriStyle.Ribbon, cell) { sample }
                    }
                }
            }
        }
    }
}

@Preview(name = "Optical timeline", widthDp = 960, heightDp = 680)
@Composable
private fun Timeline() {
    Column(Modifier.fillMaxSize().background(Color(0xFF07080C))) {
        for (style in listOf(SiriStyle.Orb, SiriStyle.Edge, SiriStyle.Island, SiriStyle.Pearl)) {
            Row(Modifier.weight(1f)) {
                for (t in listOf(.09f, .24f, .91f, 1.76f, 2.57f, 3.89f)) {
                    val frame = SiriFrame(
                        t, DemoSpeech.level(t), DemoSpeech.thinking(t),
                        expansion = ease((t - 1.7f) / .2f), reveal = (t / .54f).normalized(),
                    )
                    val cell = Modifier.weight(1f).fillMaxSize()
                    val bounds = if (style == SiriStyle.Edge) cell.padding(25.dp, 4.dp) else cell
                    SiriVisualizer(style, bounds, 16.dp) { frame }
                }
            }
        }
    }
}

@Composable
private fun ContactSheet(frame: SiriFrame, canvas: Boolean = false) {
    Column(Modifier.fillMaxSize().background(Color(0xFF07080C))) {
        for (row in 0..3) {
            Row(Modifier.weight(1f)) {
                repeat(2) { column ->
                    val style = SiriStyle.entries[row * 2 + column]
                    val bounds = Modifier.weight(1f).fillMaxSize().padding(8.dp)
                    if (canvas && style >= SiriStyle.Orb) {
                        Box(bounds.canvasOptics(style, 32.dp) { frame })
                    } else {
                        SiriVisualizer(style, bounds, 32.dp) { frame }
                    }
                }
            }
        }
    }
}

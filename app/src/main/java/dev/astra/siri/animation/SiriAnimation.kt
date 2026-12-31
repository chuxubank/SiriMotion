package dev.astra.siri.animation

import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.isActive

private val motionSaver = Saver<VoiceMotion, DoubleArray>(
    save = { it.snapshot() },
    restore = { VoiceMotion.restore(it) },
)

/**
 * Size this component using [modifier]. A null [amplitude] plays a silent
 * demonstration. A provider supplies a real 0..1 level without recomposition.
 * Toggle [thinking] while waiting and [responding] during speech playback.
 * Either flag switches off automatic demo state changes. Thinking takes precedence.
 */
@Composable
fun SiriAnimation(
    style: SiriStyle,
    modifier: Modifier = Modifier,
    amplitude: (() -> Float)? = null,
    thinking: Boolean? = null,
    playing: Boolean = true,
    speed: Float = 1f,
    cornerRadius: Dp = 40.dp,
    gain: Float = 1f,
    responding: Boolean? = null,
) {
    val frame = rememberSiriFrame(amplitude, thinking, playing, speed, gain, responding)
    SiriVisualizer(style, modifier, cornerRadius) { frame.value }
}

/** Share one clock between effects, including during a transition. */
@Composable
fun rememberSiriFrame(
    amplitude: (() -> Float)? = null,
    thinking: Boolean? = null,
    playing: Boolean = true,
    speed: Float = 1f,
    gain: Float = 1f,
    responding: Boolean? = null,
): State<SiriFrame> {
    val inspecting = LocalInspectionMode.current
    val motion = rememberSaveable(saver = motionSaver) { VoiceMotion() }
    val frame = remember(inspecting, motion) {
        val initial = motion.current()
        mutableStateOf(when {
            inspecting -> SiriFrame(1.5f, .62f)
            !playing && initial.seconds == 0f -> initial.copy(reveal = 1f)
            else -> initial
        })
    }
    val source by rememberUpdatedState(amplitude)
    val rate by rememberUpdatedState(speed)
    val process by rememberUpdatedState(thinking)
    val reply by rememberUpdatedState(responding)
    val sensitivity by rememberUpdatedState(gain)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    if (playing && !inspecting) {
        LaunchedEffect(lifecycle, motion, frame) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                var last = withFrameNanos { it }
                while (isActive) {
                    withFrameNanos { time ->
                        val dt = (time - last) * 1e-9f
                        last = time
                        frame.value = motion.step(dt, rate, source?.invoke(), process, sensitivity, reply)
                    }
                }
            }
        }
    }
    return frame
}

/** A clock-free drawing surface, also useful for seeking and screenshot tests. */
@Composable
fun SiriVisualizer(
    style: SiriStyle,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 40.dp,
    frame: () -> SiriFrame,
) {
    val sample = { frame().bounded() }
    val visual = when (style) {
        SiriStyle.Microphone -> Modifier.microphone(sample)
        SiriStyle.Monochrome -> Modifier.monochrome(sample)
        SiriStyle.Spectrum, SiriStyle.Ribbon -> Modifier.coloredWaves(style, sample)
        SiriStyle.Orb, SiriStyle.Edge, SiriStyle.Island, SiriStyle.Pearl ->
            Modifier.opticalEffect(style, cornerRadius, sample)
    }
    Spacer(modifier.clipToBounds().then(visual))
}

package dev.astra.siri.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSliderState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.astra.siri.animation.SiriFrame
import dev.astra.siri.animation.SiriStyle
import dev.astra.siri.animation.SiriVisualizer
import dev.astra.siri.animation.rememberSiriFrame
import kotlin.math.abs

private enum class ControlSize(val titleGap: Dp, val playbackGap: Dp, val bottomGap: Dp) {
    Tight(6.dp, 8.dp, 0.dp), Compact(12.dp, 18.dp, 10.dp), Regular(27.dp, 42.dp, 28.dp)
}

@Composable
internal fun Gallery(
    playing: Boolean,
    amplitude: (() -> Float)?,
    immersive: Boolean,
    onTogglePlayback: () -> Unit,
    onChangeSource: (Boolean) -> Unit,
    onToggleImmersive: () -> Unit,
) {
    var selected by rememberSaveable { mutableStateOf(SiriStyle.Orb) }
    var adjusting by rememberSaveable { mutableStateOf(false) }
    val speed = rememberSliderState(value = 1f, steps = 6, trackRange = .25f..2f)
    val gain = rememberSliderState(value = 1f, trackRange = 0f..2f)
    var replay by rememberSaveable { mutableIntStateOf(0) }
    val hasPhases = amplitude == null && (selected == SiriStyle.Orb || selected == SiriStyle.Ribbon)
    var phase by rememberSaveable(selected, amplitude != null) { mutableStateOf(DemoPhase.Auto) }
    val preview = phase.takeIf { hasPhases && it != DemoPhase.Auto }
    val frame = key(replay) {
        rememberSiriFrame(
            amplitude, playing = playing, speed = speed.value, gain = gain.value,
            thinking = preview?.let { it == DemoPhase.Thinking },
            responding = preview?.let { it == DemoPhase.Responding },
        )
    }
    // A newly selected optical demo should include its entrance. Paused
    // comparisons and live input keep their existing sample and audio filter.
    val select: (SiriStyle) -> Unit = { next ->
        if (next != selected) {
            if (playing && amplitude == null && next >= SiriStyle.Orb) replay++
            selected = next
        }
    }
    val enteredAt = rememberSaveable(selected, replay, immersive) {
        if (playing && (immersive || amplitude != null)) frame.value.seconds else -1f
    }
    val sample: () -> SiriFrame = {
        val f = frame.value
        val elapsed = f.seconds - enteredAt
        if (enteredAt <= 0f || elapsed >= .54f) f
        else f.copy(reveal = (elapsed / .54f).coerceIn(0f, 1f))
    }
    val step: (Int) -> Unit = { delta ->
        val all = SiriStyle.entries
        select(all[(selected.ordinal + delta).mod(all.size)])
    }
    val currentStep by rememberUpdatedState(step)
    BackHandler(immersive, onToggleImmersive)
    val window = LocalWindowInfo.current.containerSize
    val height = with(LocalDensity.current) { window.height.toDp() }
    val horizontal = window.width > window.height && window.width > with(LocalDensity.current) { 470.dp.toPx() }
    val controlsSize = when {
        horizontal && height < 360.dp -> ControlSize.Tight
        height < 675.dp -> ControlSize.Compact
        else -> ControlSize.Regular
    }
    val stageModifier = Modifier.fillMaxSize().clickable(
        interactionSource = null, indication = null, role = Role.Button,
        onClickLabel = if (immersive) "返回控制界面" else "原位预览", onClick = onToggleImmersive,
    )

    Box(
        Modifier.fillMaxSize().background(Color(0xFF06070B))
            .pointerInput(Unit) {
                var travel = 0f
                detectHorizontalDragGestures(
                    onDragStart = { travel = 0f },
                    onHorizontalDrag = { change, dx -> change.consume(); travel += dx },
                    onDragEnd = {
                        if (abs(travel) > 47.dp.toPx()) currentStep(if (travel < 0f) 1 else -1)
                    },
                )
            },
    ) {
        Backdrop(selected, immersive)
        if (selected == SiriStyle.Edge) {
            EdgeLighting(sample)
        }
        if (immersive) {
            Box(stageModifier) {
                OriginalPosition(selected, sample)
            }
        } else {
            Column(
                Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Header(
                    onAdjust = { adjusting = true }, onExpand = onToggleImmersive,
                    tight = controlsSize == ControlSize.Tight,
                )
                val controls: @Composable () -> Unit = {
                    EffectControls(
                        selected, playing, amplitude != null, controlsSize, preview, step, select,
                        onChangeSource, onTogglePlayback, level = { frame.value.level },
                    )
                }
                if (horizontal) {
                    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.weight(1f)) {
                            Showcase(selected, stageModifier, sample)
                        }
                        Box(
                            Modifier.fillMaxWidth(.53f).padding(end = 8.dp)
                                .verticalScroll(rememberScrollState()),
                            contentAlignment = Alignment.Center,
                        ) { controls() }
                    }
                } else {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        Showcase(selected, stageModifier, sample)
                    }
                    controls()
                }
                Spacer(Modifier.height(controlsSize.bottomGap))
            }
        }
        if (adjusting) {
            Settings(
                speed = speed, gain = gain,
                phase = phase.takeIf { hasPhases },
                onPhase = {
                    phase = it
                    if (!playing) onTogglePlayback()
                    adjusting = false
                },
                onReset = { phase = DemoPhase.Auto },
                onDismiss = { adjusting = false },
                onReplay = {
                    replay++
                    if (!playing) onTogglePlayback()
                    adjusting = false
                },
            )
        }
    }
}

@Composable
private fun Showcase(style: SiriStyle, modifier: Modifier, frame: () -> SiriFrame) {
    Crossfade(style, modifier, tween(270), label = "Style") { item ->
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val bounds = when (item) {
                SiriStyle.Microphone -> Modifier.size(252.dp)
                SiriStyle.Monochrome, SiriStyle.Spectrum, SiriStyle.Ribbon ->
                    Modifier.widthIn(max = 660.dp).fillMaxWidth().height(224.dp)
                SiriStyle.Orb -> Modifier.size(350.dp)
                SiriStyle.Island -> Modifier.size(372.dp)
                SiriStyle.Pearl -> Modifier.size(492.dp, 322.dp)
                SiriStyle.Edge -> null
            }
            if (bounds != null) SiriVisualizer(item, bounds, frame = frame)
        }
    }
}

@Composable
private fun EffectControls(
    selected: SiriStyle,
    playing: Boolean,
    mic: Boolean,
    size: ControlSize,
    preview: DemoPhase?,
    step: (Int) -> Unit,
    select: (SiriStyle) -> Unit,
    onChangeSource: (Boolean) -> Unit,
    onTogglePlayback: () -> Unit,
    level: () -> Float,
) {
    val compact = size != ControlSize.Regular
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            Modifier.widthIn(max = 378.dp).fillMaxWidth().padding(horizontal = if (compact) 8.dp else 22.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundButton(Symbol.Before, "上一款", { step(-1) }, false)
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(selected.title, fontSize = if (compact) 21.sp else 24.sp, fontWeight = FontWeight.SemiBold,
                    color = Color.White, letterSpacing = .5.sp, maxLines = 1)
                Spacer(Modifier.height(5.dp))
                Text(if (preview == null) selected.version else "${selected.version} · ${preview.label}",
                    color = Color(0xFFA4A5B1), fontSize = 15.sp, maxLines = 1)
            }
            RoundButton(Symbol.After, "下一款", { step(1) }, false)
        }
        Spacer(Modifier.height(size.titleGap))
        StyleBar(selected, select)
        Spacer(Modifier.height(size.playbackGap))
        PlaybackBar(mic, playing, onChangeSource, onTogglePlayback, level, compact)
    }
}

@Preview(widthDp = 393, heightDp = 852, showSystemUi = true)
@Preview(widthDp = 320, heightDp = 568)
@Preview(widthDp = 852, heightDp = 393)
@Preview(widthDp = 640, heightDp = 360)
@Composable
private fun GalleryPreview() {
    Gallery(true, null, false, {}, {}, {})
}

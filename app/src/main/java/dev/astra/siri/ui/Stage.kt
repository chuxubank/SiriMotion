package dev.astra.siri.ui

import android.os.Build
import android.view.RoundedCorner
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import dev.astra.siri.animation.SiriFrame
import dev.astra.siri.animation.SiriStyle
import dev.astra.siri.animation.SiriVisualizer
import kotlin.math.min

@Composable
internal fun Backdrop(style: SiriStyle, immersive: Boolean) {
    Crossfade(style, Modifier.fillMaxSize(), tween(340), label = "Ambient light") { item ->
        Spacer(Modifier.fillMaxSize().drawWithCache {
            val hues = when (item) {
                SiriStyle.Microphone -> Color(0xFF675196) to Color(0xFF484959)
                SiriStyle.Monochrome -> Color(0xFF407577) to Color(0xFF344479)
                SiriStyle.Spectrum, SiriStyle.Ribbon -> Color(0xFF007C81) to Color(0xFF9C1747)
                SiriStyle.Orb -> Color(0xFF1671B2) to Color(0xFFA02D81)
                SiriStyle.Edge -> Color(0xFF17468C) to Color(0xFFA13945)
                SiriStyle.Island -> Color(0xFF395886) to Color(0xFF865B3A)
                SiriStyle.Pearl -> Color(0xFF616475) to Color(0xFF75695A)
            }
            val colorful = immersive && item != SiriStyle.Microphone && item != SiriStyle.Pearl
            val opacity = when {
                item == SiriStyle.Pearl -> .02f
                colorful -> .46f
                else -> .105f
            }
            val y = when {
                item == SiriStyle.Island && immersive -> .18f
                colorful -> .6f
                else -> .4f
            }
            val r = size.minDimension * if (colorful) 1.35f else .84f
            val a = Brush.radialGradient(listOf(hues.first, Color.Transparent),
                Offset(size.width * .28f, size.height * y), r)
            val b = Brush.radialGradient(listOf(hues.second, Color.Transparent),
                Offset(size.width * .79f, size.height * (y - .09f)), r * .9f)
            onDrawBehind {
                drawRect(a, alpha = opacity)
                drawRect(b, alpha = opacity)
            }
        })
    }
}

@Composable
internal fun EdgeLighting(frame: () -> SiriFrame) {
    val view = LocalView.current
    val radius = if (Build.VERSION.SDK_INT >= 31) {
        view.rootWindowInsets?.getRoundedCorner(RoundedCorner.POSITION_TOP_LEFT)?.radius ?: 0
    } else 0
    val corner = if (radius == 0) 40.dp else with(LocalDensity.current) { radius.toDp() }
    SiriVisualizer(SiriStyle.Edge, Modifier.fillMaxSize(), corner, frame)
}

@Composable
internal fun BoxScope.OriginalPosition(style: SiriStyle, frame: () -> SiriFrame) {
    val window = LocalWindowInfo.current.containerSize
    val shortSide = with(LocalDensity.current) { min(window.width, window.height).toDp() }.coerceAtMost(510.dp)
    when (style) {
        SiriStyle.Island -> {
            // The lens is 38% of the screen width, with the upper edge pinned
            // just below the top of the display in both capsule states.
            SiriVisualizer(
                style, Modifier.align(Alignment.TopCenter)
                    .size(shortSide * .60f, shortSide * .39f)
                    .graphicsLayer { translationY = -size.height * .071f },
                frame = frame,
            )
            return
        }
        SiriStyle.Orb -> {
            SiriVisualizer(
                style, Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = shortSide * .005f).size(shortSide * .43f),
                frame = frame,
            )
            return
        }
        SiriStyle.Edge -> return
        SiriStyle.Pearl -> {
            SiriVisualizer(
                style, Modifier.align(Alignment.Center).size(shortSide * .63f, shortSide * .37f),
                frame = frame,
            )
            return
        }
        else -> Unit
    }
    val start = remember(style) { Animatable(0f) }
    LaunchedEffect(start) {
        start.animateTo(1f, tween(350, easing = FastOutSlowInEasing))
    }
    val enter = Modifier.graphicsLayer {
        val zoom = .21f + .79f * start.value
        scaleX = zoom
        scaleY = zoom
        alpha = start.value
    }
    when (style) {
        SiriStyle.Microphone -> Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(shortSide * .31f)
                .background(Color(0xFF17181D)).drawWithCache {
                    val vignette = Brush.verticalGradient(
                        listOf(Color(0x4BFFFFFF), Color.Transparent, Color(0x9A000000)),
                    )
                    onDrawBehind {
                        drawRect(vignette, alpha = .36f)
                        for (y in 0 until size.height.toInt() step 4) {
                            drawLine(Color(0x09000000), Offset(0f, y.toFloat()), Offset(size.width, y.toFloat()))
                        }
                    }
                }, contentAlignment = Alignment.Center,
        ) { SiriVisualizer(style, Modifier.size(shortSide * .30f).then(enter), frame = frame) }
        else -> SiriVisualizer(
            style,
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = if (style == SiriStyle.Ribbon) shortSide * .046f else 0.dp)
                .fillMaxWidth().height(shortSide * .25f).then(enter),
            frame = frame,
        )
    }
}

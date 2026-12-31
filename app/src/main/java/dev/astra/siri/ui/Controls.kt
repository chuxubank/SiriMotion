package dev.astra.siri.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import dev.astra.siri.animation.SiriFrame
import dev.astra.siri.animation.SiriStyle
import dev.astra.siri.animation.SiriVisualizer

internal val SiriStyle.title: String get() = when (this) {
    SiriStyle.Microphone -> "经典麦克风"
    SiriStyle.Monochrome -> "白色声波"
    SiriStyle.Spectrum -> "彩色声波"
    SiriStyle.Ribbon -> "流动光带"
    SiriStyle.Orb -> "流彩光球"
    SiriStyle.Edge -> "屏幕边光"
    SiriStyle.Island -> "灵动岛"
    SiriStyle.Pearl -> "棱镜声波"
}

internal val SiriStyle.version: String get() = when (this) {
    SiriStyle.Microphone -> "iOS 5 – 6"
    SiriStyle.Monochrome -> "iOS 7 – 8"
    SiriStyle.Spectrum -> "iOS 9 – 10"
    SiriStyle.Ribbon -> "iOS 11 – 13"
    SiriStyle.Orb -> "iOS 14 – 17"
    SiriStyle.Edge -> "iOS 18 / 26"
    SiriStyle.Island -> "iOS 27"
    SiriStyle.Pearl -> "Siri AI · 发布演示"
}

private val glassEdge = Brush.verticalGradient(
    listOf(Color(0x40FFFFFF), Color(0x14FFFFFF), Color(0x21FFFFFF)),
)

@Composable
internal fun RoundButton(
    icon: Symbol,
    label: String,
    onClick: () -> Unit,
    glass: Boolean = true,
) {
    val background = if (glass) Modifier.background(Color(0x14FFFFFF), CircleShape)
        .border(.75.dp, glassEdge, CircleShape) else Modifier
    Box(
        modifier = Modifier.size(46.dp).then(background).clip(CircleShape)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) { Glyph(icon, Modifier.size(21.dp), if (glass) Color.White else Color(0xA8FFFFFF)) }
}

@Composable
internal fun Header(onAdjust: () -> Unit, onExpand: () -> Unit, tight: Boolean) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = if (tight) 0.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("Siri", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 34.sp,
            letterSpacing = (-1.25).sp)
        Spacer(Modifier.weight(1f))
        RoundButton(Symbol.Tune, "动画设置", onAdjust)
        Spacer(Modifier.width(10.dp))
        RoundButton(Symbol.Expand, "原位预览", onExpand)
    }
}

private val thumbnail = SiriFrame(.54f, .49f)
private val prismThumbnail = SiriFrame(2.8f, .68f, expansion = 1f)

@Composable
internal fun StyleBar(selected: SiriStyle, select: (SiriStyle) -> Unit) {
    Row(
        Modifier.widthIn(max = 492.dp).fillMaxWidth().selectableGroup().padding(horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        for (style in SiriStyle.entries) {
            val chosen = style == selected
            val shape = RoundedCornerShape(32)
            val outline by animateColorAsState(
                if (chosen) Color(0xDDF1F3FF) else Color.Transparent, label = "Selection",
            )
            val surface by animateColorAsState(
                if (chosen) Color(0x2FFFFFFF) else Color(0x0CFFFFFF), label = "Tile",
            )
            Box(
                Modifier.weight(1f).height(58.dp)
                    .selectable(chosen, role = Role.Tab, indication = null, interactionSource = null) { select(style) }
                    .semantics { contentDescription = "${style.title}，${style.version}" },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.padding(horizontal = 2.dp).aspectRatio(1f)
                        .background(surface, shape).border(1.45.dp, outline, shape).clip(shape),
                    contentAlignment = Alignment.Center,
                ) {
                    val wave = style in SiriStyle.Monochrome..SiriStyle.Ribbon
                    val effect = when {
                        wave -> Modifier.graphicsLayer { scaleY = 2.75f }.fillMaxWidth(.93f).aspectRatio(1f)
                        style == SiriStyle.Pearl -> Modifier.fillMaxWidth(.96f).aspectRatio(1.9f)
                        style == SiriStyle.Edge -> Modifier.fillMaxWidth(.60f).aspectRatio(.8f)
                        style == SiriStyle.Island -> Modifier.graphicsLayer { scaleX = 1.26f; scaleY = 1.26f }
                            .fillMaxWidth().aspectRatio(1f)
                        else -> Modifier.fillMaxWidth(.93f).aspectRatio(1f)
                    }
                    SiriVisualizer(style, effect, 6.dp) {
                        if (style == SiriStyle.Pearl) prismThumbnail else thumbnail
                    }
                }
            }
        }
    }
}

@Composable
internal fun PlaybackBar(
    mic: Boolean,
    playing: Boolean,
    onSource: (Boolean) -> Unit,
    onPlayback: () -> Unit,
    level: () -> Float,
    compact: Boolean,
) {
    val slide by animateFloatAsState(if (mic) 1f else 0f, label = "Source")
    Row(
        Modifier.widthIn(max = 382.dp).fillMaxWidth().padding(horizontal = if (compact) 12.dp else 24.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 9.dp else 14.dp),
    ) {
        Box(
            Modifier.weight(1f).height(60.dp).clip(CircleShape)
                .background(Color(0xFF18191F)).border(.8.dp, glassEdge, CircleShape).padding(5.dp),
        ) {
            Box(Modifier.fillMaxWidth(.5f).height(50.dp)
                .graphicsLayer { translationX = size.width * slide }
                .background(Color(0xFF373940), CircleShape).border(.6.dp, glassEdge, CircleShape))
            Row(Modifier.selectableGroup()) {
                repeat(2) { i ->
                    val live = i == 1
                    val active = live == mic
                    val color by animateColorAsState(
                        if (active) Color.White else Color(0xFFABACB4), label = "Source label",
                    )
                    Row(
                        Modifier.weight(1f).height(50.dp).clip(CircleShape)
                            .selectable(active, role = Role.RadioButton) { onSource(live) },
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Glyph(if (live) Symbol.Mic else Symbol.Wave, Modifier.size(19.dp), color,
                            if (active) level else null)
                        Spacer(Modifier.width(7.dp))
                        Text(if (live) "麦克风" else "演示", fontSize = if (compact) 14.sp else 15.sp,
                            fontWeight = FontWeight.Medium, color = color, maxLines = 1)
                    }
                }
            }
        }
        Box(
            Modifier.size(60.dp).clip(CircleShape).background(Color(0xFFF7F7FA))
                .clickable(role = Role.Button, onClick = onPlayback)
                .semantics { contentDescription = if (playing) "暂停" else "继续" },
            contentAlignment = Alignment.Center,
        ) {
            Glyph(if (playing) Symbol.Pause else Symbol.Play, Modifier.size(24.dp), Color(0xFF090A0D))
        }
    }
}

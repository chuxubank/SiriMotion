package dev.astra.siri.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

internal enum class DemoPhase(val label: String) {
    Auto("自动"), Listening("聆听"), Thinking("思考"), Responding("回答")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun Settings(
    speed: SliderState,
    gain: SliderState,
    phase: DemoPhase?,
    onPhase: (DemoPhase) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
    onReplay: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss, containerColor = Color(0xFF191A20), contentColor = Color.White,
        sheetState = rememberBottomSheetState(
            initialValue = SheetValue.Hidden,
            enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
        ),
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding()
                .padding(horizontal = 26.dp).padding(bottom = 28.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("动画设置", fontSize = 23.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f))
                RoundButton(Symbol.Close, "关闭", onDismiss)
            }
            Spacer(Modifier.height(22.dp))
            if (phase != null) {
                Text("演示阶段", fontSize = 16.sp)
                Spacer(Modifier.height(10.dp))
                Row(
                    Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFF101117))
                        .padding(4.dp).selectableGroup(),
                ) {
                    for (item in DemoPhase.entries) {
                        val checked = phase == item
                        Row(
                            Modifier.weight(1f).height(46.dp).clip(CircleShape)
                                .background(if (checked) Color(0xFF3B3D46) else Color.Transparent)
                                .selectable(checked, role = Role.RadioButton) { onPhase(item) },
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(item.label, color = if (checked) Color.White else Color(0xFFBCBFCC),
                                fontSize = 15.sp, maxLines = 1)
                        }
                    }
                }
                Spacer(Modifier.height(22.dp))
            }
            Setting("动画速度", speed, "${(speed.value * 100).roundToInt() / 100f}×")
            Setting("响应强度", gain, "${(gain.value * 100).roundToInt()}%")
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth().clip(CircleShape).background(Color(0xFF303138))
                    .clickable(role = Role.Button, onClick = onReplay).height(52.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Glyph(Symbol.Restart, Modifier.size(19.dp))
                Spacer(Modifier.width(7.dp))
                Text("重新播放", fontSize = 16.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                Text("恢复默认设置", color = Color(0xFFB7BACA),
                    modifier = Modifier.clickable(role = Role.Button) {
                        speed.value = 1f
                        gain.value = 1f
                        onReset()
                    }.padding(15.dp))
            }
        }
    }
}

@Composable
private fun Setting(
    name: String,
    state: SliderState,
    display: String,
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(name, fontSize = 16.sp)
        Text(display, color = Color(0xFFB7BACA))
    }
    Slider(
        state, onValueChange = { state.value = it },
        modifier = Modifier.semantics { contentDescription = name },
        colors = SliderDefaults.colors(
            thumbColor = Color.White, activeTrackColor = Color(0xFFE0E6FF),
            inactiveTrackColor = Color(0xFF42434B),
        ),
    )
    Spacer(Modifier.height(12.dp))
}

package dev.astra.siri

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.retain.retain
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import dev.astra.siri.audio.AudioMeter
import dev.astra.siri.ui.Gallery
import kotlinx.coroutines.CancellationException

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        setContent {
            // Carry a live session through rotation, never through process death.
            var useMic by retain { mutableStateOf(false) }
            var playing by rememberSaveable { mutableStateOf(true) }
            var immersive by rememberSaveable { mutableStateOf(false) }
            val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
                useMic = allowed
                playing = true
                if (!allowed) message("未开启麦克风，已切回演示")
            }
            val meter = remember { AudioMeter() }
            if (useMic && playing) {
                LaunchedEffect(meter) {
                    try {
                        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                            meter.listen(applicationContext)
                        }
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: RuntimeException) {
                        useMic = false
                        message("麦克风不可用，已切回演示")
                    }
                }
            }
            if (immersive) {
                DisposableEffect(window) {
                    val bars = WindowCompat.getInsetsController(window, window.decorView)
                    bars.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                    bars.hide(WindowInsetsCompat.Type.systemBars())
                    onDispose { bars.show(WindowInsetsCompat.Type.systemBars()) }
                }
            }
            MaterialTheme(colorScheme = darkColorScheme()) {
                Gallery(
                    playing = playing,
                    amplitude = if (useMic) ({ meter.level }) else null,
                    immersive = immersive,
                    onTogglePlayback = { playing = !playing },
                    onChangeSource = { mic ->
                        if (mic && checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
                            permission.launch(Manifest.permission.RECORD_AUDIO)
                        } else {
                            useMic = mic
                            playing = true
                        }
                    },
                    onToggleImmersive = { immersive = !immersive },
                )
            }
        }
    }

    private fun message(text: String) = Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
}

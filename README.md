# SiriMotion

**English** · [简体中文](README.zh-CN.md)

SiriMotion renders eight Siri-inspired voice animations on Android using Jetpack Compose, Canvas, and AGSL. Pause the demo to compare styles at the same point in time, or use your microphone to see how each animation responds to your voice.

[Download the demo APK](https://github.com/chuxubank/SiriMotion/releases/download/v1.0/SiriMotion-1.0-demo.apk) · [60 fps video](docs/preview.mp4) · [Full-size comparison](docs/effects.png) · [Test results (in Chinese)](docs/validation.md)

<p>
  <img src="docs/app.png" width="281" alt="SiriMotion controls with the default Orb animation">
  <img src="docs/preview.webp" width="343" alt="All eight animations playing in sync, from the classic microphone to the prismatic waveform">
</p>

SiriMotion is an independent project with no affiliation with Apple. The demo APK uses a debug signing key and runs on Android 8.0 (API 26) or later.

## Try the demo

The app opens in **Demo** (演示) mode. A silent loop simulates a question, a processing phase, and a reply. The app interface is in Chinese.

- **Switch styles** by swiping left or right, tapping a thumbnail, or using the arrows.
- **Go full screen** by tapping the animation or the expand button in the upper right. Each style appears at its intended relative size and position. Swipe to change styles, then tap the screen or press Back to restore the controls.
- **Adjust playback** in Animation settings (动画设置). Change the speed from 0.25× to 2×, set the response strength from 0% to 200%, or restart the animation.
- **Use your voice** by switching to Microphone (麦克风). The app asks for recording permission only when you select this mode. If you decline, the demo remains available.

While the animation is playing in the foreground, microphone mode calculates the RMS level of each 20 ms block of mono PCM audio. Pausing playback, switching to Demo, or leaving the app releases the microphone. The app never saves audio to disk and has no network permission.

Microphone input drives the listening animation only. The demo enters the processing phase automatically. In your own app, you can set the processing state explicitly. SiriMotion provides visual effects only and includes no speech recognition, speech synthesis, or connection to Siri.

## Animation styles

The table groups the designs by major changes to Siri on iPhone. The original appearance varies by device, OS version, language, and Apple Intelligence availability. The last row covers a separate design shown in the Siri AI announcement.

| Reference | `SiriStyle` | Motion |
| --- | --- | --- |
| [iOS 5–6](https://www.macworld.com/article/221919/ios-7-review-radical-redesign-is-more-than-skin-deep.html/0) | `Microphone` | Purple lights on a metal microphone rise and fall with volume. The outer ring spins during processing. |
| [iOS 7–8](https://www.macworld.com/article/221892/get-to-know-ios-7-siri.html) | `Monochrome` | Six white curves cross at shared points, then curl into a ring around the microphone. |
| [iOS 9–10](https://pxlnv.com/blog/ios-9-review/) | `Spectrum` | Three sets of symmetrical, colored standing waves overlap. |
| [iOS 11–13](https://arstechnica.com/gadgets/2017/09/ios-11-thoroughly-reviewed/) | `Ribbon` | The main and side peaks drift independently before folding into a rotating swirl of color. |
| [iOS 14–17](https://developer.apple.com/videos/play/wwdc2020/101/?time=792) | `Orb` | An orb sits near the bottom of the screen. Curved layers of color, a bright focal point, and surface reflections move independently. |
| [iOS 18 / 26](https://www.apple.com/newsroom/2024/06/introducing-apple-intelligence-for-iphone-ipad-and-mac/) | `Edge` | A gradient spreads in both directions from the side button along the screen border. Its brightness and width follow the volume. |
| [iOS 27](https://developer.apple.com/videos/play/wwdc2026/101/?time=2108) | `Island` | A short pill at the top of the screen opens into a glass sphere. During processing, it stretches into a longer pill with six rotating dots. |
| [Siri AI announcement](https://www.apple.com/newsroom/2026/09/siri-ai-a-profoundly-more-capable-and-personal-assistant-is-here/) | `Pearl` | The shell expands and fades as a central beam splits into a two-layer waveform with prismatic edges. |

The app draws every frame in real time and generates the demo volume curve in code. It uses no screenshots, video clips, image sequences, or proprietary Apple assets.

The animations are based on publicly available footage. We have yet to compare them frame by frame against an iPhone with matching display conditions and audio input, so exact timing and pixel accuracy are unverified. Screen corners, color gamut, and graphics drivers can also affect the result on Android.

## Build

Open the project in Android Studio, or run the following command with a JDK and the Android SDK configured. The tested setup used Temurin 25.0.5.1, Android SDK Platform 37.2, and Build Tools 37.0.0.

```sh
./gradlew :app:assembleDemo
```

The installable APK is written to `app/build/outputs/apk/demo/app-demo.apk`. The demo build uses release optimizations and your local debug signing key. Use `:app:assembleDebug` for development or `:app:assembleRelease` for a release APK, which is unsigned by default.

## Use in a Compose app

Start with [SiriAnimation.kt](app/src/main/java/dev/astra/siri/animation/SiriAnimation.kt). Copy the [animation package](app/src/main/java/dev/astra/siri/animation) into your Android project and include Compose Foundation and Lifecycle Runtime Compose. The optional preview file also requires `ui-tooling-preview`.

The `Modifier` sets the drawing bounds. Give `Edge` the full window. For horizontal waveforms, start with a height of about one quarter of the screen width.

```kotlin
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import dev.astra.siri.animation.SiriAnimation
import dev.astra.siri.animation.SiriStyle

@Composable
fun OrbDemo() {
    SiriAnimation(style = SiriStyle.Orb, modifier = Modifier.size(240.dp))
}

@Composable
fun VoiceOverlay(level: () -> Float, processing: Boolean, playing: Boolean) {
    SiriAnimation(
        style = SiriStyle.Edge,
        modifier = Modifier.fillMaxSize(),
        amplitude = level,
        thinking = processing,
        playing = playing,
        cornerRadius = 40.dp,
    )
}
```

### Drive the animation with audio

The component calls `amplitude` on the main thread once per frame. Keep the callback lightweight and return a level between `0f` and `1f`. Pass `null` to play the built-in demo. A callback that returns `0f` represents silence in a live input stream.

See [AudioMeter.kt](app/src/main/java/dev/astra/siri/audio/AudioMeter.kt) for an example of converting audio samples into levels. The component itself never requests permission or opens the microphone.

### Synchronize multiple animations

Call `rememberSiriFrame(...)` once and pass the same `{ clock.value }` lambda to each `SiriVisualizer`. To render a specific frame, supply a [SiriFrame](app/src/main/java/dev/astra/siri/animation/VoiceMotion.kt) directly. The `seconds` field sets the animation time. The other four fields take values from 0 to 1.

| Field | Controls |
| --- | --- |
| `level` | Audio level |
| `thinking` | Progress into the processing state |
| `expansion` | How far the prismatic waveform has opened |
| `reveal` | Progress through the entrance animation |

### Rendering compatibility

On Android 13 and later, `Orb`, `Edge`, `Island`, and `Pearl` use AGSL. On Android 8.0 through 12L, or if a runtime shader fails to compile, they fall back to Canvas. Glow, refraction, and edge softness can differ between the two renderers. The other four styles use Canvas on all supported Android versions.

# SiriMotion

[English](README.md) · **简体中文**

用 Jetpack Compose、Canvas 和 AGSL 在 Android 上实时绘制八款 Siri 语音动效。可以暂停在同一帧切换样式，也可以用麦克风驱动。

[下载演示 APK](https://github.com/chuxubank/SiriMotion/releases/download/v1.2/SiriMotion-1.2-demo.apk) · [v1.0 与 v1.2 对比视频（60 帧/秒）](https://github.com/chuxubank/SiriMotion/releases/download/v1.2/SiriMotion-v1.0-v1.2.mp4) · [八款同屏视频（60 帧/秒）](https://github.com/chuxubank/SiriMotion/releases/download/v1.2/SiriMotion-1.2-gallery.mp4)

<p align="center">
  <a href="https://github.com/chuxubank/SiriMotion/releases/download/v1.2/SiriMotion-v1.0-v1.2.mp4"><picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/orb-comparison.png"><img src="docs/comparison.webp" width="368" alt="并排对比 v1.0 与 v1.2 的光球聆听、思考和回答阶段，以及边光、灵动岛和棱镜"></picture></a>
  <a href="https://github.com/chuxubank/SiriMotion/releases/download/v1.2/SiriMotion-1.2-gallery.mp4"><picture><source media="(prefers-reduced-motion: reduce)" srcset="docs/effects.png"><img src="docs/preview.webp" width="368" alt="从经典麦克风到棱镜，v1.2 的八款动画同步播放"></picture></a>
</p>

对比视频的 **0:03** 可以看到六个白色圆片在 v1.2 的暗色球壳内翻转。**0:08** 开始对比边光、灵动岛和棱镜。

[光球三阶段对比图（PNG）](docs/orb-comparison.png) · [八款同屏大图（PNG）](docs/effects.png) · [验证记录](docs/validation.md)

这是独立的动效研究项目，与 Apple 无关联。演示 APK 使用调试签名，支持 Android 8.0 及以上版本。

## 体验

- [应用主界面](docs/app.png)默认播放无声演示，依次模拟提问、处理和回答。左右滑动、点缩略图或箭头都能换款。演示播放中切换到 Orb、Edge、Island 或 Pearl，会从该款的入场动画开始。先暂停再切换，可对比同一时刻的效果。
- 想单独看某一段，选「流彩光球」或「流动光带」，点右上角的「动画设置」，在「演示阶段」里选「聆听」「思考」或「回答」。动画会恢复播放并保持该阶段。选「自动」、切换款式或输入源、恢复默认设置都能退出单段演示。
- 点动画区或右上角展开按钮可隐藏控件，按对应设计的相对尺寸和位置显示。全屏下仍能左右滑动，点一下或按返回键回到控制页。
- 在“动画设置”里可调节 0.25× 到 2× 的速度和 0% 到 200% 的响应强度，也可以从头播放。
- 选择“麦克风”后才会请求录音权限。应用在前台播放时用 20 ms 单声道 PCM 片段计算 RMS 音量，暂停、切回演示或退到后台时释放录音器。音频不写入文件，应用没有网络权限。拒绝授权时仍可使用演示。
- 麦克风模式只驱动聆听动画，静音时不会自动进入思考或回答。项目不提供语音识别、语音合成或 Siri 服务。

## 设计对应

按 iPhone 的主要设计变化分组。具体设备、系统版本、语言和 Apple Intelligence 可用性会影响原机显示的样式。最后一项单列发布演示中的视觉设计。

| 参考 | 组件枚举 | 动效 |
| --- | --- | --- |
| [iOS 5–6](https://www.macworld.com/article/221919/ios-7-review-radical-redesign-is-more-than-skin-deep.html/0) | `Microphone` | 金属麦克风，紫色灯阵随音量升降，处理时外圈旋转 |
| [iOS 7–8](https://www.macworld.com/article/221892/get-to-know-ios-7-siri.html) | `Monochrome` | 六条白色曲线共用交点，结束时卷成麦克风外圈 |
| [iOS 9–10](https://pxlnv.com/blog/ios-9-review/) | `Spectrum` | 三组对称彩色驻波相互叠加 |
| [iOS 11–13](https://arstechnica.com/gadgets/2017/09/ios-11-thoroughly-reviewed/) | `Ribbon` | 聆听时是彩色波形，思考时收成旋转的小光球，回答时保留小球 |
| [iOS 14–17](https://developer.apple.com/videos/play/wwdc2020/101/?time=808) | `Orb` | 底部光球随音量收放，思考时暗色球壳内有六个白色圆片翻转，回答时小球的亮芯随音节明暗变化 |
| [iOS 18 / 26](https://www.apple.com/newsroom/2024/06/introducing-apple-intelligence-for-iphone-ipad-and-mac/) | `Edge` | 侧键亮光沿圆角向两侧扩散，外缘细亮带和内侧光晕随音量起伏 |
| [iOS 27](https://developer.apple.com/videos/play/wwdc2026/101/?time=2108) | `Island` | 顶部固定，玻璃胶囊向下展开露出彩色波形，处理时收成长胶囊，左侧六个光点旋转 |
| [Siri AI 发布演示](https://www.apple.com/newsroom/2026/09/siri-ai-a-profoundly-more-capable-and-personal-assistant-is-here/) | `Pearl` | 球壳放大淡出，中心白光展开为两层交叠光带，蓝金色高光沿折面移动 |

所有效果都由程序绘制，应用不依赖截图、视频、序列帧或苹果私有资源。本次对照公开演示的关键帧调整形状和节奏，演示的音量曲线由程序合成。尚未在相同屏幕和音频输入下逐帧比对原机，不能保证像素级或时间上的 1:1。不同 Android 设备的圆角、色域和图形驱动也会造成差异。

### 两种光球设计，三个阶段

[Apple 的 iOS 13 与 iOS 14 对照演示](https://developer.apple.com/videos/play/wwdc2020/10068/?time=193)展示了两种设计。早期的彩色波形会收成小光球，后来底部光球在聆听时就已出现。项目分别用 `Ribbon` 和 `Orb` 表示。[WWDC21 演示](https://developer.apple.com/videos/play/wwdc2021/10283/?time=176)里能看到底部光球从聆听到思考、再到回答的变化。

![上排是流彩光球，下排是流动光带，从左到右依次为聆听、思考、回答](docs/orb-phases.png)

默认 1× 速度下，Orb 内部色片的运动周期从 v1.1 的 3.6 秒延长到 7.2 秒。入场速度、麦克风响应和 8.4 秒的演示循环时长保持不变。

## 构建

在 Android Studio 中打开本目录，或在配置好 JDK 和 Android SDK 的终端执行以下命令。本次验证使用 Temurin 25.0.5.1、Android SDK Platform 37.2 和 Build Tools 37.0.0，最低支持 Android 8.0（API 26）。

```sh
./gradlew :app:assembleDemo
```

可安装的本地演示包位于 `app/build/outputs/apk/demo/app-demo.apk`。它继承 Release 优化并使用本机调试签名，仅供本地试用。正式构建使用 `:app:assembleRelease`，默认输出未签名 APK。日常调试使用 `:app:assembleDebug`。

## 接入 Compose

入口在 [SiriAnimation.kt](app/src/main/java/dev/astra/siri/animation/SiriAnimation.kt)。复制 [animation](app/src/main/java/dev/astra/siri/animation) 包到已有 Compose Android 项目时，保留 Compose Foundation 和 Lifecycle Runtime Compose 依赖。预览文件可选，用到 `ui-tooling-preview`。组件按传入的 `Modifier` 确定绘制范围，建议为边光提供整个窗口，为横向声波留出约四分之一屏宽的高度。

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
fun AssistantOrb(level: () -> Float, thinking: Boolean, responding: Boolean) {
    SiriAnimation(
        style = SiriStyle.Orb,
        modifier = Modifier.size(240.dp),
        amplitude = level,
        thinking = thinking,
        responding = responding,
    )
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

`amplitude` 是在主线程按帧读取的轻量函数，返回 0 到 1 的音量。传入 `null` 使用演示，返回 `0f` 表示实时静音。可参考 [AudioMeter.kt](app/src/main/java/dev/astra/siri/audio/AudioMeter.kt) 将音频采样换算为音量。组件本身不会申请权限或开启麦克风。

等待结果时传入 `thinking = true`，播放回答时传入 `responding = true`。使用 `Orb` 或 `Ribbon` 时，可在回答期间让 `amplitude` 返回播放音量，让亮芯跟随语音变化。`SiriAnimation` 和 `rememberSiriFrame` 都支持这两个可选参数。只要明确指定其中一个，就会关闭自动阶段切换。两者同时为真时，思考优先。

多种动效同步时，只调用一次 `rememberSiriFrame(...)`，给多个 `SiriVisualizer` 传入同一个 `{ clock.value }`。需要精确指定某一帧时，可以直接提供 [SiriFrame](app/src/main/java/dev/astra/siri/animation/VoiceMotion.kt)。`seconds` 表示动画时间，`level`、`thinking`、`expansion`、`reveal` 和 `responding` 分别控制音量、思考进度、棱镜展开、入场进度和回答进度，范围均为 0 到 1。

Android 13 及以上使用 AGSL 绘制光球、边光、灵动岛和棱镜。Android 8–12L 及运行时着色器编译失败时使用 Canvas 近似绘制，发光、折射和边缘柔化会有差异。其余四种效果各版本都用 Canvas 绘制。Island 下半部透出背景，用高光模拟折射，不会采样或扭曲下方的实际界面。

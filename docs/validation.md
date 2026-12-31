# SiriMotion 1.1 构建与验证记录

这一版主要调整了 Orb、Edge、Island 和 Pearl。可以在[新旧版对比视频](https://github.com/chuxubank/SiriMotion/releases/download/v1.1/SiriMotion-1.1-comparison.mp4)里逐帧查看变化。左列是 v1.0，右列是 v1.1，两列使用同一段模拟语音和相同的时间步长。

## 画面对照

| 动效 | 公开参考 | 本次调整 |
| --- | --- | --- |
| Orb | [WWDC 2020](https://developer.apple.com/videos/play/wwdc2020/101/?time=808) | 在 12 组姿态之间插值，让三片曲面依次侧转、交叠。焦点偏移和球壳反光独立于音量变化 |
| Edge | [WWDC 2024](https://developer.apple.com/videos/play/wwdc2024/101/?time=4612) | 侧键处先亮起，光沿屏幕周长双向推进。外缘保留饱和的细亮带，内侧光晕随音量伸缩 |
| Island | [WWDC 2026](https://developer.apple.com/videos/play/wwdc2026/101/?time=2108) · [iOS](https://www.apple.com/os/ios/) | 展开时固定胶囊上沿，聆听时宽高比约为 1.37，处理时收起波形，左端出现六个旋转光点 |
| Pearl | [Siri AI 发布演示](https://www.apple.com/newsroom/2026/09/siri-ai-a-profoundly-more-capable-and-personal-assistant-is-here/) | 演示播放到 1.70–1.90 秒时，球壳迅速放大并淡出，白光展开成两层带有蓝金边缘的波形 |

参考画面用于校准轮廓、颜色和节奏。Island 通过透明度和高光模拟玻璃质感，未对下方界面做实时折射。尚未用相同的显示条件和音频输入在 iPhone 与 Android 上逐帧测量误差。

## 编译环境

本次在 macOS 上使用项目自带的 Gradle 9.9.4 Wrapper。通过 `JAVA_HOME` 指定的 Temurin 25.0.5.1 与 Android 工程模型和预览报告的实际 Gradle JVM 一致。Java 编译目标为 17。

- 工程为 `SiriMotion`，模块为 `:app`，包名为 `dev.astra.siri`。Android Gradle Plugin 9.5.3，Kotlin 2.5.0，Compose BOM 2026.12.00。
- 最低 API 26，目标 API 37，编译平台 37.2，Build Tools 37.0.0。首次构建由 Gradle 在本机 Android SDK 中补装了 Platform 37.2。
- `android-project` Core 0.1.7 使用 schema 1，执行元数据同步时返回 `ready`，识别了 debug、demo、release 三个变体。单独执行 `:app:assembleDemo` 成功。
- 以下任务在依赖就绪后以离线模式执行成功，Lint 报告为零问题。demo 使用 R8 和资源压缩，APK 通过签名校验。release 保持未签名。

```sh
./gradlew --offline :app:assembleDebug :app:assembleDebugAndroidTest \
    :app:testDebugUnitTest :app:lintDebug :app:assembleDemo :app:assembleRelease
```

## 功能验证

| 项目 | 结果 |
| --- | --- |
| JVM 单元测试 | 17 项通过。覆盖 PCM 处理、音量平滑、30/60/90/120 Hz 采样、时间恢复、越界输入与波形。新增[光球姿态连续性、胶囊定位和棱镜展开测试](../app/src/test/java/dev/astra/siri/animation/OpticalMotionTest.kt) |
| Android 12，API 31 | ARM64 模拟器，Canvas 路径。8 项设备测试通过 |
| Android 15，API 35 | ARM64 模拟器，AGSL 路径。8 项设备测试通过，未记录到着色器编译失败或回退 |
| Android 15 实机 | 通过 USB 覆盖安装 demo 并启动，包版本为 1.1。实机安装文件的 SHA-256 与发布包相同。横屏下逐一切换四款并检查画面，未记录到着色器回退或崩溃 |
| 通用交互 | [VisualizerTest](../app/src/androidTest/java/dev/astra/siri/VisualizerTest.kt) 检查八款动效对音量和时间的响应、处理时的可见性，以及暂停后选款、首尾切换和暂停帧恢复 |
| 四款动效 | [OpticalTest](../app/src/androidTest/java/dev/astra/siri/OpticalTest.kt) 从实际绘制结果中采样，检查光球从中心放大、边光起点和中央透明度、胶囊上沿和六点数量、棱镜外壳消失及光带横向展开 |

v1.0 的手动测试还覆盖了旋转、全屏进退、手势、调速、灵敏度，以及录音授权、暂停和退后台释放。详见[上一版记录](https://github.com/chuxubank/SiriMotion/blob/v1.0/docs/validation.md)。本次未使用真人语音做灵敏度校准。

## 静态预览

使用 `compose-preview render`，目标为项目根目录下的 `:app`，variant 为 `debug`，component 为 `main`，component name 为 `debug`。Renderer 0.0.1-alpha17，Layoutlib 17.0.4，Detector 32.5.1。渲染与 Gradle 使用相同的 Temurin 25.0.5.1。

| 源文件 | 确认的预览 | 结果 |
| --- | --- | --- |
| [EffectPreviews.kt](../app/src/main/java/dev/astra/siri/animation/EffectPreviews.kt) | 660 × 880 dp 的聆听、处理、Canvas 兼容视图，以及 960 × 680 dp 的四款动效时间轴，每款六个时间点 | 4 / 4 |
| [Gallery.kt](../app/src/main/java/dev/astra/siri/ui/Gallery.kt) | 393 × 852、320 × 568、852 × 393、640 × 360 dp | 4 / 4 |

两个目标都返回 `ready`、`stale=false`、`previewCheck=ok`。8 张图片均已目视检查，失败数为 0。Layoutlib 在查询交互回调时记录了 `NoSuchFieldException: mCallbacks` 警告，静态 PNG 生成成功。运动和手势另在模拟器验证。

Gradle 的测试和 Lint 报告生成在 `app/build/reports/`。构建日志和预览工具的临时输出未收入仓库。

## 同屏视频

[ComparisonTest.kt](../app/src/androidTest/java/dev/astra/siri/ComparisonTest.kt) 用同一条时间轴驱动八个 Compose 组件。通过 instrumentation 参数 `frames=504`，以 1/60 秒步长逐帧推进并从 Android 15 获取 PNG。普通设备测试没有这个参数，不会导出文件。

[八款同屏视频](preview.mp4) 为 1080 × 1920，[四款新旧对比视频](https://github.com/chuxubank/SiriMotion/releases/download/v1.1/SiriMotion-1.1-comparison.mp4) 为 1080 × 1664。两段视频均采用 H.264、60 帧/秒、BT.709，全长 8.4 秒，无音轨。[同屏静帧](effects.png) 取自同一批 PNG。视频采样率由导出步长决定，实际运行帧率受设备影响。

## 流畅度抽查

在两台 1080 × 2340、420 dpi 的模拟器上运行 v1.1 demo 包。每次选款后等待 0.7 秒，重置 `dumpsys gfxinfo`，随后采样 8.4 秒。表格记录总帧数和第 95 百分位帧耗时。

| 动效 | Android 12 帧数 | Android 12 P95 | Android 15 帧数 | Android 15 P95 |
| --- | ---: | ---: | ---: | ---: |
| Orb | 505 | 17 ms | 507 | 17 ms |
| Edge | 506 | 19 ms | 507 | 22 ms |
| Island | 505 | 18 ms | 507 | 23 ms |
| Pearl | 507 | 20 ms | 507 | 21 ms |

共采样 4,051 帧，八次抽查的 `Number Frame deadline missed` 均为 0。系统另列的旧版统计中，Android 12 上的 Island 有 1 次 `Number Frame deadline missed (legacy)`，各组 `Janky frames (legacy)` 比例为 0–45.96%。这组数据只反映本次模拟器运行情况，无法据此保证真机帧率。

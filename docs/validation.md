# SiriMotion 1.2 构建与验证记录

[v1.0 与 v1.2 对比视频](https://github.com/chuxubank/SiriMotion/releases/download/v1.2/SiriMotion-v1.0-v1.2.mp4)左列为 v1.0，右列为 v1.2。第 3 秒可以看到新版光球进入思考阶段，第 8 秒开始对比边光、灵动岛和棱镜。也可查看[光球三阶段对比图](orb-comparison.png)。

如需单独查看 v1.2 对两种光球的改动，请看 [v1.1 与 v1.2 的 Orb 和 Ribbon 对比视频](https://github.com/chuxubank/SiriMotion/releases/download/v1.2/SiriMotion-1.2-Orb.mp4)。边光、灵动岛和棱镜的校准记录见 [v1.1](https://github.com/chuxubank/SiriMotion/blob/v1.1/docs/validation.md)。

## 光球对照

[Apple 的 WWDC20 演示](https://developer.apple.com/videos/play/wwdc2020/10068/?time=193)将 iOS 13 与 iOS 14 的界面并排展示。[WWDC21 演示](https://developer.apple.com/videos/play/wwdc2021/10283/?time=176)能看到用户提问、等待和听到答复时球体的变化。下图来自本项目的 Compose 渲染结果。

![两种光球在聆听、思考和回答时的形态](orb-phases.png)

| 阶段 | 流动光带 Ribbon | 流彩光球 Orb |
| --- | --- | --- |
| 聆听 | 彩色波峰分别随音量起伏 | 球壳随音量收放，内部色片从每 3.6 秒一周放慢到每 7.2 秒一周 |
| 思考 | 波形收束成带有三片彩色曲面的小球 | 球壳缩小并变暗，六个白色圆片在环上旋转、翻面 |
| 回答 | 保持小球，中心随音节发亮 | 圆片向内聚合，亮芯重新出现。语音主要改变亮芯和色片，外径变化较小 |

默认演示周期为 8.4 秒。3.34 秒开始收束，4.09 秒开始向回答过渡，7.96 秒开始回到聆听。三个过渡各用 0.34 秒，再由同一时间常数平滑。可在「动画设置」的「演示阶段」中固定某个阶段观察。麦克风模式只跟随音量，没有语音识别或问答逻辑。

本项目用公开演示的关键帧比对轮廓和节奏。演示时长和运动周期是复现时选定的参数，尚未在相同显示条件和音频输入下对 iPhone 与 Android 做逐帧误差测量。

## 编译与测试

在 macOS 上使用项目自带的 Gradle 9.9.4 Wrapper、Temurin 25.0.5.1、Android SDK Platform 37.2 和 Build Tools 37.0.0。最低 API 26，目标 API 37。依赖就绪后执行以下命令，构建成功，Lint 报告为零问题。demo 使用 R8、资源压缩和本地调试签名，release 输出未签名 APK。

```sh
./gradlew --offline :app:assembleDebug :app:assembleDebugAndroidTest \
    :app:testDebugUnitTest :app:lintDebug :app:assembleDemo :app:assembleRelease
```

| 验证项目 | 结果 |
| --- | --- |
| JVM 单元测试 | 22 项通过。含 [30、60、90、120 Hz 下的阶段切换、实时静音与恢复](../app/src/test/java/dev/astra/siri/animation/VoiceMotionTest.kt)以及[光球速度、圆片投影、回答尺寸与减弱动态效果](../app/src/test/java/dev/astra/siri/animation/OpticalMotionTest.kt) |
| Android 12，API 31 | ARM64 模拟器，Canvas 路径，11 项设备测试通过 |
| Android 15，API 35 | ARM64 模拟器，AGSL 路径，11 项设备测试通过。未发现着色器回退日志 |
| Android 15 实机 | 通过 USB 将 demo 从 v1.1 覆盖安装至 v1.2，启动成功。安装文件的 SHA-256 与发布包一致，应用日志未发现着色器回退或崩溃 |
| 画面采样 | [OpticalTest](../app/src/androidTest/java/dev/astra/siri/OpticalTest.kt) 在环带上采样 720 个角度，核对六个白色圆片。另检查回答时球壳缩小、亮芯随语音变化，以及旧款光带在回答时保持收束 |
| 交互 | [VisualizerTest](../app/src/androidTest/java/dev/astra/siri/VisualizerTest.kt) 检查手动选择阶段、暂停后恢复、切换样式回到自动，以及八款动效的音量响应。另在 Android 12 上检查了 320 × 568 dp 竖屏和 568 × 320 dp 横屏的设置面板 |

### Compose 预览

使用 `compose-preview render`，模块为 `:app`，variant 为 `debug`，component 为 `main`，component name 为 `debug`。渲染器与 Gradle 使用相同的 JDK。两个目标都返回 `ready`、`stale=false`、`previewCheck=ok`。

- [EffectPreviews.kt](../app/src/main/java/dev/astra/siri/animation/EffectPreviews.kt) 的 5 张预览包括聆听、思考、Canvas 兼容视图、光球的三个阶段对照和四款动效时间轴。
- [Gallery.kt](../app/src/main/java/dev/astra/siri/ui/Gallery.kt) 的 4 张预览覆盖 393 × 852、320 × 568、852 × 393、640 × 360 dp。

已检查全部 9 张预览。Layoutlib 查询交互回调时记录了 `NoSuchFieldException: mCallbacks` 警告，静态 PNG 均生成成功。实际交互另在模拟器上验证。

## 视频与采样

[ComparisonTest.kt](../app/src/androidTest/java/dev/astra/siri/ComparisonTest.kt) 用同一时钟驱动八个 Compose 组件。在 Android 15 上额外传入 instrumentation 参数 `frames=504`，以 1/60 秒步长逐帧导出 PNG。普通设备测试不会写出这些文件。

[八款同屏视频](preview.mp4)将 v1.2 的 1080 × 1920 画面重新排版，换上英文标签，保留了完整的 504 帧和 8.4 秒演示周期。[同屏静帧](effects.png)和[两种光球的阶段对照图](orb-phases.png)也取自这次导出。

v1.0 与 v1.2 的对比视频使用两个版本的 Kotlin 动画代码和着色器，通过 Skia 渲染，共 804 帧，时长 13.4 秒。两列使用相同的模拟音量曲线。为了看清圆片翻转，光球片段给两侧的模拟输入都增加了 1.4 秒静音，动画仍按原速播放。应用内的演示时长未变。

两段英文视频均为 1080 × 1350、H.264、60 帧/秒，无音轨。README 中的 WebP 预览为 25 帧/秒，时长与对应视频一致。八款同屏预览从入场完成后开始循环。视频帧率由导出步长决定，设备实测数据见下表。

### 流畅度抽查

在两台 1080 × 2340、420 dpi 的模拟器上安装 v1.2 demo。待选款和入场结束，重置 `dumpsys gfxinfo`，每组采样 8.4 秒。表中 P95 为第 95 百分位帧耗时。

| 动效 | Android 12 帧数 | Android 12 P95 | Android 15 帧数 | Android 15 P95 |
| --- | ---: | ---: | ---: | ---: |
| Orb | 506 | 10 ms | 505 | 17 ms |
| Ribbon | 507 | 19 ms | 507 | 20 ms |

共采样 2,025 帧。四组的 `Number Frame deadline missed` 和 `Janky frames` 均为 0。系统另列的 `Janky frames (legacy)` 中，Orb 两组均为 0，Ribbon 在 Android 12 和 15 上分别为 19.53% 和 4.73%。这些数据只反映本次模拟器运行情况。真机启动后的一次累计采样为 24,060 帧，其中 53 帧错过截止时间，未限定款式和采样窗口。

# 构建与验证记录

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
| JVM 单元测试 | 14 项通过。覆盖静音与满幅 PCM、噪声门限、音量平滑、30/60/90/120 Hz 采样、时间恢复、越界输入、白线交点、彩色波形和棱镜展开 |
| Android 12，API 31 | ARM64 临时模拟器，Canvas 路径。安装及启动成功，4 项设备测试通过 |
| Android 15，API 35 | ARM64 临时模拟器，AGSL 路径。安装及启动成功，4 项设备测试通过 |
| 渲染状态 | [设备测试](../app/src/androidTest/java/dev/astra/siri/VisualizerTest.kt) 对八款动效分别验证音量变化、时间推进和处理状态下的可见性。另测暂停后选款、首尾切换和暂停帧恢复 |
| 旋转与操作 | 验证小屏横屏、全屏进退、滑动换款、播放暂停、重播、调速、调节灵敏度和恢复默认值。暂停后转横屏再转回，白色波形区域的像素差为零 |
| 麦克风 | 在 Android 15 模拟器验证拒绝回退、仅本次授权、旋转恢复、暂停和退后台释放。通过系统 AppOps 查看录音状态。模拟器禁用了宿主音频，未用真人语音校准灵敏度 |

另在 Android 15 实机上确认演示包可安装和启动，主界面显示八款动效入口。设备测试覆盖两条绘制路径，尚未在所有 Android 机型、刷新率或折叠屏形态上验证。

## 静态预览

使用 `compose-preview render`，目标为项目根目录下的 `:app`，variant 为 `debug`，component 为 `main`，component name 为 `debug`。Renderer 0.0.1-alpha17，Layoutlib 17.0.4，Detector 32.5.1。渲染与 Gradle 使用相同的 Temurin 25.0.5.1。

| 源文件 | 确认的预览 | 结果 |
| --- | --- | --- |
| [EffectPreviews.kt](../app/src/main/java/dev/astra/siri/animation/EffectPreviews.kt) | 660 × 880 dp 的聆听、处理、Canvas 兼容视图，860 × 580 dp 的五个时间点 | 4 / 4 |
| [Gallery.kt](../app/src/main/java/dev/astra/siri/ui/Gallery.kt) | 393 × 852、320 × 568、852 × 393、640 × 360 dp | 4 / 4 |

两个目标都返回 `ready`、`stale=false`、`previewCheck=ok`。8 张图片均已目视检查，失败数为 0。Layoutlib 在查询交互回调时记录了 `NoSuchFieldException: mCallbacks` 警告，静态 PNG 生成成功。运动和手势另在模拟器验证。

Gradle 的测试和 Lint 报告生成在 `app/build/reports/`。构建日志和预览工具的临时输出未收入仓库。

## 同屏视频

[ComparisonTest.kt](../app/src/androidTest/java/dev/astra/siri/ComparisonTest.kt) 用同一条时间轴驱动八个 Compose 组件。通过 instrumentation 参数 `frames=504`，以 1/60 秒步长逐帧推进并从 Android 15 获取 PNG。普通设备测试没有这个参数，不会导出文件。

[预览视频](preview.mp4) 采用 H.264、1080 × 1920、60 帧/秒、BT.709，全长 8.4 秒，无音轨。[同屏静帧](effects.png) 取自同一批 PNG。视频采样率由导出步长决定，实际运行帧率受设备影响。

## 流畅度抽查

用继承 Release 设置的 demo 包在 1080 × 2340、420 dpi 的模拟器上运行。每次选款后等待 0.8 秒再重置 `dumpsys gfxinfo`，随后采样一个 8.4 秒的周期。下表记录开发中第一轮抽查，统计口径是 `Number Frame deadline missed`。

| 系统 | 抽查范围 | 总帧数 | 超过帧截止时间 | 各款第 95 百分位帧耗时 |
| --- | --- | ---: | ---: | ---: |
| Android 15 | 八款全部 | 4,048 | 1 | 23–24 ms |
| Android 12 | 光球、边光、灵动岛、棱镜 | 2,022 | 0 | 21–23 ms |

这些数据仅描述本机模拟器和当时的构建。系统另列的旧版 `Janky frames (legacy)` 统计更高，Android 15 为 46%–75% 左右。实际流畅度还需结合目标手机的显示和 GPU 管线评估。

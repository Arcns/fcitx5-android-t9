# fcitx5-android Project Memory

这份文档只保留“新窗口最值得先知道的长期事实”。
目标：减少路径误判、回归命令失效、重复排障。

## 0. 当前仓库快照（2026-04-16）

- 本仓已完成全量 SDK 化重组（提交：`8e4cd9ef`）：
  - 输入法核心在 `:ime-sdk:core`。
  - `:app` 是最小 Demo 壳，仅做 SDK 调用与接入验收。
- 当前模块结构（见 [settings.gradle.kts](/Users/arc/AndroidStudioProjects/fcitx5-android/settings.gradle.kts)）：
  - `:app`
  - `:ime-sdk:core`
  - `:ime-sdk:codegen`
  - `:ime-sdk:lib:*`
  - `:ime-sdk:plugin:*`
- `build-logic` 已迁入 [ime-sdk/build-logic](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/build-logic)。
- `third_party`、`tools`、`tests`、`docs`、`plugin`、`lib`、`codegen` 已迁入 `ime-sdk/` 命名空间。

## 1. 先看哪里（新窗口最快上手）

### 1.1 SDK 对外入口

- SDK API：
  [FcitxImeSdk.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/sdk/FcitxImeSdk.kt)
  - `openSetup(context)`
  - `openSettings(context)`
  - `isEnabled()`
  - `isSelected()`
  - `showPicker()`
- 宿主覆盖配置：
  [FcitxHostConfig.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/sdk/FcitxHostConfig.kt)

### 1.2 运行时初始化（已去 Application 强绑定）

- Runtime Env：
  [FcitxRuntimeEnv.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/runtime/FcitxRuntimeEnv.kt)
- AndroidX Startup 初始化器：
  [FcitxRuntimeInitializer.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/runtime/FcitxRuntimeInitializer.kt)
- Manifest 注册点（Startup meta-data、IME Service、IPC/Provider）：
  [ime-sdk/core/src/main/AndroidManifest.xml](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/AndroidManifest.xml)

### 1.3 输入法与数据核心

- IME Service：
  [FcitxInputMethodService.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt)
- 资源同步/Data Descriptor：
  [DataManager.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/core/data/DataManager.kt)
- 内嵌插件去重与识别：
  [EmbeddedPlugins.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/core/data/EmbeddedPlugins.kt)
- 插件协议解析：
  [PluginManifestParser.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/core/data/PluginManifestParser.kt)
  [PluginDescriptor.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/core/data/PluginDescriptor.kt)

## 2. Demo 壳边界（必须记住）

- `:app` 现在仅保留最小 demo UI 与验收测试。
- `app/src/main` 当前只应有 4 个文件：
  - [AndroidManifest.xml](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/AndroidManifest.xml)
  - [DemoActivity.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/demo/DemoActivity.kt)
  - [activity_demo.xml](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/res/layout/activity_demo.xml)
  - [strings.xml](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/res/values/strings.xml)
- 设计目标：宿主工程仅依赖 `:ime-sdk:core` 即可接入输入法功能。

## 3. 插件协议与宿主化边界（0.2）

- 当前插件协议版本：`0.2`（见 `PluginDescriptor.pluginAPI`）。
- 约束：插件包名前缀必须是 `<hostApplicationId>.plugin.`。
- Action/permission 统一由宿主 appId 派生（`FcitxRuntimeEnv`）：
  - `${appId}.plugin.MANIFEST`
  - `${appId}.plugin.SERVICE`
  - `${appId}.permission.PLUGIN`
  - `${appId}.permission.IPC`
- 旧 `0.1` 插件按不兼容处理（会被拒绝并记录失败原因）。

## 4. 测试迁移事实（本窗口关键）

- 输入法核心 instrumentation 测试已迁到：
  [ime-sdk/core/src/androidTest](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/androidTest)
- 核心 JVM 测试已迁到：
  [ime-sdk/core/src/test](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/test)
- `:app` 仅保留 demo 壳验收测试：
  - [DemoShellSmokeTest.java](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/demo/DemoShellSmokeTest.java)
  - [ImeTypingAcceptanceTest.java](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/demo/ImeTypingAcceptanceTest.java)

## 5. 验收命令（当前可用）

- 全量构建验收：
  `./gradlew --no-daemon --max-workers=1 clean :ime-sdk:core:assembleDebug :app:assembleDebug assembleDebugPlugins`
- JVM 回归：
  `./gradlew --no-daemon --max-workers=1 :ime-sdk:core:testDebugUnitTest`
- Demo fresh-install 打字验收：
  `./gradlew --no-daemon --max-workers=1 :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=org.fcitx.fcitx5.android.demo.ImeTypingAcceptanceTest`
- 核心 instrumentation（按类过滤）：
  `./gradlew --no-daemon --max-workers=1 :ime-sdk:core:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=org.fcitx.fcitx5.android.RimePredictionTest`

## 6. AAR 产物验收要点

- 目标 AAR：
  [ime-sdk/core/build/outputs/aar/core-debug.aar](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/build/outputs/aar/core-debug.aar)
- 至少应包含：
  - `assets/descriptor.json`
  - `assets/usr/share/fcitx5/addon/rime.conf`
  - `assets/usr/share/rime-data/default.yaml`
  - `jni/*/*.so`（含 `librime.so`）
- 快速检查命令：
  `unzip -l ime-sdk/core/build/outputs/aar/core-debug.aar | rg 'assets/descriptor.json|assets/usr/share/fcitx5/addon/rime.conf|assets/usr/share/rime-data/default.yaml|jni/.+\.so'`

## 7. rime.conf 崩溃排障（本窗口已验证）

- 历史高频崩溃：
  `FileNotFoundException: usr/share/fcitx5/addon/rime.conf`
- 本窗口验收结论：
  - clean + 卸载重装后可正常打字；
  - logcat 中可见 `DataManager: Action: CreateFile(path=usr/share/fcitx5/addon/rime.conf, src=Main)`；
  - 未复现该崩溃。
- 若未来再现，优先检查：
  1. AAR 是否包含 `assets/usr/share/fcitx5/addon/rime.conf`。
  2. `descriptor.json` 是否包含对应文件项。
  3. `DataManager.sync()` 是否被执行。

## 8. Rime/T9/Prediction 关键边界（仍有效）

- Rime 数据真源目录：
  [ime-sdk/plugin/rime/src/main/cpp/rime-data](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/plugin/rime/src/main/cpp/rime-data)
- 不要手改构建镜像目录：
  `ime-sdk/plugin/rime/src/main/assets/usr/share/rime-data/`
- `t9.schema.yaml` 的 bucket derive 规则不能随意删除。
- Post-commit prediction 关键状态机：
  [PostCommitPredictionTracker.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/input/prediction/PostCommitPredictionTracker.kt)
- 展开候选窗口与预测态收起语义：
  [BaseExpandedCandidateWindow.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/core/src/main/java/org/fcitx/fcitx5/android/input/candidates/expanded/window/BaseExpandedCandidateWindow.kt)

## 9. 迁移后常见“过时路径”替换表

- `:sdk:ime` -> `:ime-sdk:core`
- `:plugin:rime` -> `:ime-sdk:plugin:rime`
- `:lib:*` -> `:ime-sdk:lib:*`
- `build-logic/...` -> `ime-sdk/build-logic/...`
- `tools/predict/...` -> `ime-sdk/tools/predict/...`
- `third_party/extra-cmake-modules/...` -> `ime-sdk/third_party/extra-cmake-modules/...`
- `app/src/main/java/org/fcitx/...`（核心实现）-> `ime-sdk/core/src/main/java/org/fcitx/...`

## 10. 已过时且应避免继续使用的旧命令

- 旧：`./gradlew :plugin:rime:assembleDebug`
- 新：`./gradlew :ime-sdk:plugin:rime:assembleDebug`

- 旧：`./gradlew :app:testDebugUnitTest --tests ...`
- 新：`./gradlew :ime-sdk:core:testDebugUnitTest --tests ...`

- 旧：`./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`
- 新（默认内嵌 Rime 场景）：`./gradlew :app:installDebug :app:installDebugAndroidTest`

---

补充说明：
- 本文件在根路径恢复为新窗口默认入口：
  [docs/superpowers/project-memory.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/project-memory.md)
- 为兼容旧引用，同步镜像到：
  [ime-sdk/docs/superpowers/project-memory.md](/Users/arc/AndroidStudioProjects/fcitx5-android/ime-sdk/docs/superpowers/project-memory.md)

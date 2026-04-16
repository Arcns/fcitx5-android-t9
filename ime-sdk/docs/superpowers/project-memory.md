# fcitx5-android Project Memory

这份文档只保留“后续窗口最值得先知道的长期事实”。
目标：减少重复摸索、误判验收和无效试错。

## 0. 当前仓库初始化现状（2026-04-15）

- 当前目标是“零额外初始化”：`git clone` 后按 README 装好 Android SDK/NDK/CMake 即可走默认构建，不再要求手工跑 `git submodule update --init --recursive`。
- 仓库已去除 submodule 入口：`.gitmodules` 已删除，索引里无 gitlink（非 `160000` 模式文件）。
- `extra-cmake-modules` 已 vendor 到：
  [third_party/extra-cmake-modules](/Users/arc/AndroidStudioProjects/fcitx5-android/third_party/extra-cmake-modules)
- ECM 查找优先本地 vendor，再回退系统路径；入口：
  [lib/fcitx5/src/main/cpp/cmake/FindECM.cmake](/Users/arc/AndroidStudioProjects/fcitx5-android/lib/fcitx5/src/main/cpp/cmake/FindECM.cmake)
- gettext 运行时机制保留，但本地默认构建不再依赖 `msgfmt/msgmerge`：
  [build-logic/convention/src/main/kotlin/FcitxComponentPlugin.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/build-logic/convention/src/main/kotlin/FcitxComponentPlugin.kt)
  已不再注册 translation-file 构建链路。
- 当前仅保留并提交 `zh_CN` 的预编译 `.mo`：
  - [app/src/main/assets/usr/share/locale/zh_CN/LC_MESSAGES](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/assets/usr/share/locale/zh_CN/LC_MESSAGES)
  - [plugin/rime/src/main/assets/usr/share/locale/zh_CN/LC_MESSAGES](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/assets/usr/share/locale/zh_CN/LC_MESSAGES)
- 工作区若出现 `others/`（如 `others/Hamster`）通常是本地临时资料，不是构建必需目录；可删除以保持 `git status` 干净。
- 以上改动已在提交 `c29bb0bd` 落盘；README 依赖说明已同步更新。

## 1. 先看哪里

### 1.1 需求与方案

- 九宫格主方案：
  [docs/superpowers/plans/拼音九宫格开发方案.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/拼音九宫格开发方案.md)
- Stage1~Stage3 计划：
  [docs/superpowers/plans/2026-04-09-rime-ice-stage1.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/2026-04-09-rime-ice-stage1.md)
  [docs/superpowers/plans/2026-04-10-rime-ice-stage2.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/2026-04-10-rime-ice-stage2.md)
  [docs/superpowers/plans/2026-04-10-rime-ice-stage3.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/2026-04-10-rime-ice-stage3.md)
- librime-predict 生成链路与可复现结论：
  [docs/superpowers/specs/2026-04-14-librime-predict-build-chain.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/specs/2026-04-14-librime-predict-build-chain.md)

### 1.2 关键入口代码

- 输入法主编排：
  [app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt)
- Post-commit prediction 状态机：
  [app/src/main/java/org/fcitx/fcitx5/android/input/prediction/PostCommitPredictionTracker.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/prediction/PostCommitPredictionTracker.kt)
- 展开候选窗口与收起语义：
  [app/src/main/java/org/fcitx/fcitx5/android/input/candidates/expanded/window/BaseExpandedCandidateWindow.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/candidates/expanded/window/BaseExpandedCandidateWindow.kt)
- T9 状态层：
  [app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt)
  [app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt)
- Rime schema 真源：
  [plugin/rime/src/main/cpp/rime-data/rime_ice.schema.yaml](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data/rime_ice.schema.yaml)
  [plugin/rime/src/main/cpp/rime-data/t9.schema.yaml](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data/t9.schema.yaml)
- 预测库生成工具：
  [tools/predict/build_simplified_predict_db_from_official_release.sh](/Users/arc/AndroidStudioProjects/fcitx5-android/tools/predict/build_simplified_predict_db_from_official_release.sh)
  [tools/predict/build_predict_db_from_tsv.sh](/Users/arc/AndroidStudioProjects/fcitx5-android/tools/predict/build_predict_db_from_tsv.sh)

## 2. 架构边界（不要偏）

### 2.1 九宫格主路线

- 主路线仍是：
  `fcitx5-android -> lua/t9_processor -> Rime-ice`
- 前端可复用现有候选栏、展开页、service 广播通道。
- 前端不能自建 T9 authority（不要重建 digits replay/comment parser 驱动候选逻辑）。

### 2.2 Rime 数据源边界

- 唯一手工可编辑真源目录：
  [plugin/rime/src/main/cpp/rime-data](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data)
- 不要手改：
  `plugin/rime/src/main/assets/usr/share/rime-data/`
- `rime-data` 层级必须保留（`lua/`, `opencc/`, `cn_dicts/`, `en_dicts/` 等目录不能拍平）。

### 2.3 T9 authority 分层

- session/runtime 真相：Rime + plugin/rime
- service 编排：`FcitxInputMethodService` + `T9Coordinator`
- UI 投影：`KeyboardWindow` / `T9Keyboard` / candidate UI

## 3. 当前稳定事实（T9 + Prediction）

### 3.1 T9 raw input 不是纯数字

- 当前链路使用代表字符 bucket（含 `'` 与字母桶），不是 Hamster 的纯数字 `inputKeys` 模型。
- side rail 干预后，raw input 允许混入真实字母。

### 3.2 `t9.schema.yaml` 必须保留 bucket derive

- 因 Lua 送入 Rime 的并非纯数字，`speller/algebra` 的 bucket derive 不能删。
- 删掉会导致 `94126/233` 等路径明显偏候选。

### 3.3 Post-commit prediction 已接入主链

- 生效范围：`ime == rime` 且 schema in `{rime_ice, t9}`。
- service 侧状态机：
  `Idle -> Pending -> Active`（见 `PostCommitPredictionTracker`）。
- 触发与同步：
  - `CommitStringEvent` 后 `armPostCommitPrediction(...)`
  - `InputPanelEvent` / `CandidateListEvent` / `PagedCandidateEvent` 同步 phase
  - 清理去抖延迟：`PENDING_PREDICTION_CLEAR_DELAY_MS = 180ms`

### 3.4 删除键与预测态语义（本次窗口确认）

- 当预测态 `Active` 且候选栏显示预测候选时：
  - 删除键先消费预测态（清空预测候选）
  - 不应先删 composing/host 文本
- 入口实现：
  - `consumeDeleteActionForPostCommitPrediction()`
  - 在 `onT9BackspaceRequested()` 与 `handleBackspaceKey()` 前置调用

### 3.5 展开候选页与预测态语义（本次窗口确认）

- 预期：在展开页选词后若进入预测态，应该退出展开页，回到主候选栏显示预测候选。
- 现实现：`BaseExpandedCandidateWindow#onPostCommitPredictionStateUpdate`
  - `Pending`：不收起
  - `Active/Idle` 且 `preedit` 空、窗口已附着时：`attachWindow(KeyboardWindow)` 收起展开页

### 3.6 预测数据库事实

- schema 已启用 `predictor` + `predict_translator`，数据库名 `predict.db`。
- 当前仓库内预测库位置：
  [plugin/rime/src/main/cpp/rime-data/predict.db](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data/predict.db)
- 该库由官方链路生成并做简体化处理（工具在 `tools/predict/`）。

### 3.7 简体市场约束已落测试

- 回归要求：预测候选应出现简体（如 `我们`），不应出现繁体（如 `我們`）。
- 见：
  `RimePredictionTest#simplifiedPredictionCandidatesStaySimplifiedAfterCommit`

## 4. 候选与展开页的长期注意点

### 4.1 展开页不要回退到扁平候选字符串

- T9 展开页使用扁平 `getCandidates(offset, limit)` 会把 `text + comment` 混成展示文本。
- 稳定做法是结构化候选链路：
  `getStructuredCandidates -> CandidatesPagingSource -> Expanded adapter`

### 4.2 UI 验收不要用“包含字符串就点”

- 候选文本常含 comment，测试点击不能只靠 `contains("北京")`。
- 应取结构化 `candidate.text` 或 `substringBefore(' ')` 做精确匹配。

## 5. 测试与回归清单

### 5.1 Prediction 主链回归

- [app/src/androidTest/java/org/fcitx/fcitx5/android/RimePredictionTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimePredictionTest.kt)
  - `predictDatabaseIsBundledIntoRuntimeRimeData`
  - `rimeIceCommitCanEnterPredictionAndContinueOnce`
  - `t9CommitCanEnterPredictionAndContinueOnce`
  - `simplifiedPredictionCandidatesStaySimplifiedAfterCommit`

### 5.2 展开页+预测交互回归（本次新增）

- [app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3UiAcceptanceTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3UiAcceptanceTest.kt)
  - `expandedSelectionThatTriggersPredictionReturnsToMainCandidateBar`

### 5.3 JVM 状态机回归

- [app/src/test/java/org/fcitx/fcitx5/android/input/prediction/PostCommitPredictionTrackerTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/test/java/org/fcitx/fcitx5/android/input/prediction/PostCommitPredictionTrackerTest.kt)

## 6. 构建、初始化与排障套路

### 6.1 零初始化依赖的自检顺序（本次窗口确认）

- 先验证“本机没有 gettext 工具也能过默认链路”：
  `GETTEXT_MSGFMT_EXECUTABLE=/__missing__/msgfmt GETTEXT_MSGMERGE_EXECUTABLE=/__missing__/msgmerge ./gradlew --no-daemon :app:generateDataDescriptor --rerun-tasks`
- 再做整包验证：
  `./gradlew --no-daemon :app:assembleDebug`
- 若以上都通过，可视为默认开发流程不依赖本地 gettext 环境。

### 6.2 plugin/rime 改动后的安装顺序

- 常用：
  `./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`

### 6.3 instrumentation 稳定性

- 不要并行向同一模拟器发多条 instrumentation。
- 卡住/状态脏时先：
  - `adb shell am force-stop org.fcitx.fcitx5.android.debug`
  - `adb shell am force-stop org.fcitx.fcitx5.android.debug.test`
  - `adb logcat -c`

### 6.4 KSP 缓存损坏优先清缓存

- 典型报错：`NoSuchFileException ... kspCaches` / `Storage corrupted ... lookups.tab_i`
- 先清：
  - `app/build/kspCaches`
  - `app/build/generated/ksp`
  - `app/build/tmp/kspCaches`

### 6.5 Gradle journal 锁冲突（本次窗口确认）

- 症状：
  `Timeout waiting to lock journal cache (/Users/arc/.gradle/caches/journal-1)`
- 根因：
  旧 Gradle daemon 持有 `journal-1.lock`（看日志里的 `Owner PID`）。
- 稳定处理：
  1. `./gradlew --stop`
  2. `pkill -f "org.gradle.launcher.daemon.bootstrap.GradleDaemon"`
  3. `lsof /Users/arc/.gradle/caches/journal-1/journal-1.lock`（确认无占用或仅新 daemon）
  4. 再跑 `./gradlew help` 或目标构建任务
- 不要在进程仍存活时硬删 lock 文件。

## 7. 常用命令

- 零初始化验证（禁用本地 gettext）：
  `GETTEXT_MSGFMT_EXECUTABLE=/__missing__/msgfmt GETTEXT_MSGMERGE_EXECUTABLE=/__missing__/msgmerge ./gradlew --no-daemon :app:generateDataDescriptor --rerun-tasks`
- 默认构建验证：
  `./gradlew --no-daemon :app:assembleDebug`
- JVM 定向测试：
  `./gradlew :app:testDebugUnitTest --tests org.fcitx.fcitx5.android.input.prediction.PostCommitPredictionTrackerTest`
- Prediction instrumentation：
  `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=org.fcitx.fcitx5.android.RimePredictionTest`
- 展开页+预测定向用例：
  `./gradlew :app:connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=org.fcitx.fcitx5.android.RimeIceStage3UiAcceptanceTest#expandedSelectionThatTriggersPredictionReturnsToMainCandidateBar`
- 安装 app/plugin/androidTest：
  `./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`
- 清日志：
  `adb logcat -c`

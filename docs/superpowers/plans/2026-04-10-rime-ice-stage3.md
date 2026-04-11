# 第三阶段 `Rime-ice` 拼音九宫格完善 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 以 Hamster 的成熟九宫格交互逻辑为主要参考，在尽量复用 `fcitx5-android` 现有架构、轮子和 UI 通道的前提下，完成第三阶段剩余 6 项需求的正确实现与真实验收。

**Architecture:** 第三阶段继续沿用 `Rime-ice t9 schema + Lua + PreeditUi + PagedCandidateEvent + 现有键盘/候选 UI` 主链，不重造输入协议。真正新增的只有 raw-input/caret/replace-input 窄 bridge，以及围绕它建立的 `T9Coordinator + T9PinyinResolver` 会话协调层；side rail、顶部预览、连续选词、删除恢复都要围绕这条真实 composition 链工作，而不是围绕 comment parser 或本地 replay 假象工作。

**Tech Stack:** Kotlin, Android `RecyclerView`, `PreeditUi`, `PagedCandidateEvent`, `CommonKeyActionListener`, `FcitxInputMethodService`, JNI/native bridge, librime input APIs, JVM tests, Android instrumentation tests

---

## 2026-04-11 计划修正原则

- 第一优先级：重点参考 Hamster 的拼音九宫格已有功能逻辑按 `fcitx5-android` 的最佳实践方式复刻，减少走弯路。
- 第二优先级：尽量复用 `fcitx5-android` 现有架构、轮子、UI 通道，尽量不要造新路子。
- 禁止继续沿用以下错误前提：
  - side rail 是 comment 提示栏
  - side rail 点击等价于本地 digits rewrite + replay
  - 右侧外挂 rail 是可接受布局
  - fixture scaffold 通过等于第三阶段验收通过

## 重开 stage3 时必须避免复用的错误路线

- 不再把 rail 挂在键盘右侧，挤掉本应存在的右侧功能列。
- 不再把九宫格主体保留为“简化主数字块”，而忽略左辅助栏和右功能列。
- 不再把 `comment` 解析层当成 side rail authority。
- 不再把 `consumedDigits/rewriteDigits/replay tail` 当成 stage3 主链。
- 不再用 fixture scaffold 或 `@Ignore` runtime test 冒充第三阶段验收通过。

## 核心架构结论

1. 顶部 T9 输入串、主候选栏、展开候选页都继续复用 `fcitx5-android` 现有 UI 通道。
2. side rail 的 authority 改为 raw input + caret + preedit + replacement window，不再是 `PagedCandidate.comment`。
3. 键盘底盘必须重建成“左侧辅助栏 + 中间 `1-9` 主键区 + 右侧功能列”。
4. 候选点击、side rail 点击、backspace 都经过同一个 `T9Coordinator`。
5. 只新增 raw-input bridge 和 `T9PinyinResolver` 这两类最小必要能力。

## 文件结构与职责

### 继续复用

- `app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditComponent.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditUi.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/horizontal/HorizontalCandidateComponent.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/expanded/window/BaseExpandedCandidateWindow.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/CommonKeyActionListener.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/NumberKeyboard.kt`

### 新增最小必要能力

- `app/src/main/java/org/fcitx/fcitx5/android/core/FcitxAPI.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt`
- `app/src/main/cpp/native-lib.cpp`
- `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolver.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9UiState.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SideRailComponent.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SideRailUi.kt`
- `app/src/androidTest/java/org/fcitx/fcitx5/android/RimeRawInputBridgeTest.kt`
- `app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3Test.kt`
- `app/src/test/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolverTest.kt`
- `app/src/test/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducerTest.kt`

### 重点重构

- `app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/T9Keyboard.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/InputView.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditComponent.kt`

## Task 1: 补齐 raw-input bridge

**Files:**
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/core/FcitxAPI.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt`
- Modify: `app/src/main/cpp/native-lib.cpp`
- Create: `app/src/androidTest/java/org/fcitx/fcitx5/android/RimeRawInputBridgeTest.kt`

- [ ] 桥接当前 session 的 raw input 读取能力。
- [ ] 桥接当前 session 的 caret 读取能力。
- [ ] 桥接指定窗口的 replace-input 能力。
- [ ] raw-input bridge 的命名和暴露面尽量对齐当前 librime / fcitx 已有 API，只保留 read input / read caret / replace input 这 3 个最小操作。
- [ ] 用 instrumentation 验证 replace-input 后 composition 与候选发生真实变化。
- [ ] 断言 replace-input 写入的是拼音字母串，且 raw input 允许进入数字 + 字母混合态。

**完成标准：**

- Android 层可以不依赖 digits replay，直接改写当前 composition 输入串。

## Task 2: 重写 T9 会话真相源

**Files:**
- Create: `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9UiState.kt`
- Create: `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt`
- Create: `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt`
- Create: `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolver.kt`
- Create: `app/src/test/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolverTest.kt`

- [ ] 把 `T9UiState` 从“rawDigits + comment paths”改成“raw input + caret + replacement window + side rail entries + intervention checkpoint”。
- [ ] 新增 `T9PinyinResolver`，从 raw input + preedit 推导 side rail 拼音候选与替换窗口。
- [ ] 把 `T9Coordinator` 的 side rail 点击入口改为 replace-input 通道。
- [ ] 如后续确需 `comment` 辅助解析，则新增轻量辅助层；不再预设 `T9CommentParser` 为核心文件。
- [ ] 用 JVM 单测锁定 replacement window 和 side rail 候选规则。

**完成标准：**

- side rail 的数据源和动作语义都已脱离 comment-driven 路线。

## Task 3: 重建九宫格底盘

**Files:**
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/T9Keyboard.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/InputView.kt`
- Create: `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SideRailComponent.kt`
- Create: `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SideRailUi.kt`

- [ ] 以 `NumberKeyboard` 的底盘节奏为参考，重建“左辅助栏 + 中主键区 + 右功能列”。
- [ ] 中间主键区明确为 `1-9`，其中 `1` 负责分词 `'`，`2-9` 对应 `ABC` 到 `WXYZ`。
- [ ] 左侧辅助栏空输入显示标点，有输入显示拼音候选。
- [ ] 右侧功能列恢复 backspace、重输、return/confirm。
- [ ] 长按扩展继续复用现有 popup 和按键基础交互。
- [ ] 长按扩展项的数字 / 英文内容语义优先参考 Hamster 现有九宫格行为，不自行发明另一套。

**完成标准：**

- 键盘底盘回到需求要求的主流九宫格形态。

## Task 4: 接通顶部预览与 side rail

**Files:**
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditComponent.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SideRailComponent.kt`

- [ ] 顶部预览继续复用 `PreeditUi`，但数据改为真实 T9 composition 预览。
- [ ] side rail 继续使用标准列表控件，不手搓滚动。
- [ ] side rail 点击后不直接 commit、不直接 select candidate，而是改写 composition input。
- [ ] 保证 side rail 和顶部预览都由 coordinator 提供真相源，`InputView` 只做绑定。

**完成标准：**

- 顶部预览和 side rail 同时围绕真实 composition 工作。

## Task 5: 校正连续选词与候选链路

**Files:**
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/horizontal/HorizontalCandidateComponent.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/expanded/window/BaseExpandedCandidateWindow.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt`
- Create: `app/src/test/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducerTest.kt`

- [ ] 让主候选点击继续复用现有候选 UI，但由 `T9Coordinator` 接管九宫格特有的分段推进逻辑。
- [ ] 在实现前先用代表性样例采样锁定“candidate select 后未确认 tail 还剩哪一段”的边界规则，再把该规则写进状态机和测试。
- [ ] 校正“先选前段，再继续收敛后段”的 tail 延续语义。
- [ ] 校正“前段选词 + 中途 side rail 干预 + 后续继续选词”的混合链路。
- [ ] 去掉对 `comment -> consumedDigits` 的核心依赖，改成基于真实 composition 边界推进。

**完成标准：**

- 需求 4 和需求 5 在同一条真实状态机上成立。

## Task 6: 校正删除 / 回退 / 状态恢复

**Files:**
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/CommonKeyActionListener.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt`

- [ ] 把 backspace 改成分层回退模型。
- [ ] 第一次删除优先撤销最近一次 side rail 替换。
- [ ] 之后再回退当前 tail。
- [ ] 最后才回到上一个已确认分段后的中间态。
- [ ] 用样例覆盖“干预后立即删”“连续选词后删”“干预 + 连删两次”。

**完成标准：**

- 删除行为符合九宫格心智，而不是字符级删一位或整链清空。

## Task 7: 按真实语义重写 stage3 验收

**Files:**
- Create: `app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3Test.kt`
- Modify: `app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt`

- [ ] 去掉“fixture table scaffold 即通过”的旧口径。
- [ ] 把 `SelectSideRailPath` 接成真实可执行动作。
- [ ] 增加独立的键盘底盘 runtime 断言：
  - 左辅助栏存在
  - 中间 `1-9` 主键区存在
  - 右功能列存在
  - `1` 键语义是分词 `'`
- [ ] 固定分词符类样例断言目标词真实进入候选。
- [ ] 增加独立的顶部 T9 输入串 runtime 断言：
  - 显示的是恢复后的拼音预览
  - 不是原始数字串
  - 不是 side rail comment 直出
- [ ] 拼音分段可干预类样例断言切换 side rail 后第二字段明显分流。
- [ ] 连续选词类样例断言 tail 继续收敛。
- [ ] 混合链路类样例断言 side rail 干预后中段和尾段都继续正确收敛。
- [ ] 删除恢复类样例断言删除回到正确中间态。

**完成标准：**

- 第三阶段验收真正验证需求文档里的 5 类核心样例，而不是只验证 scaffold。

## 建议验证命令

```bash
./gradlew :app:compileDebugKotlin :app:compileDebugAndroidTestKotlin
./gradlew :app:testDebugUnitTest --tests org.fcitx.fcitx5.android.input.t9.T9PinyinResolverTest
./gradlew :app:testDebugUnitTest --tests org.fcitx.fcitx5.android.input.t9.T9SessionReducerTest
adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeRawInputBridgeTest org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner
adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage3Test org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner
```

## 最终验收口径

- 一切以 [拼音九宫格开发方案.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/拼音九宫格开发方案.md) 为准。
- 若某个实现只“长得像 Hamster”，但没有复刻其关键交互语义，不算通过。
- 若某个实现复刻了 Hamster 语义，但完全绕开 `fcitx5-android` 现有架构另造了一套大系统，也不算合格实现。
- 合格实现必须同时满足：
  - 逻辑上优先参考 Hamster 的成熟九宫格行为
  - 工程上优先复用 `fcitx5-android` 现有架构、轮子、UI 通道

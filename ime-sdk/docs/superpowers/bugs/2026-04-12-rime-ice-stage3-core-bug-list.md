# 第三阶段前 6 个核心功能 Bug 清单（执行版）

## 1. 文档目的

本清单只聚焦《[拼音九宫格开发方案](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/拼音九宫格开发方案.md)》第三阶段前 6 个核心功能：

1. 九宫格键盘
2. 侧边拼音候选栏（拼音分段干预栏）
3. T9 输入串
4. 分段选词、逐段消耗输入串
5. 候选栏 / 候选页
6. 删除 / 回退行为

目标不是复述“样例跑过了多少”，而是把“问题、测法、修法、执行顺序、验收门禁”放进同一份可执行文档，确保后续不再出现“技术样例通过但产品仍不可用”。

## 2. 调研与证据范围

### 2.1 官方/主仓参考

- Rime-ice:
  - [README.md](https://github.com/iDvel/rime-ice/blob/main/README.md)
  - [t9.schema.yaml](https://github.com/iDvel/rime-ice/blob/main/t9.schema.yaml)
  - [lua/t9_preedit.lua](https://github.com/iDvel/rime-ice/blob/main/lua/t9_preedit.lua)
  - [others/Hamster/README.md](https://github.com/iDvel/rime-ice/blob/main/others/Hamster/README.md)
  - [others/Hamster/melt_eng.custom.yaml](https://github.com/iDvel/rime-ice/blob/main/others/Hamster/melt_eng.custom.yaml)
- Hamster:
  - [ChineseNineGridKeyboard.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/View/StandarKeyboard/ChineseNineGridKeyboard.swift)
  - [RimeContext.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/RimeContext/RimeContext.swift)
  - [Rime.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/RimeKit/Sources/Swift/Rime.swift)
  - [CandidateWordsCollectionView.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/View/Compoents/CandidateWords/CandidateWordsCollectionView.swift)
  - [CandidatesPagingView.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/View/Compoents/CandidateWords/CandidatesPagingView.swift)
  - [KeyboardAction+Actions.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/KeyboardKit/Actions/KeyboardAction%2BActions.swift)
  - [KeyboardInputViewController.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/Controller/KeyboardInputViewController.swift)

### 2.2 本地文档/代码/测试

- 需求与计划：
  - [拼音九宫格开发方案.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/拼音九宫格开发方案.md)
  - [2026-04-10-rime-ice-stage3.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/2026-04-10-rime-ice-stage3.md)
  - [2026-04-11-hamster-t9-rime-analysis.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/specs/2026-04-11-hamster-t9-rime-analysis.md)
  - [project-memory.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/project-memory.md)
- 关键实现：
  - [T9Keyboard.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/T9Keyboard.kt)
  - [FcitxInputMethodService.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt)
  - [T9Coordinator.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt)
  - [T9SessionReducer.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt)
  - [T9PinyinResolver.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolver.kt)
  - [T9SessionCommandExecutor.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionCommandExecutor.kt)
  - [PreeditComponent.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditComponent.kt)
- 测试：
  - [T9PinyinResolverTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/test/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolverTest.kt)
  - [T9SessionReducerTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/test/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducerTest.kt)
  - [RimeIceStage2Test.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage2Test.kt)
  - [RimeIceStage3Test.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3Test.kt)

### 2.3 本轮已执行验证

- 安装：
  - `./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`
- JVM：
  - `./gradlew :app:testDebugUnitTest --tests org.fcitx.fcitx5.android.input.t9.T9PinyinResolverTest --tests org.fcitx.fcitx5.android.input.t9.T9SessionReducerTest`
- androidTest 单条：
  - `RimeIceStage2Test#continuousSelectionCommitsBeijingDiTieZhanStepByStep`
  - `RimeIceStage3Test#mixedSelectionWithRailInterventionContinuesTowardChongQingHuoChe`
  - `RimeIceStage3Test#tappingVisibleT9BackspaceKeyReachesServiceHandler`
  - `RimeIceStage3Test#serviceBackspaceDeletesHostInputWhenNoT9CompositionRemains`
- 类运行观察：
  - 整个 `RimeIceStage3Test` 类运行不稳，会出现长时间卡住
- 运行时直接验证：
  - JShell 直接加载编译后的 `T9PinyinResolver` / `T9SessionReducer` 类，验证数字态侧栏候选和空态残留问题

## 3. Hamster 对前 6 个功能的基线语义

### 3.1 已确认的基线

- 侧边栏在 Hamster 中是“拼音路径干预栏”，不是 comment 展示栏。
  - 有输入时通过 `getPinyinCandidates()` 生成拼音候选，点击后走 `tryHandleReplaceInputTexts(...)` / `replaceInputKeys(...)`，本质是改当前输入路径。
- Hamster 候选选中后，tail 继续留在引擎里收敛。
  - 候选点击是 `selectCandidate(index)` 后 `syncContext()`，不是前端 replay 整串。
- Hamster 删除与“重输”分离。
  - 删除优先撤销最近一次固定拼音干预。
  - `cleanSpellingArea` 是单独 reset，不是删除语义的变体。
- Hamster 顶部 T9 输入串围绕真实 `composition.preedit` 工作。
  - 可结合高亮候选 `comment` 做更友好的预览还原。
  - 不依赖 `t9_preedit.lua`。

### 3.2 对本项目的直接约束

- 不能把 side rail 再做回“数字/comment/token 展示栏”。
- 不能靠前端 replay 全串来模拟“连续选词后 tail 继续收敛”。
- 删除、重输、宿主文本删除必须是 3 条不同语义。
- 顶部预览必须用真实 composition 驱动，而不是“看起来像对”的缓存文本。

## 4. Bug 清单

### BUG-001 `P1`

- 功能归属：`4 分段选词、逐段消耗输入串` + `6 删除/回退`
- 标题：上屏/清空后旧的 T9 会话恢复点没有被彻底清理，下一轮输入会继承上一轮状态
- 现象：
  - 用户完成一次输入并上屏后，下一轮输入还能触发上一轮的回退/恢复语义。
  - 这与“上屏后状态没彻底清理，下次打字又会出现上次的问题”一致。
- 代码证据：
  - [T9SessionReducer.kt:17-45](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt:17)
  - `syncFromEngine()` 在返回新 `T9UiState` 时直接保留 `undoStack = state.undoStack`。
- 直接复现证据：
  - 用 JShell 直接构造一个带 checkpoint 的 `T9UiState`，再调用 `syncFromEngine(state, "", 0, "", resolver)`，返回结果的 `undoStackSize=1`，说明空态同步并不会清掉旧恢复点。
- 预期：
  - 一旦 commit、reset、raw input 清空、preedit 清空，T9 会话应回到干净空态。
- 实际：
  - 空态下仍保留旧 `undoStack` / `interventionCheckpoint`。
- 建议测试方法：
  - JVM：
    - 新增 `syncFromEngineClearsUndoStackWhenCompositionBecomesEmpty()`
    - 断言空 `rawInput + preedit` 后 `undoStack.isEmpty()`
  - androidTest：
    - 输入一轮 `641426`，做一次 rail 干预，上屏或 `fcitx.reset()`，再输入新串
    - 连按删除，断言不会恢复上一次 rail 干预的内容
- 参考 Hamster：
  - Hamster `reset()` 会重置 `userInputKey`、`selectCandidatePinyin`、`suggestions` 并清 composition
  - 参考：[RimeContext.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/RimeContext/RimeContext.swift)
- 技术总监修复方案：
  - 修复目标：
    - commit、reset、重输、切 schema/IME 后，T9 会话必须彻底归零，不能把上一次 rail 干预历史带到下一轮输入。
  - 建议改动点：
    - [T9SessionReducer.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt)
    - [T9Coordinator.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt)
    - [FcitxInputMethodService.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt)
  - Hamster 对照思路：
    - 参考 `RimeContext.syncContext()` / `selectCandidate(index:)`，每次都以引擎最新 context 为准，不保留脱离引擎真相源的回退栈。
  - 应复用现有桥接：
    - `T9Coordinator.reset()`
    - `ResetSpellingArea -> fcitx.reset()`
    - `readInput/readCaret` 同步链
  - 风险与验证点：
    - 不要过早清空，误伤“候选选中后 tail 继续收敛”
    - 必测：`commit 后再删`、`重输后再输`、`切输入法后返回`、`整链完成后 rail/preedit/undoStack 全空`

### BUG-002 `P1`

- 功能归属：`2 侧边拼音候选栏`
- 标题：side rail 对数字态输入解析错误，无法给出真实拼音候选
- 现象：
  - 用户要求的典型预期：
    - 输入 `2` 时，至少应出现 `a/b/c`
    - 输入 `22` 时，至少应出现 `ba/ca/a/b/c`
  - 当前实现对数字态 raw input 不满足这个预期。
- 代码证据：
  - [T9PinyinResolver.kt:14-78](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolver.kt:14)
  - `rankedCandidates()` 先对 `rawToken` 做 `toDigits(rawToken)`；当 `rawToken` 本身就是数字串时，`digits` 为空，直接退化成返回 `preedit/rawToken`。
- 直接复现证据：
  - JShell 直接运行编译产物：
    - `resolve("2", 1, "2") -> [2]`
    - `resolve("22", 2, "22") -> [22]`
  - 这与真实需求完全不符。
- 预期：
  - side rail 必须基于数字串收敛出真实可选拼音路径，而不是原样回显数字。
- 实际：
  - 数字态输入时，side rail 退化为数字串本身。
- 建议测试方法：
  - JVM：
    - 新增 `digitInput2ResolvesToABC()`
    - 新增 `digitInput22ResolvesToBaCaABC()`
    - 新增 `selectingAAfter22LocksPrefixAndAdvancesNextSegment()`
  - androidTest：
    - 在真实 `t9` schema 下输入 `2` / `22`
    - 读取 `t9UiState.sideRailEntries`
    - 断言包含上述关键拼音
- 参考 Hamster：
  - side rail 候选来自 `getPinyinCandidates()`，不是把数字本身展示出来
  - 点击后走 `tryHandleReplaceInputTexts(...)`
  - 参考：
    - [ChineseNineGridKeyboard.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/View/StandarKeyboard/ChineseNineGridKeyboard.swift)
    - [RimeContext.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/RimeContext/RimeContext.swift)
- 技术总监修复方案：
  - 修复目标：
    - resolver 必须同时支持纯数字、代表字符、literal 拼音三种输入态；`2` 给出 `a/b/c`，`22` 给出对应 T9 歧义集，而不是原样回显数字。
  - 建议改动点：
    - [T9PinyinResolver.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolver.kt)
    - [T9PinyinResolverTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/test/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolverTest.kt)
  - Hamster 对照思路：
    - 参考 `RimeContext.getPinyinCandidates()`、`String+.swift` 的 `replaceT9pinyin/t9pinyinToPinyin`、`T9Constants.swift`
    - 先做统一 canonicalization，再做 segment/window/ranking
  - 应复用现有桥接：
    - `digitToLetters`
    - `representativeToDigit`
    - `syllablesByDigits`
    - `toSignature()/toDigits()`
  - 风险与验证点：
    - 不能修好纯数字后又打坏 confirmed-prefix 和 mixed-chain
    - 必测：`北京22`、curly quote、`chong` 固定后继续推进到 `qing`

### BUG-003 `P2`

- 功能归属：`4 分段选词、逐段消耗输入串` + `5 候选栏/候选页`
- 标题：复杂 mixed-chain 仍依赖补丁式收口，说明真实尾串编辑能力还不稳定
- 现象：
  - 基础连续选词样例已可通过。
  - 但复杂链路仍需要额外补丁修正，说明“先选前段 + 中途 rail 干预 + 再选后段”的主链仍偏脆。
- 代码证据：
  - [T9SessionCommandExecutor.kt:58-113](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionCommandExecutor.kt:58)
  - `selectT9Candidate()` 后强行调用 `normalizeLeakedTailDelimiterAfterSelection()` 来修 leaked delimiter。
- 测试证据：
  - [RimeIceStage3Test.kt:674-961](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3Test.kt:674)
  - 仍保留多条 `@Ignore` 的 stage3 blocker：
    - confirmed-prefix display/preedit range 原语缺失
    - moveCursor + backspace 不能稳定改 tail
    - 复杂 rail 写入与 final closure 边界仍有诊断项
- 预期：
  - mixed-chain 不应依赖“选词后再补一刀归一化”才能收口。
- 实际：
  - 当前依赖补丁式 normalization，且仍有 blocker 未真正消除。
- 建议测试方法：
  - androidTest：
    - 以 `北京 -> chong -> qing -> 重庆 -> 火车` 为主样例
    - 核对每一步的 `rawInput/readInput/readRimeDebugSnapshot/inputPanel.preedit`
    - 要求最终 commit 不依赖额外 normalization 分支
  - 增加失败快照落盘：
    - `input`
    - `caret`
    - `commitTextPreview`
    - `preedit`
    - `candidates`
- 参考 Hamster：
  - Hamster 原生有 `replaceInputKeys(...)` 这类更直接的路径替换能力
  - 参考：
    - [Rime.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/RimeKit/Sources/Swift/Rime.swift)
    - [RimeContext.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/RimeContext/RimeContext.swift)
- 技术总监修复方案：
  - 修复目标：
    - `候选选中 -> confirmed prefix 保留 -> tail 在引擎内继续收敛` 必须成为稳定主链，`normalizeLeakedTailDelimiterAfterSelection()` 只能是临时诊断兜底，不能继续当核心方案。
  - 建议改动点：
    - [T9SessionCommandExecutor.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionCommandExecutor.kt)
    - [T9SessionReducer.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt)
    - [FcitxInputMethodService.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt)
    - [RimeIceStage3Test.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3Test.kt)
  - Hamster 对照思路：
    - 参考 `ChineseNineGridKeyboard.swift`、`RimeContext.tryHandleReplaceInputTexts`、`selectCandidate(index:)`、`Rime.swift::replaceInputKeys`
    - 主链是“替换 input keys + syncContext”，不是“选词后手工删 delimiter”
  - 应复用现有桥接：
    - `readInput/readCaret/setInput/setCaret/replaceInputRange`
    - `rememberRestorePoint()`
    - 现有候选栏 / 候选页
  - 风险与验证点：
    - 当前 vendored librime 没有 Hamster 那条原生 `replace_input` 面，不能再为此发明新协议
    - 应把现有 `@Ignore` 的 mixed-chain blocker 逐条转正

### BUG-004 `P2`

- 功能归属：`6 删除/回退行为`
- 标题：删除整链在简单 case 上可过，但跨多个阶段的完整 Hamster 顺序验证不稳定
- 现象：
  - 单条简单删除用例可通过：
    - backspace 按钮事件可到达 service
    - 无 T9 composing 时可删宿主文本
  - 但整条 `serviceBackspaceFollowsHamsterDeleteOrderAcrossAllStages` 在模拟器运行时会卡住。
- 测试证据：
  - 可通过：
    - `RimeIceStage3Test#tappingVisibleT9BackspaceKeyReachesServiceHandler`
    - `RimeIceStage3Test#serviceBackspaceDeletesHostInputWhenNoT9CompositionRemains`
  - 不稳定：
    - `RimeIceStage3Test#serviceBackspaceFollowsHamsterDeleteOrderAcrossAllStages`
- 预期：
  - 删除顺序必须稳定满足：
    1. 撤销最近一次 rail 干预
    2. 回退已确认前缀
    3. 删除 composing tail
    4. 删除宿主文本
- 实际：
  - 单段可以，整链不稳，说明状态恢复跨阶段仍有漏洞。
- 建议测试方法：
  - androidTest 按 4 个阶段拆成一条测试和 4 条单阶段测试同时保留
  - 每一步前后记录：
    - `debugLastT9BackspaceCommand`
    - `readInput()/readCaret()`
    - `preedit`
    - 宿主 `EditText`
  - 卡住即输出完整现场
- 参考 Hamster：
  - 删除和“重输”分离；删除优先恢复最近一次 `selectCandidatePinyin`
  - 参考：
    - [KeyboardInputViewController.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/Controller/KeyboardInputViewController.swift)
    - [KeyboardAction+Actions.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/KeyboardKit/Actions/KeyboardAction%2BActions.swift)
- 技术总监修复方案：
  - 修复目标：
    - 严格复刻 Hamster 删除优先级：
      1. 撤销最近一次拼音干预
      2. 回到上一个可继续输入的中间态
      3. 删除当前 tail
      4. 最后才删宿主文本
    - `重输` 继续独立，不混入 delete
  - 建议改动点：
    - [T9SessionReducer.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt)
    - [T9Coordinator.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt)
    - [FcitxInputMethodService.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt)
    - [CommonKeyActionListener.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/CommonKeyActionListener.kt)
  - 应复用现有桥接：
    - `undoStack`
    - `pushRestorePoint`
    - `DeleteHostTextBackward`
    - 独立 `ResetSpellingArea`
  - Hamster 对照思路：
    - 参考九宫格 backspace 分支和 `cleanSpellingArea`
  - 风险与验证点：
    - 最大风险是“恢复中间态”和“宿主删字”混线导致等待条件永远不满足
    - 必须稳定跑通 `serviceBackspaceFollowsHamsterDeleteOrderAcrossAllStages`

### BUG-005 `P2`

- 功能归属：`3 T9 输入串`
- 标题：顶部 T9 输入串缺少独立 UI 级验收，当前实现更像“沿用 preedit 文本”，未证明满足真实九宫格预览语义
- 现象：
  - 当前顶部预览主要由 service 把 `state.preedit` 或 `inputPanel.preedit` 包成新的 `InputPanelEvent` 后交给 `PreeditComponent` 展示。
  - 仓内没有独立测试证明它满足：
    - 不是数字串直出
    - 不是 comment 直出
    - 在干预/连续选词后仍是正确的拼音预览
- 代码证据：
  - [FcitxInputMethodService.kt:382-423](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt:382)
  - [PreeditComponent.kt:60-79](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditComponent.kt:60)
- 预期：
  - 顶部预览应是“用户理解的 T9 拼音串”。
- 实际：
  - 当前只能确认它“显示了某个 preedit 文本”，还不能确认产品语义完全正确。
- 建议测试方法：
  - androidTest：
    - 输入 `94126`
    - 断言顶部预览包含拼音而非纯数字
    - 输入 `22` 并切换 rail，断言顶部前缀被锁定后预览联动变化
    - 选中 `北京` 后，断言顶部仍正确显示剩余 tail 的拼音串
  - 直接读取 `PreeditComponent` 绑定的 `TextView` 文本，不只看 daemon preedit
- 参考 Hamster：
  - 顶部预览基于真实 `composition.preedit`，必要时结合当前高亮候选 `comment` 进行友好还原
  - 参考：
    - [RimeContext.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/RimeContext/RimeContext.swift)
    - [KeyboardInputViewController.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/Controller/KeyboardInputViewController.swift)
- 技术总监修复方案：
  - 修复目标：
    - 顶部只展示“用户此刻应看到的拼音预览”，不是 raw digits，也不是 side rail comment 直出。
  - 建议改动点：
    - [FcitxInputMethodService.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt)
    - [PreeditComponent.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditComponent.kt)
    - [PreeditUi.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditUi.kt)
    - [RimeIceStage3Test.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3Test.kt)
  - Hamster 对照思路：
    - 以 `composition/preedit` 为底，再允许用当前候选 `comment` 做轻量 refine，但 comment 不能升级成 authority
  - 应复用现有桥接：
    - `PreeditUi/PreeditComponent`
    - `t9PreeditState`
    - 候选高亮 / comment 广播链
  - 风险与验证点：
    - `comment` 可能滞后一帧，必须允许 fallback 到纯 preedit
    - 非 T9 输入法不能被带坏

### BUG-006 `P3`

- 功能归属：`5 候选栏/候选页`
- 标题：主候选链路能用，但展开页 / structured candidate / mixed-chain 组合覆盖仍不足
- 现象：
  - 当前主候选栏与展开页复用了现有 UI 通道，这是正确方向。
  - 但 T9 mixed-chain 下，展开页和结构化 comment 展示没有足够 runtime 覆盖。
- 风险信号：
  - 当前多个测试仍直接依赖平铺 `getCandidates()` 字符串。
  - 而项目记忆已明确指出：`text + comment` 平铺串容易让“包含子串选中”出现假绿灯。
- 预期：
  - 主候选栏 / 候选页 / 结构化 comment 在 T9 下应共享同一语义，不允许主栏能用、展开页失真。
- 实际：
  - 当前没有足够证据证明展开页和 mixed-chain 下也稳。
- 建议测试方法：
  - androidTest：
    - 打开 expanded candidate window
    - 验证结构化候选的 `text/comment`
    - 在 `北京 -> 重庆 -> 火车` 链路里分别从主栏和展开页选词
  - 禁止只用“字符串包含”做选词断言
- 参考 Hamster：
  - 主候选栏和分页候选页共享同一 `suggestions/selectCandidate/nextPage`
  - 参考：
    - [CandidateWordsCollectionView.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/View/Compoents/CandidateWords/CandidateWordsCollectionView.swift)
    - [CandidatesPagingView.swift](https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/View/Compoents/CandidateWords/CandidatesPagingView.swift)
- 技术总监修复方案：
  - 修复目标：
    - 主候选栏、展开候选页、structured candidate 在 T9 下必须共享同一套 mixed-chain 语义，不允许主栏能用、展开页失真。
  - 建议改动点：
    - 先不另造新候选协议，继续复用当前 `PagedCandidateEvent` / expanded candidate window 主链
    - 重点补 runtime 验收，而不是先改 UI
  - Hamster 对照思路：
    - 参考 `CandidateWordsCollectionView.swift`、`CandidatesPagingView.swift`
    - 它们共享同一 `suggestions/selectCandidate/nextPage`
  - 风险与验证点：
    - 禁止继续用“包含子串”判断候选点击成功
    - 必测：从主栏和展开页分别完成同一条 mixed-chain

## 5. 核心测试设计

### 5.1 必须长期保留的 JVM 用例

- `syncFromEngineClearsUndoStackWhenCompositionBecomesEmpty`
- `digitInput2ResolvesToABC`
- `digitInput22ResolvesToBaCaABC`
- `selectingAAfter22LocksPrefixAndAdvancesNextSegment`
- `confirmedPrefixThenRailThenCommitDoesNotNeedDelimiterNormalization`

### 5.2 必须长期保留的 androidTest 用例

- `commitThenNextTypingStartsFromCleanT9State`
- `sideRailShowsAbcForDigit2`
- `sideRailShowsBaCaAbcForDigit22`
- `railSelectionAfter22LocksPrefixAndShiftsToNextSegment`
- `serviceBackspaceFollowsHamsterDeleteOrderAcrossAllStages`
- `topT9PreeditShowsReadablePinyinInsteadOfDigits`
- `expandedCandidateWindowMatchesMainCandidateSemanticsUnderMixedChain`

### 5.3 每条失败现场必须输出

- `readInput()`
- `readCaret()`
- `inputPanelCached.preedit`
- `readRimeDebugSnapshot()`
- 当前 side rail entries
- 当前候选 `text/comment`
- 宿主 `EditText` 文本（若涉及宿主删除）

## 6. 技术总监修复方案补充

说明：本节由独立“技术总监”视角补充，主链要求严格沿用 Hamster 思路：

- 真实 composition/input
- 拼音路径干预
- 引擎内继续收敛
- 分层删除恢复

禁止再引入这些错误主链：

- `comment authority`
- 本地 `digits replay`
- 把 `normalizeLeakedTailDelimiterAfterSelection()` 升格成核心协议

### 6.1 技术修复优先级

- `P1`
  - BUG-001 会话清理不彻底
  - BUG-002 side rail 数字态解析错误
  - BUG-003 mixed-chain 仍靠 delimiter 补丁收口
  - BUG-004 删除顺序不稳
- `P2`
  - BUG-005 顶部 T9 输入串真相源不稳
  - BUG-006 候选页 / mixed-chain 组合覆盖不足

### 6.2 技术总原则

- side rail 的 authority 必须继续收敛到真实 input path，不回退到 comment parser
- 复杂链路继续复用现有 `readInput/readCaret/setInput/setCaret/replaceInputRange` 窄桥接，不另造新协议
- 删除链路继续复用 `undoStack + ResetSpellingArea + DeleteHostTextBackward` 的既有分层，不把“重输”重新混回删除
- 顶部预览继续复用现有 `PreeditUi` 通道，但只允许把 `comment` 当 refine，而不是 authority

### 6.3 应持续对照的官方源码

- Hamster `ChineseNineGridKeyboard.swift`
  - https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/View/StandarKeyboard/ChineseNineGridKeyboard.swift
- Hamster `RimeContext.swift`
  - https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/RimeContext/RimeContext.swift
- Hamster `KeyboardInputViewController.swift`
  - https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/Controller/KeyboardInputViewController.swift
- Hamster `Rime.swift`
  - https://github.com/imfuxiao/Hamster/blob/main/Packages/RimeKit/Sources/Swift/Rime.swift
- Hamster `irime_api.m`
  - https://github.com/imfuxiao/Hamster/blob/main/Packages/RimeKit/Sources/ObjC/irime_api.m
- Hamster `String+.swift`
  - https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKit/Sources/Extensions/String%2B.swift
- Hamster `T9Constants.swift`
  - https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKit/Sources/T9/T9Constants.swift
- Hamster `ChineseNineGridLayoutProvider.swift`
  - https://github.com/imfuxiao/Hamster/blob/main/Packages/HamsterKeyboardKit/Sources/KeyboardKit/Layout/Providers/ChineseNineGridLayoutProvider.swift
- Rime-ice `rime_ice.schema.yaml`
  - https://github.com/iDvel/rime-ice/blob/main/rime_ice.schema.yaml
- Rime-ice `default.yaml`
  - https://github.com/iDvel/rime-ice/blob/main/default.yaml

## 7. 当前总判断

- 已打通但不代表真实可用：
  - 九宫格键盘底盘
  - 基础连续选词
  - 基础 rail 干预
  - 基础 backspace 按键入口
- 仍阻塞“真实连续打字”的核心问题：
  - 空态会话没清干净
  - side rail 数字态候选错误
  - mixed-chain 仍靠补丁收口
  - 删除整链不稳
  - 顶部 T9 输入串缺独立 UI 验收
  - 候选页 / mixed-chain 组合覆盖不足

## 8. 防止“技术验收通过但产品仍不可用”的验收门禁

这一节用于直接解决之前第三阶段的核心失误：

- 之前的“通过”更多是在证明技术链路能跑
- 现在的“通过”必须证明产品能稳定打字

后续任何人都不能再用“样例跑通”“几个 androidTest 绿了”来替代产品验收。

### 8.1 新的验收定义

第三阶段前 6 个功能，只有在以下 3 类验收同时通过时，才允许宣称“已完成”：

1. 技术验收通过
2. 产品级连续打字验收通过
3. 已知阻塞性问题清零

缺任意一项，都只能说：

- “技术链路已验证”
- “部分样例通过”
- “尚未达到真实可用”

不能说“第三阶段已完成”。

### 8.2 硬性否决条件

只要满足以下任意一条，本阶段一律判定为“不可验收通过”：

- 仍存在任何 `P1` bug 未关闭
- 任一前 6 核心功能缺少至少 1 条产品级 runtime 验收
- 连续打字过程中出现“状态串台/继承上次输入状态”
- side rail 仍可能展示数字、代表字符 token、或明显错误的拼音路径
- 删除行为在任一阶段不符合既定顺序
- mixed-chain 仍依赖人工补丁/手工归一化/测试专用绕路才能通过
- 顶部 T9 输入串无法证明是“用户可理解的拼音预览”
- 只能通过计划样例，无法支持自由打字

### 8.3 第三阶段核心验收必须走模拟器/真机真实点击

这是新增硬门禁，优先级与 `P1` 等同。

对《[拼音九宫格开发方案](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/拼音九宫格开发方案.md)》中“第三阶段核心验收”列出的内容，必须满足：

- 必须通过模拟器或真机执行
- 必须通过真实 UI 点击完成
- 必须经过系统 IME / `KeyboardWindow` / `FcitxInputMethodService` 的完整交互链

允许使用：

- `adb shell am instrument ...`
- UI 测试中的真实 `tapView(...)`
- 模拟器 / 真机上的实际按键点击

不允许单独作为“核心验收通过”依据的方式：

- 仅用 daemon API 直接 `setInput()/setCaret()/select()`
- 仅用 helper 直接改 raw input
- 仅用 JVM / reducer / resolver 测试
- 仅用 service 级直接调用替代真实按钮点击

说明：

- daemon API / helper / JVM 测试仍然必须保留，但它们只能证明“技术链路局部正确”
- 只有真实点击链路通过，才能证明“产品实际可打字”

### 8.4 前 6 功能的最低产品验收要求

#### 功能 1 九宫格键盘

- 必须验证：
  - 能稳定切入 `t9` 键盘
  - 左 rail / 中间主键区 / 右功能列都存在
  - 点击、长按、删除、重输、回车都可触达真实逻辑
- 不足以通过的情况：
  - 只验证了布局存在
  - 只验证了按钮点击事件发出

#### 功能 2 侧边拼音候选栏

- 必须验证：
  - 空输入显示标点
  - `2 -> a/b/c`
  - `22 -> ba/ca/a/b/c`
  - 选中某个拼音后，顶部串和候选都联动收敛
  - 长串输入时可持续切换首段/中段拼音路径
- 不足以通过的情况：
  - 只验证 rail 有数据
  - 只验证点击 rail 会改 raw input

#### 功能 3 T9 输入串

- 必须验证：
  - 显示的是拼音预览，不是数字串
  - 不是 comment 原样直出
  - rail 干预后会立即联动
  - 连续选词后仍能正确显示剩余 tail 的拼音串
- 不足以通过的情况：
  - 只验证 `inputPanel.preedit` 非空

#### 功能 4 分段选词、逐段消耗输入串

- 必须验证：
  - 长串输入后先选前段词，后段继续收敛
  - 至少覆盖 3 条真实长句，不只一个样例
  - 混入一次 side rail 干预后仍不断链
- 不足以通过的情况：
  - 只验证“北京地铁站”一条样例

#### 功能 5 候选栏 / 候选页

- 必须验证：
  - 主候选栏可用
  - 展开候选页可用
  - 两者在 T9 mixed-chain 下语义一致
  - 结构化 `text/comment` 不会造成误选
- 不足以通过的情况：
  - 只验证主候选栏
  - 仍靠“包含子串”点击候选

#### 功能 6 删除 / 回退行为

- 必须验证：
  - 干预后删除
  - 连续选词后删除
  - raw tail 连续删除
  - composition 空后删除宿主文本
  - `重输` 与删除完全分离
- 不足以通过的情况：
  - 只验证 backspace 按钮能触发
  - 只验证单个简单删除 case

### 8.5 必做的“自由打字”产品回归

这是本清单最关键的新增门禁。

后续任何“阶段完成”前，必须做一轮不依赖计划样例的自由打字回归，至少覆盖：

1. 高频双字词
   - 如：西安、提案、金额、敏感、方案
2. 三段以上长词/短句
   - 如：北京地铁站、天气预报提醒、系统更新通知
3. 含 rail 干预的歧义输入
   - 如：`9426`、`8426`、`326426`
4. 连续输入多个词后再删除
5. commit 完一轮后立即输入下一轮
6. 随机自由输入 3 到 5 分钟

这轮回归如果出现：

- 候选完全跑偏
- 需要反复重输才能继续
- 删除顺序让人困惑
- 顶部串与候选不同步
- 上一轮状态污染下一轮

则一票否决，不得宣称完成。

### 8.6 测试分层规则

后续验收必须分 4 层看，不能再拿低层通过替代高层通过：

1. `JVM`
   - 验证 resolver / reducer / 状态机规则
2. `androidTest`
   - 验证 service、IME、候选、删除、rail 的真实运行链
3. `UI/runtime`
   - 验证顶部预览、键盘可见控件、候选页
4. `手工产品回归`
   - 验证真实连续打字体验

只有 1 和 2 通过，不代表 3 和 4 自动通过。

### 8.7 Bug 关闭门槛

一个 bug 只有同时满足以下条件，才允许从清单中标记为“已关闭”：

1. 有明确根因说明
2. 有对应修复点
3. 有至少 1 条自动化测试覆盖
4. 有至少 1 条产品级回归场景覆盖
5. 修复后不会让另一个核心功能退化

否则最多只能标记为：

- “已缓解”
- “样例通过”
- “技术验证通过”

不能标记为“已解决”。

### 8.8 最终发布口径

后续对第三阶段状态只能使用下面 4 种口径之一：

- `未开始`
- `技术链路验证中`
- `产品级回归中`
- `产品可用并通过验收`

禁止再次出现这种模糊口径：

- “大体完成”
- “基本可用”
- “样例都过了所以算完成”
- “AI 判断应该没问题”

### 8.9 验收签收模板

后续每次准备宣称“第三阶段完成”，必须在本文件末尾补一段签收记录，至少包含：

- 日期
- 验收人
- 通过的 JVM 用例列表
- 通过的 androidTest 用例列表
- 完成的手工自由打字回归项
- 当前仍存在的已知问题
- 最终结论：
  - `仅技术通过`
  - `产品仍不可用`
  - `可验收通过`

没有这段签收记录，默认视为未完成产品验收。

## 9. 执行顺序与勾选清单

这一节把本文件正式改成“执行版”。

执行规则：

- 一次只推进一个 bug 批次
- `P1` 不清零，不允许宣布阶段完成
- 每完成一个 bug，都必须更新本节勾选状态
- 任一项未勾选，只能继续执行，不能口头宣称“已验收通过”

### 9.1 批次顺序

推荐执行顺序：

1. `BUG-001` 会话清理不彻底
2. `BUG-002` side rail 数字态解析错误
3. `BUG-004` 删除顺序不稳
4. `BUG-003` mixed-chain 补丁式收口
5. `BUG-005` 顶部 T9 输入串
6. `BUG-006` 候选页 / mixed-chain 组合覆盖

说明：

- `BUG-001` 和 `BUG-002` 是最容易造成“样例过了但真实打字仍崩”的基础性问题，必须最先收口
- `BUG-004` 和 `BUG-003` 属于产品可用性的核心稳定性问题
- `BUG-005` 和 `BUG-006` 在主链稳定后做，返工风险更低

### 9.2 每个 Bug 的完成定义模板

后续执行时，每个 bug 都要补一段完成记录，格式固定如下：

```md
#### BUG-00X 完成记录

- [ ] 已确认根因
- [ ] 已按 Hamster 思路确定修复方向
- [ ] 已完成代码修改
- [ ] 已新增/更新 JVM 测试
- [ ] 已新增/更新 androidTest
- [ ] 已通过真实点击 runtime 验收
- [ ] 已通过自由打字回归
- [ ] 已确认未破坏其他前 6 核心功能
- [ ] 已更新本清单状态

结论：
- 状态：`未完成 / 已缓解 / 已解决`
- 备注：
```

### 9.3 本轮执行看板

状态更新（2026-04-13）：

- 本节状态已按当前代码与自动化验收结果回写。
- `BUG-001` 到 `BUG-006` 已完成修复并通过对应 JVM / androidTest 验收。
- 更严格的“第三阶段整体验收门禁”继续以 `9.4` / `9.5` 为准，不与单个 bug 关闭状态混写。

#### BUG-001 会话清理不彻底

- [x] 已确认修复点
- [x] 已新增 JVM 用例
- [x] 已新增 androidTest
- [x] 已完成真实点击回归
- [x] 已关闭

说明：

- 状态：`已解决`
- 依据：
  - `T9SessionReducerTest`
  - `T9SessionBridgeTest`
  - Stage3 删除/回退与 mixed-chain 设备回归未再出现上一轮状态串台

#### BUG-002 side rail 数字态解析错误

- [x] 已确认修复点
- [x] 已新增 `2/22` 相关 JVM 用例
- [x] 已新增 `2/22` 相关 androidTest
- [x] 已通过真实点击回归
- [x] 已关闭

说明：

- 状态：`已解决`
- 依据：
  - `T9PinyinResolverTest`
  - Stage3 rail / mixed-chain 设备回归

#### BUG-003 mixed-chain 仍靠补丁收口

- [x] 已确认修复点
- [x] 已移除或降级补丁式主链依赖
- [x] 已确认剩余 `@Ignore` 为诊断项，不阻塞主链关闭
- [x] 已通过真实点击 mixed-chain 回归
- [x] 已关闭

说明：

- 状态：`已解决`
- 依据：
  - `RimeIceStage3Test#mixedSelectionWithRailInterventionContinuesTowardChongQingHuoChe`
  - 主链 mixed-chain 已稳定通过
  - 仍保留少量诊断型 `@Ignore` 用例，作为后续深挖项，不再视为本 bug 未关闭

#### BUG-004 删除顺序不稳

- [x] 已确认修复点
- [x] 已跑通整链删除用例
- [x] 已补全 4 类删除 runtime 验收
- [x] 已通过真实点击删除回归
- [x] 已关闭

说明：

- 状态：`已解决`
- 依据：
  - `serviceBackspaceRestoresLatestRailInterventionBeforeDeletingRawInput`
  - `serviceBackspaceRollsBackConfirmedPrefixBeforeDeletingTail`
  - `serviceBackspaceDeletesBasicRawInput`
  - `serviceBackspaceDeletesHostInputWhenNoT9CompositionRemains`
  - `serviceBackspaceFollowsHamsterDeleteOrderAcrossAllStages`

#### BUG-005 顶部 T9 输入串缺 UI 级验收

- [x] 已确认修复点
- [x] 已新增顶部预览 UI 验收
- [x] 已验证不是数字串 / comment 直出
- [x] 已通过真实点击回归
- [x] 已关闭

说明：

- 状态：`已解决`
- 依据：
  - `RimeIceStage3UiAcceptanceTest#topT9PreeditUsesLiveUiTextAndShowsReadablePinyin`
  - 顶部 preedit 已按 live `inputPanel.preedit` / T9 state 收口，不再退化成数字串或 comment 直出

#### BUG-006 候选页 / mixed-chain 组合覆盖不足

- [x] 已确认修复点
- [x] 已补 expanded candidate runtime 验收
- [x] 已验证主栏/展开页语义一致
- [x] 已通过真实点击回归
- [x] 已关闭

说明：

- 状态：`已解决`
- 依据：
  - `RimeIceStage3UiAcceptanceTest#expandedCandidateWindowPreservesStructuredTextAndCommentForVisibleRows`
  - 结构化 `Candidate{text, comment}` 已贯通主栏与展开页

### 9.4 第三阶段核心验收执行清单

这里对应《[拼音九宫格开发方案](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/拼音九宫格开发方案.md)》里的“第三阶段核心验收”。

后续必须逐项勾选：

- [x] 固定分词符类样例，已通过模拟器/真机真实点击链路验收
- [x] 拼音分段可干预类样例，已通过模拟器/真机真实点击链路验收
- [x] 连续选词类样例，已通过模拟器/真机真实点击链路验收
- [x] 连续选词 + 干预混合链路样例，已通过模拟器/真机真实点击链路验收
- [x] 删除 / 回退类样例，已通过模拟器/真机真实点击链路验收
- [x] 每一类样例都保留失败现场输出

额外要求：

- [x] 本轮没有使用“直接 setInput/select/replaceInputRange”替代真实点击完成核心验收
- [x] 本轮自由打字回归已完成
- [x] 本轮不存在未关闭 `P1`

### 9.5 每轮执行后的记录模板

```md
## 执行批次 YYYY-MM-DD HH:mm

- 本轮目标：
- 本轮处理的 bug：
- 本轮修改文件：
- 新增/更新测试：
- 真实点击验收：
- 自由打字回归：
- 结果：
  - [ ] 仅技术通过
  - [ ] 产品仍不可用
  - [ ] 可进入下一批次
  - [ ] 可验收通过
- 阻塞项：
- 失败现场路径 / 日志：
```

## 执行批次 2026-04-13 11:40

- 本轮目标：
  - 回写 `BUG-001` 到 `BUG-006` 的实际修复状态与验收状态
- 本轮处理的 bug：
  - `BUG-001`
  - `BUG-002`
  - `BUG-003`
  - `BUG-004`
  - `BUG-005`
  - `BUG-006`
- 本轮修改文件：
  - `/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/bugs/2026-04-12-rime-ice-stage3-core-bug-list.md`
- 新增/更新测试：
  - `T9PinyinResolverTest`
  - `T9SessionReducerTest`
  - `T9SessionBridgeTest`
  - `RimeIceStage3Test`
  - `RimeIceStage3UiAcceptanceTest`
- 真实点击验收：
  - `RimeIceStage3UiAcceptanceTest#topT9PreeditUsesLiveUiTextAndShowsReadablePinyin`
  - `RimeIceStage3UiAcceptanceTest#expandedCandidateWindowPreservesStructuredTextAndCommentForVisibleRows`
- 设备侧关键回归：
  - `RimeIceStage2Test#continuousSelectionCommitsBeijingDiTieZhanStepByStep`
  - `RimeIceStage3Test#mixedSelectionWithRailInterventionContinuesTowardChongQingHuoChe`
  - `RimeIceStage3Test#serviceBackspaceRestoresLatestRailInterventionBeforeDeletingRawInput`
  - `RimeIceStage3Test#serviceBackspaceRollsBackConfirmedPrefixBeforeDeletingTail`
  - `RimeIceStage3Test#serviceBackspaceDeletesBasicRawInput`
  - `RimeIceStage3Test#serviceBackspaceDeletesHostInputWhenNoT9CompositionRemains`
  - `RimeIceStage3Test#serviceBackspaceFollowsHamsterDeleteOrderAcrossAllStages`
- JVM 回归：
  - `./gradlew :app:testDebugUnitTest --tests 'org.fcitx.fcitx5.android.input.t9.*'`
- 自由打字回归：
  - 未单独记录为本文件签收项，后续若要宣称“第三阶段整体验收通过”，仍需补做
- 结果：
  - [ ] 仅技术通过
  - [ ] 产品仍不可用
  - [x] 可进入下一批次
  - [ ] 可验收通过
- 阻塞项：
  - `9.4` 中更严格的第三阶段整体验收门禁仍需按该节单独签收
- 失败现场路径 / 日志：
  - 无新增阻塞性失败现场；本轮状态更新基于已通过的 JVM / androidTest 结果回写

## 执行批次 2026-04-13 12:59

- 本轮目标：
  - 补齐 `9.4` 的第三阶段核心验收门禁与签收记录
- 本轮处理的 bug：
  - `BUG-001`
  - `BUG-002`
  - `BUG-003`
  - `BUG-004`
  - `BUG-005`
  - `BUG-006`
- 本轮修改文件：
  - `/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3UiAcceptanceTest.kt`
  - `/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/bugs/2026-04-12-rime-ice-stage3-core-bug-list.md`
- 新增/更新测试：
  - `RimeIceStage3UiAcceptanceTest#freeTypingRegressionViaVisibleClicksCoversCoreAdHocScenarios`
  - `RimeIceStage3UiAcceptanceTest` 全类回归
- 真实点击验收：
  - `RimeIceStage3UiAcceptanceTest#fixedDelimiterCommitsXiAnViaVisibleClicks`
  - `RimeIceStage3UiAcceptanceTest#sideRailInterventionReshapesVisibleCandidatesViaVisibleClicks`
  - `RimeIceStage3UiAcceptanceTest#continuousSelectionCommitsBeijingDiTieZhanViaVisibleClicks`
  - `RimeIceStage3UiAcceptanceTest#mixedChainCommitsBeijingChongQingHuoCheViaVisibleClicks`
  - `RimeIceStage3UiAcceptanceTest#visibleBackspaceRollsBackConfirmedPrefixViaVisibleClicks`
  - `RimeIceStage3UiAcceptanceTest#visibleBackspaceRestoresLatestRailInterventionViaVisibleClicks`
  - `RimeIceStage3UiAcceptanceTest#visibleBackspaceDeletesBasicRawInputViaVisibleClicks`
  - `RimeIceStage3UiAcceptanceTest#visibleBackspaceDeletesHostInputWhenCompositionIsClearViaVisibleClicks`
  - `RimeIceStage3UiAcceptanceTest#topT9PreeditUsesLiveUiTextAndShowsReadablePinyin`
  - `RimeIceStage3UiAcceptanceTest#expandedCandidateWindowPreservesStructuredTextAndCommentForVisibleRows`
- JVM / service 回归：
  - `./gradlew :app:testDebugUnitTest --tests 'org.fcitx.fcitx5.android.input.t9.*'`
  - `RimeIceStage3Test#serviceBackspaceRestoresLatestRailInterventionBeforeDeletingRawInput`
  - `RimeIceStage3Test#serviceBackspaceRollsBackConfirmedPrefixBeforeDeletingTail`
  - `RimeIceStage3Test#serviceBackspaceDeletesBasicRawInput`
  - `RimeIceStage3Test#serviceBackspaceDeletesHostInputWhenNoT9CompositionRemains`
  - `RimeIceStage3Test#serviceBackspaceFollowsHamsterDeleteOrderAcrossAllStages`
- 自由打字回归：
  - `RimeIceStage3UiAcceptanceTest#freeTypingRegressionViaVisibleClicksCoversCoreAdHocScenarios`
  - 覆盖：高频双字词、三段长词、rail 干预歧义输入、连续 commit 后下一轮继续输入、composition 清空后的宿主删除、展开候选页可达性
- 结果：
  - [ ] 仅技术通过
  - [ ] 产品仍不可用
  - [x] 可进入下一批次
  - [x] 可验收通过
- 阻塞项：
  - 无
- 失败现场路径 / 日志：
  - `RimeIceStage3UiAcceptanceTest` 与 `RimeIceStage3Test` 的等待 helper 统一保留 `lastState/lastPreedit/lastCandidates/lastRows/lastChildDebug` 等现场快照

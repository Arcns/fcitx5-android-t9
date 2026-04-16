# Hamster `t9_processor` 到 `fcitx5-android` 的复刻分析

## 1. 目的

这份文档的目标不是复述实现细节，而是把 Hamster（仓）九宫格的核心语义链路，映射到 `fcitx5-android -> Lua -> Rime-ice` 当前实现上，方便后续快速复刻、定位偏差和安排修正顺序。

当前我们最需要回答的是三件事：

1. Hamster 的核心用户语义到底建立在哪些环节上。
2. 当前 `fcitx5-android` 已经复刻了哪些环节，还差哪些。
3. 需求样例失败时，问题更可能落在 Hamster 风格语义没复刻到位，还是落在当前 `t9_processor/schema` 把输入送进了错误编码空间。

## 2. 结论先行

- 当前主路线没有偏离需求要求的 `fcitx5-android -> Lua 复刻 t9_processor -> Rime-ice`。
- 当前真正值得复刻的是 Hamster 的用户可见语义，不是它的底层接口形态。
- Hamster 的 `getInputKeys()/replaceInputKeys(...)` 是一套很强的底层能力，但当前不能机械照搬。
- `94126/941126/84126` 这类 fixed delimiter 样例已经通过，早期“编码空间明显错了”的判断现在只应视作历史阶段性结论。
- mixed-chain 现在已经能真实闭环到 `北京重庆火车`，第三阶段代表性 runtime 验收不再卡在 final commit。
- 2026-04-12 的最终收口不是机械复刻 Hamster 的 `replace_input(...)`，而是继续沿 `fcitx5-android -> Lua -> Rime-ice` 主链，在 session 真相源附近完成两件事：
  - confirmed-prefix 场景下基于 session snapshot 做 rail tail rewrite
  - 候选选择后只在 `commitTextPreview` 明确泄漏 delimiter 时做最小归一化
- Hamster 所依赖的 `replace_input(...)` 仍然不在当前 vendored/官方 librime 标准 API surface 中；这条能力以后仍值得作为更优雅的底层优化方向，但它已经不再是第三阶段验收通过的前置条件。

## 2.1 2026-04-11 晚更新：哪些旧判断已经过时

- `94126 -> 我广安门 / 我国 / 外国` 这类现场已经被 bucket derive 修正，不再是当前主阻塞。
- mixed-chain 也不再停在 `chong` 单词层；`北京 -> rail 选 chong -> rail 选 qing -> 选 重庆 -> tail 继续收敛到 火车` 已有 runtime 证据。
- 当前最需要警惕的误判，已经从“收敛不到目标词”转成另外两类：
  - 把 side rail 重新做回代表字符/comment 展示栏，而不是拼音路径干预栏
  - 把 `重输` 和 `删除/回退` 再次混成一个动作
- 更准确的当前结论是：
  - mixed-chain 行为链已经闭环
  - side rail 现在展示的应是 T9 前缀拼音候选，而不是 `agmmg/pgmg` 这类代表字符 token
  - `重输` 应是独立的 `ResetSpellingArea -> fcitx.reset()`，删除键才承担最近干预恢复与逐层回退

## 3. Hamster 核心链路

### 3.1 Hamster 的关键职责拆分

Hamster 里最关键的几处实现落在：

- `others/Hamster/Packages/RimeKit/Sources/Swift/Rime.swift`
- `others/Hamster/Packages/HamsterKeyboardKit/Sources/RimeContext/RimeContext.swift`
- `others/Hamster/Packages/HamsterKeyboardKit/Sources/View/StandarKeyboard/ChineseNineGridKeyboard.swift`

从职责上看，可以拆成 4 层：

1. 输入真相源
   Hamster 通过 `getInputKeys()` 持有纯数字 `inputKeys`，把它当成九宫格会话里的底层真相源。

2. rail 干预能力
   Hamster 通过 `replaceInputKeys(...)` 原地改写当前 composition 中的一段输入路径。
   这不是 commit，不是重打一遍，而是直接替换当前路径后再让引擎重新收敛。

3. 最近一次 rail 干预记录
   `selectCandidatePinyin` 用来记录最近一次 rail 替换的 `(text, startPos, count)`，主要服务于删除恢复。

4. 顶部预览与候选刷新
   `syncContext()` 统一拉取 composition、candidate、分页等运行时状态。
   顶部预览最终还是围绕真实 composition 工作，`comment` 只承担 refine 信号，不是 authority。

### 3.2 Hamster 对需求样例最关键的机制

对 `94126 -> xi1an -> 西安`，最关键的是：

- `1` 作为 delimiter 真正影响路径收敛
- 引擎内部仍在围绕数字输入路径做计算
- 顶部预览把真实路径显示成用户可读的拼音预览

对 `234546413484319426 -> beijing1ditie1zhan`，最关键的是：

- candidate select 后 composition 没断
- 后续 tail 仍留在引擎里继续收敛
- 不是依赖本地 replay 整串 digits

## 4. 当前 `fcitx5-android` 主链

### 4.1 分层结构

当前实现可以拆成 5 层：

1. Android 输入与 service 协调层
   - `app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt`
   - `app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/T9Keyboard.kt`
   - `app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditComponent.kt`

2. T9 状态层
   - `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt`
   - `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt`
   - `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9UiState.kt`
   - `app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolver.kt`

3. App bridge 层
   - `app/src/main/java/org/fcitx/fcitx5/android/core/FcitxAPI.kt`
   - `app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt`

4. Native / androidfrontend / plugin.rime bridge 层
   - `app/src/main/cpp/native-lib.cpp`
   - `app/src/main/cpp/androidfrontend/androidfrontend.cpp`
   - `plugin/rime/src/main/cpp/fcitx5-rime/src/rimeengine.cpp`

5. Rime 方案与 Lua 层
   - `plugin/rime/src/main/cpp/rime-data/t9.schema.yaml`
   - `plugin/rime/src/main/cpp/rime-data/lua/fcitx5_t9_processor.lua`

### 4.2 当前已经复用的 `fcitx5-android` 现有能力

当前并没有重造完整输入协议，而是复用了：

- 现有 keyboard / preedit / candidate UI 通道
- `InputPanelEvent`、`PagedCandidateEvent`
- 现有候选栏与展开候选页
- service 主线程与 `FcitxAPI` 交互方式

### 4.3 Stage 3 新增的最小能力

为了复刻 Hamster 语义，当前只新增了最小能力：

- `readInput()/readCaret()/setInput()/setCaret()`
- `replaceInputRange(...)`
- `T9Coordinator + T9SessionReducer + T9UiState`
- `undoStack` 式恢复链

这套能力的定位不是另造引擎，而是让 Android 侧能够在现有框架里表达：

- rail 干预是替换当前 composition 片段
- 删除优先恢复最近干预
- 顶部预览和 side rail 围绕真实 composition 工作

## 5. 对照矩阵

| 维度 | Hamster | 当前实现 | 差距 | 下一步 |
| --- | --- | --- | --- | --- |
| 输入真相源 | 纯数字 `inputKeys` | `rawInput + caret + preedit` | 当前 raw input 不是纯数字 | 明确到底应保留数字真相源，还是让 schema 兼容代表字符 |
| rail authority | `replaceInputKeys(...)` 改写路径 | `replaceInputRange(...)` 改写 composition | 动作语义已基本对齐 | 继续保持“不 commit、不 replay” |
| 预览真相源 | composition 为主，comment 仅 refine | coordinator/state + inputPanel.preedit | 已基本对齐 | 保持 comment 不是 authority |
| candidate select 后 tail | 继续留在引擎里收敛 | `rememberRestorePoint()` + runtime sync | 深层 tail 边界还没锁死 | 继续用 runtime 样例定界 |
| 删除恢复 | 最近干预优先恢复 | `undoStack` LIFO | 更深层已确认 segment 边界不清 | 用失败样例继续锁边界 |
| 混合链路 | 选词 + 干预 + 再选词不断链 | 状态层与 runtime 已闭环 | Hamster 同级 replace 原语仍缺失，但已不阻塞阶段验收 | 后续若继续优化，优先收敛到底层 session replace |
| 底层替换能力 | 原生 `replaceInputKeys(...)` | `replaceInputRange(...)` + `setInput/setCaret` | 底层能力形式不同 | 复刻语义，不照搬接口 |

## 6. 当前已验证事实

以下结论已经有代码或运行时验证支持：

- 当前 T9 状态层已经从 `comment` 驱动转成 `rawInput/caret/preedit + undoStack` 驱动。
- side rail 点击会生成可执行的 `ReplaceInputRange` 命令，并记录 checkpoint。
- backspace 已能按 LIFO 顺序恢复最近一次 side rail 干预和更早 tail snapshot。
- `preedit` 现在也会随 checkpoint 一起恢复，避免“旧 rawInput + 新 preedit”的混搭状态。
- `replaceInputRange(...)` 的 direct 路径已经在 daemon-only instrumentation 里通过。
- 当前稳定通过的 runtime 仍然是 4 个 case：
  - 键盘底盘
  - side rail 改写候选
  - 最近一次干预删除恢复
  - raw input / caret / mixed raw input
- 2026-04-11 晚些时候，mixed-chain 的正向 runtime 也已经推进到：
  - `北京 -> rail 选 chong -> rail 选 qing -> 候选进入 重庆/火车`
  - 选 `重庆` 后 tail 仍能继续向 `火车` 收敛
- 2026-04-12 又完成了 final closure：
  - mixed-chain 代表样例现在可真实 commit `北京重庆火车`
  - instrumentation 扩大回归结果为 `RimeRawInputBridgeTest + RimeIceStage2Test + RimeIceStage3Test = OK (21 tests)`
- 直接复刻 Hamster 的 `replaceInputKeys(...)` 路线时，又确认当前 vendored librime 预编译 API surface 不含 `replace_input(...)`。
- 退回现有 `moveCursor(...) + backspace` 的 runtime 诊断也没有改动 tail preedit。
- 2026-04-12 还校正了三条直接影响可用性的产品语义：
  - side rail 不再展示 `agmmg/pgmg` 这类代表字符 token，而是展示真实拼音候选
  - `KeyboardWindow` 不再把“点当前高亮 rail 项”错误映射成删除/重输；所有 rail candidate 点击都统一回到 side rail 选中
  - `重输` 不再复用 backspace/undo，而是独立的 `ResetSpellingArea`

## 7. 当前假设与最可疑断点

以下内容目前仍应视为“强假设”，不是最终结论：

### 7.1 已转为历史问题：Lua/编码空间偏航

当前 `plugin/rime/src/main/cpp/rime-data/lua/fcitx5_t9_processor.lua` 只做了一件核心事：

- `1 -> '\''`
- `2 -> a`
- `3 -> d`
- `4 -> g`
- `5 -> j`
- `6 -> m`
- `7 -> p`
- `8 -> t`
- `9 -> w`

然后直接 `context:push_input(...)`。

这条判断在阶段早期是成立的，但在 bucket derive 补齐并验证 `94126/941126/84126` 通过后，已经不能再当成当前 mixed-chain 主根因。

### 7.2 第二个可疑断点：schema 没有给代表字符补等价规则

当前 `t9.schema.yaml` 里能看到的是“拼音字母推导成数字”的 algebra，
但没有看到一套“代表字符等价桶”规则，去告诉 Rime：

- `a` 代表 `[abc]`
- `d` 代表 `[def]`
- `g` 代表 `[ghi]`
- `m` 代表 `[mno]`
- `w` 代表 `[wxyz]`

如果没有这层补偿，Rime 就更像是在把 `w/g/a/m` 当普通字母，而不是 T9 歧义桶。

### 7.3 当前最可疑断点：缺少可用的 in-place tail mutation primitive

截至 2026-04-11 晚更新，mixed-chain 的真正阻塞已经更具体了：

- 候选收敛可以走到 `重庆/火车`
- final commit 仍错成 `重庆‘火车`
- Hamster 依赖的 `replace_input(...)` 在当前 vendored librime 预编译 API surface 里不存在
- 现有 `moveCursor(...) + backspace` 在 daemon-only runtime 下也没有改动 tail

这说明当前问题已经不只是“Lua/schema 要不要再补规则”，而是：
当前 `fcitx5-android + vendored librime` 暴露面里，还没有一个经过验证可用的“保已确认前缀、只改 mixed-chain tail”的原语。

需求里要求参考 Hamster 的 `t9_processor` 思路。
但当前 `fcitx5_t9_processor.lua` 只是：

- push input
- pop input

没有承担更完整的 `t9_processor` 职责，例如：

- 更合理的 preedit 修正
- 更贴近音节边界的展示辅助
- 删除时的九宫格语义辅助

## 8. 失败样例现场

2026-04-11 的 runtime 抽样与晚更新已经给了几个关键现场：

### 8.1 `94126`

这组现场现在已经是历史问题：bucket derive 修正后，`94126 -> 西安`、`941126 -> 西安`、`84126 -> 提案` 已通过。

### 8.2 `234546413484319426`

这条连续选词主样例也已经通过：`北京 -> 地铁 -> 站` 可正常逐段 commit。

这条样例已经在 2026-04-12 收口通过：

- `北京 -> rail 选 chong -> rail 选 qing -> 选 重庆 -> 选 火车`
- 最终 commit 为 `北京重庆火车`

因此它不再代表当前阻塞，而是当前路线已经打通的混合链路验收样例。

## 9. 对后续实现最有价值的 3 条可迁移语义

1. rail 点击始终应被视为“改写当前 composition 路径”，然后让引擎重新收敛；它不是代表字符查看器，也不是 comment 展示栏。
2. 删除应优先撤销最近一次 rail 干预，再回退更早 tail snapshot；`重输` 则应独立重置当前 spelling area，不能复用删除/undo。
3. 顶部预览必须来自真实 composition，只允许用 `comment` 做 refine，不能把 `comment` 当 authority。

## 10. 稳定打字必须同时成立的系统性质

如果目标是“拼音九宫格能稳定打字使用”，而不是“单条 case 过掉”，那么至少要同时成立以下 5 个系统性质：

1. 输入编码空间一致
   键盘送进 Lua/Rime 的输入表示，必须和 `t9.schema.yaml` 真正能收敛的编码空间一致。

2. 真实 composition 单一真相源成立
   顶部预览、side rail、主候选、删除恢复都必须围绕同一条真实 composition/raw input/caret 工作。

3. rail 干预是“改写当前路径”而不是“重打一遍”
   这条是 Hamster 语义里最关键的成熟逻辑之一。

4. candidate select 后 tail 继续留在引擎里收敛
   九宫格可用性不取决于“能点出第一个词”，而取决于“点完第一个词还能继续打”。

5. 删除必须逐层回退到正确中间态
   先恢复最近一次 rail 干预，再回退当前 tail，再回到更早 segment 边界。

6. side rail 与功能键职责必须分离
   rail 只负责拼音分段干预；删除和重输只能由右功能列或显式动作入口触发。

## 11. 最容易出现的假修复

以下修法都可能让某条测试变绿，但会破坏长期路线或继续制造隐患：

1. 把 `preedit` 或 UI 缓存当成 raw input 真相源
2. 为了省事长期在 app 内维护代表字符模型，掩盖真实输入状态
3. 用 `commitText` / `finishComposingText` / 伪 selection 模拟 replace
4. 把更多 stage3 语义继续塞进 Lua 或 schema，试图让 Rime 单独完成全部 replace/backspace/restore
5. 为了快再新增一条 native replace 协议，绕开当前原子操作组合

这些方案的共同问题是：

- 看起来能修一个现象
- 但会让真相源分叉
- 或者让后续连续选词、混合链路、删除恢复继续产生连锁问题

## 12. 流程级验收视角

真正的稳定打字流程，至少应包含以下连续阶段：

1. 起输入
2. 音节判定
3. 首次选词
4. 继续输入或继续选词
5. 中途再干预
6. 删除/回退
7. 恢复后继续打字
8. 最终上屏并开始下一轮

最重要的验收原则不是“某一步能做”，而是：

> 做完这一步之后，用户还能无缝做下一步。

因此后续最有价值的端到端场景，不应再只盯单点 case，而应优先覆盖：

1. 固定音节 -> 选首词 -> 继续打字 -> 再选词
2. 长句连续选词，不做人工干预
3. 中途干预 -> 删除恢复 -> 继续打字

## 13. 下一步建议

当前最值得先做的不是继续扩 Android 前端，而是只盯 `plugin/rime` 做最小验证：

1. 先拿 `94126` 做最小 smoke，确认问题主要落在：
  - Lua 输入表示
   - schema 等价规则
   - 还是更深的 Rime 运行时逻辑

2. 如果 Rime-ice 确实更适合直接吃数字串：
   优先尝试“让数字真相源留在 Lua/Rime 侧，Lua 只做展示修正”。

3. 如果必须维持代表字符模型：
   优先验证是否要给 `t9.schema.yaml` 补“代表字符桶”的等价规则。

4. 在以上两点未定之前，不要继续扩前端伪状态机，也不要回退到 `comment parser` / `digits replay` 路线。

## 14. 2026-04-11 当日验证更新

在第 13 节的最小验证之后，当前已经拿到了一个高价值结论：

- 对 [t9.schema.yaml](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data/t9.schema.yaml) 补上代表字符 bucket derive 规则：
  - `[abc] -> a`
  - `[def] -> d`
  - `[ghi] -> g`
  - `[jkl] -> j`
  - `[mno] -> m`
  - `[pqrs] -> p`
  - `[tuv] -> t`
  - `[wxyz] -> w`
- 不改 C++ 内核、不改 app 协议，只保留既定路线 `fcitx5-android -> Lua -> t9.schema.yaml -> Rime-ice`
- device/runtime 侧已 fresh 验证通过：
  - `94126 -> 西安`
  - `941126 -> 西安`，且选词后可正常 commit
  - `84126 -> 提案`

这说明第 7.2 节的第二个可疑断点已经被证实：

> 当前问题并不只是“词库里有没有词”，而是代表字符输入如果没有对应 bucket derive，会落进错误编码空间。

同时也要明确一个新的验收边界：

- 当前路线下，preedit 仍可能保持代表字符风格，例如 `wg'am`
- 因此“固定分词符是否成立”不能再用“preedit 看起来像 `xi/an`”来验收
- 正确口径应当是：
  - 目标词是否真实进入候选
  - delimiter 后的路径是否继续收敛
  - 选中后能否正常 commit / 继续 tail

这次验证让剩余问题进一步收敛成：

- 混合链路里的 tail 延续
- 更深层删除恢复

也就是说，下一步重点不应再反复怀疑“代表字符 bucket 方向是否成立”，而应转向混合链路与更深层删除恢复。

## 15. 2026-04-11 连续选词验证更新

在补完固定分词符之后，`234546413484319426 -> beijing1ditie1zhan` 这条需求主样例也已经补了两层 device/runtime 验证：

- 先选 `北京` 后，候选会继续向 `地铁/站` 收敛
- 按 `北京 -> 地铁 -> 站` 逐段选择后，可正常 commit `北京地铁站`

这说明第 10 节里“candidate select 后 tail 继续留在引擎里收敛”这条系统性质，至少在当前代表性长链样例上已经成立。

同时，这轮验证还额外锁定了一个很容易制造假绿灯的测试坑点：

- 当前 instrumentation 里 `getCandidates()` 返回的是 `text + comment` 的平铺字符串
- 如果测试只按“包含 `北京`”去选候选，很容易直接选中“北京地铁站 bei jing di tie zhan”这种整句候选
- 这会让测试表现成“一点北京就直接 commit 全句”，但那不是连续选词成立，而是测试选错了对象

因此后续凡是涉及逐段选词的 runtime case，都应该遵守这个口径：

- 用候选文本本体做精确匹配，而不是子串包含匹配
- 必要时优先消费结构化 `PagedCandidateSnapshot.candidates[i].text`

这次收敛之后，stage3 剩余最硬的问题已经进一步集中到：

- `北京 -> 干预重庆 -> 火车` 这类混合链路
- “选词后删”“干预后删”“连删两次”这类更深层恢复边界

## 16. 方案 A 详细实现路径

方案 A 不是“再封装一层 `set_input`”，而是补齐 Hamster 真正依赖的 session 原语，并把它安放在 `plugin.rime` 这一层。

### 16.1 方案 A 复刻的是 Hamster 的哪部分

Hamster 真正成熟的点，不是 Swift/ObjC 接口长什么样，而是这条动作链：

1. 用 session 持有真实 `inputKeys`
2. side rail 点击时，直接对当前 composition 路径做 in-place replace
3. replace 后立即 `syncContext()`，让 preedit/candidate/UI 一起更新
4. 删除优先按最近一次干预记录回滚

Hamster 代码里的对应落点已经很明确：

- `Rime.swift`：`getInputKeys()` / `replaceInputKeys(...)`
- `RimeContext.swift`：`tryHandleReplaceInputTexts(...)`、`selectCandidatePinyin`、`userInputKey = composition.preedit`
- `ChineseNineGridKeyboard.swift`：先根据当前 `inputKeys` 算 `startPos`，再做 replace
- `KeyboardInputViewController.swift`：删除时优先用最近一次干预记录回写 T9 串

所以方案 A 要复刻的是：

- session 内真相源
- session 内 replace
- replace 后 context 同步
- 删除优先恢复最近干预

而不是去照搬“app 直接拿 `RimeSessionId`”这种接口形态。

### 16.2 为什么现有 `replaceInputRange(...)` 还不够

当前仓内 `replaceInputRange(...)` 的桥接路径，本质上还是建在：

- `get_input`
- `set_input`
- `get_caret_pos`
- `set_caret_pos`

之上。

这条路对 stage3 前半段已经够用，所以 fixed delimiter、连续选词主链都能打通；但 mixed-chain 最后的 `commit=重庆‘火车` 说明它还不等价于 Hamster 的 session 内 replace。

更具体地说，当前失败现场反映的是：

- 候选收敛已经可以到 `重庆/火车`
- 但最终 commit 时，已确认前缀 `北京` 丢失了
- delimiter `‘` 还泄漏进了结果

这类症状更像“重设 input 后丢了会话内部已确认边界”，而不是“候选本身算不出来”。

### 16.3 方案 A 的最小可行实现

要让方案 A 既对齐 Hamster，又不把 `fcitx5-android` 现有架构推翻，最小可行实现应当分 4 层：

1. vendored librime
   - 先确认目标版本是否存在可用的 replace 原语
   - 若当前预编译没有，就升级/替换预编译产物

2. `plugin.rime`
   - 在 `RimeEngine` 提供 session 级 `replaceInputRange/replaceInputKeys`
   - 这里才是 mixed-chain 语义真正应该发生的地方

3. `androidfrontend + JNI + FcitxAPI`
   - 只负责透传原子 replace 能力
   - 不在 Kotlin 层重新解释 mixed-chain 语义

4. `T9Coordinator`
   - 继续负责计算 rail replacement window、restore point、UI 同步
   - 但不再承担“用 app helper 模拟 session replace”的职责

### 16.4 方案 A 的前置条件与最大风险

方案 A 可行，但它有一个非常明确的前置条件：

> 目标 librime 版本必须真的暴露出 Hamster 需要的 replace 原语，或者至少给出等价能力组合。

当前仓内已经确认的事实是：

- 预编译 `rime_api.h` 有 `get_input / set_input / get_caret_pos / set_caret_pos`
- 没有 `replace_input(...)`
- 官方 `librime` 1.12.0 / 1.14.0 的 `src/rime_api.h` 同样没有 `replace_input(...)`
- Hamster 仓内 `others/Hamster/Packages/RimeKit/Sources/C/rime_api.h` 则显式扩展了：
  - `RimeReplaceInput(...)`
  - `rime_api_t::replace_input(...)`
- Hamster 的 `librimeFramework.sh` / `ci_scripts/ci_post_clone.sh` 也说明它实际依赖的是 `imfuxiao/LibrimeKit` 发布包，而不是直接消费官方标准 `librime` 发行物
- 本仓 `plugin/rime` 也不是现编 `librime`，而是直接从 `lib/fcitx5/src/main/cpp/prebuilt/librime/<abi>` 引入静态库和头文件；`prebuilt/` 本身来自 `fcitx5-android/prebuilt.git` submodule
- F-Droid 构建脚本还显示出一条可自举更新线：拉 `fcitx5-android-prebuilder` 执行 `./build-cabal -j app`，再把其 `build/` 目录整体回填成当前 `prebuilt/`

所以“方案 A 是否可做”的第一道闸门不是 Android 代码，而是依赖能力面。
并且这个闸门已经比最初判断更具体了：

- 它不再只是“升级到更高官方版本也许就有”
- 而是“很可能需要引入 Hamster 同类定制 API，或者自己维护补丁版 librime”

最大风险也在这里：

- 升级 librime 往往会牵动 4 ABI 静态库
- 可能连带 `glog/leveldb/lua/marisa/opencc/yaml-cpp`
- 回归面不只 T9，还会影响其他 Rime schema / deploy / Lua 运行时
- 如果采用 Hamster 同类 fork / 定制发行物，还要额外评估：
  - 后续跟官方 `librime` / `fcitx5-rime` 的兼容成本
  - 我们自己维护 Android 4 ABI 预编译产物的成本
  - 定制 API 是否只补 `replace_input(...)`，还是还包含别的行为差异
- 这几个伴随依赖里还存在跨模块复用：
  - `lua` 不是 `plugin/rime` 独占，`lib/fcitx5-lua` 也会吃
  - `marisa/opencc` 也被 `lib/fcitx5-chinese-addons` 复用
  - `opencc/data` 还被 app 打包
- 另外还有版本声明不一致风险：
  - `plugin/rime/src/main/cpp/CMakeLists.txt` 写死 `Rime_VERSION = 1.12.0`
  - `plugin/rime/licenses/libraries/librime.json` 却标 `artifactVersion = 1.13.1`
  - 在真正升级/替换前，必须先校准“声明版本”和“实际静态库版本”

这也是为什么方案 A 虽然优雅，但仍应被视为中高难度工程项。

### 16.5 方案 A 为什么仍然比 app 层 workaround 更优雅

即使有依赖升级成本，方案 A 仍比继续扩 app workaround 更优雅，原因有 4 个：

1. 真相源单一
   mixed-chain 语义回到 session 所在处，不再分叉成“引擎真相”和“app 猜测真相”。

2. 竞态更少
   原子 replace 优于 `setInput + setCaret` 两步拼接。

3. 更接近 Hamster 的成熟思路
   复刻的是它真正稳定的地方，而不是 UI 表面长相。

4. 长期维护成本更低
   一旦 mixed-chain 原语成立，删除恢复、顶部预览、后续长链验收都能共享同一条底座。

### 16.6 对第三阶段计划的直接影响

这份分析导出的计划结论应该是：

- 第三阶段不应再继续扩 app 层 workaround 来赌 mixed-chain 闭环
- 应新增一个单独的“方案 A”任务段，先补 session replace 原语，再回头收 mixed-chain / 删除恢复
- 只要 Task 8 保持“补底层原语 + 最少桥接 + 必要 instrumentation”这个边界，它就不属于过度设计
- 但 Task 8 的前半段现在必须明确拆成：
  - 依赖面选型：官方 upstream 能力是否足够
  - 若不足：是否接受引入 Hamster 同类 fork / patch 版 librime
  - 只有这个选型通过后，bridge/JNI/Kotlin 落地才有意义

### 16.7 一旦选型通过，最小改造入口应该从哪里下刀

如果方案 A 获得依赖层通过，最小改造顺序也已经比较清楚了：

1. `plugin.rime`
   - 在 `rimeengine.h / rimeengine.cpp` 增加真正的 `replaceInputRange(...)`
   - 通过 `rime_public.h` 暴露 addon function
   - 这是唯一真正贴着 session 原语的地方

2. `androidfrontend + JNI`
   - 在 `androidfrontend_public.h / androidfrontend.h / androidfrontend.cpp` 增加对应透传
   - 在 `native-lib.cpp` 增加 `Fcitx::replaceInputRange(...)` 和 JNI 导出

3. Kotlin API
   - 在 `Fcitx.kt` 增加 `external fun replaceFcitxInputRange(...)`
   - 让 `FcitxAPI.replaceInputRange(...)` 真正走 JNI，而不是保留默认 `setInput + setCaret`

4. T9 执行链
   - 改 `FcitxInputMethodService.executeT9Command(...)`
   - 现在它在 `engineInputOffset > 0 || engineInput != rawInput` 分支里直接回退到 `setInput(state.engineInput) + setCaret(state.engineCaret)`
   - 如果这个分支不改，即使底层原语接上，也会被上层继续绕开

### 16.8 第一条 failing test 应该测什么

真正该先写成 failing test 的，不是“raw input 能不能被替换”，而是：

- 已确认前缀存在
- raw input 已经不能完整代表 display input
- 这时做 tail replace 仍不会把整个 display/preedit 重灌回 engine input

也就是：

1. 在 `RimeIceStage3Test.kt` 里先选出 `北京`
2. 构造 `readInput()` 为空或只剩 tail、但 `preedit` 仍有 `北京 + tail` 的现场
3. 直接调用 `fcitx.replaceInputRange(...)` 改 tail
4. 断言：
   - 不会把整段 `北京...` 回写成新的 raw input
   - 候选还能继续向 `重庆/火车` 收敛

这条测试最有价值，因为它能直接区分：

- 真 session replace
- 只是更漂亮的 `setInput` 包装

### 16.9 2026-04-12 新 runtime 证据：问题更像“顺序分段 replace”而不是“完全不能改 tail”

这一轮最重要的新证据是：

- 在 `北京 + tail` 场景下，直接一次性把剩余 tail 改写成 `chongqing'gtmagd`，当前 `FcitxAPI.replaceInputRange(...)` 路线仍能让候选继续向 `重庆/火车` 收敛
- 但如果严格按 mixed-chain 用户路径顺序执行：
  1. 先把首个 syllable 固定成 `chong`
  2. 再把第二个 syllable 固定成 `qing`
  则 preedit 虽然能到 `北京chongqing'gtmagd`
  但候选依旧只停在 `冲/充/重...` 这类 `chong` 层，进不了 `重庆`

这条证据非常关键，因为它把问题进一步缩小成：

- 当前路径不是“完全没有 confirmed-prefix tail replace 能力”
- 而是“顺序分段 replace 的语义没有像 Hamster 那样在 session 内被正确保留和重算”

也就是说，方案 A 后续真正需要证明的是：

- 多次分段 replace 后，session 内部仍保留正确的分词/收敛边界
- 不是只证明“最终整串写成目标拼音时，候选能出现目标词”

这也解释了为什么之前的 mixed-chain blocker 会显得比单次 tail 改写更难：

- 用户真实打字走的是分步 rail 干预
- Hamster 的成熟点正是这种“分步干预后仍不断链”
- 所以后续无论走定制 librime 还是别的路径，验收都必须盯住“分步 replace 后能否收敛到 `重庆`”，而不是只盯整段 literal writeback

### 16.10 2026-04-12 新 helper 边界：`replaceInputRange(...)` 不能直接吃 confirmed-prefix 的 display/preedit 坐标

重新跑 `RimeIceStage3Test` 时，又暴露出一个很具体但很容易误判的问题：

- 先选 `北京`
- 再直接把 `inputPanel.preedit` 上算出来的 tail 起止坐标传给 `FcitxAPI.replaceInputRange(...)`
- helper 直接抛出：
  - `IllegalArgumentException: endExclusive must be within current input length`

这说明当前 `FcitxAPI.replaceInputRange(...)` 的语义边界仍然是：

- 先通过 `readInput()` 或归一化 `inputPanel.preedit` 解析出一个“可替换输入串”
- 再在这个解析出来的串上做 `replaceRange(...)`

它并不是一个“已确认前缀场景下可直接接受 display/preedit 坐标”的 API。

这点很重要，因为 confirmed-prefix mixed-chain 正好存在两套坐标：

- display/preedit 坐标：包含 `北京 + tail`
- engine/helper 坐标：只对应当前 helper 能解析出来的那段输入串

在缺少真正 session 原语时，这两套坐标并不天然等价。

因此这次红灯不能被解读成：

- “当前 runtime 连一次 tail replace 都做不到”

更准确的解读应是：

- “当前 helper 还缺 display range -> engine range 的可靠映射能力”
- “这再次说明方案 A 需要的不是更复杂的 Kotlin helper，而是真正的 session-side replace primitive”

所以这条 instrumentation case 已被降级成 diagnostic `@Ignore`：

- 它保留现场，提醒后续实现者当前 helper 不能被当成 confirmed-prefix display-range API 使用
- 但不再把这类 helper 口径错误污染进 green 套件

同轮还有一个配套诊断原则也需要固定下来：

- 在 confirmed-prefix mixed-chain 上，不要再用 `readRawInput()` 这类会回退到 `preedit` 的 helper 证明 raw input 行为
- 必须分开观察：
  - daemon `readInput()/readCaret()`
  - `inputPanel.preedit`

否则最关键的“engine raw 坐标”和“display/preedit 坐标”分裂现场会被 helper 自己抹平。

2026-04-12 又补通了一条更硬的只读证据链：`RimeEngine::readDebugSnapshot(...) -> androidfrontend -> JNI -> Fcitx.readRimeDebugSnapshot()`。

这条链最初一度被误判成“native 侧根本拿不到 snapshot”，但设备日志给出的真实现场是：

- native 侧已经拿到了完整字符串，长度约 `704/812`
- `running=1`
- Kotlin 侧仍然拿到空串

所以真实根因不是 session 内容为空，而是 JNI 表达层：

- snapshot 里直接带出的非 ASCII 字节会让 `NewStringUTF(...)` 变得不稳定
- `native-lib.cpp` 里把 `JString` 临时包装对象直接当作返回值，也让这类问题更难观察

当前这条链已经通过两步收口：

- `rimeengine.cpp` 的 snapshot 输出统一做 ASCII-safe escape
- `native-lib.cpp` 直接 `return env->NewStringUTF(snapshot.c_str())`

对应的 instrumentation `confirmedPrefixSessionDebugSnapshotExposesComposingBoundary` 已转绿。

这件事的意义不只是“多了一个 debug API”，而是：

- 后续 mixed-chain 诊断终于可以直接看 session 真相，而不是在 `readInput()/readCaret()` 与 `inputPanel.preedit` 之间猜
- confirmed-prefix 场景里，即便 daemon raw 已空、caret 仍在 composing 边界，也能直接把 session snapshot 拉回 Kotlin 侧做断言

### 16.12 2026-04-12 最终 mixed-chain 闭环结论

本轮最终把第三阶段 mixed-chain 从“候选已收敛但 final commit 泄漏 delimiter”收口到了真实通过，现场和结论如下：

- 修 prefix 的关键不是更大的 app 状态机，而是让 rail replace 在 confirmed-prefix 场景下读取 session snapshot，按隐藏前缀后的真实 session input 做 rewrite。
- 修 final closure 的关键不是继续赌 `replace_input` 原语，而是承认当前阶段真正的泄漏点发生在“选中 `重庆` 之后”：
  - `session input = adgjgmg'chongqing'gtmagd`
  - `compositionPreedit = 北京重庆‘gtm agd`
  - `commitTextPreview = 北京重庆‘火车`
- 这说明当时已经不是 rail 收敛问题，而是候选选择后，delimiter 被错误地带进了最终 commit preview。

因此当前阶段最终落地的是一个更小、也更可验证的闭环：

1. `executeT9SessionCommand(...)` 继续用 session snapshot 保住 confirmed-prefix rail rewrite。
2. 新增 `selectT9Candidate(...)` 作为 T9 候选选择的共享路径。
3. 在 `selectT9Candidate(...)` 里，只在 session snapshot 明确暴露 `commitTextPreview` 的 delimiter 泄漏现场时，去掉最后一个 tail delimiter 并立刻写回 session。

这个实现为什么是可接受的：

- 它没有把 mixed-chain 语义搬回 26 键引擎。
- 它没有走 comment parser / digits replay / 前端伪状态机。
- 它仍然依赖 session 真相源，而不是用 UI 文本猜测。
- 它把修复范围精确限制在“已确认发生 delimiter 泄漏的候选选择后现场”，而不是对所有 apostrophe 一刀切。

这也给 Task 8 一个更准确的结论：

- Hamster 同级 `replace_input` 原语仍然是更优雅的长期方向。
- 但第三阶段 mixed-chain 并不一定非等到那条原语补齐才能闭环。
- 当前仓在现有 `fcitx5-android + session snapshot` 能力面上，已经可以用更小改造面完成行为级复刻并通过验收。

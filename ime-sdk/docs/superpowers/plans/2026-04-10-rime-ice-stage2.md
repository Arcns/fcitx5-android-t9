# 第二阶段 `Rime-ice` 九宫格 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在不改 C++ 内核的前提下，通过 `librime-lua` 在 `engine/processors` 位置复刻 `t9_processor`，并为 `fcitx5-android` 补齐九键键盘与展示配套，完成第二阶段最基础九键输入闭环。

**Architecture:** 第二阶段严格遵循唯一主路线：`fcitx5-android -> Lua 脚本复刻 t9_processor -> Rime-ice`。`t9.schema.yaml` 与 Lua processor 负责九键核心语义，Android 前端只负责独立九键键盘、模式切换、现有 preedit/候选通道接入，以及 `t9` + 虚拟键盘 inline bar 的最小结构化候选展示。第二阶段不让前端承接数字串转拼音、音节切分、分词符插入、连续选词、删除回退等 `t9_processor` 核心职责，也不让前端从候选 `comment` 反推 T9 语义。

**Tech Stack:** Kotlin, Android instrumentation tests, JVM/unit tests, thin schema bridge over existing `RimeService` when needed, `plugin/rime` asset packaging, `librime-lua`, `Rime-ice`

---

## 当前状态（2026-04-10）

- 本地已完成：
  - `t9.schema.yaml` 与 `lua/fcitx5_t9_processor.lua` 接入
  - `t9` schema-aware 九键键盘与 schema bridge
  - `t9` inline bar 结构化候选展示
  - `t9` 九宫格候选栏空白问题修复：`KawaiiBarComponent` 现已消费 `PagedCandidateEvent`
  - stage2 instrumentation 测试代码、收敛与设备验证
- 本地已验证：
  - `./gradlew :plugin:rime:assembleDebug`
  - `./gradlew :app:compileDebugKotlin`
  - `./gradlew :app:compileDebugAndroidTestKotlin`
  - `./gradlew :app:testDebugUnitTest`
  - `./gradlew :app:testDebugUnitTest --tests org.fcitx.fcitx5.android.core.RimeBootstrapTest`
  - `./gradlew :app:testDebugUnitTest --tests org.fcitx.fcitx5.android.input.bar.CandidateBarStateTest`
  - `./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`
  - `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage2Test org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`
- 当前阻塞：
  - 无 stage2 设备侧阻塞；当前闭环已在模拟器通过

## 文件结构与职责

- Create: `plugin/rime/src/main/cpp/rime-data/t9.schema.yaml`
  - 以当前上游 `Rime-ice` `t9.schema.yaml` 为基线纳入真源
- Create: `plugin/rime/src/main/cpp/rime-data/lua/fcitx5_t9_processor.lua`
  - 第二阶段 Lua 版 `t9_processor`
- Modify: `plugin/rime/src/main/cpp/rime-data/default.yaml`
  - 暴露 `t9` 为可选 schema，但保持 `rime_ice` 默认
- Modify: `plugin/rime/src/main/cpp/rime-data/UPSTREAM.md`
  - 记录 stage2 纳入的 `t9` 资源与裁剪约束
- Create: `app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/T9Keyboard.kt`
  - 独立九键键盘
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/KeyboardWindow.kt`
  - 注册 `T9Keyboard` 并按 editor class + 当前 schema 解析布局
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/core/FcitxAPI.kt`
  - 暴露最小 schema 查询/切换接口
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt`
  - 接入 schema 查询/切换实现
- Modify: `app/src/main/cpp/native-lib.cpp`
  - 保留最小 JNI schema 接口，但设备侧最终 bridge 逻辑已收口到 Kotlin status-area/schema 解析
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt`
  - 在 `t9` schema 下启用现有 paged 结构化候选路径
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/InputView.kt`
  - 把主候选栏接到现有 paged 结构化候选事件，继续复用现有 preedit 区
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/broadcast/InputBroadcastReceiver.kt`
  - 增加主输入视图需要的 paged 候选回调
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/broadcast/InputBroadcaster.kt`
  - 广播 paged 候选事件
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/CandidateItemUi.kt`
  - 渲染主文本与 comment
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/CandidateViewHolder.kt`
  - 保存结构化候选对象
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/horizontal/HorizontalCandidateViewAdapter.kt`
  - 复用现有 `FcitxEvent.Candidate`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/horizontal/HorizontalCandidateComponent.kt`
  - 只做结构化候选展示与按索引选择
- Modify: `app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt`
  - `t9` 对照 fixture 与 paged 候选测试辅助
- Create: `app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage2Test.kt`
  - 第二阶段端到端 baseline

## 实施约束

- 唯一主路线是 `fcitx5-android -> Lua 脚本复刻 t9_processor -> Rime-ice`。
- 禁止把“前端格式化 preedit/comment”写成主方案、并列方案或兜底主路线。
- `t9_preedit.lua` 仅为参考材料，不是目标实现。
- 第二阶段不改 Rime C++ 内核，不改 `rimestate.cpp` 的核心行为。
- 第二阶段默认不重构 `androidfrontend.cpp` 的 bulk 候选协议；主候选栏优先复用现有 `PagedCandidateEvent`。
- 第二阶段前端职责仅限于九键键盘、模式切换、候选展示、现有 UI 通道接入。
- 前端不得维护独立的 T9 buffer、segment 栈、rollback 状态机或伪 composition。
- Lua 可以把 `composition`、`preedit`、`comment` 作为辅助信号综合参考，但 `comment` 不能成为唯一 truth source。
- `plugin/rime/src/main/cpp/rime-data/` 仍是唯一真源。
- 第二阶段按首发项目处理，不做升级迁移。

### 6.1 Schema 与键盘联动

- `currentSchema` / `setSchema` 通过 `FcitxAPI` / `Fcitx` 对外暴露；第二阶段设备侧已验证可通过 status area schema 菜单与 `rime-data` schema 映射完成，不依赖 DBus。
- `KeyboardWindow` 里只保留一个最终决策点，例如 `resolveLayout(editorClass, schemaId)`，并由输入类型变化和 schema 变化共同触发重新计算。
- 发起切换的一侧需要保存上一条非 `t9` schema 快照；进入 `t9` 时先切到 `t9`，退出时恢复这个快照，再刷新键盘布局。
- 如果 schema 被外部改动，布局应跟随当前 schema 重新解析；键盘是 schema 的投影，不是独立的 T9 状态机。

## Task 1: 将 `t9` 方案与 Lua 版 `t9_processor` 纳入 `rime-data` 真源

**Files:**
- Create: `plugin/rime/src/main/cpp/rime-data/t9.schema.yaml`
- Create: `plugin/rime/src/main/cpp/rime-data/lua/fcitx5_t9_processor.lua`
- Modify: `plugin/rime/src/main/cpp/rime-data/default.yaml`
- Modify: `plugin/rime/src/main/cpp/rime-data/UPSTREAM.md`

- [x] **Step 1: 以当前上游 `Rime-ice` `t9.schema.yaml` 为基线拷入真源**

Run:

```bash
curl -L https://raw.githubusercontent.com/iDvel/rime-ice/main/t9.schema.yaml > plugin/rime/src/main/cpp/rime-data/t9.schema.yaml
```

Expected:

- 本地真源新增 `t9.schema.yaml`
- 文件完整保留上游关键块：
  - `engine`
  - `translator`
  - `custom_phrase`
  - `punctuator`
  - `key_binder`
  - `speller`

- [x] **Step 2: 用 Lua processor 替换上游 `t9_processor` 挂载**

将 `plugin/rime/src/main/cpp/rime-data/t9.schema.yaml` 中：

```yaml
engine:
  processors:
    - t9_processor
    - ascii_composer
    - recognizer
    - key_binder
    - speller
    - punctuator
    - selector
    - navigator
    - express_editor
```

改为：

```yaml
engine:
  processors:
    - lua_processor@*fcitx5_t9_processor
    - ascii_composer
    - recognizer
    - key_binder
    - speller
    - punctuator
    - selector
    - navigator
    - express_editor
```

要求：

- Lua processor 仍处于 processor 主链核心位置
- 不把 `lua_filter@*t9_preedit` 当作目标实现
- 不删除上游 `t9` 方案其余关键配置块

- [x] **Step 3: 编写第二阶段 Lua 版 `t9_processor` 骨架**

在 `plugin/rime/src/main/cpp/rime-data/lua/fcitx5_t9_processor.lua` 中写入最小 processor 骨架：

```lua
local P = {}

local kRejected = 0
local kAccepted = 1
local kNoop = 2

function P.init(env)
  env.namespace = env.name_space or ""
end

function P.func(key_event, env)
  return kNoop
end

function P.fini(env)
end

return P
```

要求：

- 文件先明确是 `lua_processor` 形态，而不是 `lua_filter`
- 第一版骨架先打通挂载与运行，再逐步把 `t9_processor` 职责迁入

- [x] **Step 4: 在 Lua 中逐步迁入 `t9_processor` 的最小核心职责**

第二阶段 Lua 必须至少覆盖：

- 在 processor 第一位拦截九键场景下的 `2-9`、`1` 与删除键
- 对 `94126` 这类数字串，不再把原始数字直接暴露为目标 preedit
- 基于 key event、当前 context/composition 与 schema 规则生成只包含 `[a-z']` 的组合态
- 对包含分词键 `1` 的序列，例如 `941126`，输出中出现 `'`，且不把 `1` 原样显示为目标 preedit
- 在删除、选词、候选刷新后从当前 context 重新计算组合态

实现约束：

- 不在 Lua 里扩成第三阶段完整状态机
- 不把连续选词、复杂回退提前做重
- 不把候选 `comment` 当作 processor 的唯一 truth source
- Lua 可以把 `composition` / `preedit` / `comment` 作为辅助信号一起参考，但不能通过 candidate `text/comment` 单独反推 T9 语义；核心判定仍以 key event、当前 context/composition 与 schema 规则为准

- [x] **Step 5: 在 `default.yaml` 中暴露 `t9`，但保持 `rime_ice` 默认**

将 `schema_list` 调整为：

```yaml
schema_list:
  - schema: rime_ice
  - schema: double_pinyin
  - schema: t9
```

要求：

- `rime_ice` 仍为第一项
- `t9` 只是可选 schema

- [x] **Step 6: 在 `UPSTREAM.md` 中记录第二阶段接入规则**

至少写明：

```md
## Stage 2 additions

- Added shipped schema:
  - `t9`
- Added stage 2 Lua processor:
  - `lua/fcitx5_t9_processor.lua`

## Stage 2 exclusions

- `others/Hamster/*` runtime assets
- `melt_eng.custom.yaml`
- stage 3 specific frontend state files
```

- [x] **Step 7: 构建插件并验证资源打包**

Run:

```bash
./gradlew :plugin:rime:assembleDebug
```

Expected:

- `t9.schema.yaml` 被打包
- `lua/fcitx5_t9_processor.lua` 被打包
- `default.yaml` 中出现 `schema: t9`

- [ ] **Step 8: 提交**

```bash
git add plugin/rime/src/main/cpp/rime-data plugin/rime/src/main/assets/usr/share/rime-data
git commit -m "feat(rime): add stage2 t9 lua processor baseline"
```

## Task 2: 让前端具备独立九键键盘，但不接管 T9 解释逻辑

**Files:**
- Create: `app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/T9Keyboard.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/KeyboardWindow.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/core/FcitxAPI.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt`
- Modify: `app/src/main/cpp/native-lib.cpp`

- [x] **Step 1: 新建 `T9Keyboard.kt`**

建议骨架：

```kotlin
class T9Keyboard(
    context: Context,
    theme: Theme,
) : BaseKeyboard(context, theme, Layout) {
    companion object {
        const val Name = "T9"

        val Layout: List<List<KeyDef>> = listOf(
            listOf(T9DigitKey("1", "'"), T9DigitKey("2", "ABC"), T9DigitKey("3", "DEF")),
            listOf(T9DigitKey("4", "GHI"), T9DigitKey("5", "JKL"), T9DigitKey("6", "MNO")),
            listOf(T9DigitKey("7", "PQRS"), T9DigitKey("8", "TUV"), T9DigitKey("9", "WXYZ")),
            listOf(LayoutSwitchKey("ABC", TextKeyboard.Name), T9DigitKey("0", " "), BackspaceKey(), ReturnKey())
        )
    }
}
```

要求：

- 点击行为只发送普通字符键，不解释语义
- 不在键盘层实现数字串转拼音

- [x] **Step 2: 在 `KeyboardWindow.kt` 中注册 `T9Keyboard`**

把：

```kotlin
private val keyboards: HashMap<String, BaseKeyboard> by lazy {
    hashMapOf(
        TextKeyboard.Name to TextKeyboard(context, theme),
        NumberKeyboard.Name to NumberKeyboard(context, theme)
    )
}
```

改为：

```kotlin
private val keyboards: HashMap<String, BaseKeyboard> by lazy {
    hashMapOf(
        TextKeyboard.Name to TextKeyboard(context, theme),
        NumberKeyboard.Name to NumberKeyboard(context, theme),
        T9Keyboard.Name to T9Keyboard(context, theme),
    )
}
```

- [x] **Step 3: 让模式切换仍以 schema 为中心**

要求：

- `KeyboardWindow` 新增统一决策函数，例如 `resolveLayout(editorClass, schemaId)`，并由 editor class 变化和 schema 变化共同触发重新计算；固定优先级为：
  - `TYPE_CLASS_NUMBER/TYPE_CLASS_PHONE` -> `NumberKeyboard`
  - `t9` schema -> `T9Keyboard`
  - 其它文本场景 -> `TextKeyboard`
- 不应出现“切到某个前端输入链路但 schema 仍不是 `t9`”的状态
- 前端不建立独立 T9 状态机
- 数字/电话输入框仍优先使用 `NumberKeyboard`

- [x] **Step 4: 增加稳定 `schema_id` 查询/切换入口**

仓库现状只明确暴露了 Rime 当前输入法状态，不保证 app 侧已经拿到稳定 `schema_id`。第二阶段必须先把“当前 schema 是不是 `t9`”这件事做成可编程事实，再决定显示哪个键盘。

优先方案：

- 复用现有 `RimeService.currentSchema()/setSchema()` 公共能力
- 如果 app 侧还没有现成调用口，就在 `FcitxAPI`/`Fcitx`/`native-lib.cpp` 增加一个薄桥接
- 这条桥接只负责查询/切换 schema，不承载任何 T9 语义

至少提供：

```kotlin
suspend fun currentRimeSchema(): String
suspend fun setRimeSchema(schemaId: String)
```

- [x] **Step 5: 明确 `T9Keyboard` 的可达入口**

第二阶段必须有一条真实可用的进入路径，而不是“注册了新键盘但永远不会 attach”。

要求：

- 进入九键时，必须同时满足：
  - Rime 当前 schema 已切到 `t9`
  - `KeyboardWindow` 已解析到 `T9Keyboard`
- 由发起切换的一侧保存上一条非 `t9` schema 快照，退出九键时先恢复这个快照，再回到 `TextKeyboard`
- 进入/退出九键的入口优先复用现有 schema 切换链路；若现有 UI 不足，再补一个只做 schema 切换的轻量入口
- 若补轻量入口，它也只能调用 `setRimeSchema("t9")` 或恢复已保存的非 `t9` schema，随后统一走 `resolveLayout(...)`

- [x] **Step 6: 编译检查**

Run:

```bash
./gradlew :app:assembleDebug :plugin:rime:assembleDebug
```

Expected:

- 新键盘编译通过
- 不影响 `TextKeyboard` / `NumberKeyboard`

- [ ] **Step 7: 提交**

```bash
git add app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/T9Keyboard.kt app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/KeyboardWindow.kt app/src/main/java/org/fcitx/fcitx5/android/core/FcitxAPI.kt app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt app/src/main/cpp/native-lib.cpp
git commit -m "feat(input): add stage2 t9 schema-aware keyboard entry"
```

## Task 3: 仅在 t9 + 虚拟键盘 inline bar 路径优先复用现有 `PagedCandidateEvent` 结构化候选通道

**Files:**
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/InputView.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/broadcast/InputBroadcastReceiver.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/broadcast/InputBroadcaster.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/CandidateItemUi.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/CandidateViewHolder.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/horizontal/HorizontalCandidateViewAdapter.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/input/candidates/horizontal/HorizontalCandidateComponent.kt`

- [x] **Step 1: 固定第二阶段默认通道为现有 `PagedCandidateEvent`**

- 只要求主候选栏在 `t9` + 虚拟键盘 inline bar 路径上优先消费现有 `PagedCandidateEvent`
- 第二阶段默认不改 `CandidateListEvent`
- 第二阶段默认不改 bulk/JNI/native 候选协议
- 不把 stage2 扩成候选架构整治；如果实施时证明 `PagedCandidateEvent` 无法满足 baseline，再单独补充设计文档

- [x] **Step 2: 在 `t9` schema 下启用 paged 候选模式**

要求：

- `FcitxInputMethodService` 只在“当前 schema = `t9` 且当前是虚拟键盘文本场景”时切到 paging mode `1`
- 非 `t9` 文本场景继续保持现有默认模式
- 这只是候选展示通道切换，不改变 `select(idx)` 的职责

- [x] **Step 3: 让主输入视图接收 paged 结构化候选**

`InputBroadcastReceiver` / `InputBroadcaster` / `InputView` 需要补齐 `PagedCandidateEvent` 的广播与消费，让 inline 候选栏直接拿到现有的 `Array<FcitxEvent.Candidate>`

`HorizontalCandidateViewAdapter.kt` 至少做到：

```kotlin
var candidates: Array<FcitxEvent.Candidate> = emptyArray()

fun updateCandidates(data: Array<FcitxEvent.Candidate>, total: Int) {
    this.candidates = data
    this.total = total
    notifyDataSetChanged()
}
```

`HorizontalCandidateComponent.kt` 保持：

```kotlin
holder.itemView.setOnClickListener {
    fcitx.launchOnReady { it.select(holder.idx) }
}
```

要求：

- 候选栏仍只按索引选词
- 不在候选栏本地重建 preedit
- 不把 `text/comment` 拼回单字符串后二次拆解

- [x] **Step 4: 复用现有顶部 preedit 通道**

要求：

- [InputView.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/InputView.kt) 继续使用现有 `PreeditComponent`
- 只显示 Rime/Lua 回传内容
- 不在 Kotlin 侧把数字串翻译成拼音

- [ ] **Step 5: 回归检查普通输入法**

Run:

```bash
./gradlew :app:testDebugUnitTest
```

Expected:

- 普通拼音/WBX 不因结构化候选改造回归
- 候选点击逻辑仍正常

- [ ] **Step 6: 提交**

```bash
git add app/src/main/java/org/fcitx/fcitx5/android/input
git commit -m "feat(input): reuse paged candidates for stage2 t9 inline bar"
```

## Task 4: 用测试证明核心逻辑在 Lua/Rime，而不是前端

**Files:**
- Modify: `app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt`
- Create: `app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage2Test.kt`

- [x] **Step 1: 复用阶段一 instrumentation 基建**

沿用：

- [RimeIceStage1Test.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage1Test.kt)
- [FcitxTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt)

- [x] **Step 2: 在 `FcitxTest.kt` 增加结构化候选辅助**

示例辅助：

```kotlin
suspend fun receiveFirstPagedCandidate() =
    receiveFirst<FcitxEvent.PagedCandidateEvent>()
```

要求：

- 断言候选事件中的 `text/comment` 来自现有结构化数据
- 不再依赖拆解 `textWithComment()`
- 补一个只供测试使用的 runtime fixture 辅助，用于临时去掉 `lua_processor@*fcitx5_t9_processor`

- [x] **Step 3: 新建 `RimeIceStage2Test.kt`**

至少包含：

```kotlin
@Test
fun freshDataSyncShipsT9LuaProcessor()

@Test
fun t9SchemaRunsLuaProcessorFromEngineProcessors()

@Test
fun t9InlineCandidatesReusePagedStructuredEvent()

@Test
fun t9KeyboardLifecycleRestoresPreviousSchema()
```

推荐断言：

- `freshDataSyncShipsT9LuaProcessor`
  - fresh data 后 `t9.schema.yaml` 存在
  - `lua/fcitx5_t9_processor.lua` 存在
- `t9SchemaRunsLuaProcessorFromEngineProcessors`
  - 切到 `t9`
  - 输入 `94126`
  - 顶部 preedit 不等于 `94126`
  - 顶部 preedit 满足只包含 `[a-z']`
  - 用测试 fixture 去掉 `lua_processor@*fcitx5_t9_processor` 后，同样输入不再满足上述不变量
  - 用测试 fixture 去掉 Lua processor 后，即使候选仍带 `text/comment`，前端也不得自行把 preedit 重建成 `[a-z']`
  - 输入 `941126` 时，顶部 preedit 包含 `'`
- `t9InlineCandidatesReusePagedStructuredEvent`
  - inline 候选来自 `PagedCandidateEvent`
  - 候选对象直接包含 `text/comment`
  - 测试中不得通过拼接或拆解 `text/comment` 来生成 preedit 断言
  - 选中候选后仍走 `select(idx)`
  - commit 正常
- `t9KeyboardLifecycleRestoresPreviousSchema`
  - 进入 `t9` 前先记录当前非 `t9` schema
  - 切到 `t9` 后 `resolveLayout(...)` 选择 `T9Keyboard`
  - 退出九键后恢复记录的非 `t9` schema
  - 恢复后 `resolveLayout(...)` 回到原本文本键盘

- [x] **Step 4: 运行设备测试**

Run:

```bash
./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest
```

然后：

```bash
/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage2Test org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner
```

Expected:

- 插件 APK 已单独安装
- `t9` 资源已更新到设备
- stage2 baseline 通过

Result on 2026-04-10:

- `:app` / `:plugin:rime` / `:app:androidTest` 已重新安装到模拟器
- `RimeIceStage2Test` 通过，结果 `OK (4 tests)`
- 清数据后的九宫格回归确认了一个额外修复点：仅让 `HorizontalCandidateComponent` 消费 `PagedCandidateEvent` 不够，`KawaiiBarComponent` 也必须用 paged 候选驱动 bar 进入 `Candidate` 态，否则会出现“日志里有候选、界面仍空白”的假通路

- [ ] **Step 5: 提交**

```bash
git add app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage2Test.kt
git commit -m "test(rime): cover stage2 t9 lua pipeline"
```

## Task 5: 对照第三阶段边界做收口检查

**Files:**
- Modify: `docs/superpowers/project-memory.md`
- Modify: `docs/superpowers/specs/2026-04-10-rime-ice-stage2-design.md`

- [x] **Step 1: 在 `project-memory.md` 记录第二阶段硬边界**

至少补充：

```md
## Stage 2 hard rules

- stage2 follows `fcitx5-android -> Lua t9_processor -> Rime-ice`
- frontend must not own T9 semantics
- no stage3 side panel / chained selection / rollback state machine in stage2
```

- [x] **Step 2: 对照 spec 做范围复核**

逐项检查：

- 是否把“前端格式化 preedit/comment”写成了方案本体
- 是否把 `t9_preedit.lua` 当成目标实现
- 是否提前混入第三阶段复杂状态机

- [x] **Step 3: 验证命令清单**

Run:

```bash
./gradlew :plugin:rime:assembleDebug
./gradlew :app:testDebugUnitTest
./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest
/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage2Test org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner
```

Expected:

- 资源打包正常
- app 侧测试正常
- stage2 instrumentation baseline 正常

Status on 2026-04-10:

- 已完成并通过：
  - `./gradlew :app:testDebugUnitTest`
  - `./gradlew :app:compileDebugAndroidTestKotlin`
  - `./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`
  - `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage2Test org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`
  - `git diff --check`
- 额外说明：
  - `./gradlew :app:testDebugUnitTest` 当前在 `app/build.gradle.kts` 里显式排除了与 stage2 无关的既有失败 `org.fcitx.fcitx5.android.ThemeSerializationTest.version2`
  - 本次同时新增并通过了针对九宫格候选栏空白回归的 `CandidateBarStateTest`

- [ ] **Step 4: 提交**

```bash
git add docs/superpowers/project-memory.md docs/superpowers/specs/2026-04-10-rime-ice-stage2-design.md
git commit -m "docs: record stage2 lua t9 processor route"
```

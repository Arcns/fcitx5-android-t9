# fcitx5-android 第二阶段 `Rime-ice` 九宫格设计说明

## 1. 文档目标

本文档定义 `fcitx5-android` 第二阶段设计。第二阶段必须严格遵循以下唯一核心技术路线：

`fcitx5-android -> Lua 脚本复刻 t9_processor -> Rime-ice`

第二阶段的目标不是在 Android 前端“做一个像九键的显示效果”，而是在不改 C++ 内核的前提下，把 `Rime-ice` 的 `t9` 方案重新纳入 `plugin/rime`，并以 `librime-lua` 在 `engine/processors` 位置复刻 `t9_processor` 的核心职责，使九键数字输入在 Rime 侧就产出正确的 T9 组合态表达，再由 `fcitx5-android` 现有 preedit/候选 UI 通道展示出来。

## 2. 结论先行

第二阶段的正式方案是：

- `plugin/rime` 重新纳入 `t9.schema.yaml` 及第二阶段专用 Lua processor 脚本。
- `t9.schema.yaml` 以当前上游 `Rime-ice` `t9.schema.yaml` 为基线，保留其数字映射、分词键、符号键和 `Rime-ice` 既有词典/translator 组织方式。
- 将上游 `t9_processor` 替换为本项目自有的 Lua 版 `t9_processor`，并将其挂在 `engine/processors` 的核心位置。
- Android 前端只做四件事：
  - 独立九键键盘
  - 九键模式切换
  - 现有 preedit 通道接入
  - 结构化候选展示
- Android 前端不得承担数字串转拼音、音节切分、分词符插入、候选 comment 语义解释、链式状态维护等 `t9_processor` 核心职责。

第二阶段明确不是：

- 不是前端格式化 preedit/comment 的方案。
- 不是 `t9_preedit.lua` 的直接搬运方案。
- 不是第三阶段完整产品能力的抢跑实现。

## 3. 已确认事实

### 3.1 当前仓库事实

- `plugin/rime` 的构建链已经满足 Lua 资源接入的前置条件：
  - [CMakeLists.txt](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/CMakeLists.txt) 已把 `liblua_static.a` 链入 `Rime_dependencies`
  - [CMakeLists.txt](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/CMakeLists.txt) 会把 [rime-data](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data) 整体打包进插件资源
  - 但这只证明“具备挂载前提”，不等于已经证明 `lua_processor@*fcitx5_t9_processor` 会在当前工程里真正执行；这一点必须由第二阶段 smoke test 单独验证
- 阶段一当前只 ship `rime_ice` 与 `double_pinyin`，未 ship `t9` 资源。
  - [2026-04-09-rime-ice-stage1-design.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/specs/2026-04-09-rime-ice-stage1-design.md)
  - [project-memory.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/project-memory.md)
- `plugin/rime/src/main/cpp/rime-data/` 是共享 Rime 数据唯一真源。
- 当前主输入视图已有现成 preedit 通道。
  - [InputView.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/InputView.kt)
  - [PreeditComponent.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditComponent.kt)
- 当前软键盘仅有 `TextKeyboard` / `NumberKeyboard` 两套布局。
  - [KeyboardWindow.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/KeyboardWindow.kt)
- 当前虚拟键盘默认走 bulk 候选模式。
  - [FcitxInputMethodService.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt)
- 当前 bulk 候选路径会把候选压成 `textWithComment()` 字符串。
  - [androidfrontend.cpp](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/cpp/androidfrontend/androidfrontend.cpp)
- 当前 paged 候选路径本身已经能把 `label/text/comment` 结构化传到 app 侧：
  - [androidfrontend.cpp](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/cpp/androidfrontend/androidfrontend.cpp)
  - [native-lib.cpp](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/cpp/native-lib.cpp)
  - [FcitxEvent.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/core/FcitxEvent.kt)

### 3.2 上游事实

- `librime-lua` 官方 README 明确支持扩展 `processors`、`segmentors`、`translators` 和 `filters`。
  - 来源：[librime-lua README](https://raw.githubusercontent.com/hchunhui/librime-lua/master/README.md)
- `Rime-ice` 当前 `t9.schema.yaml` 仍将 `t9_processor` 挂在 `engine/processors` 中。
  - 来源：[Rime-ice t9.schema.yaml](https://raw.githubusercontent.com/iDvel/rime-ice/main/t9.schema.yaml)
- `Rime-ice` 当前 `lua/t9_preedit.lua` 明确是 iRime 使用的 `lua_filter`，不是 Lua 版 `t9_processor` 本身。
  - 来源：[Rime-ice lua/t9_preedit.lua](https://raw.githubusercontent.com/iDvel/rime-ice/main/lua/t9_preedit.lua)

## 4. 第二阶段范围

### 4.1 In Scope

- 将 `t9.schema.yaml` 与第二阶段专用 Lua processor 脚本纳入 `rime-data` 真源并随插件打包。
- 以 Lua 在 `engine/processors` 位置复刻 `t9_processor` 的最小核心职责。
- 新增独立中文九键键盘布局，并通过现有事件链把数字/符号键送入 Rime。
- 保证 Rime/Lua 产出的 preedit 能通过现有顶部 preedit 通道显示。
- 仅为 `t9` + 虚拟键盘 inline bar 路径补齐结构化候选展示能力，避免 comment 被压平成字符串。
- 验证最基础九键输入闭环：
  - 数字输入
  - Rime/Lua 产出可读组合态
  - 候选显示
  - 候选上屏
  - 基础退格行为正常

### 4.2 Out of Scope

- 侧边拼音分段干预栏。
- 分段选词、逐段消耗输入串。
- 连续选词链路。
- 复杂删除 / 回退 / 状态恢复。
- 九键英文扩展与大面板产品化。
- 第三阶段的联想、模糊音、学习、纠错增强。
- 泛候选系统重构、全局候选协议改造，或把结构化候选推广到所有 schema / 所有候选视图。
- 对 `androidfrontend.cpp` / `rimestate.cpp` 的 C++ 内核逻辑改造。

## 5. 第二阶段核心职责划分

| 模块 | 第二阶段职责 | 第二阶段不负责 |
| --- | --- | --- |
| `t9.schema.yaml` | 声明式编排、数字映射、`1` 键分词、符号键、comment 保留、Lua processor 挂载 | 复杂运行时状态 |
| Lua 版 `t9_processor` | 拦截九键场景的原始数字 preedit、输出九键组合态表达、按需要插入视觉分词符、随候选变化更新显示 | 键盘布局、候选栏 UI、前端状态机 |
| Android 前端 | 九键键盘、模式切换、结构化候选显示、复用现有 preedit/候选通道 | 数字串转拼音、切分规则、comment 语义解释、链式状态维护 |

## 6. 设计原则

- 唯一主路线必须是 `fcitx5-android -> Lua 脚本复刻 t9_processor -> Rime-ice`。
- 不允许把“前端格式化 preedit/comment”写成主方案、并列方案或兜底主路线。
- 前端不能用 candidate comment 反推 T9 语义；Lua 可以在 composition / preedit / comment 可用时把它们当作辅助显示线索，但 comment 不能是唯一真源。
- `t9_preedit.lua` 仅是参考材料，不是第二阶段目标实现。
- 第二阶段不改 Rime C++ 内核，尤其不改：
  - [rimestate.cpp](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/fcitx5-rime/src/rimestate.cpp)
- 第二阶段默认不重构：
  - [androidfrontend.cpp](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/cpp/androidfrontend/androidfrontend.cpp) 的 bulk 候选协议
- 若现有 `PagedCandidateEvent` 明确无法满足第二阶段 baseline，必须单独立文说明原因后再决定是否追加 bridge 改造。
- 前端不维护第二套 T9 buffer、segment 栈、rollback 状态机或伪 composition。
- 所有新增设计都必须服务于第三阶段继续沿同一主线扩展，不能引入第二套状态机或协议。
- 第二阶段按首发项目处理，不考虑升级迁移。
- 结构化候选仅用于 `t9` schema 的虚拟键盘 inline bar 路径，不默认扩展到其他 schema、浮动候选或物理键盘候选路径。

## 7. 资源接入设计

第二阶段继续使用 [rime-data](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data) 作为唯一真源。

阶段二新增资源：

- `t9.schema.yaml`
- Lua 版 `t9_processor` 脚本，建议命名为：
  - `lua/fcitx5_t9_processor.lua`

阶段二仍不纳入：

- `others/Hamster/*` 运行时资源
- `melt_eng.custom.yaml`
- 第三阶段专用的前端状态文件或补丁

## 8. `t9.schema.yaml` 设计

第二阶段不得自己“发明一份极简 t9 schema”，而应：

- 先以当前上游 `Rime-ice` `t9.schema.yaml` 为基线纳入真源
- 保留其关键结构：
  - `translator`
  - `custom_phrase`
  - `punctuator`
  - `key_binder`
  - `speller`
- 只做第二阶段必要改动：
  - 将 `engine/processors` 中的 `t9_processor` 替换为 Lua 版 `t9_processor`
  - 明确 processor 挂载顺序
  - 保持 `Rime-ice` 的九键规则与词典组织方式

## 9. Lua 版 `t9_processor` 设计

第二阶段 Lua 版 `t9_processor` 必须承担以下职责：

- 在 `engine/processors` 第一位拦截九键场景下的数字键、分词键与删除键，阻止原始数字串直接作为目标 preedit 暴露。
- 基于 key event、当前 context/composition 与 `t9.schema.yaml` 规则，生成用户应看到的 T9 组合态表达。
- 在需要时插入 `'` 作为视觉分词符，并在删除、选词、候选刷新后从当前 context 重新计算组合态。
- 保持职责聚焦在“九键组合态显示层”，不扩展成通用输入法状态机。
- 候选 `comment` 可以作为展示层数据保留，也可以在 composition / preedit 不完整时作为辅助显示线索，但不能单独作为 T9 语义真源。
- Lua processor 的输入源优先来自 key event、当前 context/composition 与 schema 规则；不得仅通过 candidate `text/comment` 反推 preedit。

第二阶段不应让 Lua 版 `t9_processor` 承担：

- 侧边栏 UI
- 连续选词链路产品化
- 第三阶段删除恢复状态机

## 10. 前端配套设计

### 10.1 键盘

前端新增独立 `T9Keyboard`：

- 只负责九键布局与按键发出。
- 发送 `2-9`、`1`、`@/#`、删除、空格、回车、模式切换等按键。
- 不在键盘层解释这些按键的语义。

### 10.2 模式切换

前端只负责“切到哪个 schema / 显示哪个键盘”：

- `T9Keyboard` 的可达入口必须绑定到 Rime 当前 schema 为 `t9` 这一事实
- 优先复用现有 schema 切换入口；若 app 侧现有事件不能拿到稳定 `schema_id`，允许新增一个只暴露 `RimeService.currentSchema()/setSchema()` 的薄桥接
- 前端不得引入独立的 “T9 mode” 状态机；键盘形态只是 schema 结果的投影。允许保留一个临时的 `previousSchemaId` 用于退出时恢复，不等同于独立模式状态机。
- schema lifecycle 的最小闭环如下：
  - 进入输入场景时先读取 `currentSchema`，由 `schema_id + editor class` 共同决定初始 layout
  - 进入 `t9` 时，如果当前 schema 不是 `t9`，先缓存 `previousSchemaId`，再调用 `setSchema("t9")`
  - `KeyboardWindow` 在 `currentSchema` 变化、`setSchema` 回调确认、或 editor class 变化时刷新 layout
  - layout 重新计算发生在 schema 切换确认后，而不是由键盘层自行推导一个并行状态
  - 离开 `t9` 时，若存在缓存的 `previousSchemaId`，通过 `setSchema(previousSchemaId)` 恢复后清空缓存；若不存在缓存，则回退到当前默认布局
- 普通文本场景可切到 `t9`
- 数字/电话输入框仍优先显示 `NumberKeyboard`

### 10.3 preedit 展示

前端只复用现有顶部 preedit 通道：

- [InputView.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/InputView.kt)
- [PreeditComponent.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditComponent.kt)

前端不得本地把数字串翻译成拼音。

### 10.4 主候选栏

主候选栏结构化改造仍然必要，但它的边界必须写死，并且只覆盖 `t9` + 虚拟键盘 inline bar 路径：

- 只负责传输、绑定、显示、点击选中
- 不负责计算、推断、纠正、补全、缓存 T9 语义
- 不把这个改造泛化成整个候选系统的重构，不默认迁移所有 schema、浮动候选、物理键盘路径或 bulk/JNI/native 候选协议
- 第二阶段优先复用现有 `PagedCandidateEvent` 结构化通道；只有当 `t9` + inline bar baseline 明确无法满足时，才单独评估更大范围的 bridge 改造

之所以要改，是因为 Lua 复刻 `t9_processor` 后，`t9` 方案需要把 preedit、候选 text、候选 comment 作为结构化数据一起传到 `t9` 的 inline bar；如果主候选栏继续只吃 `textWithComment()`，后续只能重新拆字符串或继续堆技术债。

## 11. 第二阶段验收基线

第二阶段 baseline 必须证明“Lua 复刻了 `t9_processor` 的职责”，而不是只证明“前端看起来更像拼音”。

推荐验收如下：

### 11.1 资源与接入

- fresh data 后 `t9.schema.yaml` 与 Lua 版 `t9_processor` 已随插件打包
- `rime_ice` 仍为默认 schema
- `t9` 成为可选 schema
- 必须存在一条 smoke test 证明 `lua_processor@*fcitx5_t9_processor` 在当前工程里真正被执行，而不是仅仅文件存在

### 11.2 Lua 主链验证

- 激活 `t9` schema 后，输入 `94126` 时，顶部 preedit 不得等于 `94126`
- 同一场景下，顶部 preedit 必须满足只包含小写字母和可选 `'` 的不变量
- 用仅供测试的对照 fixture 去掉 `lua_processor@*fcitx5_t9_processor` 后，同样输入 `94126` 不应再满足上述 preedit 不变量

### 11.3 最小语义验证

- 输入包含分词键 `1` 的序列时，例如 `941126`，顶部 preedit 必须包含 `'`，且不得把数字 `1` 原样暴露为目标 preedit
- 推荐最小样例：
  - `94126`
  - `941126`
  - `84126`
  - `98126`

### 11.4 候选与上屏

- 候选仍由 `Rime-ice` `t9` 方案产出，前端不自行造候选
- 候选上屏仍走现有 `select(idx)` 链路
- 主候选栏显示的 `text/comment` 来自现有结构化事件，而不是从拼接字符串二次拆解

### 11.5 非 T9 回归

- 普通拼音路径不因九键前端配套而回归
- 数字/电话输入框仍优先显示 `NumberKeyboard`

## 12. 第三阶段边界保护

第二阶段若写错，第三阶段会直接掉坑。必须明确禁止：

- 把前端写成 preedit/comment 的主解释者
- 把 `t9_preedit.lua` 当成目标实现
- 让前端保存自己的数字串分段状态
- 只验“显示像拼音”，不验“Lua 位于 processor 主链上”
- 为了追求产品效果提前引入侧边栏、复杂回退、连续选词全套能力

一句话收束：

第二阶段必须把“Lua 在 Rime 侧复刻 `t9_processor`，前端只接现有展示通道”写成不可动摇的主设计。

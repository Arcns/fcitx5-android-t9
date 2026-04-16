# fcitx5-android 第三阶段 `Rime-ice` 拼音九宫格设计说明

## 1. 目标

第三阶段不是继续证明“九宫格能打字”，而是把 `Rime-ice` 九宫格补成一条符合主流手机拼音输入法心智的完整链路。

第三阶段必须交付这 6 个能力：

1. 独立中文九宫格布局
2. 侧边拼音候选栏
3. 顶部 T9 输入串预览
4. 分段选词、逐段消耗输入串
5. 候选栏 / 候选页正确收敛
6. 删除 / 回退 / 状态恢复

## 2. 本轮写死的实现原则

### 2.1 产品逻辑原则

- 重点参考 Hamster 的拼音九宫格已有功能逻辑进行复刻，优先复刻其成熟交互语义，减少自己发明新链路。
- Hamster 是“交互和状态模型参考”，不是“逐像素 UI 模板”。
- 只要 Hamster 已有成熟路径，就优先思考如何用 `fcitx5-android` 现有通道把同样语义做出来，而不是先另造一层新协议。

### 2.2 工程实现原则

- 尽量复用 `fcitx5-android` 现有架构、轮子、UI 通道。
- 顶部预览复用现有 `PreeditUi` / `PreeditComponent`。
- 主候选栏 / 候选页继续复用现有 `PagedCandidateEvent`、横向候选栏、展开候选页。
- 按键点击、长按扩展、弹出面板、主题和尺寸体系继续走现有键盘通道。
- 只有 `fcitx5-android` 当前确实缺失的能力，才新增窄桥接或窄组件。

### 2.3 明确禁止

- 不再把 side rail 理解成 comment 提示栏。
- 不再把“点击 side rail”实现成“本地改 digits 再整串 replay”的主路径。
- 不再把“测试脚手架能跑”误判成“需求验收通过”。
- 不再为了模仿 Hamster 外观而绕开 `fcitx5-android` 现有组件体系。

## 3. 参考基线

### 3.1 需求基线

- [拼音九宫格开发方案.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/拼音九宫格开发方案.md)

### 3.2 Hamster 参考源码

- [others/Hamster](/Users/arc/AndroidStudioProjects/fcitx5-android/others/Hamster)
- 重点参考：
  - [ChineseNineGridKeyboard.swift](/Users/arc/AndroidStudioProjects/fcitx5-android/others/Hamster/Packages/HamsterKeyboardKit/Sources/View/StandarKeyboard/ChineseNineGridKeyboard.swift)
  - [ChineseNineGridLayoutProvider.swift](/Users/arc/AndroidStudioProjects/fcitx5-android/others/Hamster/Packages/HamsterKeyboardKit/Sources/KeyboardKit/Layout/Providers/ChineseNineGridLayoutProvider.swift)
  - [RimeContext.swift](/Users/arc/AndroidStudioProjects/fcitx5-android/others/Hamster/Packages/HamsterKeyboardKit/Sources/RimeContext/RimeContext.swift)
  - [KeyboardInputViewController.swift](/Users/arc/AndroidStudioProjects/fcitx5-android/others/Hamster/Packages/HamsterKeyboardKit/Sources/Controller/KeyboardInputViewController.swift)
  - [Rime.swift](/Users/arc/AndroidStudioProjects/fcitx5-android/others/Hamster/Packages/RimeKit/Sources/Swift/Rime.swift)

### 3.3 当前 `fcitx5-android` 复用基线

- [InputView.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/InputView.kt)
- [PreeditComponent.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/preedit/PreeditComponent.kt)
- [HorizontalCandidateComponent.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/candidates/horizontal/HorizontalCandidateComponent.kt)
- [BaseExpandedCandidateWindow.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/candidates/expanded/window/BaseExpandedCandidateWindow.kt)
- [NumberKeyboard.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/NumberKeyboard.kt)
- [KeyboardWindow.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/KeyboardWindow.kt)
- [CommonKeyActionListener.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/CommonKeyActionListener.kt)

### 3.4 当前 stage2 raw input 现实

第三阶段不是在一张白纸上复刻 Hamster。

当前 stage2 已经存在一个必须显式继承的现实前提：

- `1-9` 数字键按下后，Lua processor 推进到 Rime composition 的不是原始数字串
- 当前 raw input 实际是代表字符输入串：`' / a / d / g / j / m / p / t / w`
- 因此 Hamster 可以直接围绕“数字 raw input”做推导，我们这里则必须围绕“stage2 代表字符 raw input + T9 数字分组语义”做推导

这意味着：

- Hamster 参考的是交互语义和状态模型
- 不是要求第三阶段必须把 raw input 表示法回退成纯数字串

## 4. 主流九宫格的核心问题

九宫格不是 26 键输入的“缩写版”，而是另一套心智模型。

同一串数字同时存在：

1. 字母歧义
2. 音节切分歧义
3. 长串连续输入后的路径漂移问题
4. 删除后如何回到合适中间态的问题

因此成熟九宫格不是只有“主候选栏 + 点字上屏”，还必须具备：

- 拼写层干预入口
- 当前拼音预览
- 连续选词后的 tail 延续
- 可逆的删除 / 回退

## 5. 六个需求的正确语义

### 5.1 需求 1：九宫格键盘

第三阶段键盘骨架必须是：

- 左侧辅助栏
- 中间 `1-9` 主键区
- 右侧功能列

其中：

- `1` 负责分词 `'`
- `2-9` 负责 `ABC` 到 `WXYZ`
- 长按数字 / 英文扩展面板继续复用 `fcitx5-android` 现有 popup 和交互通道
- 长按扩展面板里的具体数字 / 英文内容语义优先参考 Hamster 现有九宫格行为
- 整体以 `fcitx5-android` 数字键盘底盘为基础组织，不要求逐项复刻历史数字键盘的具体标签

Hamster 在结构上给我们的参考是“左辅助栏 + 中主键区 + 右功能列”，不是要求照抄其当前公开分支顶左键文案。

### 5.2 需求 2：侧边拼音候选栏

side rail 的本质是拼写区干预栏，不是候选说明栏。

功能契约：

- 当前 T9 空输入时显示标点
- 输入后显示拼音候选列
- 点击后不直接 commit，不直接选词
- 点击后替换当前 composition/raw input 里的目标拼音段
- 替换后主候选重新收敛
- 滚动必须使用标准列表控件，达到 `RecyclerView` 等价体验

Hamster 的核心参考点是：

- 数据源来自 `getPinyinCandidates()`
- 写入方式是 `replaceInputKeys(...)`
- 删除时优先撤销最近一次 side rail 替换

在本项目里，对应语义不是直接寻找一个同名底层 API，而是基于 `read input + read caret + set input + set caret` 封装出等价的 `replaceInputRange(...)` helper。

### 5.3 需求 3：T9 输入串

顶部这条不是原始数字串回显，也不是本地随便拼一条字符串。

它应是：

- 当前九宫格 composition 的实时拼音预览
- 显示位置复用 `fcitx5-android` 现有顶部 preedit 通道
- 数据上参考 Hamster 的思路，从当前 composition/preedit 出发，还原用户此刻最应该看到的拼音串

工程约束：

- 只复用 `PreeditComponent` / `PreeditUi`
- 不额外创造新的顶部 UI 容器
- 不把 side rail comment 直接镜像成顶部文本
- `comment` 允许作为顶部预览 refine 的辅助信号，但不能回退成 side rail authority

### 5.4 需求 4：分段选词、逐段消耗输入串

正确语义是：

- 输入整串数字
- 先确认前段词
- 保留未确认尾段
- 继续对尾段收敛和选词

这要求系统真正理解“已确认 prefix”和“当前未确认 tail”的边界，而不是简单靠 comment 长度猜测。

Hamster 的参考价值在于：

- 它把 side rail 干预和连续选词都建立在真实 composition/raw input 之上
- 不是在前端维护一份脱离引擎的伪 digits 链

### 5.5 需求 5：候选栏 / 候选页

主候选栏和 side rail 不是一回事。

契约应当分开：

- 主候选栏 / 候选页继续展示 Rime-ice t9 方案给出的词候选
- side rail 只负责拼音路径干预
- 候选点击之后，系统应继续在剩余 tail 上收敛，而不是丢失上下文或整串重来
- candidate select 之后“未确认 tail 还剩哪一段”的边界规则，必须先用代表性样例采样锁定，再进入状态机实现

工程上应继续复用：

- `PagedCandidateEvent`
- 横向候选栏
- 展开候选页
- 现有候选长按 action menu 语义

不能再把 side rail 数据和主候选点击逻辑绑死在同一份 comment parser 上。

### 5.6 需求 6：删除 / 回退 / 状态恢复

九宫格删除必须符合“逐层回退”的手机心智。

至少应分成这几层：

1. 若最近一次动作是 side rail 拼音替换，第一次删除先撤销这次替换
2. 若当前还有未确认 tail，则继续回退 tail
3. 若前面已有确认词段，则回到上一个可继续输入的中间态

删除不能表现成：

- 一次删一个普通字符的 26 键逻辑
- 或者一步把整条链直接清空

这条语义必须重点参考 Hamster 的删除协调逻辑，并在 `fcitx5-android` 的 service/coordinator 层复刻。

## 6. 架构设计结论

### 6.1 复用优先

第三阶段主链仍然是：

`fcitx5-android UI 通道 -> service/coordinator -> Rime-ice t9 schema + Lua -> paged candidates/preedit`

优先复用：

- 现有按键交互链
- 现有顶部 preedit
- 现有候选展示
- 现有 service 生命周期
- 现有 `RecyclerView` / adapter 体系

键盘承载约束也一并写死：

- side rail 必须作为 T9 键盘底盘的一部分挂在 `KeyboardWindow` 的 T9 专用容器内
- 不能再作为 `InputView` 外侧兄弟视图外挂出来
- 这样才能同时满足“左辅助栏 + 中间主键区 + 右功能列”的整体验收口径

### 6.2 新增最小能力

只有一条新增硬能力必须补：

- raw input / caret / set input / set caret 的窄 bridge

理由：

- Hamster 的关键语义依赖 `replaceInputKeys(...)`
- side rail 和删除恢复都离不开真实 composition 输入串
- 这不是另造协议，而是把 librime 已有能力桥接进当前工程
- 当前 librime 现成提供的是：
  - 读取 input
  - 读取 caret
  - set input
  - set caret
- 第三阶段应在 android frontend 公共接口、JNI glue、Kotlin API 上补齐这 4 个原子操作，再在 app 层封装一个 `replaceInputRange(...)` helper
- bridge 的命名和能力边界应尽量对齐当前 librime / fcitx 已有 API，不把 helper 误写成“底层原生已有的 replace-input 单接口”
- 不额外扩展新的协议层或抽象层

### 6.3 会话层

`T9Coordinator` 需要在 stage2 基线之上重新引入，但职责必须按新方案重写为：

- 管理当前 T9 会话状态
- 协调 side rail 替换
- 协调连续选词
- 管理删除 / 回退 checkpoint
- 向 `InputView`、`PreeditComponent`、候选栏暴露可订阅状态

接线边界也必须固定：

- T9 模式下由 coordinator 驱动 `PreeditComponent`
- 非 T9 模式保持现有 `InputPanelEvent` -> `PreeditComponent` 链路不动

它不再负责：

- 以 `PagedCandidate.comment` 为 authority 推断路径
- 把 side rail 点击退化为 digits rewrite + replay

它应被视为第三阶段重新新建的会话协调层，而不是沿用上一轮错误实现的类壳子。

### 6.4 side rail 数据层

需要一个新的 `T9PinyinResolver`，它的 authority 是：

- 当前 raw input
- 当前 caret
- 当前 composition/preedit
- 当前未确认段的 replacement window

`comment` 的新角色仅限于：

- 顶部预览 refine 辅助
- 运行时观测
- instrumentation 断言辅助

### 6.5 删除 / 恢复状态层

checkpoint 不能只存“当前 rawDigits 快照”。

至少需要覆盖：

- 已确认 segments
- 当前 raw input
- 当前 tail 边界
- 最近一次 side rail 替换记录
- 恢复时需要的 replacement window 信息

## 7. 验收口径

### 7.1 第三阶段验收必须验证真实 runtime 语义

通过标准不是：

- 某个 fixture 表能加载
- 某个 scaffold 测试不报错
- 某个 side rail UI 看起来出现了

通过标准必须是：

- 真实键盘布局正确
- 真实键盘布局被 runtime 断言为“左辅助栏 + 中间 `1-9` 主键区 + 右功能列”
- `1` 键 runtime 断言为分词 `'`
- 真实 side rail 点击改写了 composition 输入串
- 真实 raw input / caret 在 side rail 干预前后按预期变化
- 顶部 T9 输入串被 runtime 断言为真实拼音预览，而不是数字串或 side rail comment 直出
- 真实候选在目标路径上收敛
- 真实连续选词链路成立
- 真实删除 / 恢复链路成立

### 7.2 五类验收样例的真实含义

#### 固定分词符

- 验证 `1` 作为 delimiter 真正影响路径收敛
- 不能只看 preedit 非空
- 必须看目标词是否进入候选

#### 拼音分段可干预

- 验证选中 side rail 首字段后，第二字段候选明显分流
- 不能只验证“side rail 出现了某个选中态”
- 验证第一次 side rail 干预前后 raw input 与 caret 的变化符合 replacement window 预期

#### 连续选词

- 验证先选前段后，后段仍在正确 tail 上继续收敛
- 验证主候选点击接管后，现有候选长按 action menu 语义未回归

#### 连续选词 + 干预混合链路

- 验证中途插入一次 side rail 干预后，后续还能继续正确选词

#### 删除 / 回退 / 状态恢复

- 验证删除回到的是正确中间态
- 不是异常清空，也不是边界乱掉

### 7.3 当前错误验收方式必须废弃

以下都不能再被称为“第三阶段验收通过”：

- 只跑 fixture 表结构测试
- runtime test 仍然 `@Ignore`
- `SelectSideRailPath` 还没接好
- 只断言 preedit 或候选非空

## 8. 直接落地约束

### 8.1 必须重构的错误现状

- 上一轮错误实现里的“右侧外挂 rail”结构不得复活。
- 上一轮错误实现里的 `comment`-driven side rail authority 不得复活。
- 上一轮错误实现里的 `consumedDigits/rewriteDigits/replay tail` 主链不得复活。
- 第三阶段验收不得再走 scaffold 式通过口径，必须回到真实 runtime 交互口径。

### 8.2 实现时的选择准则

当“更像 Hamster 的用户语义”和“更像 `fcitx5-android` 的工程方式”同时存在时，选择标准是：

- 用户可见行为优先对齐 Hamster 的成熟逻辑
- 工程落地优先复用 `fcitx5-android` 现有组件和桥接链
- 只有现有链路无法表达该语义时，才新增最小桥接能力
- 所有涉及 tail 边界、replacement window、candidate select 后剩余输入的规则，都先做样例采样，再固化成实现与测试

## 9. 本轮结论

第三阶段后续开发必须同时满足两件事：

1. 重点参考 Hamster 的拼音九宫格已有功能逻辑，减少走弯路
2. 尽量复用 `fcitx5-android` 现有架构、轮子、UI 通道，尽量不要造新路子

这两条不是“建议”，而是第三阶段剩余实现和验收的硬约束。

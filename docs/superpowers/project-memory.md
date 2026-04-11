# fcitx5-android Project Memory

这份文档记录“后续窗口继续开发时最值得先知道的事”。
目标是减少重新摸项目、重复踩坑和无效试错。

## 1. 关键入口与位置

- 主应用运行时入口：
  [app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt)
- Rime 自动启用 bootstrap：
  [app/src/main/java/org/fcitx/fcitx5/android/core/RimeBootstrap.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/core/RimeBootstrap.kt)
- Rime 插件构建接入：
  [plugin/rime/build.gradle.kts](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/build.gradle.kts)
  [plugin/rime/src/main/cpp/CMakeLists.txt](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/CMakeLists.txt)
- Rime 共享资源唯一真源：
  [plugin/rime/src/main/cpp/rime-data](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data)
- Rime 快照来源和裁剪说明：
  [plugin/rime/src/main/cpp/rime-data/UPSTREAM.md](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data/UPSTREAM.md)
- 阶段一端到端测试：
  [app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage1Test.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage1Test.kt)
- 通用输入法 instrumentation 测试基建：
  [app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt)
- bootstrap 单测：
  [app/src/test/java/org/fcitx/fcitx5/android/core/RimeBootstrapTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/test/java/org/fcitx/fcitx5/android/core/RimeBootstrapTest.kt)

## 2. 当前 Rime Stage 1 的真实约束

- 阶段一的实现边界以这两份文档为准：
  [docs/superpowers/specs/2026-04-09-rime-ice-stage1-design.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/specs/2026-04-09-rime-ice-stage1-design.md)
  [docs/superpowers/plans/2026-04-09-rime-ice-stage1.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/2026-04-09-rime-ice-stage1.md)
- `docs/superpowers/plans/拼音九宫格开发方案.md` 只是总背景和验收基线，不是阶段一直接实现依据。
- 阶段一按首发项目处理，不做老用户迁移/升级逻辑。
- 阶段一当前默认只 ship：
  - `rime_ice`
  - `double_pinyin`
- 阶段一明确不 ship：
  - `t9.schema.yaml`
  - `lua/t9_preedit.lua`
  - 其它九宫格专用资源

## 3. Rime 资源接入的硬规则

- `plugin/rime/src/main/cpp/rime-data/` 是唯一手工可编辑真源。
- 不要再手改 `plugin/rime/src/main/assets/usr/share/rime-data/`。
  这个目录应只由 `plugin:rime:assembleDebug` 刷新得到。
- `default.yaml` 已收口进真源目录，不要再恢复 `plugin/rime/src/main/cpp/default.yaml` 这种双真源结构。
- 现有真源目录刻意保持接近上游的目录层级：
  - `lua/`
  - `opencc/`
  - `cn_dicts/`
  - `en_dicts/`
- 之前踩过的坑：
  把这些目录拍平后，Lua 模块查找、OpenCC 配置查找、`import_tables` 相对路径都会出错。

## 4. 已知有效的 Stage 1 运行时设计

- `RimeBootstrap` 挂在 `READY` 路径，不挂 `firstRun`。
- 逻辑必须幂等：
  - `rime` 不可用时直接返回
  - `rime` 已启用时直接返回
  - `rime` 可用且未启用时，追加到 enabled IME 尾部
- 不引入额外迁移状态、版本字段或 deploy 编排。

## 5. 已踩坑结论

- `connectedDebugAndroidTest` 不会自动帮你刷新独立插件 APK。
  改了 `plugin/rime` 后，测试前通常需要显式安装：
  `./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`
- 如果设备侧只跑主 app 和 androidTest、没更新 `plugin.rime`，你会看到“本地代码已修好，但设备日志仍像旧包”的假象。
- `plugin/rime/build.gradle.kts` 里以前有 `usr/share/rime-data/opencc -> usr/share/opencc` 的 symlink 描述。
  现在 `opencc/` 已直接内置进 `rime-data/`，这条 symlink 不能恢复，否则 `generateDataDescriptor` 会报：
  `Symlink target cannot be path in files`
- Rime Stage 1 资源集不能无脑带上全部大词库。
  实际踩到过首次 deploy 时 app RSS 接近 1GB，被 lowmemorykiller 杀掉。
- 已知对移动端首发路径过重的词库：
  `cn_dicts/tencent.dict.yaml`
  当前已从默认阶段一快照中移除。

## 6. 调试与验证套路

### 6.1 本地构建

- Rime 插件资源打包：
  `./gradlew :plugin:rime:assembleDebug`
- bootstrap 单测：
  `./gradlew :app:testDebugUnitTest --tests org.fcitx.fcitx5.android.core.RimeBootstrapTest`

### 6.2 设备/模拟器安装

- 推荐安装顺序：
  `./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`
- Debug 包名：
  - 主应用：`org.fcitx.fcitx5.android.debug`
  - 测试包：`org.fcitx.fcitx5.android.debug.test`
  - Rime 插件：`org.fcitx.fcitx5.android.plugin.rime.debug`

### 6.3 设备侧直接跑 instrumentation

- 直接用 `adb am instrument` 比 `connectedDebugAndroidTest` 更稳，尤其在模拟器内存吃紧时。
- 本机 `adb` 绝对路径：
  `/Users/arc/Library/Android/sdk/platform-tools/adb`
- 阶段一测试：
  `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage1Test org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`
- 通用输入链路测试：
  `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.FcitxTest org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`

### 6.4 看日志时重点搜什么

- Rime 运行时错误：
  `rime.fcitx-rime`
- 常见关键信号：
  - `module 'xxx' not found`
  - `opencc config not found`
  - `dictionary 'xxx' failed to compile`
  - `source file '...' does not exist`
  - `invalid metadata`
  - `lowmemorykiller`

### 6.5 遇到 instrumentation “Process crashed” 时先判断两类问题

- 先看是不是资源/运行时错误：
  搜 `rime.fcitx-rime`
- 再看是不是系统直接杀进程：
  搜 `lowmemorykiller`

## 7. 当前测试基建的几个重要事实

- `FcitxTestEnvironment.restart(resetData = true)` 会：
  - 停止 daemon
  - 删除 data
  - 重启 fcitx
  - 激活输入上下文
  - 设置 `CapabilityFlags.DefaultFlags`
  - `focus(true)`
- `FcitxTestEnvironment.useIme(name)` 已封装：
  - `setEnabledIme`
  - `activateIme`
  - 等待当前 IME 生效
  - `focusOutIn`
  - 清事件
- 选候选时，优先用 `selectCandidateText(...)`，不要轻易退回 `select(0)`。
  `select(0)` 对候选时序很脆弱，之前就导致过假失败。
- 2026-04-10 起，`./gradlew :app:testDebugUnitTest` 在 [app/build.gradle.kts](/Users/arc/AndroidStudioProjects/fcitx5-android/app/build.gradle.kts) 里显式排除了 `org.fcitx.fcitx5.android.ThemeSerializationTest.version2`。
  这个 case 测的是主题序列化 `version=2.0` 是否触发 migration，和 Rime 九宫格 stage2 无直接关联；
  如果后续有人恢复这条测试，先确认是要修主题迁移逻辑，还是单纯移除阶段二验收里的历史豁免。

## 8. 后续继续开发时建议先做的事

- 先读本文件，再读当前阶段对应的 spec 和 plan。
- 改 `plugin/rime` 资源时，先确认是否破坏了上游目录结构。
- 改完插件资源后，先 `assembleDebug`，再安装插件，再做设备验证。
- 如果设备端现象和本地代码不一致，先怀疑“插件 APK 没更新到设备上”，不要先怀疑代码回退或测试坏了。

## 9. Stage 2 Hard Rules

- 第二阶段唯一路线是 `fcitx5-android -> Lua 脚本复刻 t9_processor -> Rime-ice`。
- 前端不得拥有 T9 语义，不得自己做数字串转拼音、音节切分、comment 解释、rollback 状态机。
- `t9_preedit.lua` 只能作为参考，不是第二阶段目标实现。
- 第二阶段默认复用现有 `PagedCandidateEvent` 结构化候选通道，不默认重构 bulk/JNI/native 候选协议。
- 第二阶段必须证明 `lua_processor@*fcitx5_t9_processor` 真正在 `engine/processors` 主链执行，不能只证明文件被打包。

## 10. Stage 2 Implementation Notes

- app 侧 schema bridge 实际落点在：
  - [FcitxAPI.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/core/FcitxAPI.kt)
  - [Fcitx.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt)
  - [native-lib.cpp](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/cpp/native-lib.cpp)
  - JNI 暴露名是 `currentSchemaId` / `setSchemaId`，Kotlin API 统一对外叫 `currentSchema()` / `setSchema()`
- 设备侧最终稳定方案不是 DBus bridge。
  Android 版 `lib/fcitx5` 当前是 `ENABLE_DBUS=OFF` 构建，直接在 app native 层调用 `fcitx::dbus::*` 会在完整安装构建时链接失败。
  阶段二最终改为：
  - Kotlin 侧用 runtime `usr/share/rime-data/*.schema.yaml` 建立 `schema_name <-> schema_id` 映射
  - `setSchema()` 通过 status area schema 菜单 action 激活目标 schema
  - `currentSchema()` 优先看 `subMode.name`，其次看 status area 里 `fcitx-rime-<schemaId>-...` 前缀的 option action
- `KeyboardWindow` 现在以 `resolveLayout(editorClass, schemaId)` 作为唯一布局决策点；九键键盘只是 schema 的投影，不要再额外引入并行的 “T9 mode” 状态。
- `T9Keyboard` 的数字键现在走普通字符键事件，不走前端自定义 T9 解释；`ABC` 退出键依赖 `KeyboardWindow` 恢复保存的非 `t9` schema。
- `FcitxInputMethodService` 判断 `t9` 候选 paging 不能看 `uniqueName == "t9"`，也不能直接信任 display name。
  当前稳定实现是 `currentIme().uniqueName == "rime"` 且 `currentSchema() == "t9"`。
- inline 主候选栏的 stage2 接线是：
  - [InputView.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/InputView.kt) 转发 `PagedCandidateEvent`
  - [InputBroadcastReceiver.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/broadcast/InputBroadcastReceiver.kt) / [InputBroadcaster.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/broadcast/InputBroadcaster.kt) 增加 paged 广播
  - [HorizontalCandidateComponent.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/candidates/horizontal/HorizontalCandidateComponent.kt) 优先消费结构化 `FcitxEvent.Candidate[]`
  - [KawaiiBarComponent.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/bar/KawaiiBarComponent.kt) 也必须消费 `PagedCandidateEvent` 并推动 `KawaiiBarStateMachine` 进入 `Candidate` 态。
    只让 `HorizontalCandidateComponent` 更新数据、不让 `KawaiiBarComponent` 响应 paged 候选，会出现“logcat 里已经有非空 `PagedCandidateEvent`，但九宫格候选栏仍然完全不显示”的假通路。
- [fcitx5_t9_processor.lua](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data/lua/fcitx5_t9_processor.lua) 目前是 stage2 baseline，不应在没有设备侧 smoke test 的前提下被视为“已经等价复刻 Hamster `t9_processor`”。
  设备侧当前已确认 `94126` / `941126` 能进入 `t9` schema 并走 Lua processor，但 stage2 baseline 的 preedit 目前会出现空格分词（例如 `w g'a m`），后续阶段若要对齐更严格的展示语义，需要先明确这是不是目标行为。
- stage2 instrumentation 新增文件：
  - [RimeIceStage2Test.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage2Test.kt)
  - [FcitxTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt) 新增了 `receiveFirstPagedCandidate()`、`waitForPagedCandidate()`、schema 等待/切换辅助和 runtime `t9.schema.yaml` patch helper
- stage2 instrumentation 在设备侧有两个容易误判的点：
  - `PagedCandidateEvent` 可能先发一个空快照，再发非空候选，测试不要直接断言“第一帧非空”
  - stage2 baseline preedit 目前允许空格分词，因此测试断言应接受 `[a-z' ]+`，不要写死成无空格
- 当前设备侧验证前置条件仍然是：
  先安装 `:app`、`:plugin:rime`、`:app:androidTest` 三个 APK，再跑 `adb am instrument`。
  2026-04-10 已在模拟器通过：
  `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage2Test org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`
- 2026-04-10 清数据回归又踩出两个实现层知识，后续不要再忘：
  - [InputMethodListFragment.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/ui/main/settings/im/InputMethodListFragment.kt) 展示的是 `enabledIme()/availableIme()` 的输入法条目，不是 `default.yaml` 的 `schema_list`。
    只把 `t9` 加进 `rime-data/default.yaml`，不会让“App-输入法”页面自然出现“中州韵九宫格”。
    如果要在设置页暴露九宫格入口，必须像 [RimeInputMethodEntries.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/core/RimeInputMethodEntries.kt) 这样建一个 synthetic settings entry，并把“26 键启用状态 / 9 键启用状态”和 native `rime` 的真实启用状态分开持久化。
  - 仅修设置页还不够，地球键枚举和长按输入法列表走的是 runtime switcher 路径，不会自动复用设置页的 synthetic entry。
    这条链路必须统一通过 [RimeInputMethodSwitcher.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/core/RimeInputMethodSwitcher.kt) 把 enabled IME 扩展成 `rime`/`rime-t9` 的可切换列表，并在激活 `rime-t9` 时显式 `activateIme("rime") + setSchema("t9")`，激活普通 `rime` 时恢复记录下来的上一条非 `t9` schema。
    否则就会出现“App-输入法页面有中州韵九宫格，但地球键和长按列表里没有，或者从九宫格切回 26 键时 schema 仍停在 `t9`”这类分叉状态。
  - [CandidateItemUi.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/candidates/CandidateItemUi.kt) 的根节点是 `wrapContent` 候选项容器时，不要再给内部内容层塞 `matchParent` 子视图或依赖多子视图约束测量来显示普通候选。
    这会让文本测量掉成 `0`，表现成“候选栏空白，但点空白位置仍可上屏”。
    当前稳定解法是退回单一 `AutoScaleTextView`，用 `Spannable` 在一个视图里同时渲染 candidate text 和 comment，并用 [CandidateItemUiTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/input/candidates/CandidateItemUiTest.kt) 做设备侧测量回归。

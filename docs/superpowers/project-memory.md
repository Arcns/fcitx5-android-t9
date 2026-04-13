# fcitx5-android Project Memory

这份文档只保留“后续窗口最值得先知道的长期事实”。
目标是减少重复摸索、误判验收和无效试错。

## 1. 先看哪里

### 1.1 需求与计划

- 九宫格总方案：
  [docs/superpowers/plans/拼音九宫格开发方案.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/拼音九宫格开发方案.md)
- 第三阶段计划：
  [docs/superpowers/plans/2026-04-10-rime-ice-stage3.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/plans/2026-04-10-rime-ice-stage3.md)
- Hamster/T9/Rime 对照分析：
  [docs/superpowers/specs/2026-04-11-hamster-t9-rime-analysis.md](/Users/arc/AndroidStudioProjects/fcitx5-android/docs/superpowers/specs/2026-04-11-hamster-t9-rime-analysis.md)

### 1.2 关键代码入口

- App/native bridge：
  [app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt)
  [app/src/main/java/org/fcitx/fcitx5/android/core/FcitxAPI.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/core/FcitxAPI.kt)
  [app/src/main/cpp/native-lib.cpp](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/cpp/native-lib.cpp)
- 输入法 service：
  [app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/FcitxInputMethodService.kt)
- 键盘与 T9 UI：
  [app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/KeyboardWindow.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/KeyboardWindow.kt)
  [app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/T9Keyboard.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/keyboard/T9Keyboard.kt)
- T9 状态层：
  [app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9Coordinator.kt)
  [app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionReducer.kt)
  [app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionCommandExecutor.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9SessionCommandExecutor.kt)
  [app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolver.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/main/java/org/fcitx/fcitx5/android/input/t9/T9PinyinResolver.kt)
- Rime plugin/session：
  [plugin/rime/src/main/cpp/fcitx5-rime/src/rimeengine.cpp](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/fcitx5-rime/src/rimeengine.cpp)
  [plugin/rime/src/main/cpp/rime-data/t9.schema.yaml](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data/t9.schema.yaml)
  [plugin/rime/src/main/cpp/rime-data/lua/fcitx5_t9_processor.lua](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data/lua/fcitx5_t9_processor.lua)
- 测试基建：
  [app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt)
  [app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage2Test.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage2Test.kt)
  [app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3Test.kt](/Users/arc/AndroidStudioProjects/fcitx5-android/app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage3Test.kt)

## 2. 不能偏的架构边界

### 2.1 九宫格主路线

- 唯一路线仍是：
  `fcitx5-android -> Lua/t9_processor -> Rime-ice`
- 前端可以复用 `fcitx5-android` 现有框架、UI 通道、候选栏和 service。
- 前端不能拥有 T9 语义 authority，不要再做这些事：
  - digits replay
  - comment parser 驱动 rail
  - 前端自己算拼音/候选
  - 前端伪状态机替代引擎状态

### 2.2 Rime 资源真源

- 唯一手工可编辑真源：
  [plugin/rime/src/main/cpp/rime-data](/Users/arc/AndroidStudioProjects/fcitx5-android/plugin/rime/src/main/cpp/rime-data)
- 不要手改：
  `plugin/rime/src/main/assets/usr/share/rime-data/`
- `rime-data/` 目录结构必须保持上游层级，不能拍平：
  - `lua/`
  - `opencc/`
  - `cn_dicts/`
  - `en_dicts/`

### 2.3 T9 authority 在哪里

- T9 真相源不在 rail UI，不在 comment，不在测试 helper。
- 当前 authority 分层：
  - session/runtime 真相：Rime + plugin.rime
  - service/coordinator 编排：`FcitxInputMethodService` + `T9Coordinator`
  - UI 投影：`KeyboardWindow` / `T9Keyboard` / rail component

## 3. 当前稳定的 T9 关键事实

### 3.1 raw input 不是纯数字

- 当前 stage2/stage3 使用的是代表字符 raw input，不是 Hamster 那种纯数字 `inputKeys`。
- 代表字符 bucket：
  - `'`
  - `a d g j m p t w`
- side rail 干预后，raw input 允许混入真实字母。

### 3.2 schema 必须支持代表字符 bucket

- 因为 Lua 送进 Rime 的不是纯数字，所以 `t9.schema.yaml` 必须显式补 bucket derive：
  - `[abc] -> a`
  - `[def] -> d`
  - `[ghi] -> g`
  - `[jkl] -> j`
  - `[mno] -> m`
  - `[pqrs] -> p`
  - `[tuv] -> t`
  - `[wxyz] -> w`
- 不补这层，`94126` 会偏到错误候选路径。

### 3.3 `replaceInputRange(...)` 的真实边界

- 这是 stage3 关键 helper，但它不是 Hamster 同级 session replace 原语。
- 它仍然是当前 app/runtime 暴露面上的 helper，不能把它误当成：
  - display/preedit 坐标 API
  - session-native in-place replace
- confirmed-prefix 场景里，不能直接把 preedit 坐标喂给它。

### 3.4 session debug snapshot 很重要

- 已经有一条可用的只读 session 快照链：
  - `plugin.rime::readDebugSnapshot(InputContext*)`
  - `androidfrontend::readDebugSnapshot()`
  - `Fcitx.readRimeDebugSnapshot()`
- 后续 mixed-chain 或删除问题，不要只靠 `readInput()/preedit` 猜。
- 优先同时看：
  - `fcitx.readInput()/readCaret()`
  - `inputPanelCached.preedit`
  - `readRimeDebugSnapshot()`

## 4. T9 产品行为硬规则

### 4.1 删除键必须对齐成熟产品/Hamster

- 删除顺序应该是：
  1. 优先撤销最近一次固定拼音/rail 干预
  2. 再回退已确认前缀
  3. 再删 composing/raw input
  4. 无可回退内容时，删除宿主输入框文字
- `重输` 不是删除的一种，它必须走独立 reset 路径。

### 4.2 side rail 的真实语义

- side rail 不是 comment 展示栏。
- side rail 只应展示真实可选的拼音分段干预候选。
- 不能再展示 `agmmg/pgmg` 这类代表字符 token。
- side rail 点击必须回到 `onT9SideRailSelected(...)`，不能偷走成删除/重输。

### 4.3 候选测试不要用“包含文本”点击

- 当前测试里拿到的候选常常是 `text + comment` 平铺串。
- 不能再用“只要字符串包含 `北京` 就点”的方式做连续选词验收。
- 更稳方式：
  - `substringBefore(' ')`
  - 或直接用结构化 `PagedCandidateSnapshot.candidates[i].text`

## 5. 调试与验证套路

### 5.1 安装顺序

- 改了 `plugin/rime` 后，测试前通常要显式安装 3 个 APK：
  `./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`
- Debug 包名：
  - app：`org.fcitx.fcitx5.android.debug`
  - test：`org.fcitx.fcitx5.android.debug.test`
  - plugin：`org.fcitx.fcitx5.android.plugin.rime.debug`

### 5.2 模拟器/真机最稳的跑法

- 优先用单条 `adb shell am instrument ...`，不要默认 `connectedDebugAndroidTest`。
- 本机 `adb`：
  `/Users/arc/Library/Android/sdk/platform-tools/adb`
- 单条测试示例：
  `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage3Test#serviceBackspaceDeletesHostInputWhenNoT9CompositionRemains org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`

### 5.3 这次窗口确认过的“模拟器调试”经验

- 不要并行往同一台模拟器发多条 instrumentation。
  这会导致：
  - `Process crashed`
  - 误判成产品崩溃
- 卡住或状态脏了时，先 force-stop：
  - `adb shell am force-stop org.fcitx.fcitx5.android.debug`
  - `adb shell am force-stop org.fcitx.fcitx5.android.debug.test`
- 单条用例前先 `adb logcat -c`，再跑，定位更干净。
- 如果测试在等 IME service、可见键盘、input connection：
  - 先 `switchSystemImeToFcitx()`
  - 再启动 `ClipboardEditActivity`
  - 再等可见按钮或 service
- 对 IME 交互类用例，最好先 `FcitxTestEnvironment.restart(resetData = true)`，再：
  - `waitForEnabledIme("rime")`
  - `useIme("rime")`
  - `setRimeSchema("t9")`

### 5.4 删除键调试时最该先确认什么

- 先确认红圈删除键是否真的进了 `onT9BackspaceRequested()`。
- 不要一上来只修 reducer/service 语义。
- 当前有一条专门的按钮入口验证：
  `RimeIceStage3Test#tappingVisibleT9BackspaceKeyReachesServiceHandler`
- 这次窗口踩实的一个坑：
  “逻辑看起来改对了”不等于“红圈键真实点下去就生效”。

### 5.5 当 `currentInputConnection` 让你误判时

- IME 重绑、EditText `setText()/setSelection()`、Activity 切换都会让 `currentInputConnection` 出现短暂空窗。
- 这次窗口确认过：
  - 有时红圈键事件已经到了 T9 删除链
  - 但 `handleT9HostBackspace()` 当下拿到的 `currentInputConnection` 仍可能为空
- 当前更稳的处理是：
  - 宿主删除先复用 fcitx 现有 backspace 轮子兜底
  - 不要因为 `currentInputConnection == null` 就直接吞掉

### 5.6 instrumentation runner 的一个已知坑

- `app/build.gradle.kts` 里不要把 `junit:junit` 直接塞进 `androidTestImplementation`。
- 在当前 `androidx.test:runner:1.7.0 + API 31` 组合下，会炸成：
  `VerifyError ... org.junit.runners.Suite`

## 6. 当前测试 helper 的重要边界

- `FcitxTestEnvironment.readRawInput()` 不是“纯 daemon raw input”。
  它在 daemon raw 为空时会回退到 `inputPanelCached.preedit`。
- 所以后续诊断要分开看：
  - `fcitx.readInput()/readCaret()`
  - `FcitxTestEnvironment.readRawInput()`
  - `inputPanelCached.preedit`
- `replaceRawInputRange(...)` 是 test-only 等价 helper，本质还是 `setInput + setCaret`。
- 不要拿它证明 session-native replace 已经存在。

## 7. Hamster 相关结论

### 7.1 可以复刻什么

- 应复刻 Hamster 的行为语义：
  - rail 干预是改拼音路径，不是 commit
  - 先选前缀，tail 继续收敛
  - 删除优先回退最近干预
  - mixed-chain 不断链

### 7.2 不能机械照搬什么

- Hamster 用的是更接近纯数字 `inputKeys + replaceInputKeys(...)` 的模型。
- 当前仓不是这个真相源模型。
- 不能直接把 Hamster 的实现细节原样抄到当前 app 层。

### 7.3 `replace_input` 依赖事实

- Hamster 的 `LibrimeKit` 头里有 `RimeReplaceInput(...) / replace_input(...)`。
- 当前仓 vendored `librime` 和官方 `librime 1.12/1.14` 没这条 API。
- 所以“Hamster 同级 session replace 原语”如果以后要做，意味着：
  - 要么引入定制 API
  - 要么维护补丁版 librime
- 不要再误以为“升级官方 librime 版本”就自然有。

## 8. 当前状态判断

- stage3 技术主链已经打通很多，但“样例通过”不等于“产品真实可用”。
- 后续窗口不要再只用计划样例、局部 instrumentation 或单点绿灯就宣称“阶段完成”。
- 更可靠的验收顺序是：
  1. 真实按钮入口
  2. 删除/重输/rail 点击这些关键交互
  3. 宿主输入框联动
  4. 再看样例词链是否通过
- 也就是说，后续以“成熟输入法可连续打字”为最高验收标准，不以“文档样例跑绿”替代产品验收。

## 9. 常用命令

- JVM 定向单测：
  `./gradlew :app:testDebugUnitTest --tests org.fcitx.fcitx5.android.input.t9.T9PinyinResolverTest --tests org.fcitx.fcitx5.android.input.t9.T9SessionReducerTest --tests org.fcitx.fcitx5.android.input.t9.T9SessionBridgeTest`
- 安装 app/plugin/androidTest：
  `./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`
- 单条 stage3 instrumentation：
  `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage3Test#<TestName> org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`
- 清日志：
  `/Users/arc/Library/Android/sdk/platform-tools/adb logcat -c`
- 强制停包：
  `/Users/arc/Library/Android/sdk/platform-tools/adb shell am force-stop org.fcitx.fcitx5.android.debug`
  `/Users/arc/Library/Android/sdk/platform-tools/adb shell am force-stop org.fcitx.fcitx5.android.debug.test`

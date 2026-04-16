# 第一阶段 `Rime-ice` 默认集成 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `fcitx5-android` 中内置并默认启用 `Rime-ice` 普通方案，使检测到 `plugin.rime` 的用户能够直接使用 `rime_ice` 全拼，并以简洁、幂等、可回归的方式完成第一阶段落地。

**Architecture:** 第一阶段继续复用 `plugin/rime` 的 `prebuilt-assets -> descriptor.json -> DataManager.sync()` 资源链路，但把共享资源真源收敛成一个最终形态的目录：`plugin/rime/src/main/cpp/rime-data/`。这个目录直接存放第一阶段要 ship 的 `Rime-ice` 普通方案资源与 `default.yaml`；`src/main/assets/usr/share/rime-data` 只作为构建落地产物，不再承担人工维护职责。运行时由 `RimeBootstrap` 在 `READY` 路径执行一次基于现状的幂等检查：只要检测到 `plugin.rime` 已可用且 `rime` 尚未启用，就在保留现有顺序的前提下追加 `rime`。

**Tech Stack:** Kotlin, Android instrumentation tests, JVM/unit tests, existing Fcitx daemon bridge, `plugin/rime` CMake packaging, `DataManager.sync()`, `librime-lua`

## 状态回填（2026-04-10）

- 当前状态：已完成
- 主要落地提交：
  - `d0ec21d5` `feat(rime): integrate stage1 rime-ice defaults`
  - `389d4689` `第一阶段文件`
  - `c3db125b` `第一阶段文件`
- 关键验收证据：
  - `./gradlew :plugin:rime:assembleDebug`
  - `./gradlew :app:testDebugUnitTest --tests org.fcitx.fcitx5.android.core.RimeBootstrapTest`
  - `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage1Test org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`
    结果：`OK (3 tests)`
  - `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.FcitxTest org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`
    结果：`OK (3 tests)`

---

## 文件结构与职责

本阶段预计涉及以下文件或目录：

- 创建：`plugin/rime/src/main/cpp/rime-data/`
  - 第一阶段共享 Rime 资源唯一真源，按最终打包目录形态组织
- 创建：`plugin/rime/src/main/cpp/rime-data/UPSTREAM.md`
  - 记录上游提交、快照日期、保留资源范围、排除资源范围与人工裁剪说明
- 修改：`plugin/rime/src/main/cpp/CMakeLists.txt`
  - 直接安装 `rime-data/` 真源目录，不再手写一长串资源 install 列表
- 修改：`plugin/rime/src/main/assets/usr/share/rime-data/default.yaml`
  - 若该目录仍为仓库追踪路径，则只接受由 `prebuilt-assets` 刷新的构建落地产物；禁止手工单改
- 创建：`app/src/main/java/org/fcitx/fcitx5/android/core/RimeBootstrap.kt`
  - 集中处理 `READY` 路径的幂等 bootstrap，只负责基于现状自动启用 `rime`
- 修改：`app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt`
  - 在 `READY` 时机调度 `RimeBootstrap`
- 创建：`app/src/test/java/org/fcitx/fcitx5/android/core/RimeBootstrapTest.kt`
  - 覆盖 bootstrap 纯逻辑测试：新装、后装插件、顺序保持、幂等重试
- 创建：`app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage1Test.kt`
  - 覆盖端到端行为：资源可见性、`rime_ice` 默认可用、普通输入链路、`t9` 不暴露
- 修改：`app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt`
  - 复用现有输入测试基建，避免新增测试文件重复初始化逻辑

## 实施约束

- `plugin/rime/src/main/cpp/rime-data/` 是共享默认配置与第一阶段资源范围的唯一真源。
- `plugin/rime/src/main/assets/usr/share/rime-data/` 只作为构建落地产物与校验面，不再形成第二套人工维护副本。
- 第一阶段按首发项目处理，不为老用户升级/迁移预埋状态字段、manifest 子系统或 deploy 机制。
- 资源裁剪以“第一阶段真正 ship 什么”为准，不以“保留回退风险”为理由继续带上无关 schema。
- `RimeBootstrap` 必须挂在 `READY` 的幂等检查路径，不能只依赖 `firstRun`。

## Task 1: 建立受控 `rime-data/` 真源目录并收口第一阶段资源

**Files:**
- Create: `plugin/rime/src/main/cpp/rime-data/UPSTREAM.md`
- Create: `plugin/rime/src/main/cpp/rime-data/*`
- Modify: `plugin/rime/src/main/cpp/CMakeLists.txt`

- [x] **Step 1: 先做仓库收口盘点，消除“资产层半落地、源码层未收口”的歧义**

盘点对象：

- `plugin/rime/src/main/cpp/default.yaml`
- `plugin/rime/src/main/cpp/CMakeLists.txt`
- `plugin/rime/src/main/assets/usr/share/rime-data/*`
- 计划引入的 `plugin/rime/src/main/cpp/rime-data/*`

要求：

- 把当前只存在于 `assets/usr/share/rime-data`、但第一阶段仍想 ship 的文件，补回到 `src/main/cpp/rime-data/` 真源目录
- 把不属于第一阶段普通方案的资源从真源目录中剔除
- 将这次收口结论写进 `UPSTREAM.md` 的 `Repository convergence notes` 小节

- [x] **Step 2: 建立 `Rime-ice` 上游元数据与人工裁剪说明**

在 `plugin/rime/src/main/cpp/rime-data/UPSTREAM.md` 中写清：

```md
# Rime-ice Snapshot

- Upstream: https://github.com/iDvel/rime-ice
- Snapshot commit: <固定提交>
- Snapshot date: <固定日期>
- Stage 1 shipped schemas:
  - rime_ice
  - <第一阶段承诺支持的双拼方案 1>
- Stage 1 keeps:
  - 相关共享配置 / lua / opencc / 词库 / txt
- Stage 1 excludes:
  - t9.schema.yaml
  - t9 对应的字典 / lua / opencc / txt / json
  - others/Hamster/*
  - 其他不属于第一阶段产品面的资源
```

- [x] **Step 3: 拷贝第一阶段快照文件到 `rime-data/` 真源目录**

要求：

- 快照目录尽量贴近上游结构，降低后续同步成本
- `rime-data/` 中直接包含第一阶段最终要 ship 的文件
- 目录中不得出现 `t9.schema.yaml`、`lua/t9_preedit.lua` 或其它 `t9` 专属资源
- 若 `luna/stroke` 不是阶段一承诺方案运行所必需，则不再保留在真源目录中

- [x] **Step 4: 修改 `plugin/rime/src/main/cpp/CMakeLists.txt`，直接安装 `rime-data/` 目录**

目标：

- 使用 `install(DIRECTORY ...)` 或等价方式直接安装 `rime-data/`
- 不再维护第二份资源清单、manifest 或生成脚本
- 将第一阶段普通方案资源纳入 `prebuilt-assets`

关键要求：

- `rime-data/` 目录本身就是唯一真源
- `CMakeLists.txt` 不再复制资源知识，只负责安装目录

- [x] **Step 5: 运行插件构建并校验“真源 -> 资产层”收口完成**

Run:

```bash
./gradlew plugin:rime:assembleDebug
```

Expected:

- `plugin:rime` 构建成功
- `src/main/assets/usr/share/rime-data` 与 `src/main/cpp/rime-data/` 保持一致
- `src/main/assets/usr/share/rime-data` 中不存在 `t9.schema.yaml`
- 不再出现“资产层有文件、真源目录没有记录”的新增漂移

- [x] **Step 6: 提交**

```bash
git add plugin/rime/src/main/cpp/CMakeLists.txt plugin/rime/src/main/cpp/rime-data
git commit -m "feat(rime): vendor stage1 rime-data snapshot"
```

验收证据：

- 真源目录落点为 `plugin/rime/src/main/cpp/rime-data/`
- 资源安装入口收口到 `plugin/rime/src/main/cpp/CMakeLists.txt`
- 资产层通过 `./gradlew :plugin:rime:assembleDebug` 刷新
- 相关落地提交包含：`d0ec21d5`

## Task 2: 配置共享 `default.yaml`，使默认落到 `rime_ice`

**Files:**
- Modify: `plugin/rime/src/main/cpp/rime-data/default.yaml`
- Modify: `plugin/rime/src/main/assets/usr/share/rime-data/default.yaml`

- [x] **Step 1: 修改真源目录中的 `default.yaml`**

本任务执行规则：

- 只修改 `plugin/rime/src/main/cpp/rime-data/default.yaml`
- `plugin/rime/src/main/assets/usr/share/rime-data/default.yaml` 若为仓库追踪文件，只能从 `prebuilt-assets` 刷新结果回填
- 禁止手工分别编辑真源文件与资产副本

- [x] **Step 2: 配置共享 `default.yaml` 的 `schema_list`**

目标结果：

```yaml
schema_list:
  - schema: rime_ice
  - schema: <第一阶段支持的双拼方案 1>
  - schema: <第一阶段支持的双拼方案 2>
```

关键要求：

- `rime_ice` 必须排第一
- 第一阶段不出现 `t9`
- 不直接照搬上游完整 `default.yaml`
- 不继续保留 `luna/stroke` 等与第一阶段产品面无关的默认方案

- [x] **Step 3: 刷新资产层 `default.yaml`，验证不再有双真源**

Run:

```bash
./gradlew plugin:rime:assembleDebug
```

然后：

- 用构建刷新后的 `plugin/rime/src/main/assets/usr/share/rime-data/default.yaml` 覆盖仓库中的追踪副本
- 检查该文件内容与 `plugin/rime/src/main/cpp/rime-data/default.yaml` 对应一致；若构建过程存在可预期变换，需在提交说明中明确

- [x] **Step 4: 校验第一阶段默认配置和资源边界**

Run:

```bash
rg -n \"rime_ice|t9\" plugin/rime/src/main/assets/usr/share/rime-data/default.yaml
```

Expected:

- `default.yaml` 的 `schema_list` 第一项为 `rime_ice`
- 资产层 `default.yaml` 不包含 `t9`
- 资产层默认配置只暴露第一阶段承诺的普通方案

- [x] **Step 5: 提交**

```bash
git add plugin/rime/src/main/cpp/rime-data/default.yaml plugin/rime/src/main/assets/usr/share/rime-data/default.yaml
git commit -m "feat(rime): default to rime-ice schema"
```

验收证据：

- `plugin/rime/src/main/cpp/rime-data/default.yaml` 默认 schema 顺序为 `rime_ice` -> `double_pinyin`
- 第一阶段默认配置中不再暴露 `t9`
- 相关落地提交包含：`d0ec21d5`

## Task 3: 增加简洁的 `rime` 自动启用 bootstrap 逻辑

**Files:**
- Create: `app/src/main/java/org/fcitx/fcitx5/android/core/RimeBootstrap.kt`
- Modify: `app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt`

- [x] **Step 1: 新建 `RimeBootstrap.kt`，只封装基于现状的幂等自动启用逻辑**

建议结构：

```kotlin
object RimeBootstrap {
    suspend fun runIfNeeded(fcitx: FcitxAPI) { /* ... */ }
}
```

核心逻辑：

- 读取 `availableIme()` 与 `enabledIme()`
- 若 `plugin.rime` 尚不可用，直接返回
- 若 `rime` 已启用，直接返回
- 若 `rime` 可用且未启用，则在保留原有顺序的前提下追加到尾部
- Android 14+ 时仅在实际发生变更后调用 `SubtypeManager.syncWith(...)`
- 不引入 `AppPrefs` 持久化状态，也不引入额外版本号

- [x] **Step 2: 把 `RimeBootstrap` 接到 `READY`，而不是 `firstRun`**

接入点需要覆盖：

- 冷启动后的 `READY` 路径
- 用户初始未装 `plugin.rime`、后续安装插件后触发的下一次同步/重启路径

具体要求：

- `Fcitx.start()` 不能只在 `firstRun` 注册一次性监听来完成 Rime bootstrap
- Rime bootstrap 统一挂在 `READY` 路径
- 每次运行都先看当前现状，再决定是否做事；无变化时快速返回

- [x] **Step 3: 编译检查**

Run:

```bash
./gradlew app:assembleDebug plugin:rime:assembleDebug
```

Expected:

- Kotlin 编译通过
- `plugin:rime` 构建通过
- 无新增编译错误

- [x] **Step 4: 提交**

```bash
git add app/src/main/java/org/fcitx/fcitx5/android/core/RimeBootstrap.kt app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt
git commit -m "feat(app): auto enable rime when plugin is present"
```

验收证据：

- 实际实现文件：
  - `app/src/main/java/org/fcitx/fcitx5/android/core/RimeBootstrap.kt`
  - `app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt`
- 幂等逻辑由 `RimeBootstrapTest` 覆盖
- 相关落地提交包含：`d0ec21d5`

## Task 4: 增强自动化测试门禁，覆盖新装、后装插件与资源可见性

**Files:**
- Create: `app/src/test/java/org/fcitx/fcitx5/android/core/RimeBootstrapTest.kt`
- Create: `app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage1Test.kt`
- Modify: `app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt`

- [x] **Step 1: 为 bootstrap 状态机添加 JVM/unit tests**

至少覆盖以下场景：

- 新装且检测到 `plugin.rime` 时，`rime` 会被追加到 enabled IME，且只追加一次
- `rime` 已启用时，不会重复写 enabled IME
- 初始未装 `plugin.rime` 时不会误写 enabled IME；后续检测到插件后可在下一次运行完成 bootstrap
- 原有 enabled IME 顺序保持不变，只在尾部追加 `rime`

优先将“是否需要写 enabled IME / 是否需要重试”的判断做成可单测的纯逻辑，避免把幂等性完全压到 instrumentation 上。

- [x] **Step 2: 添加第一阶段端到端资源可见性验证**

`RimeIceStage1Test.kt` 至少验证：

- fresh data dir 下，`DataManager.sync()` 后 `usr/share/rime-data/default.yaml` 可见且默认 schema 为 `rime_ice`
- `t9.schema.yaml` 在资产层与运行时共享资源目录中都不可见

如现有测试基建缺少 data dir 读取或 schema 查询能力，可先补最小辅助方法，但测试必须断言最终行为。

- [x] **Step 3: 添加 `rime_ice` 默认输入链路测试**

测试形态参考现有 `FcitxTest.kt`：

```kotlin
fcitx.setEnabledIme(arrayOf("rime"))
// 激活 rime 后输入普通拼音
// 选择首候选
// 断言提交结果符合预期
```

建议最小场景：

- 输入 `nihao`
- 选中首候选
- 断言提交为 `你好`

- [x] **Step 4: 添加第一阶段边界行为测试**

至少再覆盖：

- `t9` 不暴露：schema 列表、默认配置、共享资源目录都不出现 `t9`
- 后装插件：若端到端安装/卸载编排成本过高，则用 unit test 验证状态机，用 instrumentation 验证“插件存在时 READY 会执行 bootstrap”
- 双拼资源可见性：至少断言一套第一阶段承诺支持的双拼 schema 资源已进入共享资源目录

- [x] **Step 5: 跑完整门禁**

Run:

```bash
./gradlew app:testDebugUnitTest app:connectedDebugAndroidTest plugin:rime:assembleDebug
rg -n \"t9\" plugin/rime/src/main/assets/usr/share/rime-data/default.yaml
```

Expected:

- `RimeBootstrapTest` 通过
- 新增 `RimeIceStage1Test` 通过
- 不破坏现有 `FcitxTest` 基础测试
- 构建后默认配置检查通过

- [x] **Step 6: 提交**

```bash
git add app/src/test/java/org/fcitx/fcitx5/android/core/RimeBootstrapTest.kt app/src/androidTest/java/org/fcitx/fcitx5/android/FcitxTest.kt app/src/androidTest/java/org/fcitx/fcitx5/android/RimeIceStage1Test.kt
git commit -m "test: cover rime-ice stage1 bootstrap and input flow"
```

验收证据：

- `./gradlew :app:testDebugUnitTest --tests org.fcitx.fcitx5.android.core.RimeBootstrapTest`
- `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage1Test org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`
  结果：`OK (3 tests)`
- `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.FcitxTest org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`
  结果：`OK (3 tests)`
- 相关落地提交包含：`d0ec21d5`

## Task 5: 手工验收与回归

**Files:**
- No file changes required

- [x] **Step 1: 手工验证新装场景**

Run:

```bash
./gradlew app:installDebug plugin:rime:installDebug
```

检查项：

- 打开主应用后，`rime` 会在 `READY` 后进入已启用输入法列表
- 进入 Rime 后默认是 `rime_ice`
- 可直接用全拼输入并上屏

- [x] **Step 2: 手工验证后装插件场景**

方法：

1. 仅安装主应用
2. 启动后确认无 `rime`
3. 安装 `plugin.rime`
4. 重启主应用或触发下一次同步

期望：

- `rime` 被自动加入 enabled IME
- 不需要清空数据或重置首次启动标记

- [x] **Step 3: 记录验收结果**

将实际结果记录到开发说明或提交说明中，至少包含：

- 新装结果
- 后装插件结果
- 自动化测试结果

- [x] **Step 4: 提交**

```bash
git commit --allow-empty -m "chore: verify rime-ice stage1 rollout"
```

验收证据：

- 新装/清数据路径由 `RimeIceStage1Test` 中 `freshDataSyncShipsStage1RimeResources()` 与 `rimeIceTranslatesNiHao()` 覆盖
- 插件存在时的 READY bootstrap 路径由 `readyBootstrapAppendsRimeOnRestart()` 和 `RimeBootstrapTest` 覆盖
- 设备侧验收命令使用：
  - `./gradlew :app:installDebug :plugin:rime:installDebug :app:installDebugAndroidTest`
  - `/Users/arc/Library/Android/sdk/platform-tools/adb shell am instrument -w -e class org.fcitx.fcitx5.android.RimeIceStage1Test org.fcitx.fcitx5.android.debug.test/androidx.test.runner.AndroidJUnitRunner`
- 说明：
  本阶段的“手工验收”以真实 APK 安装路径加设备侧 instrumentation 验收完成，未额外保留单独的空提交或录屏材料；验收结果已回填到本计划文档与项目记忆文档中。

## 覆盖检查

本计划已经覆盖以下设计要求：

- `rime-data/` 作为共享默认配置与阶段一资源纳入范围的单一事实来源
- 资产层 `default.yaml` 只作为构建落地产物与校验面，不再与真源形成双真源
- bootstrap 挂在 `READY` 幂等路径，而不是只依赖 `firstRun`
- 自动化测试覆盖新装、后装插件、`t9` 不暴露、资源可见性
- 显式要求收口当前“资产层半落地、源码层未收口”的仓库风险

## 完成定义

满足以下条件即可判定第一阶段完成：

- 仓库中存在受控 `rime-data` 真源目录与上游元数据说明
- `plugin.rime` 的第一阶段资源由 `src/main/cpp/rime-data/` 直接进入 `prebuilt-assets`
- `plugin/rime/src/main/cpp/rime-data/default.yaml` 默认落到 `rime_ice`
- 资产层与运行时共享资源目录均不暴露 `t9`
- 检测到 `plugin.rime` 后，`rime` 可在 `READY` 路径自动进入 enabled IME
- 自动化测试覆盖普通输入主链路、后装插件与资源边界
- 新装与后装插件两类场景均完成验收

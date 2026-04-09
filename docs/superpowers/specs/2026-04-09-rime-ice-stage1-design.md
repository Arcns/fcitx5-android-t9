# fcitx5-android 第一阶段 `Rime-ice` 默认集成设计说明

## 1. 文档目标

本文档定义 `fcitx5-android` 集成雾凇拼音 `Rime-ice` 的第一阶段设计，目标是把 `Rime-ice` 普通方案稳定纳入当前工程与产品默认路径，为第二阶段九宫格能力建设提供一个可验证、可维护、可升级的基础底座。

本阶段只解决以下问题：

- 将一份固定版本的 `Rime-ice` 快照纳入仓库并随 `plugin.rime` 一起打包。
- 在检测到 `plugin.rime` 时，自动把 `rime` 加入主应用已启用输入法列表。
- 让新的 Rime 用户默认进入 `rime_ice` 全拼方案。
- 验证 `Rime-ice` 的普通全拼、双拼等方案能在当前 `fcitx5-android` 中正常工作。

## 2. 结论先行

第一阶段的默认方案是：

- 默认 Rime schema：`rime_ice` 全拼
- 默认集成方式：仓库内置快照
- 默认启用行为：检测到 `plugin.rime` 后自动将 `rime` 追加到已启用输入法列表

第一阶段明确不做：

- 不打包、不暴露 `t9.schema.yaml`
- 不打包 `lua/t9_preedit.lua`
- 不实现九宫格键盘 UI
- 不实现拼音侧栏、T9 顶部输入串、逐段消耗输入串、九宫格专用删除/回退逻辑
- 不改动 Rime C++ 内核

## 3. 已确认事实

### 3.1 当前仓库事实

结合当前仓库源码，已确认如下事实：

- `plugin/rime` 已启用 `librime-lua`
  - `plugin/rime/src/main/cpp/CMakeLists.txt` 已链接 `liblua_static.a`
  - `app/src/main/cpp/native-lib.cpp` 已设置 `LUA_PATH` / `LUA_CPATH`
- `plugin/rime` 当前通过 `prebuilt-assets` 将 `usr/share/rime-data` 打进插件资产
  - `plugin/rime/build.gradle.kts`
  - `build-logic/convention/src/main/kotlin/FcitxComponentPlugin.kt`
  - `build-logic/convention/src/main/kotlin/DataDescriptorPlugin.kt`
- 当前 Rime 共享数据目录来自 `rime-data/default.yaml`
  - `plugin/rime/src/main/cpp/fcitx5-rime/src/rimeengine.cpp`
- 当前主应用的“已启用输入法列表”与“可用输入法列表”是两套概念
  - 可用列表来自 `availableInputMethods()`
  - 已启用列表来自 `listInputMethods()` / `setEnabledInputMethods()`
  - 用户当前主要通过设置页手动维护该列表
- 当前工程存在一个空的首启钩子，可作为默认启用初始化入口
  - `app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt` 中的 `onFirstRun()`
- 当前插件发现走 `DataManager.sync()`，后续通过 `getLoadedPlugins()` 和 `FcitxPluginServices.connectAll()` 建立插件接入链路

### 3.2 上游事实

以 `Rime-ice` 官方仓库和官方说明为准，已确认：

- `Rime-ice` 官方 README 当前明确列出 `fcitx5-android + plugin.rime` 为 Android 前端之一，但备注为“暂不支持九宫格”。
- `Rime-ice` 的完整功能要求前端提供 `librime >= 1.8.5` 且带 `librime-lua`。
- `t9.schema.yaml` 并不是第一阶段普通方案所必需，它属于九宫格方案。
- `Rime-ice` 上游默认 `default.yaml` 会同时暴露 `rime_ice`、`t9` 和多套双拼；这不适合作为第一阶段的产品默认行为，需要做受控裁剪。

## 4. 第一阶段范围

### 4.1 In Scope

- 将 `Rime-ice` 普通方案纳入仓库与构建链路
- 让 `plugin.rime` 预装普通 `Rime-ice` 资源
- 让全新用户在 Rime 路径上默认进入 `rime_ice`
- 让已安装 `plugin.rime` 的用户自动拥有 `rime` 这一已启用输入法
- 验证普通全拼、至少一套双拼在当前产品链路中可正常输入、出词、上屏

### 4.2 Out of Scope

- 九宫格 schema、Lua、键盘布局和前端交互
- 候选 comment 的九宫格专用消费策略
- preedit 的九宫格还原
- T9 输入串与拼音分段干预栏
- 九宫格专用删除/回退
- 第二阶段及第三阶段需要的前端协调逻辑

## 5. 设计原则

- 优先复用现有 `plugin/rime` 的资产打包和同步链路，不新造远程安装机制。
- 共享 Rime data 在仓库内只能有一个真源；`C++ install` 输入和 APK 资产都是该真源的派生产物，禁止手工双写。
- 第一阶段只开放“普通方案能稳定跑通”的受控入口，资源集成以受控快照目录为准，不再维护多套来源或通用资源管理机制。
- 第一阶段按首发项目处理，只面向 fresh data 场景设计；老用户升级/迁移不纳入本阶段复杂度预算。
- 运行时默认化逻辑应基于当前事实做幂等判断，避免为阶段一引入额外的迁移状态、版本字段或 deploy 编排。
- 不在第一阶段让用户看到尚不可用的 `t9` 入口。
- 所有默认化逻辑必须幂等，能够覆盖首装和后装插件两种时机。

## 6. 资源集成策略

### 6.1 集成方式

第一阶段采用“仓库内置快照”策略，而不是：

- Git 子模块
- 构建时联网拉取
- 运行时在线下载

原因：

- 构建可复现
- CI 不依赖外网
- 可以受控裁剪 `Rime-ice` 文件集
- 后续升级可通过显式同步上游快照完成

### 6.2 资源组织

建议在 `plugin/rime` 源码树下引入一份受控的 `rime-data/` 目录，直接按最终打包目录形态维护第一阶段共享资源；并补充一个上游元数据说明文件，记录：

- 上游仓库地址
- 锁定提交
- 锁定日期
- 真源目录路径
- 第一阶段保留的 schema/资源范围
- 第一阶段明确排除的文件范围

### 6.3 单一事实来源

第一阶段应直接把最终要进入 `usr/share/rime-data` 的目录作为唯一可编辑真源，避免再维护“源码副本 + 资产副本”的双层结构。

设计约束如下：

- 仓库内只允许一份可手工编辑的 shared Rime data 真源目录；推荐使用 `plugin/rime/src/main/cpp/rime-data/`。
- `default.yaml` 应作为该目录中的一个普通文件存在，不再单独放在 `cpp/` 根目录与资产目录之间双写。
- 构建只负责把这份真源目录安装进最终资产；资产目录若仍被仓库追踪，也只能视为构建产物，不再作为第二编辑入口。
- 文档、代码评审、资源核对都以这份真源目录为准。

### 6.4 第一阶段纳入规则

第一阶段不需要为将来预先实现通用资源管理子系统；只需要维护一份受控快照目录，并把实际要 ship 的普通方案资源裁剪清楚。

第一阶段保留的内容至少包括：

- `rime_ice`
- 至少一套第一阶段决定支持的双拼方案
- 这些方案实际依赖到的共享配置、Lua、OpenCC、词库与文本资源

第一阶段明确不保留：

- `t9` 相关 schema、Lua、词库与说明文件
- 与阶段一产品面无关的历史/兼容性资源
- 仅为回退而保留、但不会在第一阶段产品中使用的额外方案

这样既能避免当前仓库的漂移问题，也不会为了“以后可能通用”而提前引入额外脚本和清单系统。

### 6.5 第一阶段排除的文件范围

以下文件和能力在第一阶段明确不进入产品面：

- `t9.schema.yaml`
- `lua/t9_preedit.lua`
- `others/Hamster/*`
- 其他仅服务九宫格的 schema、补丁和说明文件

## 7. 默认 schema 与共享配置策略

### 7.1 默认值定义

第一阶段默认 schema 必须是 `rime_ice` 全拼。

这意味着：

- 共享 `default.yaml` 中的 `schema_list` 需要以普通方案为主
- 首次部署后，Rime 的默认主路径应是 `rime_ice`
- `t9` 不能出现在第一阶段的默认 `schema_list` 中

### 7.2 配置处理策略

不能直接照搬上游 `Rime-ice` 的完整 `default.yaml`，因为上游默认包含 `t9`。

第一阶段应采用“受控裁剪”策略：

- 保留 `Rime-ice` 默认方案组织思路
- 但只输出第一阶段允许暴露的 schema 列表
- 默认列表至少包含：
  - `rime_ice`
  - 第一阶段承诺支持的双拼方案

### 7.3 与当前内置 Rime 资源的关系

当前仓库里仍带有 `luna/stroke` 等历史资源。第一阶段不再把这些资源视为默认产品面的一部分。

策略为：

- 第一阶段只 ship 首发承诺的内容：`rime_ice`、至少一套双拼，以及这些方案真实依赖到的共享文件。
- `luna/stroke` 等现有资源若不是第一阶段方案运行所必需，不应再以“回退风险”名义保留在产品面中。
- 产品默认配置、测试范围与资源目录都应围绕第一阶段实际承诺内容收敛，而不是继续兼容历史包袱。

## 8. 自动启用 `rime` 的产品策略

### 8.1 行为定义

第一阶段中，“默认集成”不仅是预装资源，还包括：

- 检测到 `plugin.rime` 后，自动将 `rime` 加入已启用输入法列表

### 8.2 为什么不能只靠首装

仅依赖首装逻辑不足以覆盖以下场景：

- 用户先安装主应用，后安装 `plugin.rime`

因此需要一个同时覆盖以下时机的幂等逻辑：

- 每次进入 `READY` 时
- 且该判断必须足够轻量，能够在正常启动路径上快速返回

### 8.3 行为边界

自动启用逻辑必须遵守以下边界：

- 只在 `rime` 可用且尚未启用时追加
- 不重复追加
- 不重排用户已有输入法顺序
- 不移除用户已有输入法

## 9. 初始化与插件接入策略

### 9.1 全新用户

全新用户路径：

- 主应用启动
- 同步数据与插件
- 检测到 `plugin.rime`
- 自动将 `rime` 加入 enabled IME
- 首次进入 Rime 时默认使用 `rime_ice`

### 9.2 后装插件

对于“先装主应用、后装 `plugin.rime`”的用户，第一阶段必须支持：

- 插件被 `DataManager.detectPlugins()` 发现
- 下一次同步/启动后自动启用 `rime`
- 首次进入 Rime 时默认进入 `rime_ice`

### 9.3 幂等规则

第一阶段不为“升级/迁移”引入额外持久化状态，运行时只基于当前事实做幂等判断：

- 若 `plugin.rime` 不可用，则不做任何写操作。
- 若 `rime` 已在 enabled IME 列表中，则不重复追加。
- 若 `rime` 可用但尚未启用，则在保留现有顺序的前提下追加到尾部。
- 共享 `default.yaml` 只作为 fresh data 下的默认方案入口，不承担运行时重置或迁移职责。

## 10. 推荐实现结构

推荐增加一个小型内部 helper，集中处理：

- `plugin.rime` 可用性检测
- `rime` 自动启用
- 基于现状的幂等判断

推荐避免把逻辑直接散落在：

- `Fcitx.kt`
- `DataManager`
- 设置页 Fragment
- 插件服务连接代码

这样可以降低后续第二阶段继续接入 Rime 特殊逻辑时的耦合。

## 11. 验收口径

第一阶段完成的判断标准：

- APK 内预装 `Rime-ice` 普通方案资源
- 仓库中 shared Rime data 只有一个真源，打包产物与 native install 输入保持一致
- 检测到 `plugin.rime` 后，`rime` 自动进入 enabled IME 列表
- fresh data 下默认进入 `rime_ice` 全拼
- 普通全拼输入可正常出词和上屏
- 至少一套双拼方案可正常切换和输入
- 第一阶段产品面中不出现 `t9`

自动化验收基线至少覆盖以下场景：

- 一层纯逻辑测试：验证何时应该追加 `rime`，以及不会重复追加。
- 一层端到端测试：验证 fresh data 下默认进入 `rime_ice`、普通输入链路可用、`t9` 不暴露。
- 构建后检查：确认打包出的 `rime-data` 与真源目录一致，且不包含 `t9`。

## 12. 风险与后续事项

### 12.1 主要风险

- `Rime-ice` 文件集较大，第一阶段需要控制纳入范围，避免无关资源膨胀。
- 默认 schema 与资源清单若继续双写，仍会在后续阶段形成漂移。
- 自动启用 `rime` 逻辑若时机选错，可能出现“可用但未进入 enabled IME”的漏执行场景。

### 12.2 第一阶段不解决的风险

- 九宫格前端尚不存在，因此不能让 `t9` 提前露出。
- 主候选栏当前默认仍是 bulk candidate 通道，这一问题属于第二阶段及以后需要处理的内容，不影响第一阶段普通方案落地。
- 若未来项目进入真实升级阶段，届时再单独设计迁移与 deploy 语义，不在第一阶段预埋复杂度。

## 13. 参考依据

### 仓库内源码路径

- `plugin/rime/build.gradle.kts`
- `plugin/rime/src/main/cpp/CMakeLists.txt`
- `plugin/rime/src/main/cpp/rime-data/default.yaml`
- `plugin/rime/src/main/assets/usr/share/rime-data/default.yaml`
- `plugin/rime/src/main/cpp/fcitx5-rime/src/rimeengine.cpp`
- `app/src/main/cpp/native-lib.cpp`
- `app/src/main/java/org/fcitx/fcitx5/android/core/Fcitx.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/core/data/DataManager.kt`
- `app/src/main/java/org/fcitx/fcitx5/android/ui/main/settings/im/InputMethodListFragment.kt`

### 上游官方资料

- `Rime-ice`: <https://github.com/iDvel/rime-ice>
- `librime`: <https://github.com/rime/librime>
- `librime-lua`: <https://github.com/hchunhui/librime-lua>
- `Trime`: <https://github.com/osfans/trime>
- `Hamster`: <https://github.com/imfuxiao/Hamster>

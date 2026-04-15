# `librime-predict` 官方 `predict.db` 生成链路梳理

## 1. 目的

这份文档只回答一件事：

在当前项目准备自维护简体 `predict.db` 之前，先把 `librime-predict` 官方认可的生成方式、输入格式、运行时约束和可复现校验链路整理清楚，避免继续靠猜测改库。

这不是“如何立刻做出一份最优中文预测库”的答案，而是“官方工具链到底怎么工作”的底稿。

## 2. 结论先行

- `predict.db` 不是黑盒专有格式，官方仓库明确提供了生成工具。
- 官方生成链有两层：
  1. `make_predict_data`：把上游频次数据整理成中间三列表。
  2. `build_predict`：把三列表编译成 `predict.db`。
- `build_predict` 的输入已经被源码写死为三列空白分隔：
  - `key`
  - `candidate_text`
  - `weight`
- 官方 CI 会直接用发布版 `predict.txt` 重建 `predict.db`，并与 release 中的 `predict.db` 做字节级 `diff`。
- 运行时预测查询是对 `last_commit.text` 做精确匹配，不会自动帮我们做简繁归一化。
- 因此，如果项目只做简体市场，后续自建简体库时必须保证：
  - 查询 key 是简体
  - 候选文本也是简体
  - 不能只把候选文本转简体而保留繁体 key

## 3. 官方源码入口

### 3.1 使用说明

- [librime-predict README](https://github.com/rime/librime-predict/blob/master/README.md)

README 明确说明：

- `predict.db` 默认放在 Rime user/shared 目录
- schema 中通过 `predictor/db` 指定文件名
- engine 需要启用 `predictor` 和 `predict_translator`

### 3.2 数据库生成工具

- [tools/build_predict.cc](https://github.com/rime/librime-predict/blob/master/tools/build_predict.cc)
- [tools/CMakeLists.txt](https://github.com/rime/librime-predict/blob/master/tools/CMakeLists.txt)
- [CMakeLists.txt](https://github.com/rime/librime-predict/blob/master/CMakeLists.txt)

这里能确认两点：

- `build_predict` 是官方随插件一起构建的工具，不是第三方脚本。
- `BUILD_TOOLS` 默认开启，说明这条生成链本来就是官方支持路径。

### 3.3 数据准备工具

- [tools/make_predict_data/src/main.rs](https://github.com/rime/librime-predict/blob/master/tools/make_predict_data/src/main.rs)

这个工具负责把更接近语料/频次表的输入，转换成 `build_predict` 所需的三列表。

### 3.4 运行时实现

- [src/predictor.cc](https://github.com/rime/librime-predict/blob/master/src/predictor.cc)
- [src/predict_engine.cc](https://github.com/rime/librime-predict/blob/master/src/predict_engine.cc)
- [src/predict_db.h](https://github.com/rime/librime-predict/blob/master/src/predict_db.h)
- [src/predict_db.cc](https://github.com/rime/librime-predict/blob/master/src/predict_db.cc)

这些文件决定了生成出来的 `predict.db` 到底怎样被查询和加载。

### 3.5 官方可复现校验

- [CI workflow](https://github.com/rime/librime-predict/blob/master/.github/workflows/ci.yml)

官方 CI 的关键步骤是：

```bash
wget https://github.com/rime/librime-predict/releases/download/data-1.0/predict.txt
wget -O release.db https://github.com/rime/librime-predict/releases/download/data-1.0/predict.db
cat predict.txt | ../plugins/predict/bin/build_predict
diff predict.db release.db
```

这意味着：

- release 中的 `predict.db` 本身就是 `build_predict` 产物
- `predict.txt -> predict.db` 这条链在官方侧是可复现、可校验的

## 4. `build_predict` 的真实输入格式

`build_predict.cc` 的读取方式是：

```cpp
std::cin >> key;
std::cin >> entry.text >> entry.weight;
```

也就是三列空白分隔：

```text
key candidate_text weight
```

官方示例文件是：

- [data/sample.txt](https://github.com/rime/librime-predict/blob/master/data/sample.txt)

样例内容类似：

```text
$	我	7
其	一	7
本	地	7
關	點	7
```

这里已经能看出 `predict.txt` 的语义：

- 第一列 `key` 是“前文”
- 第二列是下一词/后续片段候选
- 第三列是权重

## 5. `make_predict_data` 的输入语义

`make_predict_data` 的输入不是三列，而是两列 TSV：

```text
phrase_or_ngram<TAB>weight
```

它的转换逻辑由源码明确决定：

### 5.1 单个词条，不含空格

如果 key 本身不含空格，例如：

```text
中国	100
```

工具会把这个词拆成多个“前缀 -> 剩余后缀”：

- `中 -> 国`

更长词同理，例如：

```text
中华人民共和国	100
```

会得到：

- `中 -> 华人民共和国`
- `中华 -> 人民共和国`
- `中华人 -> 民共和国`
- ...

### 5.2 含空格的二元组

如果 key 含空格，例如：

```text
中国 人民	100
```

工具会把它解释成二元组：

- `中国 -> 人民`

源码里还显式跳过了：

- `xxx $`

也就是把 `$` 当作句首/边界占位，而不是正常候选。

### 5.3 去重规则

若同一个 `key -> value` 出现多次，工具保留最大权重，不做求和。

### 5.4 可选裁剪

`make_predict_data` 还支持：

- `--filter_weight`
- `--max_candidates`

这意味着它既能做原始展开，也能在生成中间三列表时顺手做低频裁剪。

## 6. `predict.db` 的内部与兼容性约束

### 6.1 格式标识

`predict_db.cc` 和 `predict_db.h` 里明确写了：

- 当前写出的格式标识是 `Rime::Predict/1.0`
- 运行时加载时检查的是前缀 `Rime::Predict/`

这说明：

- 当前实现版本是 `1.0`
- 运行时不是死卡某个完整字符串，而是允许同前缀的兼容版本

### 6.2 查询方式是精确匹配

`PredictDb::Lookup()` 使用的是：

- `exactMatchSearch`

而 `predictor.cc` 里传入查询词的来源是：

- `ctx->commit_history().back().text`

也就是“最近一次真实上屏文本”。

因此运行时语义非常明确：

- 上屏什么文字，就拿什么文字去查库
- 不自动做简繁转换
- 不自动做同义归一

### 6.3 候选输出不再二次变换

`predict_engine.cc` 会把 DB 中的候选文本直接包成：

- `SimpleCandidate("prediction", ..., db_->GetEntryText(*it))`

这意味着：

- 库里是什么文本，候选栏就拿到什么文本
- 若库里是繁体，候选默认就是繁体

## 7. 对“简体市场”最关键的工程含义

这部分不是猜测，而是从运行时源码直接推出来的限制。

### 7.1 不能只改候选，不改 key

如果我们只把候选文本转成简体，但保留繁体 key：

- 上屏 `中国`
- 查询 key 用的是 `中国`
- 库里若只有 `中國 -> ...`
- 则不会命中

所以“只修显示”不是正确方案。

### 7.2 不能指望运行时自动简繁归一

当前 `librime-predict` 本身不负责简繁转换。

因此如果项目只做简体市场，最稳妥的方向是：

- 在生成 `predict.db` 之前，就把 key 和 value 都整理成简体
- 让最终库本身就是 `zh-Hans` 语料

### 7.3 简体化应该发生在文本数据层，不是 DB 二进制层

因为官方工具链是：

`上游文本频次 -> make_predict_data -> build_predict -> predict.db`

所以正确的简体化位置应当是：

- 上游频次文本
- 或 `make_predict_data` 产出的三列表

而不是直接去 patch 二进制 `predict.db`。

## 8. 官方链路下最安全的自建方案

如果后续我们要给当前项目生成自维护简体 `predict.db`，按现有证据，最安全的路径应当是：

1. 先确定上游文本数据源
   - 格式最好是“词/短语 + 频次”或“二元组 + 频次”
2. 在文本层完成统一简体化
   - key 与 value 同步处理
3. 用官方 `make_predict_data` 生成中间三列表
4. 用官方 `build_predict` 生成 `predict.db`
5. 用目标运行时版本做加载和查询验证

相比“自己逆向 DB 格式再写入”，这条路风险最低。

## 9. 当前仓库里的复现脚本

为了把这条链固定下来，当前仓库已经补了 3 个宿主机脚本：

- [tools/predict/bootstrap_official_toolchain.sh](/Users/arc/AndroidStudioProjects/fcitx5-android/tools/predict/bootstrap_official_toolchain.sh)
- [tools/predict/build_predict_db_from_tsv.sh](/Users/arc/AndroidStudioProjects/fcitx5-android/tools/predict/build_predict_db_from_tsv.sh)
- [tools/predict/reproduce_official_release.sh](/Users/arc/AndroidStudioProjects/fcitx5-android/tools/predict/reproduce_official_release.sh)
- [tools/predict/simplify_predict_tsv.py](/Users/arc/AndroidStudioProjects/fcitx5-android/tools/predict/simplify_predict_tsv.py)
- [tools/predict/build_simplified_predict_db_from_official_release.sh](/Users/arc/AndroidStudioProjects/fcitx5-android/tools/predict/build_simplified_predict_db_from_official_release.sh)

职责分别是：

- `bootstrap_official_toolchain.sh`
  - 拉取 `librime` 与 `librime-predict`
  - 把 `librime-predict` 以 plugin 方式挂进 `librime/plugins/predict`
  - 用本机 `clang/clang++` 构建官方 `build_predict`
- `build_predict_db_from_tsv.sh`
  - 输入官方三列表
  - 调用 `build_predict` 输出 `predict.db`
- `reproduce_official_release.sh`
  - 下载官方 `data-1.0/predict.txt`
  - 下载官方 `data-1.0/predict.db`
  - 本地重建 `predict.db`
  - 与官方 release 做字节级比较
- `simplify_predict_tsv.py`
  - 对官方三列表的 key 与 value 同步做 `t2s`
  - 对简体化后发生碰撞的 `key -> value` 保留最大权重
- `build_simplified_predict_db_from_official_release.sh`
  - 先确保官方 release 可复现
  - 再产出项目可直接落库的简体 `predict.db`

### 9.1 一次性准备

如果本机没有 `cmake`，可以像这次一样在仓库外准备一份隔离环境：

```bash
python3 -m venv .codex-host-build/venvs/cmake
.codex-host-build/venvs/cmake/bin/pip install cmake
```

然后直接运行：

```bash
tools/predict/reproduce_official_release.sh
```

若要直接生成项目使用的简体预测库，可以运行：

```bash
tools/predict/build_simplified_predict_db_from_official_release.sh
```

默认会覆盖：

```text
plugin/rime/src/main/cpp/rime-data/predict.db
```

## 10. 本机实测结果

这部分是今天在当前工作机上真实跑出来的结果，不再只是建议流程。

### 10.1 执行命令

```bash
tools/predict/reproduce_official_release.sh
```

### 10.2 实测结论

- 复现成功
- 官方 `predict.txt` 在本机上可被官方 `build_predict` 重建为与 release 完全一致的 `predict.db`
- 当前脚本会输出：

```text
Official predict.db reproduced successfully.
predict.txt: .../predict.txt
release db: .../release-predict.db
rebuilt db: .../rebuilt-predict.db
```

### 10.3 本机实际依赖

本次构建不是在 Android NDK 里完成，而是在宿主机上复现官方宿主工具链。

当前机器上实际被 CMake 解析到的依赖包括：

- Xcode `clang`
- `gflags`
- `glog`
- `yaml-cpp`
- `leveldb`
- `opencc`
- `X11/keysym.h`（来自 macOS SDK / Tk framework headers）

这些依赖是“这台机器当前已具备的构建条件”，不是说未来 Linux/CI 也必须逐字照搬；但至少说明当前仓库附带的脚本已经能在真实环境下跑通官方复现。

### 10.4 本轮补掉的两个坑

这次把两类容易误伤复现的环境问题也顺手固定了：

- 避开 PATH 中被 `depot_tools` 劫持的 `ninja`
  - 脚本现在固定用 `Unix Makefiles`
- 避免 `bootstrap` 的构建日志污染命令替换返回值
  - 现在只有最终 `build_predict` 路径走 stdout，其余日志都走 stderr

## 11. 官方链路下最安全的自建方案

如果后续我们要给当前项目生成自维护简体 `predict.db`，按现有证据，最安全的路径应当是：

1. 先确定上游文本数据源
   - 格式最好是“词/短语 + 频次”或“二元组 + 频次”
2. 在文本层完成统一简体化
   - key 与 value 同步处理
3. 用官方 `make_predict_data` 生成中间三列表
4. 用官方 `build_predict` 生成 `predict.db`
5. 用目标运行时版本做加载和查询验证

当前不建议再做的事：

- 不建议继续猜测第三方失效 `predict.db` 的内部结构
- 不建议直接二进制 patch 现有 `predict.db`
- 不建议只把候选显示转简体就当成完成

## 12. 当前阶段的建议

基于这次整理与实测，下一步最稳妥的工作顺序是：

1. 先基于已跑通的官方工具链固化“简体市场数据输入规范”
2. 再选定简体数据源
3. 再做“全简体 key + 全简体 value”的自建库
4. 最后才把它 drop-in 到当前 `fcitx5-android` 运行时里做 Android 侧验证

## 13. 本轮已确认与未确认

### 13.1 已确认

- 官方生成工具是 `make_predict_data` + `build_predict`
- `build_predict` 输入是三列 `key text weight`
- 官方 CI 能重建 release `predict.db`
- 当前仓库里的宿主机脚本已经能在本机真实复现 `data-1.0`
- 运行时查询是对最近 commit 文本做精确匹配
- 当前运行时不会自动帮我们做简繁转换

### 13.2 还未确认

- 哪一份简体语料最适合当前项目
- 简体化时是否需要保留少量简繁同形混合条目
- 我们的目标 Android/Rime 运行环境是否必须用某个特定 Linux 构建产物才 100% 兼容

这些问题应该留到下一轮“项目自建简体库方案”里再做，不应该混进这一轮的官方链路确认里。

# fcitx5-android-t9

本项目来自 [fcitx5-android/fcitx5-android](https://github.com/fcitx5-android/fcitx5-android)，在原 Android 输入法框架基础上扩展了拼音九宫格输入法。

## 主要修改

- 新增 T9 九宫格键盘布局、按键资源和键盘窗口接入。
- 新增 T9 会话层，支持数字串解析、拼音候选侧栏、可读输入预览、候选选择、回删和状态恢复。
- 新增 Rime `t9.schema.yaml`、T9 Lua 处理器和候选转换逻辑，用于拼音九宫格输入。
- 补充 T9 相关单元测试、烟雾测试和输入验收测试。

## 构建

```shell
./gradlew :app:assembleDebug
```

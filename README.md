# 纸飞工作台 · PaperFly Workbench

在 Android 平板上把几个应用放进同一个工作台。主区用来处理手头的事，侧栏保留其他应用的实时画面。轻点侧卡即可换主，也可以把两张卡拖到一起分屏。保存应用组合后，下次能一键打开。

**[下载 Android V1.0.0](https://github.com/businiaoyo/paperfly-workbench/releases/tag/v1.0.0)** · [首次激活](#首次激活) · [兼容性](#兼容性) · [从源码构建](#从源码构建)

![小米平板 7S Pro 上的工作台全屏，主区打开系统壁纸，左侧同时保留五张应用卡片](docs/fullscreen-v1.webp)

*V1.0.0 横屏实机截图。系统栏与 Dock 已收起，部分侧卡预览已作隐私模糊处理。*

## 怎么用

- **切换与分屏**　从侧栏或 Dock 添加应用。点侧卡切到主区，向主区拖入可合并分屏，拖两窗之间的分隔条可调整份额。多应用卡片也可以切换到自由布局。
- **保存常用组合**　在管理首页保存一组应用和排列。下次打开组合，就能恢复这组工作环境。
- **调整工作区**　侧栏有默认、紧凑和仅图标三种宽度。整个工作台全屏可收起系统栏和 Dock，给主区留出更多空间。

## 首次激活

1. 从上方发布页下载 APK 并安装，打开工作台，进入无线激活。系统需要 Android 11 或更高版本。
2. 在系统开发者选项中打开无线调试，选择「使用配对码配对设备」。保持配对弹窗打开，在工作台的无线激活通知中输入六位配对码。
3. 回到工作台，确认服务已连接，再添加第一个应用。重启设备或覆盖安装后，如提示服务未连接，可用已配对身份重新连接。

激活通过本机 ADB 启动辅助服务，用于管理工作台里的应用窗口和输入，无需 root。无线配对仅连接本机回环地址。使用电脑也可通过 [macOS USB 激活脚本](scripts/activate-usb.command) 激活。

## 兼容性

开发期间在荣耀平板、小米平板 7 系列、联想小新平板 Pro GT 上验证过部分场景。系统版本和应用本身会影响软键盘、旋转与窗口尺寸变化。例如荣耀部分设备的微信全屏会保持原生比例，可能留边。V1 发布前重新执行了自动检查，未逐台重跑实机回归。

GitHub 用户可从 [Releases](https://github.com/businiaoyo/paperfly-workbench/releases) 获取更新。公开构建中的「软件更新」会打开 GitHub 发布页。

## 从源码构建

准备 JDK 17 和 Android SDK Platform 34，将 ANDROID_HOME 指向 SDK 目录，在项目根目录运行以下命令。

```sh
python3 scripts/check-architecture.py
./gradlew :app:testDebugUnitTest :wireless-adb:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。V1 公开源码通过架构检查和 464 项单元测试，App Debug Lint 为 0 错误、46 条警告。

## 源码导航

| 入口 | 负责的工作 |
| --- | --- |
| [model](app/src/main/java/cn/paperfly/workbench/model) 与 [data](app/src/main/java/cn/paperfly/workbench/data) | 工作台、卡片和成员的稳定身份，草稿与保存组合的读写和迁移 |
| [StageLayout](app/src/main/java/cn/paperfly/workbench/StageLayout.java) 与 [CardSession](app/src/main/java/cn/paperfly/workbench/CardSession.java) | 工作台几何、卡片归属、焦点、合并与拆分 |
| [WorkbenchService](app/src/main/java/cn/paperfly/workbench/WorkbenchService.java) | 创建自有虚拟显示器、管理应用任务与输入 |
| [无线 ADB 模块](third_party/libadb-android-bc/UPSTREAM.md) | 本机配对、连接和协议测试，含上游版本与许可说明 |

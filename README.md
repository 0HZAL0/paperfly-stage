# 纸飞工作台 · PaperFly Stage

这是 Android 开发分支，包含尚未进入正式版的 Android 11 适配和近期修复。正式版 APK 继续通过 [GitHub Releases](https://github.com/businiaoyo/paperfly-stage/releases) 提供。

在 Android 平板上，看视频时可以把时钟留在侧栏，也可以把两个应用并排拉到眼前。轻点侧卡，它就来到主区；原来的主应用退到侧栏，随时可以切回来。

**[下载 Android 版](https://github.com/businiaoyo/paperfly-stage/releases/latest)** · [首次激活](#首次激活) · [多任务布局](#多任务布局) · [兼容性](#兼容性)

![默认工作台，左侧为实时应用卡，右侧是哔哩哔哩 HD，底部显示 Dock](docs/screens/default.webp)

*小米平板 7S Pro，V1.0.0。进入工作台时，左边是等待切换的应用，右边是主应用，底部 Dock 用来切换和添加应用。*

## 给主应用留多少空间

默认侧栏方便看预览。横屏写作或看视频时，可以把侧栏收紧；只想保留切换入口时，可以切到仅图标。

| 紧凑侧栏 | 仅图标侧栏 |
| --- | --- |
| [![紧凑侧栏](docs/screens/compact.webp)](docs/screens/compact.webp) | [![仅图标侧栏](docs/screens/icons.webp)](docs/screens/icons.webp) |

Dock 可以单独隐藏。想减少侧栏应用的活动时，也可以关闭「侧栏保持活跃」，再点侧卡时恢复。

| 隐藏 Dock | 侧栏暂停角标 |
| --- | --- |
| [![隐藏 Dock](docs/screens/hide-dock.webp)](docs/screens/hide-dock.webp) | [![侧栏暂停角标](docs/screens/pause.webp)](docs/screens/pause.webp) |

## 在主区同时用几个应用

把侧卡拖进主区，两张卡就能合成分屏。拖中间的分隔条，把更多宽度给正在用的应用；切换到另一张卡时，分屏组可以一起退回侧栏。自由布局允许分别移动和缩放窗口。

| 并排分屏 | 拖动后重新分配宽度 |
| --- | --- |
| [![并排分屏](docs/screens/split.webp)](docs/screens/split.webp) | [![拖动后重新分配宽度](docs/screens/split-resized.webp)](docs/screens/split-resized.webp) |

![自由窗口，哔哩哔哩 HD 和时钟窗口错开放置](docs/screens/freeform.webp)

## 多任务布局

想直接操作每个窗口，可以点左上角的多任务图标。下面是双窗、三窗和四窗的全部 12 种布局。点图可以放大；在 App 里，用 Dock 右侧的布局按钮切换。

| 左右双分 | 上下双分 |
| --- | --- |
| [![左右双分](docs/screens/two-columns.webp)](docs/screens/two-columns.webp) | [![上下双分](docs/screens/two-rows.webp)](docs/screens/two-rows.webp) |

| 左一右二 | 左二右一 | 三列并排 |
| --- | --- | --- |
| [![左一右二](docs/screens/three-left.webp)](docs/screens/three-left.webp) | [![左二右一](docs/screens/three-right.webp)](docs/screens/three-right.webp) | [![三列并排](docs/screens/three-columns.webp)](docs/screens/three-columns.webp) |

| 上一下二 | 上二下一 |
| --- | --- |
| [![上一下二](docs/screens/three-top.webp)](docs/screens/three-top.webp) | [![上二下一](docs/screens/three-bottom.webp)](docs/screens/three-bottom.webp) |

| 四宫格 | 上三下一 | 上一下三 |
| --- | --- | --- |
| [![四宫格](docs/screens/four-grid.webp)](docs/screens/four-grid.webp) | [![上三下一](docs/screens/four-top-three.webp)](docs/screens/four-top-three.webp) | [![上一下三](docs/screens/four-bottom-three.webp)](docs/screens/four-bottom-three.webp) |

| 左一右三 | 左三右一 |
| --- | --- |
| [![左一右三](docs/screens/four-right-three.webp)](docs/screens/four-right-three.webp) | [![左三右一](docs/screens/four-left-three.webp)](docs/screens/four-left-three.webp) |

## 把常用应用存成组合

把一起使用的应用保存成组合。下次在启动页点一下就能一起打开，也可以把组合添加到桌面快捷方式。

![启动页展示上次使用的工作台和已保存的应用组合](docs/screens/combinations.webp)

## 首次激活

1. 从上方发布页下载 APK 并安装，打开工作台，进入无线激活。系统需要 Android 11 或更高版本。
2. 在系统开发者选项中打开无线调试，选择「使用配对码配对设备」。保持配对弹窗打开，在工作台的无线激活通知中输入六位配对码。
3. 回到工作台，确认服务已连接，再添加第一个应用。重启设备或覆盖安装后，如提示服务未连接，可用已配对身份重新连接。

激活通过本机 ADB 启动辅助服务，用于管理工作台里的应用窗口和输入，无需 root。无线配对仅连接本机回环地址。使用电脑也可通过 [macOS USB 激活脚本](scripts/activate-usb.command) 激活。

## 兼容性

开发期间在荣耀平板、小米平板 7 系列、联想小新平板 Pro GT 上验证过部分场景。系统版本和应用本身会影响软键盘、旋转与窗口尺寸变化。例如荣耀部分设备的微信全屏会保持原生比例，可能留边。V1 发布前重新执行了自动检查，未逐台重跑实机回归。

GitHub 用户可从 [Releases](https://github.com/businiaoyo/paperfly-stage/releases) 获取更新。公开构建中的「软件更新」会打开 GitHub 发布页。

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

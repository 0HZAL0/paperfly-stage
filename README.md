# 纸飞工作台 · PaperFly Stage

在 Android 平板与手机上，看视频时可以把时钟留在侧栏或顶部卡片栏，也可以把多个应用并排拉到眼前。轻点卡片，它就来到主区；原来的主应用退回卡片栏，随时可以切回来。

**[下载 Android 版](https://github.com/businiaoyo/paperfly-stage/releases/latest)** · [手机竖屏模式](#手机竖屏模式) · [多任务布局](#多任务布局) · [首次激活](#首次激活) · [兼容性](#兼容性)

![默认工作台，左侧为实时应用卡，右侧是哔哩哔哩 HD，底部显示 Dock](docs/screens/default.webp)

*小米平板 7S Pro，V1.0.0。进入工作台时，左边是等待切换的应用，右边是主应用，底部 Dock 用来切换和添加应用。*

## 给主应用留多少空间

默认侧栏方便看预览。横屏写作或看视频时，可以把侧栏收紧；只想保留切换入口时，可以切到仅图标。

| 紧凑侧栏 | 仅图标侧栏 |
| --- | --- |
| [![紧凑侧栏](docs/screens/compact.webp)](docs/screens/compact.webp) | [![仅图标侧栏](docs/screens/icons.webp)](docs/screens/icons.webp) |

Dock 可以单独隐藏。想减少侧栏应用的活动时，也可以关闭「侧栏保持活跃」，再点侧卡时恢复。

关闭侧栏活跃后，普通和紧凑侧卡会保留最后一帧。读屏会提示暂停状态与点按恢复。

![隐藏 Dock](docs/screens/hide-dock.webp)

## 手机竖屏模式

手机竖屏下默认启用顶部横向卡片栏，下方主应用全宽 1:1 显示；隐藏 Dock 时，主应用会自动纵向铺满到底部。顶部卡片栏支持左右滑动、轻点换主、向下拖入主区上下分屏，以及向上滑出移除；主卡顶缘正中提供紧凑的 `···` 菜单胶囊。横屏与平板仍保持原有左右侧栏，也可在「外观与比例」中随时切换。

| 隐藏 Dock 满屏形态 | 带 Dock 完整形态 |
| --- | --- |
| [![手机竖屏隐藏 Dock 满屏形态](docs/screens/phone-top-rail-full.webp)](docs/screens/phone-top-rail-full.webp) | [![手机竖屏带 Dock 完整形态](docs/screens/phone-top-rail-dock.webp)](docs/screens/phone-top-rail-dock.webp) |

## 在主区同时用几个应用

把侧卡拖进主区，两张卡就能合成分屏。拖中间的分隔条，把更多宽度给正在用的应用；切换到另一张卡时，分屏组可以一起退回侧栏。自由布局允许分别移动和缩放窗口。

针对锁竖屏应用，横屏下默认以无黑边圆角竖窗居中呈现；长按 Dock 应用图标可随时调节四档窗口比例与三档内容大小。在应用内跳转拉起工作台中的另一张卡片时，目标任务会自动归位并切为主窗口，原应用退回侧栏保留现场。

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

空工作台默认打开应用选择器。需要自动加入最近的后台应用时，可在管理首页的「帮助与设置」中开启「自动添加后台应用」。小米 / Redmi / MIUI 设备还需在开发者选项中同时开启「USB 调试」和「USB 调试（安全设置）」，否则应用画面可显示但无法接收触摸或返回输入。

无线和 USB 激活通过本机 ADB 启动辅助服务，用于管理工作台里的应用窗口和输入，无需 Root。无线配对仅连接本机回环地址。使用电脑也可通过 [macOS USB 激活脚本](scripts/activate-usb.command) 激活。已安装 Shizuku 13+ 的主用户可选择 Shizuku 激活，已 Root 的 Android 14+ 主用户可通过现有 Root 管理器授权激活。

## 兼容性

开发期间在荣耀平板、小米平板 7 / 8 系列、REDMI 手机、OPPO / 一加设备与联想小新平板 Pro GT 上验证过部分场景。支持 Android 14+ 自有虚拟屏高刷新率适配、系统分身应用独立运行与主菜单常用开关全局持久化。系统版本和应用本身会影响软键盘、旋转与窗口尺寸变化，例如荣耀部分设备的微信全屏会保持原生比例，可能留边。每版验证范围见对应的 GitHub 发布说明。

从 V1.1.0 起，可在「管理首页 → 帮助与设置 → 软件更新」检查、下载并校验 GitHub 上的正式版，随后由系统安装器确认安装。V1.0.x 用户可先从 [Releases](https://github.com/businiaoyo/paperfly-stage/releases) 下载 APK 覆盖安装。覆盖安装保留工作台配置，重新打开后可按提示激活。

## 从源码构建

准备 JDK 17 和 Android SDK Platform 34，将 ANDROID_HOME 指向 SDK 目录，在项目根目录运行以下命令。

```sh
python3 scripts/check-architecture.py
./gradlew :app:testDebugUnitTest :wireless-adb:testDebugUnitTest :app:assembleDebug :app:lintDebug
```

安装包位于 `app/build/outputs/apk/debug/app-debug.apk`。

## 源码导航

| 入口 | 负责的工作 |
| --- | --- |
| [model](app/src/main/java/cn/paperfly/workbench/model) 与 [data](app/src/main/java/cn/paperfly/workbench/data) | 工作台、卡片和成员的稳定身份，草稿与保存组合的读写和迁移 |
| [StageLayout](app/src/main/java/cn/paperfly/workbench/StageLayout.java) 与 [CardSession](app/src/main/java/cn/paperfly/workbench/CardSession.java) | 工作台几何、卡片归属、焦点、合并与拆分 |
| [WorkbenchService](app/src/main/java/cn/paperfly/workbench/WorkbenchService.java) | 创建自有虚拟显示器、管理应用任务与输入 |
| [无线 ADB 模块](third_party/libadb-android-bc/UPSTREAM.md) | 本机配对、连接和协议测试，含上游版本与许可说明 |

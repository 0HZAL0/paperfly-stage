# 纸飞工作台 · 低性能设备优化版

基于纸飞工作台 v1.2.4 的独立 Fork，面向运行多应用时容易掉帧的 Android 平板和手机。这个版本着重减少切换和启动时的画面重绘，让工作台更适合性能有限的设备。

原项目由 **businiaoyo** 维护。多窗口工作台、分屏、自由窗口和应用组合都来自上游。原版功能说明和发布记录见 [原项目](https://github.com/businiaoyo/paperfly-stage)。

**[下载最新版 APK](https://github.com/0HZAL0/paperfly-stage/releases/latest)** · 在发布页的 Assets 中选择 `PaperFly-Stage-Smooth-*.apk`。

## 这个版本的改动

| 场景 | 优化 |
| --- | --- |
| 从侧栏切换到已暂停的应用 | 关闭「侧栏保持活跃」后，切换时先显示应用图标遮罩，再淡入应用窗口。暂停截图仅在侧栏卡片内显示。 |
| 依次打开多个新应用 | 手动打开新应用时直接按主卡尺寸布局，减少侧卡升为主卡时的重复动画。应用启动请求依次执行。 |
| 一次添加多个应用 | 在「添加应用」中勾选多个应用，搜索时保留勾选。在普通工作台确认后，第一个勾选的应用进入主卡，其余应用排队启动。 |
| 从空白工作台开始 | 在管理首页的「帮助与设置」开启「每次启动时打开空白工作台」。底栏在空白时只显示「添加应用」，打开首个应用后恢复显示应用图标。 |

开发期间在小米平板 5 上验证了安装和激活，在 MuMu 模拟器上验证了切换暂停卡片、批量添加，以及空白工作台底栏的显示和恢复。

## 安装与激活

下载并安装 APK 后，在桌面打开「纸飞工作台·流畅版」。支持 **Android 11 及以上**，可通过应用内的无线激活、USB ADB 或 Shizuku 连接工作台服务。配对步骤和各厂商的调试开关说明见上游指南，也可以使用仓库中的 USB 脚本。[上游使用指南](https://github.com/businiaoyo/paperfly-stage#3-步快速上手) · [macOS USB 激活脚本](scripts/activate-usb.command)

流畅版使用独立包名 `cn.paperfly.workbench.smooth`，可与原版同时安装。两版各自保存工作台配置，并分别激活。

## 从源码构建

准备 **JDK 17** 和 **Android SDK Platform 34**，将 `ANDROID_HOME` 指向本机的 Android SDK 目录。

```sh
git clone https://github.com/0HZAL0/paperfly-stage.git
cd paperfly-stage
./gradlew :app:assembleDebug
```

Windows PowerShell 中使用 `.\gradlew.bat :app:assembleDebug`。生成的 APK 位于 `app/build/outputs/apk/debug/app-debug.apk`。

运行单元测试和静态检查时，可执行以下命令。

```sh
python3 scripts/check-architecture.py
./gradlew :app:testDebugUnitTest :wireless-adb:testDebugUnitTest :app:lintDebug
```

第三方无线 ADB 模块的来源和许可见 [libadb-android-bc 说明](third_party/libadb-android-bc/UPSTREAM.md)。

## 发布新版本

将发布提交推送到 Fork 后，创建并推送形如 `v1.2.4-smooth.2` 的标签。GitHub Actions 会按标签生成版本号，使用仓库的 `PAPERFLY_SIGNING_KEYSTORE_B64` 签名并发布 APK。已发布的流畅版可通过安装新版 APK 覆盖升级。[自动发布工作流](.github/workflows/smooth-release.yml)

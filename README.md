# RideTile · 骑车 / 还车

[下载最新版 APK](https://github.com/CYM-YYds/RideTile/releases/latest/download/ScanTimer.apk) · [发布记录](https://github.com/CYM-YYds/RideTile/releases)

Android 7.0 及以上。首次设置只需手机，无需电脑或 USB 调试。

手机上安装美团和 RideTile 即可使用。点应用图标打开设置。

## 添加快捷方式

任选一种，也可以两个都加。

- 桌面：在设置页点“添加「骑还车」到桌面”，按系统提示确认。
- 控制中心：下拉控制中心，点「自定义」或「编辑」。长按「骑车 / 还车」磁贴，拖到常用区，点「完成」。

## 骑行设置

- **倒计时时长** 默认 50 分钟。点时长输入 1～1439 的整数并保存，下次骑车时生效。
- **快捷还车** 默认开启。关闭后会清除待还车通知，桌面快捷方式和磁贴每次都打开美团单车扫码页并计时。请自行还车。开关不会改变实际订单或运行中的倒计时。

## 怎么用

出发时点桌面「骑还车」或控制中心「骑车」，打开美团单车扫码页，同时按设置的时长启动倒计时。开启快捷还车时，磁贴随即变为「还车」。

到达后，点「还车」磁贴或桌面「骑还车」，在美团单车里确认还车。若已允许通知，也可以点通知栏的「还车」打开美团单车。

应用根据上一次点击切换入口，无法读取订单。应用没有联网权限。

从 v1.7 升级后，还车入口改为打开美团 App，无需配置微信小程序快捷方式。不同手机的系统时钟和桌面支持情况可能不同。

## 从源码构建

Windows 下使用 PowerShell 7.4+、JDK 21、Android SDK Platform 34 和 Build Tools 34.0.0。设置 `JAVA_HOME` 和 `ANDROID_HOME` 后执行：

```powershell
pwsh -File ./build.ps1
adb install -r ./build/public/RideTile-debug.apk
```

脚本直接调用 Android SDK 工具，首次构建在 build 目录生成本地调试密钥。自编译包与发布包签名不同，切换时需先卸载旧包并重新配置。应用 ID 为 `local.scantimer`。

本项目为独立个人工具，使用 [MIT 许可证](LICENSE)。

# RideTile · 骑车 / 还车

从 Android 控制中心点一次「骑车」，启动系统时钟的 **50 分钟倒计时**，打开微信扫一扫。到站后，点同一块磁贴或通知栏里的「还车」，进入微信「美团骑行」小程序确认还车。

[下载签名 APK](https://github.com/CYM-YYds/RideTile/releases/latest/download/ScanTimer.apk) · [查看发布记录](https://github.com/CYM-YYds/RideTile/releases)

## 安装和首次配置

已在 vivo OriginOS、Android 16 上验证。最低 Android 7.0，其他系统和微信版本可能不兼容。需要微信、支持设置倒计时的系统时钟，以及一台用于首次配置的电脑。

1. 安装 APK。先在微信里打开「美团骑行」，点右上角「···」→「添加到桌面」。保留这个快捷方式。
2. 在电脑上安装 [Android Platform Tools](https://developer.android.com/tools/releases/platform-tools) 和 [PowerShell 7.4 或更高版本](https://learn.microsoft.com/powershell/scripting/install/installing-powershell-on-windows)。下载本仓库源码并解压。
3. 手机开启 USB 调试，用数据线连接电脑并允许调试。只连接一台手机，解锁后在源码根目录运行以下命令。

```powershell
adb devices
pwsh -File ./configure.ps1
```

如果 adb 不在 PATH，可用 `pwsh -File ./configure.ps1 -Adb "D:\platform-tools\adb.exe"`。加 `-CheckOnly` 可只检查快捷方式是否能识别。配置完成后可以关闭 USB 调试。

4. 下拉控制中心，进入编辑，把「骑车 / 还车」拖到常用区域。首次点骑车时允许通知。桌面图标也能触发相同操作。

## 日常使用

| 操作 | 结果 |
| --- | --- |
| 点「骑车」 | 手机时钟开始计时，微信打开扫一扫，通知栏出现还车入口 |
| 点「还车」或还车通知 | 打开美团骑行，清除快捷通知，磁贴恢复为骑车 |
| 提前还车 | 在小程序确认还车后，手动停止系统时钟的倒计时 |

**磁贴根据上次操作切换**，无法获知订单状态。扫码失败或取消扫码后，点一次还车可恢复骑车入口。打开小程序后还需自己完成还车。倒计时从点骑车开始，提醒声音由系统时钟控制。部分机型跳转时可能短暂闪动。

## 配置与隐私

微信的快捷方式参数与本机有关。首次安装、清除应用数据、重装或微信快捷方式失效后，请重新配置。若配置脚本无法识别，请重新创建桌面快捷方式并确认 adb 显示 device。部分系统隐藏快捷方式参数，这种情况下还车直达功能无法配置。

脚本在本机读取 Android 快捷方式列表，将美团骑行的参数交给手机上的应用私有存储。请勿公开快捷方式数据或完整调试输出。APK 无联网权限。微信负责扫码，系统时钟负责计时，开机和应用更新后会恢复待还车通知。

## 从源码构建

Windows 下使用 PowerShell 7.4+、JDK 21、Android SDK Platform 34 和 Build Tools 34.0.0。设置 `JAVA_HOME` 和 `ANDROID_HOME` 后执行：

```powershell
pwsh -File ./build.ps1
adb install -r ./build/RideTile-debug.apk
```

脚本直接调用 Android SDK 工具，首次构建在 build 目录生成本地调试密钥。自编译包与发布包签名不同，切换时需先卸载旧包并重新配置。应用 ID 为 `local.scantimer`。

本项目为独立个人工具，使用 [MIT 许可证](LICENSE)。

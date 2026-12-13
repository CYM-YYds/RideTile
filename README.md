# RideTile 骑还车

出发前点一下，打开扫码页的同时启动手机倒计时。停好车再点一下，回到骑行页面还车。支持 Android 7.0 及以上，两个版本可以同时安装。

**只想防止忘还车？下载分享版，手机上就能设置。** 平时从微信小程序骑车、愿意用电脑配置一次，可以选 Pro。

| 功能 | [下载分享版 ScanTimer.apk](https://github.com/CYM-YYds/RideTile/releases/download/v1.11.0/ScanTimer.apk) | [下载个人版 RideTile-Pro.apk](https://github.com/CYM-YYds/RideTile/releases/download/v1.11.0/RideTile-Pro.apk) |
| --- | --- | --- |
| 扫码入口 | 美团 App 单车扫码页 | 微信扫一扫 |
| 快捷还车 | 打开美团单车，手动确认 | 打开微信「美团骑行」小程序，默认手动确认 |
| 首次设置 | 安装美团即可，无需电脑 | 小程序直达需要微信快捷方式、电脑和 ADB |
| 自动点击还车 | 不支持 | 可选，依赖 GKD，实验功能 |
| 倒计时、桌面快捷方式、控制中心磁贴、还车通知 | 支持 | 支持 |
| 包名 | `local.scantimer` | `local.scantimer.personal` |

[全部发布版本](https://github.com/CYM-YYds/RideTile/releases) · [下载 Pro 配置脚本](https://github.com/CYM-YYds/RideTile/releases/download/v1.11.0/configure.ps1) · [查看脚本源码](app/personal/configure.ps1)

v1.11.0 的两个 APK 沿用已签名的安装包，手机上显示的版本号分别为 1.11.0-preview2 和 1.11.0-preview13。

## 分享版，三步开始使用

1. **设置提醒。** 安装美团并登录，安装分享版，打开「骑车 / 还车」。允许通知后，骑车时通知栏也会出现还车入口。点「倒计时时长」可设置 1～1439 分钟，默认 50 分钟，下次出发生效。比如通勤骑 8 分钟，可先试 10 分钟。
2. **添加入口。** 在设置页点「添加『骑还车』到桌面」并按系统提示确认。也可以下拉控制中心，点「编辑」或「自定义」，把自行车图标「骑车 / 还车」拖到上方常用区，点「完成」。两个入口可以同时使用。
3. **出发和还车。** 出发前点桌面「骑还车」或磁贴「骑车」，在美团扫码。停车后，再点桌面快捷方式、「还车」磁贴或通知，在美团确认还车，检查订单是否结束。

**从点快捷方式起就开始计时。** 直接在美团或微信里扫码不会启动提醒。应用按点击切换入口，不读取订单。倒计时响起不会自动还车，提前还完请手动停止系统倒计时。扫码失败也会切换到还车入口，此时再点一次并关闭多余的计时器即可。

只想扫码和计时，可以关闭「快捷还车」。之后每次点入口都会打开扫码页并计时。关闭开关会清除待还车通知，不会结束实际订单或停止已有倒计时。

## Pro，配置微信小程序直达

只用微信扫一扫和计时，可关闭「快捷还车」并跳过导入。要从快捷方式回到微信小程序，请完成以下步骤。普通手动确认还车无需 GKD。

### 1. 在手机上创建微信入口

安装个人版，登录微信，在微信搜索「美团骑行」，打开小程序，点右上角菜单 →「添加到桌面」。如被拦截，请在系统设置中允许微信创建桌面快捷方式。确保只有一个同名的微信「美团骑行」快捷方式，点开确认可以进入。

桌面上的「美团骑行」供导入使用。之后日常骑车用的是 Pro 创建的「骑还车 Pro」。

### 2. 在电脑上导入一次

以下以 Windows 为例。下载 [PowerShell 7.4 或更高版本](https://github.com/PowerShell/PowerShell/releases/latest)、[Android SDK Platform-Tools](https://developer.android.com/tools/releases/platform-tools) 和 [configure.ps1](https://github.com/CYM-YYds/RideTile/releases/download/v1.11.0/configure.ps1)。解压 Platform-Tools，将脚本放到 adb.exe 同一目录，在这个目录打开 PowerShell 7。

手机开启开发者选项和 USB 调试，用数据线连接电脑，解锁并确认调试授权。只连接一台手机。先运行以下两条命令。

```powershell
.\adb.exe devices
.\configure.ps1 -Adb .\adb.exe -CheckOnly
```

设备状态为 `device`，且脚本提示「已识别美团骑行快捷方式，未写入配置」后，执行导入。

```powershell
.\configure.ps1 -Adb .\adb.exe
```

如果 Windows 拦截了下载的脚本，请先对照[源码](app/personal/configure.ps1)确认内容，再在文件属性中解除锁定。脚本只从当前手机读取快捷方式，将所需参数传回同一台手机上的 Pro。请勿公开快捷方式转储、令牌或个人快照。

### 3. 验证并开始使用

重新打开 Pro，开启「快捷还车」，按分享版的方法添加带 Pro 字样的桌面快捷方式或磁贴。先保持自动还车关闭。点一次打开微信扫一扫，不用扫车码，退出扫码页后再点一次，确认能打开美团骑行小程序。手动取消测试倒计时。配置完成后可拔线并关闭 USB 调试。

- 找不到设备或显示 `unauthorized` 时，检查数据线和手机上的调试授权。
- 无法识别快捷方式时，检查名称、重复图标及微信的桌面快捷方式权限。部分系统会隐藏所需字段，此时建议用分享版。
- 重装 Pro、清除数据或更换微信账号后，如直达失效，请重新创建小程序快捷方式并导入。

## Pro 可选功能，GKD 自动点击还车

**仅在停稳并准备结束订单时触发，点击可能直接关锁。** 自动点击不代表订单已结束。需要拍照、支付、处理停车异常或二次确认时，请自行操作。

1. 安装 [GKD](https://github.com/gkd-kit/gkd/releases)，启用 GKD 无障碍服务，在「工具 → 调试服务」开启 HTTP 服务，端口设为 8888。Pro 访问本机 `127.0.0.1:8888`，无需电脑常连。调试服务可能允许局域网访问，请仅在可信网络使用，不需要时关闭。
2. 在 Pro 开启「快捷还车」，点「测试 GKD 联动」。分别试有广告和无广告场景，等待模拟按钮显示测试通过，不要自己按模拟按钮。测试不会操作订单。
3. 有实际骑行订单且已安全停车时，可先点「打开微信检测骑行页（只读）」。它只检查页面，不点还车。确认匹配正常后再开启「自动还车 · GKD」。
4. 正常从 Pro 入口扫码出发。停车后再点 Pro 还车入口，应用会在最长 5.5 秒内尝试识别页面并点击一次还车。遇到 GKD 忙、超时或页面变化，请立即查看订单，必要时手动还车。

跳广告由 GKD 规则独立处理。已有规则可用时无需改动。需要更快跳过时，可将[本地规则组](app/personal/gkd-wechat-100ms.json)添加到 GKD 本地订阅的微信应用（`com.tencent.mm`）下，停用重复的微信小程序开屏广告规则。该文件是规则组片段，第一条规则匹配后延迟 100 毫秒，可能影响其他微信小程序。

## 源码和构建

[共享代码](app/common) · [分享版](app/public) · [个人版及配置工具](app/personal) · [构建脚本](build.ps1)

下载[当前完整源码](https://github.com/CYM-YYds/RideTile/archive/refs/heads/main.zip)或克隆 main 分支。Windows 安装 PowerShell 7.4+、JDK 21、Android SDK Platform 34 和 Build Tools 34.0.0，设置 JAVA_HOME 和 ANDROID_HOME。在项目根目录运行以下命令。

```powershell
./build.ps1 -Variant public
./build.ps1 -Variant personal
```

生成的调试包分别位于 `build/public/RideTile-debug.apk` 和 `build/personal/RideTile-debug.apk`。首次构建会创建本地调试密钥。调试签名与发布签名不同，切换时需先卸载同包名版本，卸载会清除设置。

本项目是独立个人工具，与美团、微信无隶属关系。使用 [MIT 许可证](LICENSE)。

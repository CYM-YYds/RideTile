#requires -Version 7.4
param([string]$Adb = 'adb', [switch]$CheckOnly)
$ErrorActionPreference = 'Stop'
$PSNativeCommandUseErrorActionPreference = $true

# Keep shortcut data in memory and pass it to the phone over stdin.
$dump = & $Adb shell dumpsys shortcut
$blocks = ($dump -join "`n") -split 'ShortcutInfo \{'
$rides = @($blocks | Where-Object {
    $_ -match 'packageName=com\.tencent\.mm\b' -and
    $_ -match 'shortLabel=美团骑行,' -and
    $_ -match 'act=com\.tencent\.mm\.action\.WX_SHORTCUT\b'
})
if ($rides.Count -ne 1) {
    throw '请确认桌面有且仅有一个微信「美团骑行」快捷方式，并检查系统是否允许读取快捷方式。'
}
$arguments = @()
foreach ($key in 'id','ext_info','digest','token','type','ext_info_1') {
    $match = [regex]::Match($rides[0], "(?:\{|, )$key=([^,}\]]+)")
    if (!$match.Success -or $match.Groups[1].Value -notmatch '^[a-zA-Z0-9_-]+$') {
        throw "无法识别字段 $key，请检查微信快捷方式版本。"
    }
    $value = $match.Groups[1].Value
    $kind = if ($key -in 'type','ext_info_1') { '--ei' } else { '--es' }
    if ($kind -eq '--ei' -and $value -notmatch '^\d+$') { throw "无效的数字字段 $key" }
    $arguments += @($kind, $key, $value)
}
if ($CheckOnly) {
    Write-Output '已识别美团骑行快捷方式，未写入配置。'
    return
}
$command = 'am start -W -n local.scantimer.personal/local.scantimer.ConfigureRideActivity ' + ($arguments -join ' ')
$result = ($command + " </dev/null`n") | & $Adb shell -T "tr -d '\r' | sh" 2>&1
if (($result -join ' ') -notmatch 'Status: ok') { throw '配置入口启动失败，请检查安装与 USB 调试权限。' }
Write-Output '已向手机发送配置。请实测还车入口。'

# SPDX-License-Identifier: GPL-3.0-or-later
<#
.SYNOPSIS
  安全安装到手机主用户（user 0），不向隐藏空间/隐私空间/手机分身/工作资料写入。

.DESCRIPTION
  Android 的普通第三方 APK 无法在 Manifest/代码里限制“只能装到哪个 Android 用户”；
  目标用户由安装器决定。`adb install` 在小米等支持多用户（如 user 10 = security space）
  的设备上可能把包登记到非主用户，而普通应用商店/文件管理器只装当前空间。
  本脚本强制：
    - 手机当前必须是主空间（am get-current-user == 0）；
    - 只执行 `adb install -r --user 0`；
    - 安装后核对 user 0 已安装，且所有非 0 用户都没有该包；
    - 若隐藏空间已有旧副本只提示，不自动动其他用户的数据（请在对应空间手动卸载）。

.EXAMPLE
  pwsh tools/install_device.ps1                    # 安装最新 release APK，只装 user 0
  pwsh tools/install_device.ps1 -Apk app/build/outputs/apk/release/gyroharness-1.64.8-release.apk
  pwsh tools/install_device.ps1 -CheckOnly         # 只检查各用户安装状态
  pwsh tools/install_device.ps1 -Serial 2d9e9bde
#>
[CmdletBinding()]
param(
    [string]$Apk = '',
    [string]$Serial = '',
    [string]$Package = 'com.dsh.gyroharness',
    [switch]$CheckOnly
)

$ErrorActionPreference = 'Stop'

function Fail([string]$Message) {
    Write-Host "[install] ERROR: $Message" -ForegroundColor Red
    exit 1
}

# 寻找 adb：ADB_EXE 环境变量 > PATH > ANDROID_HOME。
$adb = $null
if ($env:ADB_EXE -and (Test-Path -LiteralPath $env:ADB_EXE)) {
    $adb = $env:ADB_EXE
}
if (-not $adb) {
    $cmd = Get-Command adb -ErrorAction SilentlyContinue
    if ($cmd) { $adb = $cmd.Source }
}
if (-not $adb -and $env:ANDROID_HOME) {
    $candidate = Join-Path $env:ANDROID_HOME 'platform-tools\adb.exe'
    if (Test-Path -LiteralPath $candidate) { $adb = $candidate }
}
if (-not $adb) { Fail '未找到 adb。请先激活 Android 工具链，或设置 ADB_EXE / ANDROID_HOME。' }

# 选设备。
if (-not $Serial) {
    $devices = @()
    foreach ($line in @(& $adb devices)) {
        if ($line -match '^(\S+)\s+device(\s|$)') { $devices += $Matches[1] }
    }
    if ($devices.Count -eq 0) { Fail '没有已授权、在线的 adb 设备；请连接手机并允许 USB 调试。' }
    if ($devices.Count -gt 1) { Fail ("检测到多个 adb 设备（{0}），请用 -Serial 指定。" -f ($devices -join ', ')) }
    $Serial = $devices[0]
}

function Invoke-Adb([string[]]$Arguments) {
    $out = @(& $adb -s $Serial @Arguments 2>&1)
    return [pscustomobject]@{ Code = $LASTEXITCODE; Text = ($out -join "`n") }
}

function Invoke-Shell([string]$Command) {
    return Invoke-Adb @('shell', $Command)
}

function Test-UserHasPackage([int]$UserId) {
    $r = Invoke-Shell ("pm list packages --user {0} {1}" -f $UserId, $Package)
    # 精确匹配包名，避免 com.dsh.gyroharness.xxx 误判。
    return (@($r.Text -split "`r?`n") -contains ("package:{0}" -f $Package))
}

# 读取用户列表与当前用户。
$usersResult = Invoke-Shell 'pm list users'
$users = @()
foreach ($m in [regex]::Matches($usersResult.Text, 'UserInfo\{(\d+):([^:}]*):')) {
    $users += [pscustomobject]@{ Id = [int]$m.Groups[1].Value; Name = $m.Groups[2].Value.Trim() }
}
if (-not ($users | Where-Object { $_.Id -eq 0 })) {
    Fail ("无法从 `pm list users` 解析主用户 user 0：{0}" -f $usersResult.Text.Trim())
}

$currentResult = Invoke-Shell 'am get-current-user'
$currentUser = -1
if ($currentResult.Text.Trim() -match '^\d+$') { $currentUser = [int]$currentResult.Text.Trim() }
if ($currentUser -lt 0) { Fail ("无法读取当前用户：{0}" -f $currentResult.Text.Trim()) }

Write-Host ("[install] 设备 {0} · 当前用户 {1} · 用户列表：{2}" -f $Serial, $currentUser, (($users | ForEach-Object { "{0}:{1}" -f $_.Id, $_.Name }) -join ', '))

$states = @{}
foreach ($u in $users) {
    $states[$u.Id] = Test-UserHasPackage $u.Id
    $mark = if ($states[$u.Id]) { '已安装' } else { '未安装' }
    Write-Host ("[install] user {0} ({1}): {2}" -f $u.Id, $u.Name, $mark)
}
$otherWithPackage = @($users | Where-Object { $_.Id -ne 0 -and $states[$_.Id] })
if ($otherWithPackage.Count -gt 0) {
    Write-Host ("[install] WARN: 非主用户中已有旧副本：{0}。请在对应隐藏空间/分身内手动卸载；本脚本不会自动卸载其他用户数据。" -f (($otherWithPackage | ForEach-Object { "user $($_.Id) ($($_.Name))" }) -join ', ')) -ForegroundColor Yellow
}

if ($CheckOnly) {
    if ($states[0] -and $otherWithPackage.Count -eq 0) {
        Write-Host ("[install] OK: {0} 只在主用户 user 0 安装。" -f $Package) -ForegroundColor Green
        exit 0
    }
    Fail ("检查未通过：主用户已安装={0}，非主用户旧副本数={1}。" -f $states[0], $otherWithPackage.Count)
}

if ($currentUser -ne 0) {
    Fail ("手机当前处于非主用户 user {0}。请先在手机上切回主空间（机主）再安装；不要用普通 adb install 从/向隐藏空间安装。" -f $currentUser)
}

# 默认选最新 release APK。
if (-not $Apk) {
    $repoRoot = Split-Path -Parent $PSScriptRoot
    $apkDir = Join-Path $repoRoot 'app\build\outputs\apk\release'
    $latest = Get-ChildItem -LiteralPath $apkDir -Filter 'gyroharness-*-release.apk' -ErrorAction SilentlyContinue |
        Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $latest) {
        Fail "没有找到 release APK：{0}。请先执行 `.\gradlew.bat :app:assembleRelease`，或用 -Apk 指定文件。" -f $apkDir
    }
    $Apk = $latest.FullName
}
if (-not (Test-Path -LiteralPath $Apk)) { Fail ("APK 不存在：{0}" -f $Apk) }
$Apk = (Resolve-Path -LiteralPath $Apk).Path
Write-Host ("[install] APK: {0}" -f $Apk)

# 关键：--user 0 只安装到主用户。
$install = Invoke-Adb @('install', '-r', '--user', '0', $Apk)
Write-Host $install.Text
if ($install.Code -ne 0 -or ($install.Text -notmatch '(?m)^Success\r?$')) {
    Fail ("安装失败（adb exit={0}）。若弹出手机系统确认框，请在手机上点允许后重试。" -f $install.Code)
}

# 安装后核验：user 0 必须在；所有非 0 用户必须没有。
$after0 = Test-UserHasPackage 0
$othersAfter = @($users | Where-Object { $_.Id -ne 0 -and (Test-UserHasPackage $_.Id) })
Write-Host ("[install] 安装后核验：user 0 已安装={0}；非主用户有副本={1}" -f $after0, (($othersAfter | ForEach-Object { $_.Id }) -join 'none'))
if (-not $after0) { Fail '安装返回成功，但主用户 user 0 未发现该包。' }
if ($othersAfter.Count -gt 0) {
    Fail ("主用户安装成功，但非主用户仍有旧副本：{0}。请在这些空间手动卸载后再验证；本脚本不自动改动其他空间。" -f (($othersAfter | ForEach-Object { "user $($_.Id) ($($_.Name))" }) -join ', '))
}
Write-Host ("[install] OK: {0} 只安装在主用户 user 0；隐藏空间/手机分身/工作资料均未安装。" -f $Package) -ForegroundColor Green

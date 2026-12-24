param(
  [Parameter(Mandatory=$true)]
  [ValidateSet('stars','starpair','sun','moon','inspect')]
  [string]$Mode,

  # zip 文件或目录，可传多个；目录会按模式自动筛选（stars排除 sun-/moon-/cal-/ext-/synthetic-；sun只取 sun-；moon只取 moon-）
  [Parameter(Mandatory=$true)]
  [string[]]$InputPaths,

  # 0 = 自动（CPU/2，最多 8）；数据量大建议 4~8。每个 worker 是独立 JVM（FieldAnalyzer 无需线程安全）
  [int]$Jobs = 0,

  [string]$OutDir = '',

  # current | old | 自定义目录（含 extrinsic.json / star-vertical.json / 可选 accel-bias.json）
  [string]$Calib = 'current',

  # hybrid | j2000 | j2016
  [string]$Catalog = 'hybrid',

  [switch]$NoDE440s,
  [switch]$StarPair,
  [int]$MinMatched = 5,
  [double]$MaxDecErr = 1.0,
  [double]$Lat = 30.8,
  [double]$Lon = 120.7,
  # sun/moon 评测：true=对每个包优先使用包内可信 GNSS 真值站点（无真值回退 Lat/Lon）；false=用 Lat/Lon
  [bool]$UseTruthSite = $false,
  [long]$NtpOffsetMs = 0,

  # 给 inspect 以外模式额外传入的 manifest 不完整包零偏目录（默认测试资源 device-params）
  [string]$AccelBiasDir = ''
)

$ErrorActionPreference = 'Stop'
$root = (Resolve-Path (Join-Path $PSScriptRoot '..\..')).Path
$toolchain = if ($env:DSH_TOOLCHAIN_HOME) { $env:DSH_TOOLCHAIN_HOME } else { 'E:\dsh-toolchain' }
$envScript = Join-Path $toolchain 'env.ps1'
if (Test-Path $envScript) { . $envScript | Out-Null }

function Resolve-InputPath([string]$p) {
  if ([System.IO.Path]::IsPathRooted($p)) { return [System.IO.Path]::GetFullPath($p) }
  return [System.IO.Path]::GetFullPath((Join-Path (Get-Location).Path $p))
}

# 注意：env.ps1 定义的是 $paths（PowerShell 变量不区分大小写），参数过去叫 $Paths 会被覆盖成工具链 PATH！
$resolvedPaths = @($InputPaths | ForEach-Object { Resolve-InputPath $_ })
$stamp = Get-Date -Format 'yyyyMMdd-HHmmss'
if (-not $OutDir) { $OutDir = Join-Path $root "docs\diagnostics\offline-$Mode-$stamp" }
if ([System.IO.Path]::IsPathRooted($OutDir)) { $OutDir = [System.IO.Path]::GetFullPath($OutDir) }
else { $OutDir = [System.IO.Path]::GetFullPath((Join-Path (Get-Location).Path $OutDir)) }
New-Item -ItemType Directory -Force -Path $OutDir | Out-Null
$cfgPath = Join-Path $OutDir 'config.txt'

if ($Jobs -le 0) { $Jobs = [Math]::Max(1, [Math]::Min(8, [Math]::Floor([Environment]::ProcessorCount / 2))) }
$calibArg = switch ($Calib) {
  'current' { Join-Path $root 'docs\diagnostics\active-pair-20261222' }
  'old' { Join-Path $root 'docs\diagnostics\backup-before-plumb-pair-20261222' }
  default {
    if ([System.IO.Path]::IsPathRooted($Calib)) { $Calib } else { [System.IO.Path]::GetFullPath((Join-Path (Get-Location).Path $Calib)) }
  }
}
if (-not $AccelBiasDir) { $AccelBiasDir = Join-Path $root 'app\src\test\resources\device-params' }
$catArg = switch ($Catalog.ToLowerInvariant()) {
  'hybrid' { Join-Path $root 'app\src\main\assets\stars-hybrid.bin' }
  'j2000' { Join-Path $root 'app\src\main\assets\stars.bin' }
  'j2016' { Join-Path $root 'app\src\main\assets\stars-j2016.bin' }
  default { $Catalog }
}

$lines = New-Object System.Collections.Generic.List[string]
$lines.Add('mode=' + $Mode)
foreach ($p in $resolvedPaths) { $lines.Add('input=' + $p) }
$lines.Add('outDir=' + $OutDir)
$lines.Add('jobs=' + $Jobs)
$lines.Add('catalog=' + $catArg)
$lines.Add('calib=' + $calibArg)
$lines.Add('accelBiasDir=' + $AccelBiasDir)
$lines.Add('kernel=' + (Join-Path $root 'app\src\main\assets\de440s.bsp'))
$lines.Add('de440s=' + (-not $NoDE440s.IsPresent))
$lines.Add('starPair=' + (($StarPair.IsPresent -or $Mode -eq 'starpair')))
$lines.Add('minMatched=' + $MinMatched)
$lines.Add('maxDecErr=' + $MaxDecErr)
$lines.Add('lat=' + $Lat)
$lines.Add('lon=' + $Lon)
$lines.Add('useTruthSite=' + $UseTruthSite)
$lines.Add('ntpOffsetMs=' + $NtpOffsetMs)
[System.IO.File]::WriteAllLines($cfgPath, $lines.ToArray(), (New-Object System.Text.UTF8Encoding($false)))

Write-Host "[offline] mode=$Mode jobs=$Jobs out=$OutDir"
Write-Host "[offline] config=$cfgPath"
Push-Location $root
try {
  & "$root\gradlew.bat" :app:offlineEval "-PofflineConfig=$cfgPath" --console=plain
  $code = $LASTEXITCODE
} finally { Pop-Location }
if ($code -ne 0) { Write-Error "[offline] Gradle/CLI failed exit=$code（详见 $OutDir）"; exit $code }
$table = switch ($Mode) {
  'stars' { 'star_frames.csv' }
  'starpair' { 'star_frames.csv' }
  'sun' { 'sun_frames.csv' }
  'moon' { 'moon_frames.csv' }
  'inspect' { 'intrinsics.csv' }
}
Write-Host "[offline] DONE. summary=$(Join-Path $OutDir 'summary.txt')"
Write-Host "[offline] table=$(Join-Path $OutDir $table)"
if (Test-Path (Join-Path $OutDir 'summary.txt')) { Get-Content (Join-Path $OutDir 'summary.txt') -Encoding UTF8 | Write-Host }

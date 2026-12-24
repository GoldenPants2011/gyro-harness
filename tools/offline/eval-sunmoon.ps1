param(
  [ValidateSet('sun','moon')][string]$Kind = 'sun',
  [Parameter(Mandatory=$true)][string[]]$Paths,
  [int]$Jobs = 0,
  [string]$OutDir = '',
  [string]$Calib = 'current',
  [switch]$NoDE440s,
  [double]$Lat = 30.8,
  [double]$Lon = 120.7,
  # 默认用每包可信 GNSS 真值站点（避免脱敏取整站点偏差）；需要显式站点时传 -UseTruthSite:$false
  [bool]$UseTruthSite = $true,
  [long]$NtpOffsetMs = 0
)
# 太阳/月亮历史包离线对时评测：SunFix / MoonFix（天顶 upModelCam 为空时自动回退 gravityAt，同生产 solveBundle）。
# 输出 outDir/sun_frames.csv 或 moon_frames.csv（dt_frame_s / dt_gnss_s / north / sigma_ms / notes）与 summary.txt
$mode = if ($Kind -eq 'sun') { 'sun' } else { 'moon' }
$p = @{ Mode = $mode; InputPaths = $Paths; Jobs = $Jobs; OutDir = $OutDir; Calib = $Calib; Lat = $Lat; Lon = $Lon; NtpOffsetMs = $NtpOffsetMs; UseTruthSite = $UseTruthSite }
if ($NoDE440s) { $p.NoDE440s = $true }
& "$PSScriptRoot\run-offline-eval.ps1" @p

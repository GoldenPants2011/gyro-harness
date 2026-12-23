param(
  [Parameter(Mandatory=$true)][string[]]$Paths,
  [int]$Jobs = 0,
  [string]$OutDir = '',
  [string]$Calib = 'current',
  [string]$Catalog = 'hybrid',
  [switch]$NoDE440s,
  [int]$MinMatched = 5,
  [double]$MaxDecErr = 1.0,
  [double]$Lat = 30.8,
  [double]$Lon = 120.7
)
# 星对矢量诊断：跑星光包并 includeStarPairZenith=true，输出 pair_support / pair_total / pair_diff_arcsec（星对旋转与Wahba星图旋转在天顶方向上的差，角秒）
# 同时输出常规对时误差。注意：星对矢量天顶 upPairCam 的构造用了 GNSS 真值天顶，不能当作无GNSS的独立盲对时输入。
$p = @{ Mode = 'starpair'; InputPaths = $Paths; Jobs = $Jobs; OutDir = $OutDir; Calib = $Calib; Catalog = $Catalog; MinMatched = $MinMatched; MaxDecErr = $MaxDecErr; Lat = $Lat; Lon = $Lon }
if ($NoDE440s) { $p.NoDE440s = $true }
& "$PSScriptRoot\run-offline-eval.ps1" @p

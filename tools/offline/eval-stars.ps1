param(
  [Parameter(Mandatory=$true)][string[]]$Paths,
  [int]$Jobs = 0,
  [string]$OutDir = '',
  [string]$Calib = 'current',
  [string]$Catalog = 'hybrid',
  [switch]$StarPair,
  [switch]$NoDE440s,
  [int]$MinMatched = 5,
  [double]$MaxDecErr = 1.0,
  [double]$Lat = 30.8,
  [double]$Lon = 120.7
)
# 星光包批量对时/寻北离线评测（FieldAnalyzer + SolveChain）。
# 输出 outDir/star_frames.csv（逐帧 dT_frame_s / dt_gnss_s / dec_err_deg / north / rms / valid）与 summary.txt
$p = @{ Mode = 'stars'; InputPaths = $Paths; Jobs = $Jobs; OutDir = $OutDir; Calib = $Calib; Catalog = $Catalog; MinMatched = $MinMatched; MaxDecErr = $MaxDecErr; Lat = $Lat; Lon = $Lon }
if ($StarPair) { $p.StarPair = $true }
if ($NoDE440s) { $p.NoDE440s = $true }
& "$PSScriptRoot\run-offline-eval.ps1" @p

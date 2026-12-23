param(
  [Parameter(Mandatory=$true)][string[]]$Paths,
  [string]$OutDir = ''
)
# 内参/相机调用链静态审计：读每个 zip 的 session.json（manifest），输出 HAL LENS_INTRINSIC_CALIBRATION / LENS_DISTORTION、
# 包内 intrinsics（保存分辨率、来源）、首帧分辨率与缩放后 fx/fy/cx/cy/k1/p2 → intrinsics.csv。
# 不跑星图/日月解算，不受镜头当前对焦/相机权限影响，秒级完成。
& "$PSScriptRoot\run-offline-eval.ps1" -Mode inspect -InputPaths $Paths -OutDir $OutDir

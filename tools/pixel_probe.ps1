# pixel_probe.ps1 — 视觉验收像素取证工具（E14-c 缺陷实证口径固化，纯 PowerShell + System.Drawing）
#
# 用法（pwsh）：
#   pwsh tools/pixel_probe.ps1 -Path shot.png -Mode hex   -X 540 -Y 1692
#   pwsh tools/pixel_probe.ps1 -Path shot.png -Mode dist  -X 540 -Y 1692 -Color '#1D9BF0'
#   pwsh tools/pixel_probe.ps1 -Path shot.png -Mode hband -Y 1692 [-X0 0 -X1 1079] [-Tol 8]
#   pwsh tools/pixel_probe.ps1 -Path shot.png -Mode vband -X 540  [-Y0 0 -Y1 2399] [-Tol 8]
#   pwsh tools/pixel_probe.ps1 -Path shot.png -Mode bbox  -Color '#1D9BF0' [-Tol 12]
#   pwsh tools/pixel_probe.ps1 -Path shot.png -Mode darkrows [-Threshold 128 -MinCount 40]
#
# 口径与坑（固化，勿删）：
# 1) 逗号优先级：pwsh 逗号运算符绑定紧于方法实参表与范围表达式。向 .NET 传数组一律
#    加括号包裹；坐标对用显式变量传递，不在实参里裸写数组字面量（否则被逗号拆参）。
# 2) GetPixel 单次毫秒级，全屏扫描不可用；统一 LockBits + Marshal.Copy 到 byte[] 再索引。
#    位图先克隆为 32bppArgb，避免 24bpp/索引色 stride 与通道序差异。
# 3) 横带（hband）结论必须竖带（vband）复核：单行色跳可能是文字/抗锯齿；只有垂直方向
#    同色连续成带才是真边界/硬切（y=1692 硬切测量即兴翻车的教训）。
# 4) 输出全 ASCII（hex/数字/英文标签），避免 GBK 控制台乱码污染取证读数；中文只进注释。
# 5) 色距 = RGB 欧氏距离（非感知加权）；bbox/darkrows 为全图扫描，1080x2400 约秒级。
param(
    [Parameter(Mandatory = $true)][string]$Path,
    [ValidateSet('hex', 'dist', 'hband', 'vband', 'bbox', 'darkrows')][string]$Mode = 'hex',
    [int]$X = 0,
    [int]$Y = 0,
    [int]$X0 = 0,
    [int]$X1 = -1,
    [int]$Y0 = 0,
    [int]$Y1 = -1,
    [string]$Color = '',
    [int]$Tol = 8,
    [int]$Threshold = 128,
    [int]$MinCount = 40
)

$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing

function Parse-Hex([string]$h) {
    $h = $h.TrimStart('#')
    if ($h.Length -ne 6) { throw "color must be #RRGGBB, got: $h" }
    return @(
        [Convert]::ToInt32($h.Substring(0, 2), 16),
        [Convert]::ToInt32($h.Substring(2, 2), 16),
        [Convert]::ToInt32($h.Substring(4, 2), 16)
    )
}

function Format-Hex([int]$r, [int]$g, [int]$b) {
    return ('#{0:X2}{1:X2}{2:X2}' -f $r, $g, $b)
}

$src = [System.Drawing.Image]::FromFile((Resolve-Path $Path))
# 坑 2：统一像素格式后再锁 bits
$bmp = New-Object System.Drawing.Bitmap($src.Width, $src.Height, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$gfx = [System.Drawing.Graphics]::FromImage($bmp)
$gfx.DrawImage($src, 0, 0, $src.Width, $src.Height)
$gfx.Dispose()
$src.Dispose()

$w = $bmp.Width
$h = $bmp.Height
if ($X1 -lt 0) { $X1 = $w - 1 }
if ($Y1 -lt 0) { $Y1 = $h - 1 }
$rect = New-Object System.Drawing.Rectangle(0, 0, $w, $h)
$data = $bmp.LockBits($rect, [System.Drawing.Imaging.ImageLockMode]::ReadOnly, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
$stride = $data.Stride
$bytes = New-Object byte[] ($stride * $h)
[System.Runtime.InteropServices.Marshal]::Copy($data.Scan0, $bytes, 0, $bytes.Length)
$bmp.UnlockBits($data)
$bmp.Dispose()

# BGRA 序（Format32bppArgb little-endian）
function Px([int]$px, [int]$py) {
    $o = $py * $stride + $px * 4
    return @($bytes[$o + 2], $bytes[$o + 1], $bytes[$o])
}

function Dist2($a, $b) {
    $dr = $a[0] - $b[0]; $dg = $a[1] - $b[1]; $db = $a[2] - $b[2]
    return ($dr * $dr + $dg * $dg + $db * $db)
}

switch ($Mode) {
    'hex' {
        $p = Px $X $Y
        Write-Output ("hex {0},{1} = {2}" -f $X, $Y, (Format-Hex $p[0] $p[1] $p[2]))
    }
    'dist' {
        $target = Parse-Hex $Color
        $p = Px $X $Y
        $d = [Math]::Sqrt((Dist2 $p $target))
        Write-Output ("dist {0},{1} {2} vs {3} = {4:F2}" -f $X, $Y, (Format-Hex $p[0] $p[1] $p[2]), $Color, $d)
    }
    'hband' {
        # 横带：行 Y 上 X0..X1 的同色游程（Tol 内合并），输出游程区间
        $runStart = $X0
        $runColor = Px $X0 $Y
        for ($x = $X0 + 1; $x -le $X1; $x++) {
            $p = Px $x $Y
            if ((Dist2 $p $runColor) -gt ($Tol * $Tol)) {
                Write-Output ("hband y={0} x={1}-{2} {3}" -f $Y, $runStart, ($x - 1), (Format-Hex $runColor[0] $runColor[1] $runColor[2]))
                $runStart = $x
                $runColor = $p
            }
        }
        Write-Output ("hband y={0} x={1}-{2} {3}" -f $Y, $runStart, $X1, (Format-Hex $runColor[0] $runColor[1] $runColor[2]))
    }
    'vband' {
        # 竖带：列 X 上 Y0..Y1 的同色游程；hband 结论的复核手段（坑 3）
        $runStart = $Y0
        $runColor = Px $X $Y0
        for ($y = $Y0 + 1; $y -le $Y1; $y++) {
            $p = Px $X $y
            if ((Dist2 $p $runColor) -gt ($Tol * $Tol)) {
                Write-Output ("vband x={0} y={1}-{2} {3}" -f $X, $runStart, ($y - 1), (Format-Hex $runColor[0] $runColor[1] $runColor[2]))
                $runStart = $y
                $runColor = $p
            }
        }
        Write-Output ("vband x={0} y={1}-{2} {3}" -f $X, $runStart, $Y1, (Format-Hex $runColor[0] $runColor[1] $runColor[2]))
    }
    'bbox' {
        $target = Parse-Hex $Color
        $tol2 = $Tol * $Tol
        $minx = $w; $maxx = -1; $miny = $h; $maxy = -1; $count = 0
        for ($y = 0; $y -lt $h; $y++) {
            $row = $y * $stride
            for ($x = 0; $x -lt $w; $x++) {
                $o = $row + $x * 4
                $dr = $bytes[$o + 2] - $target[0]; $dg = $bytes[$o + 1] - $target[1]; $db = $bytes[$o] - $target[2]
                if (($dr * $dr + $dg * $dg + $db * $db) -le $tol2) {
                    $count++
                    if ($x -lt $minx) { $minx = $x }
                    if ($x -gt $maxx) { $maxx = $x }
                    if ($y -lt $miny) { $miny = $y }
                    if ($y -gt $maxy) { $maxy = $y }
                }
            }
        }
        if ($count -eq 0) {
            Write-Output ("bbox {0} tol={1}: none" -f $Color, $Tol)
        }
        else {
            Write-Output ("bbox {0} tol={1}: x={2}-{3} y={4}-{5} count={6}" -f $Color, $Tol, $minx, $maxx, $miny, $maxy, $count)
        }
    }
    'darkrows' {
        # 暗像素行计数：每行 luminance < Threshold 的像素数，>= MinCount 的行压缩成区间输出
        $runStart = -1; $runMax = 0
        for ($y = 0; $y -lt $h; $y++) {
            $row = $y * $stride
            $count = 0
            for ($x = 0; $x -lt $w; $x++) {
                $o = $row + $x * 4
                $lum = (0.299 * $bytes[$o + 2]) + (0.587 * $bytes[$o + 1]) + (0.114 * $bytes[$o])
                if ($lum -lt $Threshold) { $count++ }
            }
            if ($count -ge $MinCount) {
                if ($runStart -lt 0) { $runStart = $y; $runMax = $count }
                elseif ($count -gt $runMax) { $runMax = $count }
            }
            elseif ($runStart -ge 0) {
                Write-Output ("darkrows y={0}-{1} max={2}" -f $runStart, ($y - 1), $runMax)
                $runStart = -1; $runMax = 0
            }
        }
        if ($runStart -ge 0) {
            Write-Output ("darkrows y={0}-{1} max={2}" -f $runStart, ($h - 1), $runMax)
        }
    }
}

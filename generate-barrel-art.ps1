$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$mods = $env:BB_STORAGE_MODS_DIR
if (-not $mods) { $mods = 'G:\Program Files\curseforge\Instances\Borders Beyond\mods' }
$species = Get-Content (Join-Path $PSScriptRoot 'woods.json') -Raw | ConvertFrom-Json
$namespace = 'tfc'
$woodMod = if ($namespace -eq 'afc') { 'afc-2.1.3-1.21.1.jar' } else { 'TerraFirmaCraft-NeoForge-1.21.1-4.2.16.jar' }
$dest = Join-Path $PSScriptRoot "src/main/resources/assets/bordersbeyond_tfc_storage/textures/block/barrel"
New-Item -ItemType Directory -Force $dest | Out-Null
function Get-Color($base, [int]$delta) {
    return [Drawing.Color]::FromArgb(255,
        [Math]::Clamp([int]($base[0] + $delta), 0, 255),
        [Math]::Clamp([int]($base[1] + $delta), 0, 255),
        [Math]::Clamp([int]($base[2] + $delta), 0, 255))
}
$zip = [IO.Compression.ZipFile]::OpenRead((Join-Path $mods $woodMod))
try {
    foreach ($wood in $species) {
        $entry = $zip.GetEntry("assets/$namespace/textures/block/wood/planks/$wood.png")
        if (-not $entry) { throw "Missing plank color reference for $wood." }
        $stream = $entry.Open()
        $planks = [Drawing.Bitmap]::new($stream)
        $base = @(0.0, 0.0, 0.0)
        try {
            $area = $planks.Width * $planks.Height
            for ($y=0; $y -lt $planks.Height; $y++) { for ($x=0; $x -lt $planks.Width; $x++) {
                $p = $planks.GetPixel($x,$y)
                $base[0] += $p.R / $area
                $base[1] += $p.G / $area
                $base[2] += $p.B / $area
            }}
        } finally { $planks.Dispose(); $stream.Dispose() }
        $pattern = @(-8, 2, 11, -2)
        $seed = 0
        foreach ($letter in $wood.ToCharArray()) { $seed += [int]$letter }
        foreach ($face in @('side','bottom','top','top_open','limited_1_top','limited_2_top','limited_3_top','limited_4_top')) {
            $tile = [Drawing.Bitmap]::new(16, 16)
            try {
                for ($y=0; $y -lt 16; $y++) { for ($x=0; $x -lt 16; $x++) {
                    $axis = if ($face -eq 'side') { $x } else { $y }
                    $length = if ($face -eq 'side') { $y } else { $x }
                    $stave = [int][Math]::Floor($axis / 4)
                    $grain = (($axis * 11 + [Math]::Floor(($length + $axis % 3) / 3) * 7 + $seed) % 17) - 8
                    $shade = $pattern[$stave] + $grain
                    if ($axis % 4 -eq 0) { $shade -= 30 }
                    if ($axis % 4 -eq 1) { $shade += 6 }
                    $color = Get-Color $base $shade
                    $closedLid = $face -eq 'top' -or $face -match '^limited_[1-4]_top$'
                    if ($closedLid) {
                        $left = [Math]::Min($x, 15 - $x)
                        $near = [Math]::Min($y, 15 - $y)
                        $depth = [Math]::Min([Math]::Min($left, $near), $left + $near - 2)
                        $run = [Math]::Floor(($x + (3 * $y + $seed) % 5) / 4)
                        $figure = (($run * 13 + [Math]::Floor($y / 2) * 7 + $seed) % 19) - 9
                        if ($depth -le 0) {
                            $rimLight = if ($x + $y -lt 15) { 13 } else { -14 }
                            $color = Get-Color $base ($rimLight + $figure)
                        } elseif ($depth -eq 1) {
                            $rimShade = if ($x + $y -lt 15) { -31 } else { -21 }
                            $color = Get-Color $base ($rimShade + $figure)
                        } else {
                            $center = 9 - [Math]::Floor(([Math]::Abs($x - 7.5) + [Math]::Abs($y - 7.5)) * 1.5)
                            $dash = if (($run + $y + $seed) % 7 -eq 0) { -11 } else { 0 }
                            $color = Get-Color $base ($center + $figure + $dash)
                        }
                    }
                    if ($face -eq 'side' -and $y -in @(3,4,11,12)) {
                        $value = if ($y -in @(3,11)) { 65 } else { 44 }
                        if ($x -in @(2,9,14)) { $value += 11 }
                        $color = [Drawing.Color]::FromArgb(255,$value,$value,$value+3)
                    } elseif (-not $closedLid -and $face -ne 'side' -and ($x -in @(0,15) -or $y -in @(0,15))) {
                        $edge = if ($x -eq 0 -or $y -eq 0) { 12 } else { -22 }
                        $color = Get-Color $base ($edge + $grain)
                    } elseif ($face -eq 'top_open' -and $x -ge 2 -and $x -le 13 -and $y -ge 2 -and $y -le 13) {
                        $color = Get-Color $base (-64 + $grain)
                    } elseif ($face -eq 'top' -and $x -in @(3,4) -and $y -in @(8,9)) {
                        $value = if ($y -eq 8) { 132 - 13 * ($x - 3) } else { 103 - 17 * ($x - 3) }
                        $color = [Drawing.Color]::FromArgb(255,$value,$value+2,$value+5)
                    }
                    $tile.SetPixel($x,$y,$color)
                }}
                $tile.Save((Join-Path $dest "$($wood)_$face.png"),[Drawing.Imaging.ImageFormat]::Png)
            } finally { $tile.Dispose() }
        }
    }
} finally { $zip.Dispose() }


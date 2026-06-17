$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$libs = Join-Path $projectRoot 'build\libs'
$mods = Join-Path $projectRoot '..\mods'

$jar = Get-ChildItem -LiteralPath $libs -Filter 'mob-power-*.jar' |
    Where-Object { $_.Name -notlike '*-sources.jar' } |
    Sort-Object LastWriteTime -Descending |
    Select-Object -First 1

if (-not $jar) {
    throw 'No built Mob Power jar found. Run .\build-mod.ps1 first.'
}

Copy-Item -LiteralPath $jar.FullName -Destination (Join-Path $mods $jar.Name) -Force
Write-Host "Installed $($jar.Name) to $mods"


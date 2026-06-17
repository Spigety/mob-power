$ErrorActionPreference = 'Stop'

$projectRoot = Split-Path -Parent $MyInvocation.MyCommand.Path
$localGradle = 'C:\Users\Auste\AppData\Roaming\.minecraft\tools\gradle-8.8\bin\gradle.bat'

Push-Location $projectRoot
try {
    if (Test-Path -LiteralPath $localGradle) {
        & $localGradle build
    } else {
        gradle build
    }
} finally {
    Pop-Location
}


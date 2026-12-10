$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
& (Join-Path $PSScriptRoot 'build.ps1')
Push-Location $projectRoot
try {
    java -cp 'build\classes' hotelhub.Main 'rooms.txt'
} finally {
    Pop-Location
}

$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
$classesDir = Join-Path $projectRoot 'build\classes'

New-Item -ItemType Directory -Force $classesDir | Out-Null
$sources = Get-ChildItem -Recurse -Filter '*.java' (Join-Path $projectRoot 'src\main\java') |
    Select-Object -ExpandProperty FullName
javac -encoding UTF-8 -d $classesDir $sources
Write-Host "Compiled $($sources.Count) Java source files."

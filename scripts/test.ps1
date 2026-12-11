$ErrorActionPreference = 'Stop'
$projectRoot = Split-Path -Parent $PSScriptRoot
Push-Location $projectRoot
try {
    New-Item -ItemType Directory -Force 'build/classes' | Out-Null
    $sources = Get-ChildItem -Recurse -Filter '*.java' 'src/main/java', 'src/test/java' |
        Select-Object -ExpandProperty FullName
    javac --release 17 -encoding UTF-8 -d 'build/classes' $sources
    if ($LASTEXITCODE -ne 0) { throw 'Compilation failed' }
    java -cp 'build/classes' hotelhub.Main --acceptance rooms.txt
    if ($LASTEXITCODE -ne 0) { throw 'Acceptance scenarios failed' }
    java -cp 'build/classes' RequirementsRegressionTest rooms.txt
    if ($LASTEXITCODE -ne 0) { throw 'Regression tests failed' }
} finally {
    Pop-Location
}

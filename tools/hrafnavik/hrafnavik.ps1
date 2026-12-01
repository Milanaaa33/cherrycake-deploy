$ErrorActionPreference = "Stop"
$scriptDir = Split-Path -Parent $MyInvocation.MyCommand.Path
$jarPath = Join-Path $scriptDir "target\hrafnavik.jar"

if (-not (Test-Path $jarPath)) {
    Push-Location $scriptDir
    try {
        mvn -q package -DskipTests
        if ($LASTEXITCODE -ne 0) { exit $LASTEXITCODE }
    } finally {
        Pop-Location
    }
}

& java -jar $jarPath @args
exit $LASTEXITCODE

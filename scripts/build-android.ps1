param(
    [ValidateSet("Debug", "Release")]
    [string]$Configuration = "Debug"
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot

& (Join-Path $PSScriptRoot "build-rust.ps1") -Configuration $Configuration
if ($LASTEXITCODE -ne 0) {
    throw "Rust native build failed with exit code $LASTEXITCODE"
}

Push-Location $projectRoot
try {
    $task = if ($Configuration -eq "Release") { ":app:assembleRelease" } else { ":app:assembleDebug" }
    & (Join-Path $projectRoot "gradlew.bat") $task
    if ($LASTEXITCODE -ne 0) {
        throw "Android Gradle build failed with exit code $LASTEXITCODE"
    }

    $variant = $Configuration.ToLowerInvariant()
    $apk = Join-Path $projectRoot "app\build\outputs\apk\$variant\app-$variant.apk"
    if (-not (Test-Path $apk)) {
        throw "Gradle completed but expected APK was not found at $apk"
    }
    Write-Host "APK ready: $apk" -ForegroundColor Green
} finally {
    Pop-Location
}

param(
    [ValidateSet("Debug", "Release")]
    [string]$Configuration = "Debug"
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$rustRoot = Join-Path $projectRoot "rust"
$jniLibs = Join-Path $projectRoot "app\src\main\jniLibs"

if (-not (Get-Command cargo -ErrorAction SilentlyContinue)) {
    throw "Rust is not installed. Install rustup from https://rustup.rs and reopen PowerShell."
}
if (-not (Get-Command rustup -ErrorAction SilentlyContinue)) {
    throw "rustup was not found. Install the Rust toolchain from https://rustup.rs."
}

$sdkRoot = $env:ANDROID_SDK_ROOT
if (-not $sdkRoot) { $sdkRoot = $env:ANDROID_HOME }
if (-not $sdkRoot) { $sdkRoot = "C:\Android" }

$ndkRoot = $env:ANDROID_NDK_HOME
if (-not $ndkRoot) {
    $ndkFolder = Join-Path $sdkRoot "ndk"
    if (-not (Test-Path $ndkFolder)) {
        throw "Android NDK not found under $ndkFolder. Install NDK 27.2.12479018 in Android Studio SDK Manager."
    }
    $ndkRoot = Get-ChildItem $ndkFolder -Directory |
        Sort-Object Name -Descending |
        Select-Object -First 1 -ExpandProperty FullName
}
if (-not (Test-Path $ndkRoot)) { throw "Android NDK path does not exist: $ndkRoot" }

$env:ANDROID_NDK_HOME = $ndkRoot
$env:ANDROID_NDK_ROOT = $ndkRoot
$env:ANDROID_NDK = $ndkRoot
$env:ANDROID_NDK_LATEST_HOME = $ndkRoot

$targets = @("aarch64-linux-android", "x86_64-linux-android")
rustup target add $targets

if (-not (Get-Command cargo-ndk -ErrorAction SilentlyContinue)) {
    cargo install cargo-ndk --locked
}
if (-not (Get-Command cargo-ndk -ErrorAction SilentlyContinue) -and -not (Get-Command cargo-ndk.exe -ErrorAction SilentlyContinue)) {
    throw "cargo-ndk installation did not complete successfully."
}

New-Item -ItemType Directory -Force -Path $jniLibs | Out-Null
$profile = if ($Configuration -eq "Release") { "--release" } else { "" }
$arguments = @("ndk", "-p", "33", "-t", "arm64-v8a", "-t", "x86_64", "-o", $jniLibs, "build", "--manifest-path", (Join-Path $rustRoot "Cargo.toml"), "-p", "launcher-core")
if ($profile) { $arguments += $profile }

Push-Location $rustRoot
try {
    # cargo-ndk resolves the Cargo workspace from the current directory.
    $arguments = @("ndk", "-p", "33", "-t", "arm64-v8a", "-t", "x86_64", "-o", $jniLibs, "build", "-p", "launcher-core")
    if ($profile) { $arguments += $profile }
    & cargo @arguments
    if ($LASTEXITCODE -ne 0) { throw "Rust Android build failed with exit code $LASTEXITCODE" }
} finally {
    Pop-Location
}

Write-Host "Rust native libraries were written to $jniLibs" -ForegroundColor Green

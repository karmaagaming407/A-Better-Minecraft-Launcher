# Rust native core

## Responsibilities

Kotlin owns the Android Activity, Compose UI, Android permissions and platform APIs. Rust is the portable launcher-engine layer for data models, validation, version metadata, download planning and launch orchestration.

The Rust crate is not currently a JVM implementation and does not contain Minecraft's renderer. A complete Java Edition runtime remains a separate engineering project.

## Android build output

The crate is compiled as a `cdylib` with cargo-ndk. The current Android ABIs are:

- `arm64-v8a` for current Android phones
- `x86_64` for emulators and development images

Generated libraries are placed in:

- `app/src/main/jniLibs/arm64-v8a/liblauncher_core.so`
- `app/src/main/jniLibs/x86_64/liblauncher_core.so`

These are generated files and are intentionally excluded from Git. Gradle packages the libraries from the standard Android `jniLibs` source directory.

## JNI bridge

`NativeBridge.kt` calls `System.loadLibrary("launcher_core")`. It exposes the native core version, capability string and memory-budget validator.

If the library cannot be loaded, the UI reports that the Rust core is not packaged. It does not silently report a successful connection.

## Build on Windows

Install Android NDK 27.3.13750724 and Rust stable, then run:

```powershell
.\scripts\build-rust.ps1
```

To produce the APK too:

```powershell
.\scripts\build-android.ps1
```

The script discovers the SDK from `ANDROID_SDK_ROOT`, `ANDROID_HOME`, or the existing `C:\Android` SDK path.

## Tests

Run host Rust unit tests:

```powershell
cargo test --manifest-path rust/Cargo.toml
```

GitHub Actions also cross-compiles the Android native library before building the APK.

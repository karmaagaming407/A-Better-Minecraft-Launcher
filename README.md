# A Better Minecraft Launcher

An Android Minecraft launcher project built around a customizable **Liquid Glass** dashboard, with Kotlin/Compose on Android and a Rust native core.

## What is implemented

### Interface and personalisation
- Kotlin + Jetpack Compose Android application
- Haze 2.2.0 Glass renderer with captured background, refraction, depth blur, tint, edge response and specular lighting
- Real source-backed surfaces instead of transparent gradient-only cards
- Accent colour and glass-strength controls
- Widget gallery: add and remove widget types
- Reorder widgets by long-press dragging or the accessible move controls
- Compact and wide widget layouts
- Widget order, visibility, sizes and appearance persist locally after closing the app
- Java, Bedrock, Downloads, Widgets and Settings sections

### Native engine foundation
- Rust workspace and Android `.so` library
- cargo-ndk cross-compilation for `arm64-v8a` and `x86_64`
- JNI bridge loaded by Kotlin at runtime
- Initial Rust domain models and validation for game editions, version IDs and memory budgets

## Important status

This is a working launcher shell and native-core foundation, **not yet a finished Minecraft game launcher**.

The following are not implemented yet:
- Microsoft account authentication and secure token storage
- Java runtime installation, Minecraft version/asset downloads and actual Java game execution
- Graphics, sound, touch and controller integration for Java Edition
- Bedrock installation detection and supported integration with the user's own official Bedrock app
- Full mod/resource-pack/shader management
- Server management, live FPS/RAM monitoring and game-session controls

The Play control remains disabled until a supported game runtime is available. The project will not claim that a game starts when it does not.

## Genuine Glass rendering

The UI uses [Haze 2.2.0](https://github.com/chrisbanes/haze), including its `haze-glass` module. The background is captured as a Glass source and the panels sample it through the Glass renderer. The styles configure refraction, depth blur, tint, specular lighting and edge response.

The app currently requires **Android 13 / API 33 or newer**. Android's `RuntimeShader` API used by modern GPU shader effects was introduced in API 33. Haze can simplify rendering on unsupported hardware or rendering paths, so the final visual quality still needs checking on physical devices.

This is not Apple's private iOS implementation and does not promise pixel-for-pixel iOS Liquid Glass parity. It is an actual source-backed, refraction-driven glass material rather than a static transparent tint.

## Build requirements

- Android Studio with Android Gradle Plugin 9.4.0 support
- JDK 17
- Android SDK Platform 37
- Android NDK 27.2.12479018
- Rust stable toolchain
- `cargo-ndk` (the PowerShell script installs it if missing)

### Windows

From the repository root:

```powershell
.\scripts\build-rust.ps1
.\gradlew.bat :app:assembleDebug
```

Or run the Rust build and APK build together:

```powershell
.\scripts\build-android.ps1
```

The debug APK is written to:

`app/build/outputs/apk/debug/app-debug.apk`

### Linux / macOS / CI

```bash
rustup target add aarch64-linux-android x86_64-linux-android
cargo install cargo-ndk --locked
cargo ndk -p 33 -t arm64-v8a -t x86_64 -o app/src/main/jniLibs build --manifest-path rust/Cargo.toml -p launcher-core --release
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

GitHub Actions runs Rust tests, cross-compiles the native library and builds the Android debug APK.

## Project structure

- `app/` Android application and Compose interface
- `app/src/main/jniLibs/` generated Rust native libraries (build output; not committed)
- `rust/launcher-core/` native launcher models, validation and JNI exports
- `scripts/build-rust.ps1` Windows Rust/NDK build
- `scripts/build-android.ps1` complete local debug build
- `docs/ARCHITECTURE.md` architecture and module boundaries
- `docs/GLASS_RENDERING.md` Glass renderer design and device limitations
- `docs/RUST_NATIVE_BUILD.md` Rust and JNI integration
- `docs/ROADMAP.md` staged implementation plan
- `docs/LEGAL.md` account, game-file and distribution rules

See the roadmap before implementing game runtime or account features.

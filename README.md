# A Better Minecraft Launcher

An Android Minecraft launcher project built around a customizable **Liquid Glass** dashboard.

**The Android interface is Kotlin + Jetpack Compose. The launcher engine foundation is Rust**, compiled into Android shared libraries and called through JNI. GitHub may show Kotlin as the largest language because the Android screen and platform integration are Kotlin; that does not mean the Rust native core is missing.

## What is implemented

### Interface and personalisation
- Kotlin + Jetpack Compose Android application
- Haze 2.2.0 Glass renderer with captured-background optics, tint, edge response and specular lighting
- Haze source-backed Blur layer on Android 13 through Android 17.1, so cards blur real pixels behind them
- Native Android window-backdrop Glass eligibility on Android 17.2 / SDK 37.2+
- Accent colour and glass-strength controls
- Widget gallery: add and remove widget types
- Reorder widgets by long-press dragging or the accessible move controls
- Compact and wide widget layouts
- Widget order, visibility, sizes and appearance persist locally after closing the app
- User-selected image wallpaper with persisted URI and image downsampling for phone memory
- Live system available/total memory in the performance widget
- Java, Bedrock, Downloads, Widgets and Settings sections

### Native engine foundation
- Rust workspace and Android `.so` library
- cargo-ndk cross-compilation for `arm64-v8a` and `x86_64`
- JNI bridge loaded by Kotlin at runtime
- Rust parsing and validation of Mojang's public version manifest
- Rust download plan/path validation, instance catalogue and Java heap argument planner
- Kotlin network client fetches the public Mojang version index and passes it to Rust for validation
- Java page lists official Mojang releases/snapshots and downloads individual version metadata JSON files
- Downloaded version metadata is SHA-1 verified, checked against its version ID and atomically stored in app-private storage
- Downloads page lists the verified metadata files stored on the device
- Home dashboard shows the latest Mojang release and links to the Java version browser
- Bedrock page detects and opens the user's installed official Minecraft app

## Important status

This is a working launcher shell and native-core foundation, **not yet a finished Minecraft game launcher**.

The following are not implemented yet:
- Microsoft account authentication and secure token storage
- Installing complete Java client versions, libraries, assets and a compatible Android JVM
- Graphics, sound, touch and controller integration for Java Edition
- Actual Java game execution, graphics, sound, touch and controller integration
- Bedrock world selection and deeper supported integration beyond opening the official installed app
- Full mod/resource-pack/shader management
- Server management, live FPS/RAM monitoring and game-session controls

The Play control remains disabled until a supported game runtime is available. The project will not claim that a game starts when it does not.

## Genuine Glass rendering

The UI uses [Haze 2.2.0](https://github.com/chrisbanes/haze), including its `haze-glass` module. Panels use the window-backdrop input with a captured-source fallback. The styles configure refraction, depth blur, tint, specular lighting, chromatic dispersion and edge response. The experimental Android native backdrop path is enabled before Compose attaches the surfaces.

The app currently requires **Android 13 / API 33 or newer**. On Android 13 through Android 17.1 it uses Haze's captured-source Blur module to blur the real wallpaper/content behind each panel, with Haze Glass edge lighting and tint. The full native window-backdrop Glass renderer is only eligible on a hardware-accelerated window on Android 17 QPR2 / SDK 37.2 or newer. On older Android versions the Glass fallback simplifies refraction and chromatic aberration, but the separate Blur layer keeps real backdrop blur. Check [the Glass renderer notes](docs/GLASS_RENDERING.md) for exact behavior.

This is not Apple's private iOS implementation and does not promise pixel-for-pixel iOS Liquid Glass parity. It uses Haze's real Glass renderer and native backdrop path where supported, rather than a static transparent tint.

## Build requirements

- Android Studio with Android Gradle Plugin 9.4.0 support
- JDK 17
- Android SDK Platform 37.2 (ext25)
- Android NDK 27.3.13750724 (or a matching NDK installed in the SDK)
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
cd rust && cargo ndk -P 33 -t arm64-v8a -t x86_64 -o ../app/src/main/jniLibs build -p launcher-core --release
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

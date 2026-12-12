# Architecture

## Platform split

The project uses Kotlin and Jetpack Compose for the Android application shell, with Rust for portable launcher-engine logic. A JNI bridge loads the Rust shared library into the Android process.

### Kotlin / Android layer

- Activity lifecycle, system bars, Android permissions and platform APIs
- Liquid Glass visual components and navigation
- Dashboard widget layout, wallpaper picker and user preferences
- Bedrock installation detection and launch handoff to the user's official app
- Mojang version-manifest network transport
- Android storage, download and account integrations as those modules are implemented
- Game surface, input and lifecycle integration when a supported Java runtime is selected

### Rust layer

- Core data models and validation
- Mojang version-manifest parsing and validation
- Download artifact metadata and safe destination-path validation
- Instance catalogue and duplicate-ID management
- Java heap/memory validation and JVM argument planning
- Runtime orchestration after a runtime strategy is validated

## Current implementation

- Kotlin Compose dashboard and navigation
- Haze 2.2.0 Glass renderer with native Android Backdrop eligibility enabled
- Local widget, wallpaper and appearance persistence
- Add/remove/reorder/compact/wide widget controls
- Live Android available/total memory in the performance widget
- Java page fetches Mojang's public version index and delegates its validation to Rust
- Version metadata can be individually downloaded, SHA-1 checked, version-ID checked and atomically saved to private app storage
- Home dashboard displays the latest release discovered from Mojang's public version index
- Bedrock page detects and opens the user's own official Minecraft Android app
- Rust native core compiled to Android shared libraries for ARM64 and x86_64
- JNI methods for version, capability, manifest, version-ID and memory validation

The current native core is a working launcher-engine foundation, not a complete Minecraft engine. A complete JVM and renderer are not part of this milestone.

## Interface principles

1. Keep game execution separate from the visual interface.
2. Do not display a working Java launch state before a supported runtime completes its readiness checks.
3. Keep the widget system data-driven so new widget types can be registered without rewriting the dashboard.
4. Save layout and theme preferences locally and validate imported layouts.
5. Keep account tokens out of logs and ordinary preferences.
6. Treat downloaded manifests and archive contents as untrusted input.

## Liquid Glass system

The current Compose implementation uses Haze 2.2.0 with the `haze`, `haze-blur` and `haze-glass` modules. The wallpaper/background layer is registered with `hazeSource`. On Android versions before 17.2, panels use `hazeBlur` with `HazeInput.Sources` to blur captured background pixels, then layer `hazeGlass` for Glass tint and lighting. On Android 17.2+, the experimental native Android window-backdrop Glass path is enabled in `MainActivity` before the effects attach.

The native backdrop renderer requires Android 17 full SDK 37.2 on a hardware-accelerated window. On older supported versions, the explicit Blur effect still blurs the actual captured backdrop, but refraction and chromatic aberration are simplified or omitted by the Glass fallback. See [GLASS_RENDERING.md](GLASS_RENDERING.md) for the exact rendering path and device checks.

## Widget model

Each dashboard widget has a stable ID, a type and a compact/wide layout hint. The current version supports add, remove, reorder, compact/wide sizing and persistent preferences. Free-form grid coordinates, multiple dashboard pages, per-widget configuration and a sandboxed custom-widget API are future work.

## Java Edition

The Java page currently retrieves and validates the public Mojang version index. Actual Java execution still requires a compatible JVM, native libraries, Minecraft library/assets downloads, rendering/input/audio integration and a version-aware launch pipeline. These parts must be implemented and tested as separate components.

## Bedrock Edition

The Android app detects and opens the user's own official Bedrock Android app. It does not redistribute proprietary game APKs or assets. World selection and deeper supported integration are future work.

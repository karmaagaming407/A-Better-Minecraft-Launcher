# Architecture

## Platform split

The project uses Kotlin and Jetpack Compose for the Android application shell, with Rust for portable launcher-engine logic. A JNI bridge loads the Rust shared library into the Android process.

### Kotlin / Android layer

- Activity lifecycle, system bars, Android permissions and platform APIs
- Liquid Glass visual components and navigation
- Dashboard widget layout and user preferences
- Account UI and Android-specific integrations
- Game surface, input and lifecycle integration when a supported runtime is selected

### Rust layer

- Core data models and validation
- Version metadata and download planning
- Instance/profile management
- Integrity checking and safe filesystem operations
- Logging and diagnostics
- Runtime orchestration after a runtime strategy is validated

## Current implementation

- Kotlin Compose dashboard and navigation
- Haze 2.2.0 source-backed Glass renderer
- Local widget and appearance persistence
- Add/remove/reorder/compact/wide widget controls
- Rust native core compiled to Android shared libraries for ARM64 and x86_64
- JNI methods for version, capability and memory-budget validation

The current native core is intentionally small. It is the integration foundation, not a complete Minecraft engine.

## Interface principles

1. Keep game execution separate from the visual interface.
2. Do not display a working launch state before a supported runtime completes its readiness checks.
3. Keep the widget system data-driven so new widget types can be registered without rewriting the dashboard.
4. Save layout and theme preferences locally and validate imported layouts.
5. Keep account tokens out of logs and ordinary preferences.
6. Treat downloaded manifests and archive contents as untrusted input.

## Liquid Glass system

The current Compose implementation uses Haze 2.2.0 with the `haze` and `haze-glass` modules. A dedicated background layer is registered with `hazeSource`. Panels use `hazeGlass` and a remembered `GlassStyle` to sample that source and render refraction, depth blur, accent tint, specular lighting, edge response and chromatic aberration.

The app currently requires Android API 33 or newer. Haze selects the rendering path available to the device; limited renderers may simplify optical features. The app does not claim exact parity with Apple's private iOS implementation.

The next visual milestone is physical-device tuning for the target phone, accessibility contrast, motion settings and GPU performance.

## Widget model

Each dashboard widget has a stable ID, a type and a compact/wide layout hint. The current version supports add, remove, reorder, compact/wide sizing and persistent preferences. Free-form grid coordinates, multiple dashboard pages, per-widget configuration and a sandboxed custom-widget API are future work.

## Java Edition

Java Edition on Android requires a compatible JVM, native libraries, rendering/input/audio integration and a version-aware launch pipeline. These parts must be implemented and tested as separate components. A complete JVM and renderer are not assumed to be part of this project.

## Bedrock Edition

The Android app must work with a legitimate user-installed Bedrock application and must not redistribute proprietary game APKs or assets. Integration is limited to supported Android capabilities and user-authorized data access.

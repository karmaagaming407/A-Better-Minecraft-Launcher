# Architecture

## Platform split

The project uses Kotlin and Jetpack Compose for the Android application shell, with Rust reserved for portable launcher logic and native operations. A small JNI boundary connects the Android app to the Rust library.

### Android layer

- Activity lifecycle, system bars, permissions and Android storage APIs
- Liquid Glass visual components and navigation
- Dashboard widget layout and user preferences
- Account UI and Android-specific integrations
- Game surface / input integration when a supported runtime is selected

### Rust layer

- Core data models and validation
- Version metadata and download planning
- Instance/profile management
- Integrity checking and safe filesystem operations
- Logging and diagnostics
- Runtime orchestration after a runtime strategy is validated

## Interface principles

1. Keep game execution separate from the visual interface.
2. Do not display a working launch state before a supported runtime completes its readiness checks.
3. Keep the widget system data-driven so new widget types can be registered without rewriting the dashboard.
4. Save layout and theme preferences locally and validate imported layouts.
5. Keep account tokens out of logs and ordinary preferences.
6. Treat downloaded manifests and archive contents as untrusted input.

## Liquid Glass system

The current Compose implementation uses translucent gradients, thin highlights, rounded surfaces and ambient accent lighting. It is an initial visual implementation, not a platform-level material blur API. The next visual milestone is to refine background sampling, light refraction, motion, accessibility contrast and low-memory fallbacks.

## Widget model

Each dashboard widget has a stable ID, a type and a layout hint. The initial prototype supports adding, removing, ordering and compact/wide display. Persistent storage, grid coordinates, drag/drop, resizing handles, widget settings and a sandboxed custom-widget API are future work.

## Java Edition

Java Edition on Android requires a compatible JVM, native libraries, rendering/input/audio integration and a version-aware launch pipeline. These parts must be implemented and tested as separate components. A complete JVM and renderer are not assumed to be part of this project.

## Bedrock Edition

The Android app must work with a legitimate user-installed Bedrock application and must not redistribute proprietary game APKs or assets. Integration is limited to supported Android capabilities and user-authorized data access.

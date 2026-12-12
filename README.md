# A Better Minecraft Launcher

An Android Minecraft launcher concept built around a customizable Liquid Glass dashboard.

## Project contents

The initial source package contains:
- Kotlin + Jetpack Compose Android application shell
- Customizable dashboard widgets with add, remove, reorder and size controls
- Liquid Glass-inspired visual components and appearance preferences
- Rust launcher-core crate and JNI bridge foundation
- Architecture, roadmap and legal notes
- Android debug build workflow

## Current status

This is an early development foundation. Minecraft Java and Bedrock game execution, Microsoft authentication, official asset/version downloads, and runtime integration are **not implemented yet**. The UI must not imply that these features are working until the corresponding integrations are complete.

## Source package

The complete initial project source is provided in [abml-source.zip](./abml-source.zip). Extract it into the repository root to get the Android Studio / Gradle project structure.

## Build requirements

- Android Studio with a compatible Android Gradle Plugin
- Android SDK and platform tools
- JDK 17 or the version required by the configured Gradle/AGP combination
- Rust toolchain for the native core

Open the repository root in Android Studio and let Gradle sync before building.

## Direction

The target is a highly customizable Android launcher for Minecraft Java and Bedrock, with a Liquid Glass interface, draggable/resizable widgets, themes, profiles, downloads, mod/resource-pack management and performance controls.

See [docs/ROADMAP.md](docs/ROADMAP.md) after extracting the source archive.

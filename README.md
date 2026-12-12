# A Better Minecraft Launcher

An Android Minecraft launcher project focused on a customizable **Liquid Glass** dashboard.

## Vision

A premium Minecraft hub for Android with a translucent layered interface, personalizable home screen, draggable/resizable widgets, Java Edition and Bedrock Edition areas, profiles, downloads, mod/resource-pack management and performance controls.

## Current foundation

- Kotlin + Jetpack Compose Android application
- Dark Liquid Glass-inspired visual system with adjustable glass intensity and accent colours
- Dashboard widget gallery with add, remove, reorder and compact/wide controls
- Separate Java, Bedrock, Downloads, Widgets and Settings sections
- Rust workspace and optional JNI bridge
- GitHub Actions Android debug build workflow

## Honest implementation status

This is an early launcher foundation. The current Play control is deliberately disabled. Minecraft Java execution, Bedrock integration, Microsoft sign-in, official version/asset downloads, mod management and the runtime layer are **not implemented yet**. They will be added in milestones and must be tested before being described as supported.

The first widget layout is currently held in app memory. Saving layouts across process restarts, free-form drag positioning and fully custom widget creation are planned follow-up work.

## Build

Requirements:
- JDK 17
- Android SDK (API 36)
- Android Studio or a compatible Gradle installation
- Rust toolchain for native-core development

On Windows:

```powershell
.\gradlew.bat :app:assembleDebug
```

On macOS/Linux:

```bash
sh ./gradlew :app:assembleDebug
```

The bootstrap scripts download Gradle 8.13 on first run if it is not already cached.

## Project structure

- `app/` Android application and Compose interface
- `rust/launcher-core/` native Rust core and JNI entry points
- `docs/ARCHITECTURE.md` architecture and module boundaries
- `docs/ROADMAP.md` staged implementation plan
- `docs/LEGAL.md` account, game-file and distribution rules

See the roadmap before implementing game runtime or account features.

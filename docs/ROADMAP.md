# Roadmap

## Phase 0 — Android and native foundation <status: implemented>

- Kotlin + Jetpack Compose Android application
- Haze 2.2.0 Glass surface renderer
- Captured-source Haze Blur on Android 13 through Android 17.1
- Native Android window-backdrop Glass eligibility on Android 17.2 / SDK 37.2+
- Accent colour, Glass intensity and user-selected wallpaper
- Widget gallery: add/remove, drag reorder, compact/wide sizing
- Local persistence of widget order, visibility, sizes and appearance
- Live Mojang release status on the home dashboard
- Official Java version index fetch and Rust validation
- SHA-1 verified version metadata downloads to private app storage
- Bedrock installation detection and official-app handoff
- Rust workspace, JNI bridge and Android shared libraries for ARM64 / x86_64
- Rust host tests and cross-compilation in GitHub Actions

## Phase 1 — Device build and UI hardening

- Confirm the latest GitHub Actions run builds and uploads the debug APK
- Install the CI APK on the target Redmi device
- Verify actual refraction and lighting on the phone GPU
- Verify portrait and landscape layouts
- Check touch targets, text scaling and accessibility contrast
- Profile animation smoothness, GPU memory and device temperature
- Add automated UI and metadata downloader tests
- Add free-form grid positioning, resize handles, multiple dashboard pages and layout presets

## Phase 2 — Full Java installation pipeline

- Add complete version descriptor parsing to the app's installation model
- Build a resumable download manager with progress, retries and cancellation
- Download client JARs, libraries and assets only after checking official metadata and entitlement
- Verify each downloaded artifact against its official size and hash
- Extract native libraries safely into a per-instance directory
- Store multiple isolated Java instances and their game directories

## Phase 3 — Accounts and security

- Register/configure a legitimate Microsoft public-client application
- Implement Microsoft OAuth and Xbox/Minecraft entitlement checks
- Store refresh/access tokens using Android Keystore-backed protection
- Add profile switching, sign-out and token expiry handling
- Ensure secrets are never written to logs

## Phase 4 — Java Edition runtime

- Select a technically suitable and legally distributable Android JVM strategy
- Install and validate the chosen ARM64 runtime
- Implement native library loading and the version-specific JVM argument builder
- Integrate a compatible graphics/window/input/audio path
- Add keyboard, controller and touchscreen controls
- Add mod loaders only after vanilla launch is stable
- Keep the launcher Play action disabled until launch readiness checks pass

## Phase 5 — Bedrock Edition integration

- Detect the user's official Bedrock Android installation
- Continue using supported Android APIs and user-authorized file access
- Add world selection/import/export only where supported by Android storage permissions
- Do not bundle or redistribute the game APK

## Phase 6 — Advanced personalisation

- Free-form grid positioning and resize handles
- Multiple dashboard pages and layout presets
- User backgrounds, palettes and animation controls
- Per-widget configuration and widget-specific actions
- Documented and sandboxed custom widget API

## Release gates

No release should claim Java or Bedrock launch support until clean-install, update, sign-in, storage, crash-recovery and device-compatibility tests pass. A game launch action must remain unavailable until the corresponding game engine works end-to-end.

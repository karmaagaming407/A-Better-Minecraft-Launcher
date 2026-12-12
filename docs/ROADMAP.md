# Roadmap

## Phase 0 — Android and native foundation

- Android app skeleton and CI workflow
- Kotlin + Jetpack Compose dashboard
- Haze 2.2.0 source-backed Liquid Glass renderer
- Accent and Glass-strength settings
- Widget gallery: add/remove, reorder, compact/wide layouts
- Local persistence of widget and appearance preferences
- Rust workspace and Android JNI bridge
- Rust host tests and Android cross-compilation for ARM64 / x86_64
- Debug APK produced by GitHub Actions

## Phase 1 — Device build and UI hardening

- Install the CI APK on the target Redmi device
- Verify actual refraction and lighting on the phone GPU
- Verify portrait and landscape layouts
- Check touch targets, text scaling and accessibility contrast
- Profile animation smoothness, GPU memory and device temperature
- Add automated UI tests and widget persistence tests
- Add free-form grid positioning, resize handles and multiple layouts

## Phase 2 — Launcher data model

- Profile and instance models in Rust
- Version metadata parsing and validation
- Download queue with progress, pause/resume and retries
- Checksum verification based on upstream metadata
- Storage location selection through Android's Storage Access Framework

## Phase 3 — Accounts and security

- Implement an approved Microsoft sign-in flow
- Store tokens with Android Keystore-backed protection
- Add profile switching and sign-out
- Ensure secrets are never written to logs

## Phase 4 — Java Edition runtime

- Select a technically suitable and legally distributable Android runtime strategy
- Implement runtime installation and compatibility checks
- Build a tested launch plan and native library loader
- Integrate graphics, touch controls, keyboard/controller input, audio and lifecycle handling
- Add mod loaders only after vanilla launch is stable

## Phase 5 — Bedrock Edition integration

- Detect the user's official Bedrock Android installation
- Integrate through supported Android APIs and user-authorized files
- Do not bundle or redistribute the game APK

## Phase 6 — Advanced personalisation

- Free-form drag positioning and resizing handles
- Multiple dashboard pages and layout presets
- User backgrounds, palettes and animation controls
- Per-widget configuration
- Documented and sandboxed custom widget API

## Release gates

No release should claim Java or Bedrock launch support until clean-install, update, sign-in, storage, crash-recovery and device-compatibility tests pass. A game launch action must remain unavailable until the corresponding game engine works end-to-end.

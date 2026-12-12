# Roadmap

## Phase 0 — Project foundation

- Android app skeleton and CI workflow
- Liquid Glass-inspired visual language
- Dashboard with widget gallery
- Add/remove/reorder/compact/wide widget controls
- Accent colour and glass-intensity controls
- Rust workspace and optional JNI status bridge

## Phase 1 — Device build and UI hardening

- Produce and install a debug APK
- Verify portrait and landscape layouts
- Check touch targets, text scaling and accessibility contrast
- Profile animation smoothness and memory use on mid-range devices
- Persist dashboard layouts and appearance choices
- Add automated tests for widget operations and preference restoration

## Phase 2 — Launcher data model

- Profile and instance models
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

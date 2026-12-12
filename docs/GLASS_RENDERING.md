# Glass renderer

## What the UI uses

The Android app uses Haze 2.2.0 with three matching artifacts:

- `haze` for source capture
- `haze-blur` for real blur of captured pixels
- `haze-glass` for the refraction-driven Glass material

The Glass material provides optical refraction, depth blur, tint, ambient response, specular highlights, edge softness and chromatic dispersion when the native renderer is available.

## Rendering path

1. `LauncherBackdrop` draws the selected wallpaper or the built-in ambient wallpaper.
2. The backdrop is registered with a single shared `HazeState` using `Modifier.hazeSource`.
3. Every launcher panel uses a source-backed Haze Blur layer on devices below Android 17 QPR2. That layer samples the actual backdrop pixels and applies a GPU blur; it is not a transparent colour card.
4. The `hazeGlass` layer adds the Glass material response, tint, lighting, edge response and (when supported) refraction.
5. On Android 17 QPR2 (SDK 37.2) or later, the experimental native Android window-backdrop path is enabled before Compose attaches the Glass modifiers. Haze can then use native backdrop rendering for the full optical material.

## Platform behavior

The app supports Android 13 / API 33 and newer.

- **Android 13 through Android 17 QPR1:** the panels use real captured-source Blur from Haze's `haze-blur` module, with Haze Glass lighting and edge treatment. Refraction and chromatic aberration are simplified by the Glass fallback.
- **Android 17 QPR2 / SDK 37.2 or newer:** native window-backdrop Glass is eligible on a hardware-accelerated window. The full native path can provide refraction, depth blur, chromatic aberration, rim lighting and interaction lighting. Haze still decides whether the device can use the native renderer.
- **Unsupported or software-rendered windows:** Haze uses its source-backed fallback. The explicit Blur layer remains responsible for actual background blur on supported Android versions.

This is not Apple's private iOS implementation and does not claim pixel-for-pixel iOS Liquid Glass parity. It uses real captured-background blur and Haze's Glass renderer; the exact refraction path depends on the Android version and device renderer.

## Performance choices

- Glass is applied to dashboard cards and the navigation surface, not every text or icon.
- A single `HazeState` is reused across the screen.
- Source blur is omitted when the API level is eligible for native Android 17.2 Glass, avoiding an unnecessary second blur pass.
- The selected wallpaper is downsampled before display to reduce memory use.
- The Glass and Blur styles are remembered and updated only when appearance preferences change.
- The launcher uses Haze's balanced/default rendering policy. Measure a release build on the physical device before increasing blur radius or adding more Glass surfaces.

## Device verification checklist

- Check whether Android 17.2 native Glass is eligible on the target device.
- Check real source blur over both bright and dark wallpaper regions.
- On API 37.2, verify refraction and chromatic aberration over a moving backdrop.
- Scroll the widget studio and check that captured source content stays aligned.
- Test app background/resume and Activity recreation.
- Check battery saver, reduced transparency and reduced animations.
- Compare frame pacing, GPU memory and temperature with Glass enabled and disabled.
- Verify legibility at the user's display scale.

# Glass renderer

## What the UI uses

The Android app uses Haze 2.2.0 with the `haze` and `haze-glass` artifacts. Haze is an open-source Compose visual-effects library. Its Glass material supports refraction, depth blur, tint, ambient response, specular highlights, chromatic dispersion and edge lighting.

## Rendering path

1. `LauncherBackdrop` draws the selected wallpaper (or built-in ambient wallpaper) and registers it with `Modifier.hazeSource`.
2. `LauncherApp` creates one `HazeState` for the screen.
3. `MainActivity` enables `HazeFeatureFlags.isPlatformBackdropEnabled` before the Glass modifiers attach.
4. `GlassPanel` uses `Modifier.hazeGlass(input = HazeInput.Backdrop(state), style = ...)`.
5. The remembered `GlassStyle` starts with `GlassStyle.regular` and adjusts refraction, accent tint, specular response, ambient response, edge softness, chromatic aberration and rim highlight.
6. The bottom navigation surface uses the Clear Glass preset with the same Backdrop input.

This is not a flat alpha overlay. The panels consume pixels rendered behind them and use Haze's Glass renderer.

## Android support and honest limitations

The app's minimum SDK is API 33. Android's `RuntimeShader` API was introduced in API 33, which is the minimum platform level needed by modern Android GPU shader paths.

Haze's full native window-backdrop Glass path is experimental and requires a hardware-accelerated window on Android 17 with the full SDK 37.2 (Android 17 QPR2) release, plus the feature flag enabled before attachment. The flag only makes the native renderer eligible; the library still checks runtime support.

On supported Android 17.2 devices, the native path can provide the full refraction, blur, chromatic aberration and rim-lighting material. On older Android releases, software-rendered windows or unsupported devices, Haze uses the captured-source fallback. That fallback keeps the material recognizable with tint, blur/edge response and lighting approximations, but it can omit true refraction and chromatic aberration. The visual output must therefore be verified on the actual phone and OS version.

This project does not claim Apple's private iOS implementation or pixel-for-pixel iOS Liquid Glass parity. It does use Haze's real source-backed Glass renderer rather than a static transparent tint.

## Performance choices

- Glass is applied to dashboard cards and the navigation surface, not every text or icon.
- A single `HazeState` is reused across the screen.
- The selected wallpaper is downsampled before display to reduce memory usage.
- The Glass style is remembered and only rebuilt when the accent or glass-strength setting changes.
- Start with Haze's balanced/default rendering policy; profile on the physical phone before increasing effects or applying Glass to large scrolling surfaces.

## Device verification checklist

- Check whether the Android 17.2 native renderer is selected on the target device.
- Check refraction over both bright and dark parts of the backdrop.
- Confirm the source fallback remains visually legible on older Android versions.
- Scroll the widget studio and check that captured source content stays aligned.
- Test app background/resume and Activity recreation.
- Check low-power mode, battery saver and reduced animations.
- Compare frame pacing and memory use with Glass disabled and enabled.
- Verify legibility at the user's display scale.

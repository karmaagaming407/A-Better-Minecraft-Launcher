# Glass renderer

## What the UI uses

The Android app uses Haze 2.2.0 with the `haze` and `haze-glass` artifacts. Haze is an open-source Compose visual-effects library. Its Glass material supports source sampling, refraction, depth blur, tint, ambient response, specular highlights and edge lighting.

## Rendering path

1. `LauncherBackdrop` draws the decorative wallpaper and registers it with `Modifier.hazeSource`.
2. `LauncherApp` creates one `HazeState` for the screen.
3. `GlassPanel` uses `Modifier.hazeGlass(input = HazeInput.Sources(state), style = ...)`.
4. The remembered `GlassStyle` starts with `GlassStyle.regular` and adjusts refraction, accent tint, specular response, ambient response, edge softness, chromatic aberration and rim highlight.
5. The bottom navigation surface uses the Clear Glass preset.

This is not a flat alpha overlay. The panels render a material from captured content behind them.

## Android support

The app's minimum SDK is API 33. Android's `RuntimeShader` was added in API 33 and is the platform API used by Android GPU runtime shader effects. The app window is hardware accelerated by default.

Haze is designed to fall back where a renderer cannot provide the complete optical path. Fallback renderers can simplify or omit refraction and chromatic aberration. The exact output is therefore dependent on Android version, GPU, hardware acceleration and the renderer selected by Haze.

## Performance choices

- Glass is applied to dashboard cards and the navigation surface, not every text or icon.
- A single source state is reused across the screen.
- The Glass style is remembered and only rebuilt when the accent or glass-strength setting changes.
- Start with Haze's balanced/default rendering policy; profile on the physical phone before increasing effects or applying Glass to large scrolling surfaces.

## Device verification checklist

- Check refraction over both bright and dark parts of the backdrop.
- Scroll the widget studio and check that captured source content stays aligned.
- Test app background/resume and Activity recreation.
- Check low-power mode, battery saver and reduced animations.
- Compare frame pacing and memory use with Glass disabled and enabled.
- Verify legibility at the user's display scale.

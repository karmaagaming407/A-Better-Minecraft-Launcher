package com.abetterminecraftlauncher.ui

import android.os.Build

/**
 * Describes which Android renderer can provide the full native backdrop path.
 *
 * Below Android 17 QPR2 the app still uses Haze's captured-source Blur
 * renderer, so the panels blur real pixels behind them instead of relying on
 * a translucent colour overlay.
 */
object GlassRuntimeSupport {
    fun nativeBackdropGlassAvailable(): Boolean {
        // SDK_INT_FULL was introduced on Android 16. Keep the major-version
        // guard first so this class also runs on API 33-35.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.BAKLAVA) return false
        return Build.VERSION.SDK_INT_FULL >= Build.VERSION_CODES_FULL.CINNAMON_BUN_2
    }

    fun renderingDescription(): String =
        if (nativeBackdropGlassAvailable()) {
            "Android 17.2+ detected. Native window-backdrop Glass is enabled when the device GPU and Haze renderer report support. The renderer includes native refraction, depth blur and lighting."
        } else {
            "Live source-backed Blur is active on this Android version. Full native refraction requires Android 17.2 (API 37.2); until then the launcher uses real captured-background blur with glass lighting and edge response."
        }
}

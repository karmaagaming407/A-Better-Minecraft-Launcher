package com.abetterminecraftlauncher

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import dev.chrisbanes.haze.HazeFeatureFlags
import com.abetterminecraftlauncher.ui.LauncherApp
import com.abetterminecraftlauncher.ui.LauncherTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Enable the experimental native Android window-backdrop path before
        // Haze Glass modifiers attach. Unsupported devices automatically use
        // the captured-source fallback.
        HazeFeatureFlags.isPlatformBackdropEnabled = true
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.TRANSPARENT
        window.navigationBarColor = AndroidColor.TRANSPARENT
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = false
            isAppearanceLightNavigationBars = false
        }

        setContent {
            LauncherTheme {
                LauncherApp()
            }
        }
    }
}

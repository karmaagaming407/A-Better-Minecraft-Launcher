package com.abetterminecraftlauncher.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val NightPalette = darkColorScheme(
    primary = Color(0xFF9AB8FF),
    onPrimary = Color(0xFF10213D),
    secondary = Color(0xFFB8C6E8),
    background = Color(0xFF070B14),
    surface = Color(0xFF111827),
    onBackground = Color(0xFFF2F5FF),
    onSurface = Color(0xFFF2F5FF)
)

@Composable
fun LauncherTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = NightPalette,
        content = content
    )
}

package com.abetterminecraftlauncher.model

enum class WidgetKind(val title: String, val description: String) {
    GAME_STATUS("Game status", "Minecraft version and launch availability"),
    PERFORMANCE("Performance", "Memory and device information"),
    DOWNLOADS("Downloads", "Your recent downloads"),
    ACCOUNT("Account", "Your selected player profile"),
    SERVER_LIST("Servers", "Quick access to favourite servers"),
    NEWS("What's new", "Launcher updates and announcements"),
    CUSTOM_NOTE("Custom note", "Write your own title and text")
}

data class LauncherWidget(
    val id: String,
    val kind: WidgetKind,
    val wide: Boolean = false,
    val customTitle: String? = null,
    val customBody: String? = null
)

fun defaultWidgets() = listOf(
    LauncherWidget("game-status", WidgetKind.GAME_STATUS, true),
    LauncherWidget("performance", WidgetKind.PERFORMANCE),
    LauncherWidget("downloads", WidgetKind.DOWNLOADS),
    LauncherWidget("account", WidgetKind.ACCOUNT)
)

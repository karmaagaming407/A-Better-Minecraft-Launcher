package com.abetterminecraftlauncher.ui

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.abetterminecraftlauncher.bridge.NativeBridge
import com.abetterminecraftlauncher.data.MojangVersionRepository
import com.abetterminecraftlauncher.data.MojangVersionEntry
import com.abetterminecraftlauncher.data.ModrinthRepository
import com.abetterminecraftlauncher.data.ModrinthProject
import com.abetterminecraftlauncher.data.ModrinthPackRepository
import com.abetterminecraftlauncher.data.ModrinthPackProject
import com.abetterminecraftlauncher.data.MicrosoftAccountRepository
import com.abetterminecraftlauncher.data.MicrosoftDeviceCode
import com.abetterminecraftlauncher.data.ProfileRepository
import com.abetterminecraftlauncher.data.LauncherProfile
import com.abetterminecraftlauncher.model.LauncherWidget
import com.abetterminecraftlauncher.model.GlassAppearance
import com.abetterminecraftlauncher.model.WidgetKind
import com.abetterminecraftlauncher.model.defaultWidgets
import com.abetterminecraftlauncher.storage.LauncherPreferences
import dev.chrisbanes.haze.HazeInput
import dev.chrisbanes.haze.blur.HazeBlurStyle
import dev.chrisbanes.haze.blur.HazeColorEffect
import dev.chrisbanes.haze.blur.hazeBlur
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.glass.GlassOptics
import dev.chrisbanes.haze.glass.GlassStyle
import dev.chrisbanes.haze.glass.hazeGlass
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import java.util.UUID

private enum class LauncherPage(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Filled.Home),
    JAVA("Java", Icons.Filled.Devices),
    BEDROCK("Bedrock", Icons.Filled.Dashboard),
    DOWNLOADS("Downloads", Icons.Filled.CloudDownload),
    WIDGETS("Widgets", Icons.Filled.Tune),
    SETTINGS("Settings", Icons.Filled.Settings)
}

private val LocalLauncherHazeState = staticCompositionLocalOf<HazeState> {
    error("Launcher Haze state was not provided")
}

private data class GlassPalette(
    val isLight: Boolean,
    val foreground: Color,
    val muted: Color,
    val label: Color,
    val edge: Color
)

private val LocalGlassPalette = staticCompositionLocalOf {
    GlassPalette(false, Color(0xFFF4F7FF), Color(0xFFB8C4D8), Color(0xFFA9B8D3), Color.White)
}

private val accentChoices = listOf(
    Color(0xFF91B5FF),
    Color(0xFFB69AFF),
    Color(0xFF74DCC7),
    Color(0xFFFFB77D),
    Color(0xFFFF83A6)
)

@Composable
fun LauncherApp() {
    val context = LocalContext.current.applicationContext
    val hazeState = rememberHazeState()

    var page by rememberSaveable { mutableStateOf(LauncherPage.HOME) }
    var widgets by remember { mutableStateOf(LauncherPreferences.loadWidgets(context)) }
    var accentIndex by remember { mutableIntStateOf(LauncherPreferences.loadAccentIndex(context)) }
    var glassStrength by remember { mutableFloatStateOf(LauncherPreferences.loadGlassStrength(context)) }
    var glassAppearance by remember { mutableStateOf(LauncherPreferences.loadGlassAppearance(context)) }
    var memoryBudgetMib by remember { mutableIntStateOf(LauncherPreferences.loadMemoryBudgetMib(context)) }
    var backgroundUri by remember { mutableStateOf(LauncherPreferences.loadBackgroundUri(context)) }
    var latestRelease by rememberSaveable { mutableStateOf<String?>(null) }
    var catalogStatus by rememberSaveable { mutableStateOf("Checking official version catalog…") }

    LaunchedEffect(Unit) {
        val result = withContext(Dispatchers.IO) {
            runCatching { MojangVersionRepository.fetchLatest() }
        }
        result.onSuccess { summary ->
            latestRelease = summary.latestRelease
            catalogStatus = "Official version catalog connected"
        }.onFailure { error ->
            catalogStatus = error.message ?: "Version catalog unavailable"
        }
    }

    val backgroundPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            backgroundUri = uri.toString()
        }
    }

    LaunchedEffect(widgets) {
        LauncherPreferences.saveWidgets(context, widgets)
    }
    LaunchedEffect(accentIndex) {
        LauncherPreferences.saveAccentIndex(context, accentIndex)
    }
    LaunchedEffect(glassStrength) {
        LauncherPreferences.saveGlassStrength(context, glassStrength)
    }
    LaunchedEffect(glassAppearance) {
        LauncherPreferences.saveGlassAppearance(context, glassAppearance)
    }
    LaunchedEffect(memoryBudgetMib) {
        LauncherPreferences.saveMemoryBudgetMib(context, memoryBudgetMib)
    }
    LaunchedEffect(backgroundUri) {
        LauncherPreferences.saveBackgroundUri(context, backgroundUri)
    }

    val accent = accentChoices[accentIndex]
    val glassPalette = if (glassAppearance == GlassAppearance.LIGHT) {
        GlassPalette(true, Color(0xFF182235), Color(0xFF526078), Color(0xFF63718A), Color.White)
    } else {
        GlassPalette(false, Color(0xFFF4F7FF), Color(0xFFB8C4D8), Color(0xFFA9B8D3), Color.White)
    }

    CompositionLocalProvider(
        LocalGlassPalette provides glassPalette,
        LocalContentColor provides glassPalette.foreground
    ) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(if (glassPalette.isLight) Color(0xFFE7EDF7) else Color(0xFF080D19))
    ) {
        // This is the real captured image source used by the Glass renderer.
        LauncherBackdrop(
            accent = accent,
            backgroundUri = backgroundUri,
            isLight = glassPalette.isLight,
            modifier = Modifier
                .fillMaxSize()
                .hazeSource(state = hazeState)
        )

        CompositionLocalProvider(LocalLauncherHazeState provides hazeState) {
            androidx.compose.material3.Scaffold(
                containerColor = Color.Transparent,
                bottomBar = {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp)
                            .height(80.dp)
                            .clip(RoundedCornerShape(40.dp))
                    ) {
                        if (!GlassRuntimeSupport.nativeBackdropGlassAvailable()) {
                            Box(
                                modifier = Modifier
                                    .matchParentSize()
                                    .hazeBlur(
                                        input = HazeInput.Sources(hazeState),
                                        style = HazeBlurStyle {
                                            blurRadius(22.dp)
                                            noiseFactor(0.04f)
                                            colorEffects(
                                                listOf(
                                                    HazeColorEffect.tint(if (glassPalette.isLight) Color.White.copy(alpha = 0.10f) else Color(0xFFB7C9FF).copy(alpha = 0.035f))
                                                )
                                            )
                                        }
                                    )
                            )
                        }
                        NavigationBar(
                            modifier = Modifier.fillMaxSize().hazeGlass(
                                input = HazeInput.Backdrop(hazeState),
                                style = GlassStyle.clear.then {
                                    shape(RoundedCornerShape(40.dp))
                                    tint(if (glassPalette.isLight) Color.White.copy(alpha = 0.24f) else Color(0xFF101827).copy(alpha = 0.28f))
                                    if (glassPalette.isLight) {
                                        specularIntensity(1.0f)
                                        ambientResponse(0.95f)
                                    } else {
                                        // Haze's documented dark Clear response.
                                        specularIntensity(0.42f)
                                        edgeShadow(Color.Black.copy(alpha = 0.25f))
                                        ambientResponse(0.22f)
                                        contrast(0.12f)
                                        whitePoint(-0.18f)
                                        chromaMultiplier(1f)
                                    }
                                }
                            ),
                            containerColor = Color.Transparent,
                            contentColor = glassPalette.foreground,
                            windowInsets = androidx.compose.foundation.layout.WindowInsets(0.dp)
                        ) {
                            LauncherPage.entries.forEach { destination ->
                                NavigationBarItem(
                                    selected = page == destination,
                                    onClick = { page = destination },
                                    icon = {
                                        Icon(
                                            destination.icon,
                                            contentDescription = destination.label
                                        )
                                    },
                                    label = { Text(destination.label, fontSize = 10.sp) }
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(horizontal = 18.dp)
                ) {
                    TopBar(accent = accent)
                    when (page) {
                        LauncherPage.HOME -> HomePage(
                            widgets = widgets,
                            accent = accent,
                            glassStrength = glassStrength,
                            latestRelease = latestRelease,
                            catalogStatus = catalogStatus,
                            onCustomize = { page = LauncherPage.WIDGETS },
                            onOpenJava = { page = LauncherPage.JAVA }
                        )
                        LauncherPage.JAVA -> EditionPage(
                            title = "Java Edition",
                            subtitle = "Your Java instances, versions and modded profiles.",
                            accent = accent,
                            glassStrength = glassStrength,
                            isBedrock = false
                        )
                        LauncherPage.BEDROCK -> EditionPage(
                            title = "Bedrock Edition",
                            subtitle = "Connect to your official Android Bedrock installation.",
                            accent = accent,
                            glassStrength = glassStrength,
                            isBedrock = true
                        )
                        LauncherPage.DOWNLOADS -> DownloadsPage(accent, glassStrength)
                        LauncherPage.WIDGETS -> WidgetsPage(
                            widgets = widgets,
                            onWidgetsChanged = { widgets = it },
                            accent = accent,
                            glassStrength = glassStrength
                        )
                        LauncherPage.SETTINGS -> SettingsPage(
                            accent = accent,
                            accentIndex = accentIndex,
                            glassStrength = glassStrength,
                            glassAppearance = glassAppearance,
                            onGlassAppearanceChanged = { glassAppearance = it },
                            memoryBudgetMib = memoryBudgetMib,
                            onMemoryBudgetChanged = { memoryBudgetMib = it },
                            onAccentSelected = { accentIndex = it },
                            onGlassChanged = { glassStrength = it },
                            backgroundUri = backgroundUri,
                            onChooseBackground = { backgroundPicker.launch(arrayOf("image/*")) },
                            onResetBackground = { backgroundUri = null }
                        )
                    }
                }
            }
        }
    }
}

    }

@Composable
private fun LauncherBackdrop(
    accent: Color,
    backgroundUri: String?,
    isLight: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var backgroundBitmap by remember(backgroundUri) { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(backgroundUri) {
        backgroundBitmap = if (backgroundUri.isNullOrBlank()) {
            null
        } else {
            runCatching {
                withContext(Dispatchers.IO) {
                    loadWallpaperBitmap(context, Uri.parse(backgroundUri))
                }
            }.getOrNull()
        }
    }

    Box(
        modifier = modifier.background(
            Brush.linearGradient(
                colors = if (isLight) listOf(Color(0xFFF5F8FF), Color(0xFFDCE6F4), Color(0xFFEDE5F7))
                else listOf(Color(0xFF14233E), Color(0xFF080D19), Color(0xFF211431))
            )
        )
    ) {
        backgroundBitmap?.let { bitmap ->
            Image(
                bitmap = bitmap,
                contentDescription = "Custom launcher background",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            (if (isLight) Color.White else Color(0xFF070B16)).copy(alpha = if (backgroundBitmap == null) 0.06f else 0.38f),
                            (if (isLight) Color.White else Color(0xFF070B16)).copy(alpha = if (backgroundBitmap == null) 0.02f else 0.48f),
                            (if (isLight) Color.White else Color(0xFF070B16)).copy(alpha = if (backgroundBitmap == null) 0.10f else 0.42f)
                        )
                    )
                )
        )
        Box(
            Modifier
                .size(360.dp)
                .align(Alignment.TopEnd)
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.40f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
        Box(
            Modifier
                .size(300.dp)
                .align(Alignment.BottomStart)
                .background(
                    Brush.radialGradient(
                        colors = listOf(Color(0xFF6D49B5).copy(alpha = 0.28f), Color.Transparent)
                    ),
                    CircleShape
                )
        )
    }
}

private fun loadWallpaperBitmap(context: Context, uri: Uri): ImageBitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, bounds)
    } ?: return null

    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    var sampleSize = 1
    while (bounds.outWidth / sampleSize > 2048 || bounds.outHeight / sampleSize > 3072) {
        sampleSize *= 2
    }

    val options = BitmapFactory.Options().apply {
        inSampleSize = sampleSize
        inPreferredConfig = Bitmap.Config.ARGB_8888
    }
    val bitmap = resolver.openInputStream(uri)?.use { stream ->
        BitmapFactory.decodeStream(stream, null, options)
    } ?: return null

    return bitmap.asImageBitmap()
}

@Composable
private fun TopBar(accent: Color) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 24.dp, bottom = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(accent.copy(alpha = 0.95f), accent.copy(alpha = 0.30f))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.Dashboard, contentDescription = null, tint = Color(0xFF101828))
        }
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text("A BETTER", fontSize = 10.sp, letterSpacing = 2.sp, color = LocalGlassPalette.current.label)
            Text("Minecraft Launcher", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Surface(
            shape = CircleShape,
            color = LocalGlassPalette.current.edge.copy(alpha = if (LocalGlassPalette.current.isLight) 0.34f else 0.08f),
            border = BorderStroke(1.dp, LocalGlassPalette.current.edge.copy(alpha = if (LocalGlassPalette.current.isLight) 0.72f else 0.13f))
        ) {
            Text("PREVIEW", modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp), fontSize = 9.sp, letterSpacing = 1.sp, color = accent)
        }
    }
}

@Composable
private fun HomePage(
    widgets: List<LauncherWidget>,
    accent: Color,
    glassStrength: Float,
    latestRelease: String?,
    catalogStatus: String,
    onCustomize: () -> Unit,
    onOpenJava: () -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        Text("YOUR GAME SPACE", color = LocalGlassPalette.current.label, fontSize = 10.sp, letterSpacing = 2.sp)
        Text("Welcome back", fontSize = 29.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
        Text("Your Minecraft hub, arranged your way.", color = LocalGlassPalette.current.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp, bottom = 18.dp))
        GlassPanel(accent, glassStrength, Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("JAVA EDITION", color = accent, fontSize = 10.sp, letterSpacing = 2.sp)
                    Text(
                        latestRelease?.let { "Latest release $it" } ?: "Java version catalog",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(top = 5.dp)
                    )
                    Text(catalogStatus, color = LocalGlassPalette.current.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    Button(
                        onClick = onOpenJava,
                        modifier = Modifier.padding(top = 14.dp)
                    ) {
                        Icon(Icons.Filled.Devices, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Browse Java versions")
                    }
                }
                Icon(Icons.Filled.Dashboard, contentDescription = null, tint = accent.copy(alpha = 0.8f), modifier = Modifier.size(54.dp))
            }
        }
        Row(
            Modifier.fillMaxWidth().padding(top = 17.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Your widgets", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onCustomize, border = BorderStroke(1.dp, accent.copy(alpha = 0.5f))) {
                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text("Personalize")
            }
        }
        if (widgets.isEmpty()) {
            GlassPanel(accent, glassStrength, Modifier.fillMaxWidth()) {
                Text("Your dashboard is empty. Add widgets to make it yours.", color = LocalGlassPalette.current.muted)
            }
        } else {
            // Wide widgets occupy a complete row. Compact widgets are paired
            // only with another compact widget, preventing accidental layout
            // overflow when users change sizes in Widget Studio.
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                var index = 0
                while (index < widgets.size) {
                    val current = widgets[index]
                    if (current.wide) {
                        DashboardWidget(current, accent, glassStrength, latestRelease, catalogStatus)
                        index += 1
                    } else {
                        val next = widgets.getOrNull(index + 1)?.takeUnless { it.wide }
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(Modifier.weight(1f)) {
                                DashboardWidget(current, accent, glassStrength, latestRelease, catalogStatus)
                            }
                            if (next != null) {
                                Box(Modifier.weight(1f)) {
                                    DashboardWidget(next, accent, glassStrength, latestRelease, catalogStatus)
                                }
                            } else {
                                Spacer(Modifier.weight(1f))
                            }
                        }
                        index += if (next == null) 1 else 2
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

private fun readSystemMemoryMiB(context: Context): Pair<Int, Int> {
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        ?: return 0 to 0
    val info = ActivityManager.MemoryInfo()
    manager.getMemoryInfo(info)
    val available = (info.availMem / (1024L * 1024L)).toInt()
    val total = (info.totalMem / (1024L * 1024L)).toInt()
    return available to total
}

@Composable
private fun DashboardWidget(
    widget: LauncherWidget,
    accent: Color,
    glassStrength: Float,
    latestRelease: String?,
    catalogStatus: String
) {
    val context = LocalContext.current
    var memoryStats by remember(context, widget.id) {
        mutableStateOf(readSystemMemoryMiB(context))
    }
    LaunchedEffect(widget.id) {
        while (true) {
            delay(2_500)
            memoryStats = readSystemMemoryMiB(context)
        }
    }
    val (availableMiB, totalMiB) = memoryStats

    GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().height(if (widget.wide) 122.dp else 142.dp)) {
        Text(widget.kind.title.uppercase(), fontSize = 10.sp, letterSpacing = 1.4.sp, color = accent)
        Spacer(Modifier.height(10.dp))
        when (widget.kind) {
            WidgetKind.GAME_STATUS -> {
                Text(latestRelease?.let { "Java $it" } ?: "Java Edition", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                Text(catalogStatus, fontSize = 10.sp, color = LocalGlassPalette.current.muted)
            }
            WidgetKind.PERFORMANCE -> {
                Text("$availableMiB MiB available", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("of $totalMiB MiB system memory", fontSize = 10.sp, color = LocalGlassPalette.current.muted)
            }
            WidgetKind.DOWNLOADS -> {
                Text("No downloads", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("Your queue is clear", fontSize = 10.sp, color = LocalGlassPalette.current.muted)
            }
            WidgetKind.ACCOUNT -> {
                Text("Not signed in", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("Microsoft sign-in planned", fontSize = 10.sp, color = LocalGlassPalette.current.muted)
            }
            WidgetKind.SERVER_LIST -> {
                Text("No favourites yet", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("Add servers in a future update", fontSize = 10.sp, color = LocalGlassPalette.current.muted)
            }
            WidgetKind.NEWS -> {
                Text("Coming soon", fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                Text("Launcher announcements", fontSize = 10.sp, color = LocalGlassPalette.current.muted)
            }
            WidgetKind.CUSTOM_NOTE -> {
                Text(
                    widget.customTitle?.takeIf { it.isNotBlank() } ?: "Your note",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    widget.customBody?.takeIf { it.isNotBlank() } ?: "Edit this widget in Widget Studio.",
                    fontSize = 10.sp,
                    color = LocalGlassPalette.current.muted,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun EditionPage(
    title: String,
    subtitle: String,
    accent: Color,
    glassStrength: Float,
    isBedrock: Boolean
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bedrockIntent = remember(context, isBedrock) {
        if (isBedrock) context.packageManager.getLaunchIntentForPackage("com.mojang.minecraftpe") else null
    }
    var profiles by remember { mutableStateOf(ProfileRepository.list(context)) }
    var selectedProfile by remember { mutableStateOf(ProfileRepository.selected(context)) }
    var newProfileName by rememberSaveable { mutableStateOf("") }
    var profileMessage by remember { mutableStateOf<String?>(null) }
    var microsoftClientId by rememberSaveable {
        mutableStateOf(context.getSharedPreferences("launcher_auth_config", Context.MODE_PRIVATE).getString("microsoft_client_id", "") ?: "")
    }
    var microsoftAccount by remember { mutableStateOf(MicrosoftAccountRepository.savedAccount(context)) }
    var deviceCode by remember { mutableStateOf<MicrosoftDeviceCode?>(null) }
    var authBusy by remember { mutableStateOf(false) }
    var authMessage by remember { mutableStateOf<String?>(null) }

    var manifestLoading by remember(isBedrock) { mutableStateOf(!isBedrock) }
    var latestRelease by remember(isBedrock) { mutableStateOf<String?>(null) }
    var latestSnapshot by remember(isBedrock) { mutableStateOf<String?>(null) }
    var versionCount by remember(isBedrock) { mutableIntStateOf(0) }
    var versions by remember(isBedrock) { mutableStateOf(emptyList<MojangVersionEntry>()) }
    var manifestError by remember(isBedrock) { mutableStateOf<String?>(null) }
    var downloadingVersion by remember(isBedrock) { mutableStateOf<String?>(null) }
    var downloadedMessage by remember(isBedrock) { mutableStateOf<String?>(null) }
    var downloadedVersionIds by remember(isBedrock) {
        mutableStateOf(
            MojangVersionRepository.listDownloadedMetadata(context)
                .map { it.nameWithoutExtension }
                .toSet()
        )
    }

    suspend fun refreshCatalog() {
        manifestLoading = true
        manifestError = null
        val result = withContext(Dispatchers.IO) {
            runCatching { MojangVersionRepository.fetchLatest() }
        }
        result.onSuccess { summary ->
            latestRelease = summary.latestRelease
            latestSnapshot = summary.latestSnapshot
            versionCount = summary.versionCount
            versions = summary.versions
        }.onFailure { error ->
            manifestError = error.message ?: "Could not load Mojang version data"
        }
        manifestLoading = false
    }

    LaunchedEffect(isBedrock) {
        if (!isBedrock) refreshCatalog()
    }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text(
            if (isBedrock) "OFFICIAL APP INTEGRATION" else "OFFICIAL VERSION DATA",
            color = accent,
            fontSize = 10.sp,
            letterSpacing = 2.sp
        )
        Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
        Text(subtitle, color = LocalGlassPalette.current.muted, fontSize = 13.sp, modifier = Modifier.padding(top = 5.dp, bottom = 18.dp))

        if (isBedrock) {
            GlassPanel(accent, glassStrength, Modifier.fillMaxWidth()) {
                Text("BEDROCK INSTALLATION", color = accent, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Text(
                    if (bedrockIntent != null) "Official app detected" else "Bedrock not detected",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    if (bedrockIntent != null) {
                        "Your installed Minecraft Bedrock app was found. The launcher can open your own official installation."
                    } else {
                        "Install Minecraft from the official store on this device. This launcher does not bundle or redistribute the game."
                    },
                    color = LocalGlassPalette.current.muted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 7.dp)
                )
                Button(
                    onClick = {
                        bedrockIntent?.let { context.startActivity(it) }
                    },
                    enabled = bedrockIntent != null,
                    modifier = Modifier.padding(top = 15.dp)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Open Minecraft Bedrock")
                }
            }
        } else {
            GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(bottom = 12.dp)) {
                Text("MICROSOFT ACCOUNT", color = accent, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Text(
                    microsoftAccount?.username ?: "Not signed in",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    if (microsoftAccount != null) "Minecraft Java entitlement verified · account tokens protected with Android Keystore"
                    else "Sign in with Microsoft device code. Your password is entered only on Microsoft's official page.",
                    color = LocalGlassPalette.current.muted,
                    fontSize = 12.sp,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 6.dp, bottom = 10.dp)
                )
                OutlinedTextField(
                    value = microsoftClientId,
                    onValueChange = { microsoftClientId = it.trim().take(64) },
                    label = { Text("Microsoft app client ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !authBusy
                )
                Text(
                    "Requires your own Microsoft Entra app registration configured as a public client with device-code flow enabled.",
                    color = LocalGlassPalette.current.muted,
                    fontSize = 10.sp,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(top = 5.dp)
                )
                Button(
                    onClick = {
                        context.getSharedPreferences("launcher_auth_config", Context.MODE_PRIVATE)
                            .edit().putString("microsoft_client_id", microsoftClientId).apply()
                        scope.launch {
                            authBusy = true
                            authMessage = "Contacting Microsoft…"
                            runCatching {
                                val code = withContext(Dispatchers.IO) {
                                    MicrosoftAccountRepository.beginDeviceLogin(microsoftClientId)
                                }
                                deviceCode = code
                                authMessage = code.message
                                withContext(Dispatchers.IO) {
                                    MicrosoftAccountRepository.completeDeviceLogin(
                                        context,
                                        microsoftClientId,
                                        code.deviceCode,
                                        code.expiresInSeconds,
                                        onWaiting = { authMessage = "Waiting for Microsoft approval…" }
                                    )
                                }
                            }.onSuccess { account ->
                                microsoftAccount = account
                                deviceCode = null
                                authMessage = "Signed in as ${account.username}. Minecraft Java ownership verified."
                            }.onFailure { error ->
                                authMessage = error.message ?: "Microsoft sign-in failed"
                                deviceCode = null
                            }
                            authBusy = false
                        }
                    },
                    enabled = !authBusy && microsoftClientId.isNotBlank(),
                    modifier = Modifier.padding(top = 10.dp)
                ) {
                    Text(if (authBusy) "Waiting for sign-in…" else if (microsoftAccount == null) "Sign in with Microsoft" else "Sign in with another account")
                }
                if (microsoftAccount != null) {
                    TextButton(onClick = {
                        MicrosoftAccountRepository.signOut(context)
                        microsoftAccount = null
                        authMessage = "Signed out"
                    }) { Text("Sign out") }
                }
                authMessage?.let {
                    Text(it, color = LocalGlassPalette.current.muted, fontSize = 11.sp,
                        lineHeight = 16.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }

            deviceCode?.let { code ->
                AlertDialog(
                    onDismissRequest = { },
                    title = { Text("Approve Microsoft sign-in") },
                    text = {
                        Column {
                            Text("Open the official Microsoft device login page and enter this code:")
                            Text(code.userCode, fontSize = 25.sp, fontWeight = FontWeight.Bold,
                                color = accent, modifier = Modifier.padding(vertical = 12.dp))
                            Text(code.verificationUri, color = LocalGlassPalette.current.muted)
                            Text("Keep this window open while you approve the sign-in.",
                                color = LocalGlassPalette.current.muted, fontSize = 12.sp)
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(code.verificationUri)))
                            }
                        }) { Text("Open Microsoft") }
                    },
                    dismissButton = {
                        TextButton(onClick = {
                            deviceCode = null
                            authBusy = false
                            authMessage = "Sign-in cancelled. Start again when ready."
                        }) { Text("Close") }
                    }
                )
            }

            GlassPanel(accent, glassStrength, Modifier.fillMaxWidth()) {
                Text("MOJANG VERSION MANIFEST", color = accent, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Text(
                    when {
                        manifestLoading -> "Checking official version data…"
                        manifestError != null -> "Version data unavailable"
                        latestRelease != null -> "Latest release $latestRelease"
                        else -> "Version data not loaded"
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 8.dp)
                )
                when {
                    manifestError != null -> Text(
                        manifestError.orEmpty(),
                        color = Color(0xFFFFB0B0),
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 7.dp)
                    )
                    latestRelease != null -> Text(
                        "Snapshot: ${latestSnapshot ?: "Unknown"} · ${versionCount} versions indexed and validated by Rust",
                        color = LocalGlassPalette.current.muted,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(top = 7.dp)
                    )
                    else -> Text(
                        "The launcher fetches the public Mojang manifest and validates its version IDs, URLs and checksums through the Rust core.",
                        color = LocalGlassPalette.current.muted,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                        modifier = Modifier.padding(top = 7.dp)
                    )
                }
                OutlinedButton(
                    onClick = { scope.launch { refreshCatalog() } },
                    enabled = !manifestLoading,
                    modifier = Modifier.padding(top = 12.dp),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                ) {
                    Text(if (manifestLoading) "Refreshing…" else "Refresh version list")
                }
            }

            downloadedMessage?.let { message ->
                GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    Text(message, color = accent, fontSize = 12.sp, lineHeight = 17.sp)
                }
            }

            if (versions.isNotEmpty()) {
                Text(
                    "AVAILABLE VERSIONS",
                    color = LocalGlassPalette.current.label,
                    fontSize = 10.sp,
                    letterSpacing = 1.5.sp,
                    modifier = Modifier.padding(top = 17.dp, bottom = 9.dp)
                )
                versions.take(12).forEach { version ->
                    GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(bottom = 9.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(version.id, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                                Text(
                                    when {
                                        version.id == latestRelease -> "LATEST RELEASE"
                                        version.id == latestSnapshot -> "LATEST SNAPSHOT"
                                        else -> version.type.uppercase()
                                    },
                                    color = accent,
                                    fontSize = 9.sp,
                                    letterSpacing = 1.2.sp,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            Button(
                                onClick = {
                                    scope.launch {
                                        downloadingVersion = version.id
                                        downloadedMessage = null
                                        val result = withContext(Dispatchers.IO) {
                                            runCatching {
                                                MojangVersionRepository.downloadVersionMetadata(context, version)
                                            }
                                        }
                                        result.onSuccess { file ->
                                            downloadedVersionIds = downloadedVersionIds + version.id
                                            downloadedMessage = "Verified and saved ${file.name} to the launcher's private metadata storage."
                                        }.onFailure { error ->
                                            downloadedMessage = "Could not download ${version.id}: ${error.message ?: "unknown error"}"
                                        }
                                        downloadingVersion = null
                                    }
                                },
                                enabled = downloadingVersion == null
                            ) {
                                Text(
                                    when {
                                        downloadingVersion == version.id -> "Saving…"
                                        version.id in downloadedVersionIds -> "Saved"
                                        else -> "Get metadata"
                                    }
                                )
                            }
                        }
                    }
                }
            }

            GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text("JAVA PROFILES", color = accent, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Text(selectedProfile.name, fontSize = 19.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(top = 6.dp))
                Text("Each profile has its own mods folder and settings.", color = LocalGlassPalette.current.muted,
                    fontSize = 11.sp, modifier = Modifier.padding(top = 3.dp, bottom = 8.dp))
                profiles.forEach { profile ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(profile.name, fontSize = 13.sp)
                            Text("${profile.gameVersion} · ${profile.loader}", color = LocalGlassPalette.current.muted, fontSize = 10.sp)
                        }
                        TextButton(onClick = {
                            ProfileRepository.select(context, profile.id)
                            selectedProfile = profile
                        }) { Text(if (selectedProfile.id == profile.id) "Active" else "Select") }
                        if (profile.id != "default") {
                            TextButton(onClick = {
                                runCatching { ProfileRepository.delete(context, profile.id) }
                                    .onSuccess {
                                        profiles = ProfileRepository.list(context)
                                        selectedProfile = ProfileRepository.selected(context)
                                        profileMessage = "Profile deleted"
                                    }.onFailure { profileMessage = it.message }
                            }) { Text("Delete") }
                        }
                    }
                }
                OutlinedTextField(
                    value = newProfileName,
                    onValueChange = { newProfileName = it.take(48) },
                    label = { Text("New profile name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(onClick = {
                    runCatching {
                        ProfileRepository.create(context, newProfileName, latestRelease ?: "1.21.11", "fabric")
                    }.onSuccess {
                        profiles = ProfileRepository.list(context)
                        selectedProfile = it
                        newProfileName = ""
                        profileMessage = "Created and selected ${it.name}"
                    }.onFailure { profileMessage = it.message }
                }, enabled = newProfileName.isNotBlank() && profiles.size < 20,
                    modifier = Modifier.padding(top = 8.dp)) { Text("Create profile") }
                profileMessage?.let { Text(it, color = LocalGlassPalette.current.muted, fontSize = 11.sp) }
            }

            ModrinthModsSection(
                accent = accent,
                glassStrength = glassStrength,
                gameVersion = selectedProfile.gameVersion,
                profileId = selectedProfile.id,
                onProfileUpdated = {
                    profiles = ProfileRepository.list(context)
                    selectedProfile = ProfileRepository.selected(context)
                }
            )

            GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(bottom = 16.dp)) {
                Text("JAVA ENGINE STATUS", color = accent, fontSize = 10.sp, letterSpacing = 1.5.sp)
                Text(
                    "Version catalog and metadata verification are available. Game installation, Microsoft entitlement and a tested Android Java runtime are still required before launching Java Edition.",
                    fontSize = 12.sp,
                    color = LocalGlassPalette.current.muted,
                    lineHeight = 18.sp,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Button(onClick = {}, enabled = false, modifier = Modifier.padding(top = 12.dp)) {
                    Text("Java runtime not installed")
                }
            }
        }
    }
}


@Composable
private fun ModrinthModsSection(
    accent: Color,
    glassStrength: Float,
    gameVersion: String,
    profileId: String,
    onProfileUpdated: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by rememberSaveable { mutableStateOf("") }
    var loader by rememberSaveable { mutableStateOf("fabric") }
    var results by remember { mutableStateOf(emptyList<ModrinthProject>()) }
    var loading by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    var installed by remember { mutableStateOf(ModrinthRepository.installedMods(context, profileId)) }
    var searching by remember { mutableStateOf(false) }
    var importingPack by remember { mutableStateOf(false) }
    var packQuery by rememberSaveable { mutableStateOf("") }
    var packs by remember { mutableStateOf(emptyList<ModrinthPackProject>()) }
    var searchingPacks by remember { mutableStateOf(false) }
    val packPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                importingPack = true
                message = "Importing Modrinth modpack…"
                runCatching { ModrinthPackRepository.install(context, uri, profileId) }
                    .onSuccess { result ->
                        ProfileRepository.updateGameTarget(context, profileId, result.minecraftVersion, result.loader)
                        onProfileUpdated()
                        message = "Imported ${result.name} · Minecraft ${result.minecraftVersion} · ${result.loader} · ${result.downloadedFiles} files"
                        installed = ModrinthRepository.installedMods(context, profileId)
                    }
                    .onFailure { message = "Modpack import failed: ${it.message}" }
                importingPack = false
            }
        }
    }

    Column(Modifier.fillMaxWidth().padding(bottom = 18.dp)) {
        Text("MOD DISCOVERY", color = accent, fontSize = 10.sp, letterSpacing = 1.5.sp)
        Text("Find mods on Modrinth", fontSize = 21.sp, fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 5.dp))
        Text("Search and install compatible Java mods directly into this launcher's default profile.",
            color = LocalGlassPalette.current.muted, fontSize = 12.sp,
            modifier = Modifier.padding(top = 4.dp, bottom = 10.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Search mods") },
            placeholder = { Text("e.g. Sodium, JEI, Lithium") }
        )
        Text("Minecraft $gameVersion", color = LocalGlassPalette.current.muted,
            fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp, bottom = 6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("fabric", "forge", "neoforge", "quilt").forEach { option ->
                if (loader == option) {
                    Button(onClick = { loader = option }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp)) {
                        Text(option.replaceFirstChar { it.uppercase() }, fontSize = 10.sp)
                    }
                } else {
                    OutlinedButton(onClick = { loader = option }, contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 10.dp, vertical = 5.dp)) {
                        Text(option.replaceFirstChar { it.uppercase() }, fontSize = 10.sp)
                    }
                }
            }
        }
        Text("MODPACKS", color = accent, fontSize = 10.sp, letterSpacing = 1.4.sp,
            modifier = Modifier.padding(top = 18.dp, bottom = 6.dp))
        OutlinedTextField(
            value = packQuery,
            onValueChange = { packQuery = it },
            label = { Text("Search Modrinth modpacks") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedButton(
            onClick = {
                scope.launch {
                    searchingPacks = true
                    runCatching { ModrinthPackRepository.search(packQuery.trim(), gameVersion) }
                        .onSuccess { packs = it }
                        .onFailure { message = "Modpack search failed: ${it.message}" }
                    searchingPacks = false
                }
            },
            enabled = !searchingPacks,
            modifier = Modifier.padding(top = 6.dp)
        ) { Text(if (searchingPacks) "Searching packs…" else "Search modpacks") }
        packs.forEach { pack ->
            GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 7.dp)) {
                Text(pack.title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text("by ${pack.author} · ${pack.downloads} downloads", color = LocalGlassPalette.current.muted, fontSize = 10.sp)
                TextButton(onClick = {
                    scope.launch {
                        importingPack = true
                        message = "Downloading ${pack.title}…"
                        runCatching {
                            val uri = ModrinthPackRepository.downloadLatest(context, pack.id)
                            ModrinthPackRepository.install(context, uri, profileId)
                        }.onSuccess { result ->
                            ProfileRepository.updateGameTarget(context, profileId, result.minecraftVersion, result.loader)
                            onProfileUpdated()
                            message = "Imported ${result.name} · MC ${result.minecraftVersion} · ${result.loader} · ${result.downloadedFiles} files"
                            installed = ModrinthRepository.installedMods(context, profileId)
                        }.onFailure { message = "Modpack install failed: ${it.message}" }
                        importingPack = false
                    }
                }, enabled = !importingPack) { Text(if (importingPack) "Installing…" else "Install modpack") }
            }
        }
        OutlinedButton(
            onClick = { packPicker.launch(arrayOf("application/x-modrinth-modpack", "application/zip", "*/*")) },
            enabled = !importingPack && !loading,
            modifier = Modifier.padding(top = 8.dp),
            border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
        ) { Text(if (importingPack) "Importing modpack…" else "Import .mrpack file") }
        Button(
            onClick = {
                scope.launch {
                    searching = true
                    message = null
                    runCatching {
                        ModrinthRepository.searchMods(query.trim(), gameVersion, loader)
                    }.onSuccess {
                        results = it
                        if (it.isEmpty()) message = "No compatible mods found. Try another search or loader."
                    }.onFailure {
                        message = it.message ?: "Could not search Modrinth"
                    }
                    searching = false
                }
            },
            enabled = !searching,
            modifier = Modifier.padding(top = 10.dp)
        ) { Text(if (searching) "Searching…" else "Search Modrinth") }

        message?.let {
            Text(it, color = LocalGlassPalette.current.muted, fontSize = 12.sp,
                modifier = Modifier.padding(top = 8.dp))
        }
        results.forEach { project ->
            GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 9.dp)) {
                Text(project.title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("by ${project.author} · ${project.downloads} downloads",
                    color = accent, fontSize = 10.sp, modifier = Modifier.padding(top = 3.dp))
                Text(project.description, color = LocalGlassPalette.current.muted,
                    fontSize = 11.sp, lineHeight = 16.sp, modifier = Modifier.padding(top = 5.dp))
                TextButton(
                    onClick = {
                        scope.launch {
                            loading = true
                            message = "Finding a compatible version of ${project.title}…"
                            runCatching {
                                val savedFiles = ModrinthRepository.installProject(
                                    context = context,
                                    projectId = project.id,
                                    gameVersion = gameVersion,
                                    loader = loader,
                                    profileId = profileId
                                )
                                installed = ModrinthRepository.installedMods(context, profileId)
                                "Installed ${project.title} and ${(savedFiles.size - 1).coerceAtLeast(0)} required dependencies."
                            }.onSuccess { message = it }.onFailure {
                                message = "Install failed: ${it.message ?: "unknown error"}"
                            }
                            loading = false
                        }
                    },
                    enabled = !loading
                ) { Text(if (loading) "Working…" else "Install mod") }
            }
        }

        Text("INSTALLED MOD FILES · ${installed.size}", color = LocalGlassPalette.current.label,
            fontSize = 10.sp, letterSpacing = 1.3.sp,
            modifier = Modifier.padding(top = 16.dp, bottom = 7.dp))
        if (installed.isEmpty()) {
            Text("No mods installed in the default profile yet.",
                color = LocalGlassPalette.current.muted, fontSize = 12.sp)
        } else {
            installed.forEach { file ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(file.name, fontSize = 12.sp)
                        Text("${(file.length() / 1024).coerceAtLeast(1)} KB",
                            color = LocalGlassPalette.current.muted, fontSize = 10.sp)
                    }
                    TextButton(onClick = {
                        if (ModrinthRepository.removeMod(context, file.name, profileId)) {
                            installed = ModrinthRepository.installedMods(context)
                            message = "Removed ${file.name}"
                        }
                    }) { Text("Remove") }
                }
            }
        }
        Text("Files are stored in the app's private default profile. Actual game loading is not enabled until the Java runtime and game installation pipeline are complete.",
            color = LocalGlassPalette.current.muted, fontSize = 10.sp, lineHeight = 15.sp,
            modifier = Modifier.padding(top = 8.dp))
    }
}



@Composable
private fun DownloadsPage(accent: Color, glassStrength: Float) {
    val context = LocalContext.current
    var metadataFiles by remember {
        mutableStateOf(MojangVersionRepository.listDownloadedMetadata(context))
    }

    Column(Modifier.fillMaxSize()) {
        Text("TRANSFER CENTER", color = accent, fontSize = 10.sp, letterSpacing = 2.sp)
        Row(
            Modifier.fillMaxWidth().padding(top = 5.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Downloads", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
            OutlinedButton(
                onClick = { metadataFiles = MojangVersionRepository.listDownloadedMetadata(context) },
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
            ) {
                Text("Refresh")
            }
        }

        GlassPanel(accent, glassStrength, Modifier.fillMaxWidth()) {
            Icon(Icons.Filled.CloudDownload, contentDescription = null, tint = accent, modifier = Modifier.size(34.dp))
            Text(
                "${metadataFiles.size} verified metadata files",
                fontSize = 19.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 12.dp)
            )
            Text(
                "These are official version JSON files saved after SHA-1 verification. Client JARs, libraries and game assets are not downloaded until the account and game-installation pipeline is implemented.",
                fontSize = 12.sp,
                color = LocalGlassPalette.current.muted,
                lineHeight = 18.sp,
                modifier = Modifier.padding(top = 5.dp)
            )
        }

        if (metadataFiles.isEmpty()) {
            GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 12.dp)) {
                Text("No metadata downloaded yet", fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "Open Java Edition and select Get metadata next to a version.",
                    fontSize = 12.sp,
                    color = LocalGlassPalette.current.muted,
                    modifier = Modifier.padding(top = 5.dp)
                )
            }
        } else {
            Column(
                Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                metadataFiles.forEach { file ->
                    GlassPanel(accent, glassStrength, Modifier.fillMaxWidth()) {
                        Text(file.nameWithoutExtension, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "${(file.length() / 1024f).toInt()} KB · verified metadata",
                            fontSize = 11.sp,
                            color = LocalGlassPalette.current.muted,
                            modifier = Modifier.padding(top = 5.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetsPage(
    widgets: List<LauncherWidget>,
    onWidgetsChanged: (List<LauncherWidget>) -> Unit,
    accent: Color,
    glassStrength: Float
) {
    val density = LocalDensity.current
    val reorderDistance = with(density) { 118.dp.toPx() }
    var editingWidgetId by rememberSaveable { mutableStateOf<String?>(null) }
    var editTitle by rememberSaveable { mutableStateOf("") }
    var editBody by rememberSaveable { mutableStateOf("") }

    if (editingWidgetId != null) {
        AlertDialog(
            onDismissRequest = { editingWidgetId = null },
            title = { Text("Edit custom note") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editTitle,
                        onValueChange = { editTitle = it.take(50) },
                        label = { Text("Widget title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = editBody,
                        onValueChange = { editBody = it.take(500) },
                        label = { Text("Your text") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val id = editingWidgetId
                        if (id != null) {
                            onWidgetsChanged(
                                widgets.map { widget ->
                                    if (widget.id == id) {
                                        widget.copy(
                                            customTitle = editTitle.trim().ifBlank { "Your note" },
                                            customBody = editBody.trim()
                                        )
                                    } else {
                                        widget
                                    }
                                }
                            )
                        }
                        editingWidgetId = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingWidgetId = null }) { Text("Cancel") }
            },
            containerColor = Color(0xFF151D2D),
            titleContentColor = Color.White,
            textContentColor = Color(0xFFD8E1F2)
        )
    
        }

    Column(Modifier.fillMaxSize()) {
        Text("MAKE IT YOURS", color = accent, fontSize = 10.sp, letterSpacing = 2.sp)
        Text("Widget studio", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp))
        Text("Hold and drag a widget to reorder it. Resize or remove it below.", color = LocalGlassPalette.current.muted, fontSize = 12.sp, modifier = Modifier.padding(top = 5.dp, bottom = 14.dp))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("YOUR DASHBOARD", color = LocalGlassPalette.current.label, fontSize = 10.sp, letterSpacing = 1.5.sp)
            widgets.forEachIndexed { index, widget ->
                var dragOffset by remember(widget.id) { mutableFloatStateOf(0f) }
                GlassPanel(
                    accent,
                    glassStrength,
                    Modifier
                        .fillMaxWidth()
                        .graphicsLayer { translationY = dragOffset }
                        .pointerInput(widget.id, index, widgets) {
                            detectDragGesturesAfterLongPress(
                                onDragStart = { dragOffset = 0f },
                                onDragEnd = { dragOffset = 0f },
                                onDragCancel = { dragOffset = 0f },
                                onDrag = { change, amount ->
                                    change.consume()
                                    dragOffset += amount.y
                                    val shift = when {
                                        dragOffset >= reorderDistance -> 1
                                        dragOffset <= -reorderDistance -> -1
                                        else -> 0
                                    }
                                    if (shift != 0) {
                                        val target = (index + shift).coerceIn(0, widgets.lastIndex)
                                        if (target != index) {
                                            onWidgetsChanged(widgets.toMutableList().apply {
                                                add(target, removeAt(index))
                                            })
                                            dragOffset -= shift * reorderDistance
                                        }
                                    }
                                }
                            )
                        }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.DragHandle, contentDescription = "Hold to drag", tint = accent)
                        Column(Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(widget.kind.title, fontWeight = FontWeight.SemiBold)
                            Text(if (widget.wide) "Wide layout" else "Compact layout", color = LocalGlassPalette.current.muted, fontSize = 11.sp)
                        }
                        IconButton(
                            onClick = {
                                if (index > 0) {
                                    onWidgetsChanged(widgets.toMutableList().apply {
                                        add(index - 1, removeAt(index))
                                    })
                                }
                            },
                            enabled = index > 0
                        ) { Icon(Icons.Filled.ArrowUpward, contentDescription = "Move up", tint = accent) }
                        IconButton(
                            onClick = {
                                if (index < widgets.lastIndex) {
                                    onWidgetsChanged(widgets.toMutableList().apply {
                                        add(index + 1, removeAt(index))
                                    })
                                }
                            },
                            enabled = index < widgets.lastIndex
                        ) { Icon(Icons.Filled.ArrowDownward, contentDescription = "Move down", tint = accent) }
                        IconButton(
                            onClick = {
                                if (editingWidgetId == widget.id) editingWidgetId = null
                                onWidgetsChanged(widgets.filterNot { it.id == widget.id })
                            }
                        ) { Icon(Icons.Filled.Delete, contentDescription = "Remove widget", tint = Color(0xFFFF9AAA)) }
                    }
                    Row(
                        Modifier.fillMaxWidth().padding(top = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onWidgetsChanged(widgets.map {
                                    if (it.id == widget.id) it.copy(wide = !it.wide) else it
                                })
                            },
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                        ) {
                            Text(if (widget.wide) "Make compact" else "Make wide")
                        }
                        if (widget.kind == WidgetKind.CUSTOM_NOTE) {
                            OutlinedButton(
                                onClick = {
                                    editTitle = widget.customTitle.orEmpty()
                                    editBody = widget.customBody.orEmpty()
                                    editingWidgetId = widget.id
                                },
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                            ) {
                                Text("Edit content")
                            }
                        }
                    }
                    if (widget.kind == WidgetKind.CUSTOM_NOTE) {
                        Text(
                            widget.customBody?.ifBlank { "No text added yet" } ?: "No text added yet",
                            color = LocalGlassPalette.current.muted,
                            fontSize = 11.sp,
                            maxLines = 2,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
            Text("WIDGET GALLERY", color = LocalGlassPalette.current.label, fontSize = 10.sp, letterSpacing = 1.5.sp, modifier = Modifier.padding(top = 8.dp))
            WidgetKind.entries.forEach { kind ->
                GlassPanel(accent, glassStrength, Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(kind.title, fontWeight = FontWeight.SemiBold)
                            Text(kind.description, color = LocalGlassPalette.current.muted, fontSize = 11.sp)
                        }
                        IconButton(onClick = {
                            onWidgetsChanged(widgets + LauncherWidget(UUID.randomUUID().toString(), kind))
                        }) {
                            Icon(Icons.Filled.Add, contentDescription = "Add ${kind.title}", tint = accent)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingsPage(
    accent: Color,
    accentIndex: Int,
    glassStrength: Float,
    glassAppearance: GlassAppearance,
    onGlassAppearanceChanged: (GlassAppearance) -> Unit,
    memoryBudgetMib: Int,
    onMemoryBudgetChanged: (Int) -> Unit,
    onAccentSelected: (Int) -> Unit,
    onGlassChanged: (Float) -> Unit,
    backgroundUri: String?,
    onChooseBackground: () -> Unit,
    onResetBackground: () -> Unit
) {
    val context = LocalContext.current
    val memoryStats = remember(context) { readSystemMemoryMiB(context) }

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Text("APPEARANCE", color = accent, fontSize = 10.sp, letterSpacing = 2.sp)
        Text("Personalization", fontSize = 28.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 5.dp, bottom = 18.dp))
        GlassPanel(accent, glassStrength, Modifier.fillMaxWidth()) {
            Text("ACCENT COLOUR", fontSize = 10.sp, letterSpacing = 1.5.sp, color = accent)
            Row(Modifier.fillMaxWidth().padding(top = 13.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                accentChoices.forEachIndexed { index, colour ->
                    Box(
                        Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(colour)
                            .then(
                                if (accentIndex == index) Modifier.border(3.dp, Color.White, CircleShape)
                                else Modifier.border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape)
                            )
                            .clickable { onAccentSelected(index) }
                    )
                }
            }
        }
        GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text("CUSTOM BACKGROUND", fontSize = 10.sp, letterSpacing = 1.5.sp, color = accent)
            Text(
                if (backgroundUri == null) "Using launcher wallpaper" else "Custom image selected",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Row(
                Modifier.fillMaxWidth().padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = onChooseBackground) {
                    Text("Choose image")
                }
                OutlinedButton(
                    onClick = onResetBackground,
                    enabled = backgroundUri != null,
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
                ) {
                    Text("Reset")
                }
            }
            Text(
                "Your selected image stays on this device. Large images are downsampled for memory use.",
                color = LocalGlassPalette.current.muted,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
        GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text("LIQUID GLASS APPEARANCE", fontSize = 10.sp, letterSpacing = 1.5.sp, color = accent)
            Text("Choose the glass material used throughout the launcher.", color = LocalGlassPalette.current.muted, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp, bottom = 12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (glassAppearance == GlassAppearance.DARK) Button(onClick = { onGlassAppearanceChanged(GlassAppearance.DARK) }, modifier = Modifier.weight(1f)) { Text("Dark glass") }
                else OutlinedButton(onClick = { onGlassAppearanceChanged(GlassAppearance.DARK) }, modifier = Modifier.weight(1f)) { Text("Dark glass") }
                if (glassAppearance == GlassAppearance.LIGHT) Button(onClick = { onGlassAppearanceChanged(GlassAppearance.LIGHT) }, modifier = Modifier.weight(1f)) { Text("Light glass") }
                else OutlinedButton(onClick = { onGlassAppearanceChanged(GlassAppearance.LIGHT) }, modifier = Modifier.weight(1f)) { Text("Light glass") }
            }
        }
        GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text("LIQUID GLASS INTENSITY", fontSize = 10.sp, letterSpacing = 1.5.sp, color = accent)
            Text("${(glassStrength * 100).toInt()}%", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            Slider(
                value = glassStrength,
                onValueChange = onGlassChanged,
                valueRange = 0.15f..1f,
                modifier = Modifier.padding(top = 5.dp)
            )
            Text("Controls the optical response, refraction strength and accent tint of Glass surfaces.", color = LocalGlassPalette.current.muted, fontSize = 11.sp)
        }
        GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text("GLASS RENDERER", color = accent, fontSize = 10.sp, letterSpacing = 1.5.sp)
            Text(
                if (GlassRuntimeSupport.nativeBackdropGlassAvailable()) "Native backdrop Glass eligible"
                else "Live source-backed blur active",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(top = 8.dp)
            )
            Text(
                GlassRuntimeSupport.renderingDescription(),
                color = LocalGlassPalette.current.muted,
                fontSize = 11.sp,
                lineHeight = 17.sp,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
        val memoryValidation = remember(memoryBudgetMib, memoryStats.first) {
            NativeBridge.validateMemory(memoryBudgetMib, memoryStats.first)
        }
        GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text("JAVA MEMORY BUDGET", fontSize = 10.sp, letterSpacing = 1.5.sp, color = accent)
            Text("$memoryBudgetMib MiB", fontSize = 24.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(top = 8.dp))
            Slider(
                value = memoryBudgetMib.toFloat(),
                onValueChange = { onMemoryBudgetChanged(it.toInt().coerceIn(512, 4096)) },
                valueRange = 512f..4096f,
                steps = 27,
                modifier = Modifier.padding(top = 5.dp)
            )
            Text(
                "Available system memory: ${memoryStats.first} MiB",
                color = LocalGlassPalette.current.muted,
                fontSize = 11.sp
            )
            Text(
                if (memoryValidation.startsWith("ok|")) {
                    "Rust check: safe for the current available-memory reading."
                } else {
                    "Rust check: ${memoryValidation.substringAfter('|')}"
                },
                color = if (memoryValidation.startsWith("ok|")) accent else Color(0xFFFFB0B0),
                fontSize = 11.sp,
                lineHeight = 16.sp,
                modifier = Modifier.padding(top = 6.dp)
            )
            Text(
                "Saved for the future Java launch configuration. It does not start or allocate a game runtime yet.",
                color = LocalGlassPalette.current.muted,
                fontSize = 10.sp,
                lineHeight = 15.sp,
                modifier = Modifier.padding(top = 5.dp)
            )
        }
        GlassPanel(accent, glassStrength, Modifier.fillMaxWidth().padding(top = 12.dp)) {
            Text("RUST NATIVE CORE", color = accent, fontSize = 10.sp, letterSpacing = 1.5.sp)
            Text(NativeBridge.statusLine(), modifier = Modifier.padding(top = 8.dp), fontSize = 13.sp)
            Text(NativeBridge.capabilitiesLine(), color = LocalGlassPalette.current.muted, fontSize = 10.sp, modifier = Modifier.padding(top = 4.dp))
        }
        Spacer(Modifier.height(18.dp))
    }
}

@Composable
private fun GlassPanel(
    accent: Color,
    glassStrength: Float,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val hazeState = LocalLauncherHazeState.current
    val palette = LocalGlassPalette.current
    val panelShape = RoundedCornerShape(24.dp)
    val nativeGlass = remember { GlassRuntimeSupport.nativeBackdropGlassAvailable() }

    // On Android 13-17.1 Haze's Glass fallback intentionally simplifies its
    // optics. This independent Haze Blur layer still samples and blurs the
    // actual background pixels, rather than substituting a coloured overlay.
    // Android 17.2+ uses the native backdrop Glass path and does not need this
    // additional blur layer.
    val sourceBlurStyle = remember(accent, glassStrength, palette.isLight) {
        HazeBlurStyle {
            blurRadius((20f + 14f * glassStrength.coerceIn(0.15f, 1f)).dp)
            noiseFactor(if (palette.isLight) 0.025f else 0.055f)
            colorEffects(
                listOf(
                    HazeColorEffect.tint(if (palette.isLight) Color.White.copy(alpha = 0.12f) else accent.copy(alpha = 0.035f * glassStrength))
                )
            )
        }
    }

    val glassStyle = remember(accent, glassStrength, palette.isLight) {
        GlassStyle.clear.then {
            shape(panelShape)
            tint(if (palette.isLight) Color.White.copy(alpha = 0.24f * glassStrength) else Color(0xFF101827).copy(alpha = 0.28f * glassStrength))
            if (!palette.isLight) {
                // Use the documented dark Clear material instead of a light
                // Clear surface tinted black.
                edgeShadow(Color.Black.copy(alpha = 0.25f))
                contrast(0.12f)
                whitePoint(-0.18f)
                chromaMultiplier(1f)
            }
            optics(
                GlassOptics.regular.copy(
                    refractionStrength = glassStrength.coerceIn(0.15f, 1f),
                    refractionHeightFraction = 0.34f
                )
            )
            specularIntensity(if (palette.isLight) 1.0f else 0.42f)
            ambientResponse(if (palette.isLight) 0.95f else 0.22f)
            edgeSoftness(10.dp)
            shape(panelShape)
            chromaticAberrationStrength(if (palette.isLight) 0.22f else 0.16f)
            rimHighlight(if (palette.isLight) 0.48f else 0.38f, 1.8.dp, 0.78f)
            edgeOutline(palette.edge.copy(alpha = if (palette.isLight) 0.72f else 0.30f), 0.85.dp)
            // The Blur layer behind this surface supplies a real source blur
            // on older Android versions; avoid a second opaque fallback scrim.
            fallbackColor(Color.Transparent)
        }
    }

    Box(
        modifier = modifier.clip(panelShape)
    ) {
        if (!nativeGlass) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .hazeBlur(
                        input = HazeInput.Sources(hazeState),
                        style = sourceBlurStyle
                    )
                    .clip(panelShape)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .hazeGlass(
                    input = HazeInput.Backdrop(hazeState),
                    style = glassStyle
                )
                .clip(panelShape)
                .border(1.dp, palette.edge.copy(alpha = if (palette.isLight) 0.58f else 0.13f), panelShape)
                .padding(16.dp),
            content = content
        )
    }
}

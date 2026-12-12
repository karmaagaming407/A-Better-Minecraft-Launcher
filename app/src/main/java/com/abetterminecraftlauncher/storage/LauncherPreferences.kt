package com.abetterminecraftlauncher.storage

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import com.abetterminecraftlauncher.model.LauncherWidget
import com.abetterminecraftlauncher.model.WidgetKind
import com.abetterminecraftlauncher.model.defaultWidgets
import com.abetterminecraftlauncher.model.GlassAppearance

/**
 * Small private preference store for user-owned launcher appearance and layout.
 * The payload is local to this app and contains no account credentials.
 */
object LauncherPreferences {
    private const val FILE_NAME = "abml_launcher_preferences"
    private const val KEY_WIDGETS = "dashboard_widgets"
    private const val KEY_ACCENT = "accent_index"
    private const val KEY_GLASS = "glass_strength"
    private const val KEY_GLASS_APPEARANCE = "glass_appearance"
    private const val KEY_MEMORY_BUDGET = "java_memory_budget_mib"
    private const val KEY_BACKGROUND = "background_image_uri"

    private fun preferences(context: Context) =
        context.getSharedPreferences(FILE_NAME, Context.MODE_PRIVATE)

    fun loadWidgets(context: Context): List<LauncherWidget> {
        val raw = preferences(context).getString(KEY_WIDGETS, null) ?: return defaultWidgets()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val id = item.optString("id").takeIf(String::isNotBlank) ?: continue
                    val kindName = item.optString("kind")
                    val kind = WidgetKind.entries.firstOrNull { it.name == kindName } ?: continue
                    add(
                        LauncherWidget(
                            id = id,
                            kind = kind,
                            wide = item.optBoolean("wide", false),
                            customTitle = item.optString("customTitle").takeUnless { it.isBlank() || it == "null" },
                            customBody = item.optString("customBody").takeUnless { it.isBlank() || it == "null" }
                        )
                    )
                }
            }
        }.getOrElse { defaultWidgets() }
    }

    fun saveWidgets(context: Context, widgets: List<LauncherWidget>) {
        val array = JSONArray()
        widgets.forEach { widget ->
            array.put(
                JSONObject()
                    .put("id", widget.id)
                    .put("kind", widget.kind.name)
                    .put("wide", widget.wide)
                    .put("customTitle", widget.customTitle ?: JSONObject.NULL)
                    .put("customBody", widget.customBody ?: JSONObject.NULL)
            )
        }
        preferences(context).edit().putString(KEY_WIDGETS, array.toString()).apply()
    }

    fun loadAccentIndex(context: Context): Int =
        preferences(context).getInt(KEY_ACCENT, 0).coerceIn(0, 4)

    fun saveAccentIndex(context: Context, index: Int) {
        preferences(context).edit().putInt(KEY_ACCENT, index.coerceIn(0, 4)).apply()
    }

    fun loadGlassStrength(context: Context): Float =
        preferences(context).getFloat(KEY_GLASS, 0.78f).coerceIn(0.15f, 1f)

    fun saveGlassStrength(context: Context, strength: Float) {
        preferences(context).edit().putFloat(KEY_GLASS, strength.coerceIn(0.15f, 1f)).apply()
    }

    fun loadGlassAppearance(context: Context): GlassAppearance =
        runCatching {
            GlassAppearance.valueOf(
                preferences(context).getString(KEY_GLASS_APPEARANCE, GlassAppearance.DARK.name)
                    ?: GlassAppearance.DARK.name
            )
        }.getOrDefault(GlassAppearance.DARK)

    fun saveGlassAppearance(context: Context, appearance: GlassAppearance) {
        preferences(context).edit().putString(KEY_GLASS_APPEARANCE, appearance.name).apply()
    }

    fun loadMemoryBudgetMib(context: Context): Int =
        preferences(context).getInt(KEY_MEMORY_BUDGET, 2048).coerceIn(512, 4096)

    fun saveMemoryBudgetMib(context: Context, value: Int) {
        preferences(context).edit()
            .putInt(KEY_MEMORY_BUDGET, value.coerceIn(512, 4096))
            .apply()
    }

    fun loadBackgroundUri(context: Context): String? =
        preferences(context).getString(KEY_BACKGROUND, null)

    fun saveBackgroundUri(context: Context, uri: String?) {
        val editor = preferences(context).edit()
        if (uri.isNullOrBlank()) {
            editor.remove(KEY_BACKGROUND)
        } else {
            editor.putString(KEY_BACKGROUND, uri)
        }
        editor.apply()
    }
}

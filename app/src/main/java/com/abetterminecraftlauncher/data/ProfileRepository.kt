package com.abetterminecraftlauncher.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class LauncherProfile(
    val id: String,
    val name: String,
    val gameVersion: String,
    val loader: String
)

object ProfileRepository {
    private const val PREFS = "abml_profiles"
    private const val KEY_SELECTED = "selected_profile"
    private const val KEY_LIST = "profile_list"

    private fun root(context: Context) = File(context.filesDir, "minecraft/profiles")
    private fun safeId(value: String) = value.matches(Regex("[a-z0-9][a-z0-9_-]{0,39}"))

    fun list(context: Context): List<LauncherProfile> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LIST, null)
        val parsed = runCatching {
            val array = JSONArray(raw ?: "[]")
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val id = item.optString("id")
                    val name = item.optString("name")
                    if (safeId(id) && name.isNotBlank() && name.length <= 48) {
                        add(LauncherProfile(
                            id,
                            name,
                            item.optString("gameVersion", "1.21.11"),
                            item.optString("loader", "fabric")
                        ))
                    }
                }
            }
        }.getOrDefault(emptyList())
        val profiles = if (parsed.isEmpty()) listOf(LauncherProfile("default", "Default", "1.21.11", "fabric")) else parsed
        val directory = root(context)
        profiles.forEach { File(directory, it.id).mkdirs() }
        if (raw == null || parsed.isEmpty()) save(context, profiles)
        return profiles
    }

    fun selected(context: Context): LauncherProfile {
        val profiles = list(context)
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_SELECTED, "default")
        return profiles.firstOrNull { it.id == id } ?: profiles.first().also { select(context, it.id) }
    }

    fun select(context: Context, id: String) {
        require(list(context).any { it.id == id }) { "Profile does not exist" }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_SELECTED, id).apply()
    }

    fun create(context: Context, name: String, gameVersion: String, loader: String): LauncherProfile {
        val clean = name.trim()
        require(clean.isNotEmpty() && clean.length <= 48) { "Profile name must be 1 to 48 characters" }
        require(gameVersion.matches(Regex("[A-Za-z0-9._+-]{1,48}"))) { "Invalid Minecraft version" }
        require(loader in setOf("vanilla", "fabric", "forge", "neoforge", "quilt")) { "Invalid loader" }
        val profiles = list(context)
        require(profiles.size < 20) { "Maximum of 20 profiles reached" }
        val base = clean.lowercase().replace(Regex("[^a-z0-9_-]+"), "-").trim('-').take(32).ifBlank { "profile" }
        var id = base
        var suffix = 2
        while (profiles.any { it.id == id }) id = "$base-${suffix++}"
        val profile = LauncherProfile(id, clean, gameVersion, loader)
        check(File(root(context), id).mkdirs()) { "Could not create profile directory" }
        save(context, profiles + profile)
        select(context, id)
        return profile
    }

    fun updateGameTarget(context: Context, id: String, gameVersion: String, loader: String) {
        require(gameVersion.matches(Regex("[A-Za-z0-9._+-]{1,48}")))
        require(loader in setOf("vanilla", "fabric", "forge", "neoforge", "quilt"))
        val profiles = list(context)
        require(profiles.any { it.id == id })
        save(context, profiles.map {
            if (it.id == id) it.copy(gameVersion = gameVersion, loader = loader) else it
        })
    }

    fun rename(context: Context, id: String, name: String) {
        val clean = name.trim()
        require(clean.isNotEmpty() && clean.length <= 48)
        val profiles = list(context)
        require(profiles.any { it.id == id })
        save(context, profiles.map { if (it.id == id) it.copy(name = clean) else it })
    }

    fun delete(context: Context, id: String) {
        require(id != "default") { "The default profile cannot be deleted" }
        val profiles = list(context)
        require(profiles.size > 1 && profiles.any { it.id == id }) { "Profile cannot be deleted" }
        val directory = File(root(context), id).canonicalFile
        require(directory.parentFile == root(context).canonicalFile)
        directory.deleteRecursively()
        val remaining = profiles.filterNot { it.id == id }
        save(context, remaining)
        if (selected(context).id == id) select(context, remaining.first().id)
    }

    fun directory(context: Context, id: String): File {
        require(list(context).any { it.id == id })
        val base = root(context).canonicalFile
        val target = File(base, id).canonicalFile
        require(target.parentFile == base)
        return target
    }

    private fun save(context: Context, profiles: List<LauncherProfile>) {
        val array = JSONArray()
        profiles.forEach { profile ->
            array.put(JSONObject()
                .put("id", profile.id)
                .put("name", profile.name)
                .put("gameVersion", profile.gameVersion)
                .put("loader", profile.loader))
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY_LIST, array.toString()).apply()
    }
}

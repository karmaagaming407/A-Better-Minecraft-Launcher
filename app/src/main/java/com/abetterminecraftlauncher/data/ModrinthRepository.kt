package com.abetterminecraftlauncher.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.MessageDigest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ModrinthProject(
    val id: String,
    val slug: String,
    val title: String,
    val description: String,
    val author: String,
    val downloads: Long,
    val iconUrl: String?,
    val categories: List<String>
)

data class ModrinthFile(
    val filename: String,
    val url: String,
    val sha512: String,
    val primary: Boolean
)

data class ModrinthVersion(
    val id: String,
    val name: String,
    val versionNumber: String,
    val gameVersions: List<String>,
    val loaders: List<String>,
    val files: List<ModrinthFile>,
    val requiredProjectIds: List<String>
)

object ModrinthRepository {
    private const val BASE = "https://api.modrinth.com/v2"
    private const val USER_AGENT = "karmaagaming407/A-Better-Minecraft-Launcher/0.3.0"
    private const val MAX_FILE_BYTES = 250L * 1024L * 1024L

    suspend fun searchMods(
        query: String,
        gameVersion: String,
        loader: String,
        limit: Int = 20
    ): List<ModrinthProject> = withContext(Dispatchers.IO) {
        val facets = JSONArray().apply {
            put(JSONArray().put("project_type:mod"))
            if (gameVersion.isNotBlank()) put(JSONArray().put("versions:$gameVersion"))
            if (loader.isNotBlank()) put(JSONArray().put("categories:$loader"))
        }
        val url = "$BASE/search?query=${enc(query)}&facets=${enc(facets.toString())}&limit=${limit.coerceIn(1, 50)}&index=relevance"
        val root = JSONObject(getText(url, 5 * 1024 * 1024))
        val hits = root.optJSONArray("hits") ?: JSONArray()
        buildList {
            for (i in 0 until hits.length()) {
                val item = hits.optJSONObject(i) ?: continue
                add(
                    ModrinthProject(
                        id = item.optString("project_id"),
                        slug = item.optString("slug"),
                        title = item.optString("title"),
                        description = item.optString("description"),
                        author = item.optString("author"),
                        downloads = item.optLong("downloads"),
                        iconUrl = item.optString("icon_url").takeIf { it.startsWith("https://") },
                        categories = item.optJSONArray("display_categories").toStringList()
                    )
                )
            }
        }
    }

    suspend fun versions(projectId: String, gameVersion: String, loader: String): List<ModrinthVersion> =
        withContext(Dispatchers.IO) {
            require(projectId.matches(Regex("[A-Za-z0-9]{4,16}"))) { "Invalid Modrinth project ID" }
            val url = "$BASE/project/$projectId/version?game_versions=${enc(JSONArray().put(gameVersion).toString())}&loaders=${enc(JSONArray().put(loader).toString())}"
            val array = JSONArray(getText(url, 8 * 1024 * 1024))
            buildList {
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val filesArray = item.optJSONArray("files") ?: JSONArray()
                    val files = buildList {
                        for (j in 0 until filesArray.length()) {
                            val file = filesArray.optJSONObject(j) ?: continue
                            val hashes = file.optJSONObject("hashes") ?: JSONObject()
                            val downloadUrl = file.optString("url")
                            val hash = hashes.optString("sha512")
                            val filename = file.optString("filename")
                            if (downloadUrl.startsWith("https://cdn.modrinth.com/") &&
                                hash.matches(Regex("[A-Fa-f0-9]{128}")) &&
                                filename.endsWith(".jar", ignoreCase = true) &&
                                filename.matches(Regex("[A-Za-z0-9._+ -]{1,180}"))
                            ) {
                                add(ModrinthFile(filename, downloadUrl, hash, file.optBoolean("primary")))
                            }
                        }
                    }
                    val dependencies = item.optJSONArray("dependencies") ?: JSONArray()
                    val required = buildList {
                        for (j in 0 until dependencies.length()) {
                            val dep = dependencies.optJSONObject(j) ?: continue
                            if (dep.optString("dependency_type") == "required") {
                                dep.optString("project_id").takeIf { it.matches(Regex("[A-Za-z0-9]{4,16}")) }?.let(::add)
                            }
                        }
                    }
                    if (files.isNotEmpty()) {
                        add(
                            ModrinthVersion(
                                id = item.optString("id"),
                                name = item.optString("name"),
                                versionNumber = item.optString("version_number"),
                                gameVersions = item.optJSONArray("game_versions").toStringList(),
                                loaders = item.optJSONArray("loaders").toStringList(),
                                files = files,
                                requiredProjectIds = required
                            )
                        )
                    }
                }
            }
        }

    /**
     * Installs a project and all of its required Modrinth dependencies.
     * Dependencies are installed first; a visited set prevents cycles and duplicate downloads.
     */
    suspend fun installProject(
        context: Context,
        projectId: String,
        gameVersion: String,
        loader: String,
        profileId: String = "default"
    ): List<File> = withContext(Dispatchers.IO) {
        val visited = linkedSetOf<String>()
        val installed = mutableListOf<File>()

        suspend fun installTree(id: String, depth: Int) {
            require(depth <= 8) { "Mod dependency tree is deeper than 8 levels" }
            require(visited.size < 32 || id in visited) { "Mod dependency tree exceeds 32 projects" }
            if (!visited.add(id)) return

            val compatible = versions(id, gameVersion, loader)
            val selected = compatible.firstOrNull()
                ?: error("No compatible version found for required dependency $id ($gameVersion, $loader)")

            selected.requiredProjectIds.forEach { dependencyId ->
                installTree(dependencyId, depth + 1)
            }

            val file = selected.files.firstOrNull { it.primary } ?: selected.files.first()
            val target = installFile(context, file, profileId)
            installed += target
        }

        installTree(projectId, 0)
        installed
    }

    suspend fun installFile(context: Context, file: ModrinthFile, profileId: String = "default"): File = withContext(Dispatchers.IO) {
        require(file.url.startsWith("https://cdn.modrinth.com/")) { "Download host is not approved" }
        require(file.sha512.matches(Regex("[A-Fa-f0-9]{128}"))) { "Invalid SHA-512 checksum" }
        require(file.filename.matches(Regex("[A-Za-z0-9._+ -]{1,180}\\.jar"))) { "Invalid mod filename" }
        val directory = File(ProfileRepository.directory(context, profileId), "mods")
        check(directory.exists() || directory.mkdirs()) { "Could not create mods directory" }
        val destination = File(directory, file.filename)
        val temporary = File(directory, "${file.filename}.download")
        val digest = MessageDigest.getInstance("SHA-512")
        val connection = (URL(file.url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Modrinth CDN returned HTTP $status")
            val expected = connection.contentLengthLong
            require(expected in 1..MAX_FILE_BYTES) { "Mod file is too large or has unknown size" }
            connection.inputStream.use { input ->
                java.io.FileOutputStream(temporary).use { output ->
                    val buffer = ByteArray(32 * 1024)
                    var total = 0L
                    while (true) {
                        val count = input.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_FILE_BYTES && total <= expected) { "Mod file exceeds its declared size" }
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                    require(total == expected) { "Mod download was incomplete" }
                    output.fd.sync()
                }
            }
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            require(actual.equals(file.sha512, ignoreCase = true)) { "SHA-512 verification failed" }
            check(temporary.renameTo(destination) || run {
                if (destination.exists()) destination.delete()
                temporary.renameTo(destination)
            }) { "Could not save mod file" }
            destination
        } finally {
            connection.disconnect()
            if (temporary.exists()) temporary.delete()
        }
    }

    fun installedMods(context: Context, profileId: String = "default"): List<File> =
        File(ProfileRepository.directory(context, profileId), "mods")
            .listFiles { file -> file.isFile && file.extension.equals("jar", true) }
            ?.sortedBy { it.name.lowercase() }.orEmpty()

    fun removeMod(context: Context, name: String, profileId: String = "default"): Boolean {
        require(name.matches(Regex("[A-Za-z0-9._+ -]{1,180}\\.jar")))
        val root = File(ProfileRepository.directory(context, profileId), "mods").canonicalFile
        val target = File(root, name).canonicalFile
        require(target.parentFile == root)
        return target.isFile && target.delete()
    }

    private fun getText(address: String, maxBytes: Int): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 20_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", USER_AGENT)
        }
        try {
            val status = connection.responseCode
            if (status !in 200..299) error("Modrinth returned HTTP $status")
            require(connection.contentLengthLong <= maxBytes) { "Modrinth response is too large" }
            val bytes = connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= maxBytes) { "Modrinth response is too large" }
                    out.write(buffer, 0, count)
                }
                out.toByteArray()
            }
            return bytes.toString(Charsets.UTF_8)
        } finally {
            connection.disconnect()
        }
    }

    private fun enc(value: String): String = URLEncoder.encode(value, "UTF-8")
    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList { for (i in 0 until length()) optString(i).takeIf(String::isNotBlank)?.let(::add) }
    }
}

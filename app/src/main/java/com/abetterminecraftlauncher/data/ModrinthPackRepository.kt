package com.abetterminecraftlauncher.data

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

data class ModrinthPackProject(val id: String, val title: String, val description: String, val author: String, val downloads: Long, val iconUrl: String?)

data class ModrinthPackInstallResult(
    val name: String,
    val minecraftVersion: String,
    val loader: String,
    val downloadedFiles: Int,
    val copiedOverrides: Int
)

/** Secure, client-side importer for the open Modrinth .mrpack format. */
object ModrinthPackRepository {
    private const val MAX_ARCHIVE = 1024L * 1024L * 1024L
    private const val MAX_ENTRY = 250L * 1024L * 1024L
    private const val MAX_FILES = 12000
    private const val AGENT = "A-Better-Minecraft-Launcher/0.3.0"

    suspend fun search(query: String, gameVersion: String): List<ModrinthPackProject> = withContext(Dispatchers.IO) {
        val facets = JSONArray().put(JSONArray().put("project_type:modpack"))
        if (gameVersion.isNotBlank()) facets.put(JSONArray().put("versions:$gameVersion"))
        val address = "https://api.modrinth.com/v2/search?query=${URLEncoder.encode(query, "UTF-8")}&facets=${URLEncoder.encode(facets.toString(), "UTF-8")}&limit=20&index=relevance"
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 20000
            setRequestProperty("User-Agent", AGENT)
            setRequestProperty("Accept", "application/json")
        }
        try {
            require(connection.responseCode in 200..299) { "Modrinth pack search failed (HTTP ${connection.responseCode})" }
            val root = JSONObject(connection.inputStream.bufferedReader().use { it.readText().take(5 * 1024 * 1024) })
            val hits = root.optJSONArray("hits") ?: JSONArray()
            buildList {
                for (i in 0 until hits.length()) {
                    val item = hits.optJSONObject(i) ?: continue
                    add(ModrinthPackProject(
                        item.optString("project_id"),
                        item.optString("title"),
                        item.optString("description"),
                        item.optString("author"),
                        item.optLong("downloads"),
                        item.optString("icon_url").takeIf { it.startsWith("https://") }
                    ))
                }
            }
        } finally { connection.disconnect() }
    }

    suspend fun downloadLatest(context: Context, projectId: String): Uri = withContext(Dispatchers.IO) {
        require(projectId.matches(Regex("[A-Za-z0-9]{4,16}"))) { "Invalid Modrinth project ID" }
        val address = "https://api.modrinth.com/v2/project/$projectId/version"
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 20000
            setRequestProperty("User-Agent", AGENT)
        }
        val version = try {
            require(connection.responseCode in 200..299) { "Could not load modpack versions" }
            val array = JSONArray(connection.inputStream.bufferedReader().use { it.readText().take(8 * 1024 * 1024) })
            (0 until array.length()).asSequence().mapNotNull { array.optJSONObject(it) }
                .firstOrNull { item ->
                    val files = item.optJSONArray("files") ?: JSONArray()
                    (0 until files.length()).any { files.optJSONObject(it)?.optString("filename")?.endsWith(".mrpack", true) == true }
                } ?: error("No downloadable .mrpack version found")
        } finally { connection.disconnect() }
        val files = version.getJSONArray("files")
        val file = (0 until files.length()).asSequence().mapNotNull { files.optJSONObject(it) }
            .firstOrNull { it.optBoolean("primary") && it.optString("filename").endsWith(".mrpack", true) }
            ?: (0 until files.length()).asSequence().mapNotNull { files.optJSONObject(it) }
                .firstOrNull { it.optString("filename").endsWith(".mrpack", true) }
            ?: error("Modrinth version has no .mrpack file")
        val remote = URL(file.getString("url"))
        require(remote.protocol == "https" && remote.host == "cdn.modrinth.com") { "Unapproved modpack download host" }
        val target = File(context.cacheDir, "modrinth-${projectId}-${System.nanoTime()}.mrpack")
        val download = (remote.openConnection() as HttpURLConnection).apply {
            connectTimeout = 15000
            readTimeout = 30000
            instanceFollowRedirects = false
            setRequestProperty("User-Agent", AGENT)
        }
        try {
            require(download.responseCode in 200..299) { "Modrinth download failed (HTTP ${download.responseCode})" }
            require(download.contentLengthLong in 1..MAX_ARCHIVE) { "Modpack archive size is invalid" }
            download.inputStream.use { input -> target.outputStream().buffered().use { output ->
                val buffer = ByteArray(32 * 1024)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_ARCHIVE) { "Modpack exceeds 1 GiB" }
                    output.write(buffer, 0, count)
                }
            } }
        } catch (error: Exception) {
            target.delete()
            throw error
        } finally { download.disconnect() }
        Uri.fromFile(target)
    }

    suspend fun install(context: Context, uri: Uri, profileId: String): ModrinthPackInstallResult =
        withContext(Dispatchers.IO) {
            val profile = ProfileRepository.directory(context, profileId)
            val staging = File(context.cacheDir, "mrpack-${System.nanoTime()}")
            check(staging.mkdirs()) { "Could not create temporary import directory" }
            var unpackedBytes = 0L
            var entries = 0
            try {
                val input = context.contentResolver.openInputStream(uri)
                    ?: error("Could not open selected modpack")
                ZipInputStream(input.buffered()).use { zip ->
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        entries++
                        require(entries <= MAX_FILES) { "Modpack contains too many files" }
                        val relative = safePath(entry.name) ?: error("Unsafe archive path: ${entry.name}")
                        if (entry.isDirectory) {
                            File(staging, relative).mkdirs()
                        } else {
                            val target = File(staging, relative)
                            check(target.parentFile?.let { it.mkdirs() || it.isDirectory } == true)
                            target.outputStream().buffered().use { output ->
                                val buffer = ByteArray(16 * 1024)
                                var entryBytes = 0L
                                while (true) {
                                    val count = zip.read(buffer)
                                    if (count < 0) break
                                    entryBytes += count
                                    unpackedBytes += count
                                    require(entryBytes <= MAX_ENTRY && unpackedBytes <= MAX_ARCHIVE) {
                                        "Modpack archive exceeds the safe extraction limit"
                                    }
                                    output.write(buffer, 0, count)
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }

                val indexFile = File(staging, "modrinth.index.json")
                require(indexFile.isFile && indexFile.length() <= 8L * 1024 * 1024) {
                    "This is not a valid Modrinth modpack"
                }
                val index = JSONObject(indexFile.readText())
                require(index.optString("formatVersion") == "1") { "Unsupported Modrinth pack format" }
                val game = index.getJSONObject("dependencies").optString("minecraft")
                require(game.matches(Regex("[A-Za-z0-9._+-]{1,48}"))) { "Invalid Minecraft version in pack" }
                val dependencies = index.getJSONObject("dependencies")
                val loader = when {
                    dependencies.has("fabric-loader") -> "fabric"
                    dependencies.has("forge") -> "forge"
                    dependencies.has("neoforge") -> "neoforge"
                    dependencies.has("quilt-loader") -> "quilt"
                    else -> "vanilla"
                }

                val files = index.optJSONArray("files") ?: error("Modpack has no file index")
                var downloaded = 0
                for (i in 0 until files.length()) {
                    val item = files.getJSONObject(i)
                    val env = item.optJSONObject("env")
                    if (env?.optString("client") == "unsupported") continue
                    val pathName = safePath(item.getString("path"))
                        ?: error("Unsafe modpack file path")
                    val hashes = item.optJSONObject("hashes") ?: error("Missing file hashes")
                    val sha1 = hashes.optString("sha1")
                    require(sha1.matches(Regex("[A-Fa-f0-9]{40}"))) { "Invalid modpack SHA-1" }
                    val size = item.optLong("fileSize", -1)
                    require(size in 1..MAX_ENTRY) { "Modpack file has invalid size" }
                    val urls = item.optJSONArray("downloads") ?: error("Missing mod download URLs")
                    require(urls.length() in 1..10) { "Invalid download mirror list" }
                    val target = File(profile, pathName)
                    check(target.parentFile?.let { it.mkdirs() || it.isDirectory } == true)
                    if (target.isFile && target.length() == size && sha1(target).equals(sha1, true)) continue
                    var saved = false
                    var lastError: Throwable? = null
                    for (u in 0 until urls.length()) {
                        try {
                            val address = URL(urls.getString(u))
                            require(address.protocol == "https" &&
                                (address.host == "cdn.modrinth.com" || address.host == "files.modrinth.com")) {
                                "Modpack file uses an unapproved download host"
                            }
                            val connection = (address.openConnection() as HttpURLConnection).apply {
                                connectTimeout = 15000
                                readTimeout = 30000
                                instanceFollowRedirects = false
                                setRequestProperty("User-Agent", AGENT)
                            }
                            val temp = File(target.parentFile, target.name + ".part")
                            try {
                                require(connection.responseCode in 200..299) { "Mod file download failed" }
                                require(connection.contentLengthLong == size) { "Mod file size mismatch" }
                                connection.inputStream.use { source ->
                                    temp.outputStream().buffered().use { output ->
                                        val buffer = ByteArray(16 * 1024)
                                        var total = 0L
                                        while (true) {
                                            val count = source.read(buffer)
                                            if (count < 0) break
                                            total += count
                                            require(total <= size) { "Downloaded file exceeds declared size" }
                                            output.write(buffer, 0, count)
                                        }
                                        require(total == size) { "Downloaded file is incomplete" }
                                    }
                                }
                                require(sha1(temp).equals(sha1, true)) { "Mod file SHA-1 mismatch" }
                                if (target.exists()) target.delete()
                                check(temp.renameTo(target)) { "Could not save modpack file" }
                                saved = true
                                break
                            } finally {
                                connection.disconnect()
                                if (temp.exists()) temp.delete()
                            }
                        } catch (error: kotlinx.coroutines.CancellationException) {
                            throw error
                        } catch (error: Exception) {
                            lastError = error
                        }
                    }
                    if (!saved) throw IllegalStateException("Could not download ${pathName}: ${lastError?.message}")
                    downloaded++
                }

                val overrides = File(staging, "overrides")
                var copied = 0
                if (overrides.isDirectory) {
                    overrides.walkTopDown().forEach { source ->
                        if (!source.isFile) return@forEach
                        val relative = source.relativeTo(overrides).invariantSeparatorsPath
                        val safe = safePath(relative) ?: error("Unsafe override path")
                        val target = File(profile, safe)
                        check(target.parentFile?.let { it.mkdirs() || it.isDirectory } == true)
                        source.copyTo(target, overwrite = true)
                        copied++
                    }
                }
                ModrinthPackInstallResult(
                    name = index.optString("name", "Imported Modrinth pack").take(100),
                    minecraftVersion = game,
                    loader = loader,
                    downloadedFiles = downloaded,
                    copiedOverrides = copied
                )
            } finally {
                staging.deleteRecursively()
            }
        }

    private fun safePath(value: String): String? {
        if (value.isBlank() || value.length > 1024 || value.startsWith("/") ||
            value.startsWith("\\") || value.contains("\\") || value.contains(":") ||
            value.any { it.code < 32 }) return null
        val parts = value.split("/")
        if (parts.any { it.isBlank() || it == "." || it == ".." }) return null
        return parts.joinToString(File.separator)
    }

    private fun sha1(file: File): String {
        val digest = MessageDigest.getInstance("SHA-1")
        file.inputStream().buffered().use { input ->
            val buffer = ByteArray(32 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count < 0) break
                digest.update(buffer, 0, count)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}

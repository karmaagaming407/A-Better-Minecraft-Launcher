package com.abetterminecraftlauncher.data

import android.content.Context
import com.abetterminecraftlauncher.bridge.NativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest

data class MojangVersionEntry(
    val id: String,
    val type: String,
    val url: String,
    val sha1: String
)

data class MojangVersionSummary(
    val latestRelease: String,
    val latestSnapshot: String,
    val versionCount: Int,
    val versions: List<MojangVersionEntry>
)

/**
 * Reads Mojang's public version index and delegates schema validation to Rust.
 *
 * The downloader below saves only official version metadata JSON. It does not
 * download the client JAR, proprietary libraries/assets, or bypass account
 * entitlement checks. Actual game installation remains a separate engine task.
 */
object MojangVersionRepository {
    private const val MANIFEST_URL =
        "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    private const val MOJANG_METADATA_HOST = "piston-meta.mojang.com"
    private const val MAX_MANIFEST_BYTES = 5 * 1024 * 1024
    private const val MAX_VERSION_JSON_BYTES = 16 * 1024 * 1024

    suspend fun fetchLatest(): MojangVersionSummary = withContext(Dispatchers.IO) {
        val connection = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "A-Better-Minecraft-Launcher/0.3.0")
        }

        try {
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                throw IllegalStateException("Mojang returned HTTP $statusCode")
            }

            val manifestBytes = connection.inputStream.use { input ->
                readLimited(input, MAX_MANIFEST_BYTES, "Mojang version manifest")
            }

            val rawManifest = manifestBytes.toString(Charsets.UTF_8)
            val nativeResponse = JSONObject(NativeBridge.parseVersionManifest(rawManifest))
            if (nativeResponse.has("error")) {
                throw IllegalStateException(
                    nativeResponse.optString("error", "Rust rejected the version manifest")
                )
            }

            val versionArray = nativeResponse.getJSONArray("versions")
            val versions = buildList {
                for (index in 0 until versionArray.length()) {
                    val item = versionArray.getJSONObject(index)
                    add(
                        MojangVersionEntry(
                            id = item.getString("id"),
                            type = item.getString("version_type"),
                            url = item.getString("url"),
                            sha1 = item.getString("sha1")
                        )
                    )
                }
            }

            MojangVersionSummary(
                latestRelease = nativeResponse.getString("latest_release"),
                latestSnapshot = nativeResponse.getString("latest_snapshot"),
                versionCount = nativeResponse.getInt("version_count"),
                versions = versions
            )
        } finally {
            connection.disconnect()
        }
    }

    /**
     * Downloads and verifies one public version metadata JSON document.
     * The destination is private to this app and uses an atomic replace.
     */
    suspend fun downloadVersionMetadata(
        context: Context,
        version: MojangVersionEntry
    ): File = withContext(Dispatchers.IO) {
        require(version.id.matches(Regex("[A-Za-z0-9._+-]{1,96}"))) {
            "The version identifier is not a safe file name"
        }
        val validation = NativeBridge.validateVersionId(version.id)
        require(validation == "ok|${version.id}") {
            "Rust rejected the version identifier: $validation"
        }

        val uri = URI(version.url)
        require(uri.scheme == "https" && uri.host == MOJANG_METADATA_HOST) {
            "The metadata URL is not an approved Mojang metadata host"
        }
        require(version.sha1.matches(Regex("[A-Fa-f0-9]{40}"))) {
            "The metadata checksum is invalid"
        }

        val directory = File(context.filesDir, "minecraft/metadata")
        check(directory.exists() || directory.mkdirs()) {
            "Could not create the private metadata directory"
        }
        val destination = File(directory, "${version.id}.json")

        if (destination.isFile) {
            val cachedHash = sha1(destination.readBytes())
            if (cachedHash.equals(version.sha1, ignoreCase = true)) {
                return@withContext destination
            }
        }

        val connection = (URL(version.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "A-Better-Minecraft-Launcher/0.3.0")
        }

        val bytes = try {
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                throw IllegalStateException("Mojang returned HTTP $statusCode for ${version.id}")
            }
            readLimited(
                connection.inputStream,
                MAX_VERSION_JSON_BYTES,
                "Version metadata for ${version.id}"
            )
        } finally {
            connection.disconnect()
        }

        val actualHash = sha1(bytes)
        require(actualHash.equals(version.sha1, ignoreCase = true)) {
            "SHA-1 verification failed for ${version.id}"
        }

        val metadata = JSONObject(bytes.toString(Charsets.UTF_8))
        require(metadata.optString("id") == version.id) {
            "Downloaded metadata does not match version ${version.id}"
        }

        val temporary = File(directory, "${version.id}.json.tmp")
        try {
            FileOutputStream(temporary).use { output ->
                output.write(bytes)
                output.fd.sync()
            }
            try {
                Files.move(
                    temporary.toPath(),
                    destination.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE
                )
            } catch (_: Exception) {
                if (destination.exists()) check(destination.delete())
                check(temporary.renameTo(destination)) {
                    "Could not move verified metadata into place"
                }
            }
        } finally {
            if (temporary.exists()) temporary.delete()
        }

        destination
    }

    fun listDownloadedMetadata(context: Context): List<File> {
        val directory = File(context.filesDir, "minecraft/metadata")
        return directory.listFiles { file ->
            file.isFile && file.extension.equals("json", ignoreCase = true)
        }?.sortedByDescending(File::lastModified).orEmpty()
    }

    private fun readLimited(
        input: java.io.InputStream,
        maxBytes: Int,
        description: String
    ): ByteArray {
        input.use { stream ->
            val output = ByteArrayOutputStream()
            val buffer = ByteArray(8 * 1024)
            var total = 0
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                if (total > maxBytes) {
                    throw IllegalStateException("$description is unexpectedly large")
                }
                output.write(buffer, 0, count)
            }
            return output.toByteArray()
        }
    }

    private fun sha1(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-1")
            .digest(bytes)
            .joinToString("") { byte -> "%02x".format(byte.toInt() and 0xff) }
}

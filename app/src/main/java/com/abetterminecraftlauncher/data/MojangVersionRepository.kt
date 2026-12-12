package com.abetterminecraftlauncher.data

import com.abetterminecraftlauncher.bridge.NativeBridge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

data class MojangVersionSummary(
    val latestRelease: String,
    val latestSnapshot: String,
    val versionCount: Int
)

/**
 * Reads Mojang's public version index and delegates schema validation to Rust.
 * The repository downloads metadata only; it does not download proprietary
 * game assets or claim that a Java runtime is available.
 */
object MojangVersionRepository {
    private const val MANIFEST_URL =
        "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json"
    private const val MAX_MANIFEST_BYTES = 5 * 1024 * 1024

    suspend fun fetchLatest(): MojangVersionSummary = withContext(Dispatchers.IO) {
        val connection = (URL(MANIFEST_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 12_000
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "A-Better-Minecraft-Launcher/0.2.0")
        }

        try {
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                throw IllegalStateException("Mojang returned HTTP $statusCode")
            }

            val manifestBytes = connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(8 * 1024)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    if (total > MAX_MANIFEST_BYTES) {
                        throw IllegalStateException("Mojang version manifest is unexpectedly large")
                    }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }

            val rawManifest = manifestBytes.toString(Charsets.UTF_8)
            val nativeResponse = JSONObject(NativeBridge.parseVersionManifest(rawManifest))
            if (nativeResponse.has("error")) {
                throw IllegalStateException(nativeResponse.optString("error", "Rust rejected the version manifest"))
            }

            MojangVersionSummary(
                latestRelease = nativeResponse.getString("latest_release"),
                latestSnapshot = nativeResponse.getString("latest_snapshot"),
                versionCount = nativeResponse.getInt("version_count")
            )
        } finally {
            connection.disconnect()
        }
    }
}

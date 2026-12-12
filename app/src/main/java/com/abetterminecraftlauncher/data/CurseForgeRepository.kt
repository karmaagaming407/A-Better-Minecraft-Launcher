package com.abetterminecraftlauncher.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CurseForgeMod(
    val id: Int,
    val name: String,
    val summary: String,
    val downloads: Long,
    val logoUrl: String?,
    val fileId: Int?,
    val filename: String?,
    val downloadUrl: String?,
    val sha1: String?
)

object CurseForgeKeyStore {
    private const val ALIAS = "abml_curseforge_api_key"
    private const val PREFS = "secure_provider_keys"
    private const val KEY = "curseforge_encrypted"

    fun save(context: Context, value: String) {
        require(value.isNotBlank() && value.length <= 512)
        val secret = getOrCreateKey()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secret)
        val encrypted = cipher.doFinal(value.trim().toByteArray(Charsets.UTF_8))
        val packed = cipher.iv + encrypted
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, Base64.encodeToString(packed, Base64.NO_WRAP)).apply()
    }

    fun load(context: Context): String? {
        val stored = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?: return null
        return runCatching {
            val packed = Base64.decode(stored, Base64.NO_WRAP)
            require(packed.size > 12)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, packed.copyOfRange(0, 12)))
            cipher.doFinal(packed.copyOfRange(12, packed.size)).toString(Charsets.UTF_8)
        }.getOrNull()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }
}

object CurseForgeRepository {
    private const val BASE = "https://api.curseforge.com/v1"
    private const val MAX_FILE_BYTES = 250L * 1024L * 1024L

    suspend fun searchMods(
        apiKey: String,
        query: String,
        gameVersion: String,
        loader: String
    ): List<CurseForgeMod> = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) { "Add your approved CurseForge API key first" }
        val loaderId = when (loader.lowercase()) {
            "forge" -> 1
            "fabric" -> 4
            "quilt" -> 5
            "neoforge" -> 6
            else -> error("Unsupported CurseForge loader")
        }
        val address = "$BASE/mods/search?gameId=432&classId=6&gameVersion=${enc(gameVersion)}&modLoaderType=$loaderId&pageSize=30&index=0&searchFilter=${enc(query)}"
        val root = JSONObject(get(address, apiKey, 8 * 1024 * 1024))
        val data = root.optJSONArray("data") ?: JSONArray()
        buildList {
            for (i in 0 until data.length()) {
                val mod = data.optJSONObject(i) ?: continue
                val latest = mod.optJSONArray("latestFiles") ?: JSONArray()
                var selected: JSONObject? = null
                for (j in 0 until latest.length()) {
                    val candidate = latest.optJSONObject(j) ?: continue
                    val versions = candidate.optJSONArray("gameVersions") ?: JSONArray()
                    if ((0 until versions.length()).any { versions.optString(it) == gameVersion }) {
                        selected = candidate
                        break
                    }
                }
                val file = selected
                val hashes = file?.optJSONArray("hashes") ?: JSONArray()
                var sha1: String? = null
                for (j in 0 until hashes.length()) {
                    val hash = hashes.optJSONObject(j) ?: continue
                    if (hash.optInt("algo") == 1) sha1 = hash.optString("value")
                }
                val url = file?.optString("downloadUrl")?.takeIf { it.startsWith("https://") }
                add(
                    CurseForgeMod(
                        id = mod.optInt("id"),
                        name = mod.optString("name"),
                        summary = mod.optString("summary"),
                        downloads = mod.optLong("downloadCount"),
                        logoUrl = mod.optJSONObject("logo")?.optString("url")?.takeIf { it.startsWith("https://") },
                        fileId = file?.optInt("id")?.takeIf { it > 0 },
                        filename = file?.optString("fileName")?.takeIf { it.endsWith(".jar", true) },
                        downloadUrl = url,
                        sha1 = sha1?.takeIf { it.matches(Regex("[A-Fa-f0-9]{40}")) }
                    )
                )
            }
        }
    }

    suspend fun install(context: Context, mod: CurseForgeMod): File = withContext(Dispatchers.IO) {
        val url = mod.downloadUrl ?: error("The author has disabled direct third-party downloads for this file")
        val filename = mod.filename ?: error("No compatible JAR file was returned")
        val expected = mod.sha1 ?: error("CurseForge did not provide a SHA-1 checksum")
        require(url.startsWith("https://") && filename.matches(Regex("[A-Za-z0-9._+ -]{1,180}\\.jar")))
        val connection = (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = false
        }
        val bytes = try {
            if (connection.responseCode !in 200..299) error("CurseForge download failed with HTTP ${connection.responseCode}")
            require(connection.contentLengthLong in 1..MAX_FILE_BYTES) { "Mod file is too large or has unknown size" }
            connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(16 * 1024)
                var total = 0L
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_FILE_BYTES) { "Mod file exceeds the 250 MiB limit" }
                    out.write(buffer, 0, count)
                }
                out.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
        val actual = MessageDigest.getInstance("SHA-1").digest(bytes)
            .joinToString("") { "%02x".format(it) }
        require(actual.equals(expected, true)) { "CurseForge SHA-1 verification failed" }
        val directory = File(context.filesDir, "minecraft/profiles/default/mods")
        check(directory.exists() || directory.mkdirs())
        val destination = File(directory, filename)
        val temporary = File(directory, "$filename.download")
        try {
            temporary.outputStream().use { it.write(bytes); it.fd.sync() }
            check(temporary.renameTo(destination) || run {
                if (destination.exists()) destination.delete()
                temporary.renameTo(destination)
            }) { "Could not save mod file" }
        } finally {
            if (temporary.exists()) temporary.delete()
        }
        destination
    }

    private fun get(address: String, key: String, maxBytes: Int): String {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12_000
            readTimeout = 20_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("x-api-key", key)
            setRequestProperty("User-Agent", "A Better Minecraft Launcher")
        }
        try {
            if (connection.responseCode !in 200..299) {
                if (connection.responseCode == 403) error("CurseForge rejected the API key. Check that it is approved and active.")
                error("CurseForge returned HTTP ${connection.responseCode}")
            }
            require(connection.contentLengthLong <= maxBytes)
            return connection.inputStream.use { input ->
                val out = java.io.ByteArrayOutputStream()
                val buffer = ByteArray(8192)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= maxBytes)
                    out.write(buffer, 0, count)
                }
                out.toByteArray().toString(Charsets.UTF_8)
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")
}

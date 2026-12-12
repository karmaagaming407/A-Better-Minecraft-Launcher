package com.abetterminecraftlauncher.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

data class MicrosoftDeviceCode(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val message: String,
    val expiresInSeconds: Long
)

data class MinecraftAccount(
    val username: String,
    val uuid: String,
    val accessToken: String,
    val refreshToken: String,
    val expiresAtMillis: Long
)

/**
 * Microsoft -> Xbox Live -> XSTS -> Minecraft Services device-code sign-in.
 * This is a public-client flow: no client secret and no password collection.
 * The app registration client ID must be supplied by the app owner.
 */
object MicrosoftAccountRepository {
    private const val AUTHORITY = "https://login.microsoftonline.com/consumers"
    private const val SCOPE = "XboxLive.signin offline_access"
    private const val PREFS = "microsoft_account_secure"
    private const val TOKEN_KEY = "encrypted_account"
    private const val KEY_ALIAS = "abml_microsoft_tokens_v1"
    private const val MAX_RESPONSE = 1024 * 1024

    suspend fun beginDeviceLogin(clientId: String): MicrosoftDeviceCode = withContext(Dispatchers.IO) {
        require(clientId.matches(Regex("[A-Fa-f0-9-]{36}"))) { "Configure a valid Microsoft application client ID first" }
        val response = postForm(
            "$AUTHORITY/oauth2/v2.0/devicecode",
            mapOf("client_id" to clientId, "scope" to SCOPE)
        )
        MicrosoftDeviceCode(
            userCode = response.getString("user_code"),
            verificationUri = response.optString("verification_uri", "https://microsoft.com/devicelogin"),
            message = response.optString("message", "Enter the code on the Microsoft sign-in page"),
            expiresInSeconds = response.optLong("expires_in", 900L)
        )
    }

    suspend fun completeDeviceLogin(
        context: Context,
        clientId: String,
        deviceCode: String,
        expiresInSeconds: Long,
        intervalSeconds: Long = 5L,
        onWaiting: (String) -> Unit = {}
    ): MinecraftAccount = withContext(Dispatchers.IO) {
        require(clientId.matches(Regex("[A-Fa-f0-9-]{36}"))) { "Invalid Microsoft client ID" }
        require(deviceCode.isNotBlank() && deviceCode.length <= 2048) { "Invalid device code" }
        val deadline = System.currentTimeMillis() + expiresInSeconds.coerceIn(60, 1800) * 1000
        var interval = intervalSeconds.coerceIn(2, 15)
        var token: JSONObject? = null
        while (token == null) {
            if (System.currentTimeMillis() >= deadline) error("Microsoft device code expired. Start sign-in again.")
            delay(interval * 1000)
            val result = postFormAllowOAuthError(
                "$AUTHORITY/oauth2/v2.0/token",
                mapOf(
                    "grant_type" to "urn:ietf:params:oauth:grant-type:device_code",
                    "client_id" to clientId,
                    "device_code" to deviceCode
                )
            )
            when (result.optString("error")) {
                "" -> token = result
                "authorization_pending" -> onWaiting("Waiting for Microsoft approval…")
                "slow_down" -> { interval = (interval + 5).coerceAtMost(30); onWaiting("Waiting for Microsoft approval…") }
                "authorization_declined" -> error("Microsoft sign-in was declined")
                "expired_token" -> error("Microsoft device code expired. Start sign-in again.")
                else -> error(result.optString("error_description", "Microsoft sign-in failed"))
            }
        }
        val oauthToken = requireNotNull(token)
        val microsoftAccess = oauthToken.getString("access_token")
        val refresh = oauthToken.optString("refresh_token")
        require(refresh.isNotBlank()) { "Microsoft did not return a refresh token" }

        val xbl = postJson(
            "https://user.auth.xboxlive.com/user/authenticate",
            JSONObject()
                .put("Properties", JSONObject()
                    .put("AuthMethod", "RPS")
                    .put("SiteName", "user.auth.xboxlive.com")
                    .put("RpsTicket", "d=$microsoftAccess"))
                .put("RelyingParty", "http://auth.xboxlive.com")
                .put("TokenType", "JWT")
        )
        val xblToken = xbl.getString("Token")
        val userHash = xbl.getJSONObject("DisplayClaims").getJSONArray("xui")
            .getJSONObject(0).getString("uhs")

        val xsts = postJson(
            "https://xsts.auth.xboxlive.com/xsts/authorize",
            JSONObject()
                .put("Properties", JSONObject()
                    .put("SandboxId", "RETAIL")
                    .put("UserTokens", org.json.JSONArray().put(xblToken)))
                .put("RelyingParty", "rp://api.minecraftservices.com/")
                .put("TokenType", "JWT")
        )
        val xstsToken = xsts.getString("Token")
        val xstsHash = xsts.getJSONObject("DisplayClaims").getJSONArray("xui")
            .getJSONObject(0).getString("uhs")
        require(xstsHash == userHash) { "Xbox identity validation failed" }

        val minecraft = postJson(
            "https://api.minecraftservices.com/authentication/login_with_xbox",
            JSONObject().put("identityToken", "XBL3.0 x=$userHash;$xstsToken")
        )
        val minecraftToken = minecraft.getString("access_token")

        val entitlements = getJson(
            "https://api.minecraftservices.com/entitlements/mcstore",
            minecraftToken
        )
        val items = entitlements.optJSONArray("items")
        require(items != null && items.length() > 0) {
            "This Microsoft account does not have Minecraft Java Edition entitlement"
        }

        val profile = getJson("https://api.minecraftservices.com/minecraft/profile", minecraftToken)
        val account = MinecraftAccount(
            username = profile.getString("name"),
            uuid = profile.getString("id"),
            accessToken = minecraftToken,
            refreshToken = refresh,
            expiresAtMillis = System.currentTimeMillis() + minecraft.optLong("expires_in", 3600L) * 1000
        )
        save(context, account)
        account
    }

    fun savedAccount(context: Context): MinecraftAccount? = runCatching {
        val encrypted = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(TOKEN_KEY, null)
            ?: return null
        val parts = encrypted.split(':', limit = 2)
        require(parts.size == 2)
        val iv = android.util.Base64.decode(parts[0], android.util.Base64.NO_WRAP)
        val ciphertext = android.util.Base64.decode(parts[1], android.util.Base64.NO_WRAP)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(128, iv))
        val json = JSONObject(String(cipher.doFinal(ciphertext), Charsets.UTF_8))
        MinecraftAccount(
            username = json.getString("username"),
            uuid = json.getString("uuid"),
            accessToken = json.getString("accessToken"),
            refreshToken = json.getString("refreshToken"),
            expiresAtMillis = json.getLong("expiresAtMillis")
        )
    }.getOrNull()

    fun signOut(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(TOKEN_KEY).apply()
    }

    private fun save(context: Context, account: MinecraftAccount) {
        val json = JSONObject()
            .put("username", account.username)
            .put("uuid", account.uuid)
            .put("accessToken", account.accessToken)
            .put("refreshToken", account.refreshToken)
            .put("expiresAtMillis", account.expiresAtMillis)
            .toString().toByteArray(Charsets.UTF_8)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(json)
        val value = android.util.Base64.encodeToString(iv, android.util.Base64.NO_WRAP) + ":" +
            android.util.Base64.encodeToString(ciphertext, android.util.Base64.NO_WRAP)
        check(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(TOKEN_KEY, value).commit()) {
            "Could not securely save the Microsoft account"
        }
    }

    private fun secretKey(): SecretKey {
        val store = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (store.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun postForm(url: String, fields: Map<String, String>): JSONObject {
        val response = postFormAllowOAuthError(url, fields)
        if (response.has("error")) error(response.optString("error_description", response.optString("error")))
        return response
    }

    private fun postFormAllowOAuthError(url: String, fields: Map<String, String>): JSONObject {
        val body = fields.entries.joinToString("&") {
            java.net.URLEncoder.encode(it.key, "UTF-8") + "=" +
                java.net.URLEncoder.encode(it.value, "UTF-8")
        }
        return requestJson(url, "POST", body, "application/x-www-form-urlencoded")
    }

    private fun postJson(url: String, body: JSONObject): JSONObject =
        requestJson(url, "POST", body.toString(), "application/json")

    private fun getJson(url: String, bearer: String): JSONObject =
        requestJson(url, "GET", null, "application/json", bearer)

    private fun requestJson(
        address: String,
        method: String,
        body: String?,
        contentType: String,
        bearer: String? = null
    ): JSONObject {
        val connection = (URL(address).openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 20_000
            instanceFollowRedirects = false
            setRequestProperty("Accept", "application/json")
            setRequestProperty("User-Agent", "A-Better-Minecraft-Launcher/1.0")
            setRequestProperty("Content-Type", contentType)
            if (bearer != null) setRequestProperty("Authorization", "Bearer $bearer")
            if (body != null) doOutput = true
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.use { input ->
                val output = StringBuilder()
                BufferedReader(InputStreamReader(input, Charsets.UTF_8)).use { reader ->
                    val buffer = CharArray(4096)
                    var total = 0
                    while (true) {
                        val count = reader.read(buffer)
                        if (count < 0) break
                        total += count
                        require(total <= MAX_RESPONSE) { "Authentication response is too large" }
                        output.append(buffer, 0, count)
                    }
                }
                output.toString()
            }.orEmpty()
            val json = if (response.isBlank()) JSONObject() else JSONObject(response)
            if (status !in 200..299 && !json.has("error")) {
                error("Authentication service returned HTTP $status")
            }
            return json
        } finally {
            connection.disconnect()
        }
    }
}

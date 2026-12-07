package it.superiaprivata.app.chat

import android.content.Context
import android.os.SystemClock
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers

data class GitHubDeviceCode(
    val deviceCode: String,
    val userCode: String,
    val verificationUri: String,
    val expiresInSeconds: Long,
    val intervalSeconds: Long
)

data class GitHubUser(val login: String, val name: String?)

object GitHubDeviceFlow {
    private const val DEVICE_CODE_URL = "https://github.com/login/device/code"
    private const val ACCESS_TOKEN_URL = "https://github.com/login/oauth/access_token"
    private const val API_BASE = "https://api.github.com"

    fun parseDeviceCode(json: String): GitHubDeviceCode {
        val value = JSONObject(json)
        return GitHubDeviceCode(
            deviceCode = value.getString("device_code").also { require(it.isNotBlank()) },
            userCode = value.getString("user_code").also { require(it.isNotBlank()) },
            verificationUri = value.getString("verification_uri").also {
                require(it == "https://github.com/login/device" || it == "https://github.com/login/device/")
            },
            expiresInSeconds = value.getLong("expires_in").also { require(it in 60L..1800L) },
            intervalSeconds = value.optLong("interval", 5L).coerceIn(1L, 30L)
        )
    }

    fun parseAccessToken(json: String): String? {
        val value = JSONObject(json)
        return value.optString("access_token").takeIf { it.isNotBlank() }
    }

    fun parseOAuthError(json: String): String? = JSONObject(json).optString("error").takeIf { it.isNotBlank() }

    suspend fun requestDeviceCode(clientId: String): GitHubDeviceCode = withContext(Dispatchers.IO) {
        require(clientId.isNotBlank()) { "Inserisci il Client ID dell'app OAuth GitHub." }
        parseDeviceCode(postForm(DEVICE_CODE_URL, mapOf("client_id" to clientId, "scope" to "public_repo workflow")))
    }

    suspend fun pollForAccessToken(
        clientId: String,
        deviceCode: GitHubDeviceCode,
        onWaiting: (String) -> Unit = {}
    ): String = withContext(Dispatchers.IO) {
        val deadline = SystemClock.elapsedRealtime() + deviceCode.expiresInSeconds * 1000L
        var interval = deviceCode.intervalSeconds
        while (SystemClock.elapsedRealtime() < deadline) {
            delay(interval * 1000L)
            val response = postForm(
                ACCESS_TOKEN_URL,
                mapOf(
                    "client_id" to clientId,
                    "device_code" to deviceCode.deviceCode,
                    "grant_type" to "urn:ietf:params:oauth:grant-type:device_code"
                )
            )
            parseAccessToken(response)?.let { return@withContext it }
            when (parseOAuthError(response)) {
                "authorization_pending" -> onWaiting("In attesa della conferma su GitHub…")
                "slow_down" -> {
                    interval += 5L
                    onWaiting("GitHub richiede un intervallo maggiore. Attendo…")
                }
                "expired_token" -> throw IllegalStateException("Codice GitHub scaduto. Avvia un nuovo collegamento.")
                "access_denied" -> throw IllegalStateException("Collegamento GitHub rifiutato.")
                "incorrect_client_credentials" -> throw IllegalStateException("Client ID GitHub non valido.")
                else -> throw IllegalStateException("Risposta OAuth GitHub non riconosciuta.")
            }
        }
        throw IllegalStateException("Tempo per autorizzare GitHub scaduto. Avvia un nuovo collegamento.")
    }

    suspend fun currentUser(accessToken: String): GitHubUser = withContext(Dispatchers.IO) {
        require(accessToken.isNotBlank()) { "Token GitHub mancante." }
        val connection = URL("$API_BASE/user").openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 15_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("X-GitHub-Api-Version", "2022-11-28")
            connection.setRequestProperty("Authorization", "Bearer $accessToken")
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val body = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw IllegalStateException("Verifica account GitHub fallita (HTTP $status).")
            val json = JSONObject(body)
            GitHubUser(json.getString("login"), json.optString("name").takeIf { it.isNotBlank() })
        } finally {
            connection.disconnect()
        }
    }

    private fun postForm(endpoint: String, values: Map<String, String>): String {
        val body = values.entries.joinToString("&") { (key, value) ->
            "\${encode(key)}=\${encode(value)}"
        }
        val connection = URL(endpoint).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = "POST"
            connection.doOutput = true
            connection.connectTimeout = 15_000
            connection.readTimeout = 20_000
            connection.setRequestProperty("Accept", "application/json")
            connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
            connection.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val response = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            if (status !in 200..299) throw IllegalStateException("OAuth GitHub non riuscito (HTTP $status).")
            return response
        } finally {
            connection.disconnect()
        }
    }

    private fun encode(value: String): String =
        URLEncoder.encode(value, Charsets.UTF_8.name())
}

/** Stores only the OAuth access token encrypted with an Android Keystore AES-GCM key. */
class GitHubTokenStore(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(PREFERENCES, Context.MODE_PRIVATE)

    fun save(token: String) {
        require(token.isNotBlank()) { "Token GitHub vuoto." }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.iv + cipher.doFinal(token.toByteArray(Charsets.UTF_8))
        check(preferences.edit().putString(TOKEN_KEY, android.util.Base64.encodeToString(encrypted, android.util.Base64.NO_WRAP)).commit()) {
            "Impossibile salvare il collegamento GitHub."
        }
    }

    fun load(): String? {
        val encoded = preferences.getString(TOKEN_KEY, null) ?: return null
        val packed = android.util.Base64.decode(encoded, android.util.Base64.NO_WRAP)
        require(packed.size > IV_BYTES) { "Credenziale GitHub cifrata non valida." }
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(
            Cipher.DECRYPT_MODE,
            getExistingKey(),
            GCMParameterSpec(TAG_BITS, packed.copyOfRange(0, IV_BYTES))
        )
        return String(cipher.doFinal(packed.copyOfRange(IV_BYTES, packed.size)), Charsets.UTF_8)
    }

    fun clear() {
        check(preferences.edit().remove(TOKEN_KEY).commit()) { "Impossibile rimuovere il collegamento GitHub." }
    }

    private fun getExistingKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        return keyStore.getKey(KEY_ALIAS, null) as? SecretKey
            ?: throw IllegalStateException("Chiave Keystore GitHub non disponibile.")
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEY_STORE).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEY_STORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val PREFERENCES = "superia_github_connection"
        const val TOKEN_KEY = "oauth_access_token_enc"
        const val ANDROID_KEY_STORE = "AndroidKeyStore"
        const val KEY_ALIAS = "superia_github_oauth_aes"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val IV_BYTES = 12
        const val TAG_BITS = 128
    }
}

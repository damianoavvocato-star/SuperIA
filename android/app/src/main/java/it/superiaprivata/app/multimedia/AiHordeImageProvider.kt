package it.superiaprivata.app.multimedia

import android.graphics.BitmapFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Base64
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive

class AiHordeHttpException(
    val statusCode: Int,
    message: String
) : IOException(message)

/**
 * Free community-compute image generation adapter for AI Horde.
 *
 * Uses the public anonymous identity, which has the lowest shared queue
 * priority and shared concurrency limits. It does not rotate keys/accounts,
 * purchase kudos, or bypass the service's quotas.
 *
 * First implementation intentionally supports text-to-image only. Image
 * editing/inpainting will be added only after the asset transport contract
 * and request-size limits are implemented and tested.
 */
class AiHordeImageProvider(
    private val apiBaseUrl: String = DEFAULT_API_BASE_URL,
    private val anonymousApiKey: String = ANONYMOUS_API_KEY,
    private val maximumWaitMillis: Long = DEFAULT_MAXIMUM_WAIT_MILLIS
) : MediaAiProvider {

    override val descriptor = MediaAiProviderDescriptor(
        id = PROVIDER_ID,
        displayName = "AI Horde – community image generation",
        mode = MediaAiExecutionMode.ONLINE,
        supportedOperations = setOf(MediaAiOperation.TEXT_TO_IMAGE),
        requiresUserAuthentication = false,
        termsUrl = "https://aihorde.net/api/v2/documents/terms",
        privacyUrl = "https://aihorde.net/api/v2/documents/privacy"
    )

    override suspend fun execute(request: MediaAiRequest): Result<MediaAiExecutionResult> {
        if (request.operation != MediaAiOperation.TEXT_TO_IMAGE) {
            return Result.failure(UnsupportedOperationException(
                "AI Horde adapter currently supports text-to-image only."
            ))
        }
        if (!request.userApprovedOnlineTransfer) {
            return Result.failure(SecurityException(
                "Online image generation requires explicit user approval."
            ))
        }
        if (request.inputAssetIds.isNotEmpty() || request.maskAssetId != null) {
            return Result.failure(IllegalArgumentException(
                "This adapter version does not upload source images or masks."
            ))
        }

        return try {
            val result = withContext(Dispatchers.IO) {
                val requestId = submit(request)
                awaitResult(requestId)
            }
            Result.success(result)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    private suspend fun submit(request: MediaAiRequest): String {
        val width = (request.requestedWidth ?: DEFAULT_IMAGE_SIZE)
            .coerceIn(MIN_IMAGE_SIZE, MAX_IMAGE_SIZE)
            .let { it - (it % IMAGE_SIZE_STEP) }
        val height = (request.requestedHeight ?: DEFAULT_IMAGE_SIZE)
            .coerceIn(MIN_IMAGE_SIZE, MAX_IMAGE_SIZE)
            .let { it - (it % IMAGE_SIZE_STEP) }

        val body = JSONObject()
            .put("prompt", request.prompt)
            .put("params", JSONObject()
                .put("width", width)
                .put("height", height)
                .put("steps", DEFAULT_STEPS)
                .put("cfg_scale", DEFAULT_CFG_SCALE)
                .put("n", 1)
                .put("karras", true))
            .put("nsfw", false)
            .put("censor_nsfw", true)
            .put("models", org.json.JSONArray())

        val response = requestJson(
            path = "/generate/async",
            method = "POST",
            body = body
        )
        return response.optString("id").takeIf { it.isNotBlank() }
            ?: throw IllegalStateException(
                response.optString("message", "AI Horde did not return a request id.")
            )
    }

    private suspend fun awaitResult(requestId: String): MediaAiExecutionResult {
        val startedAt = System.currentTimeMillis()
        while (System.currentTimeMillis() - startedAt < maximumWaitMillis) {
            coroutineContext.ensureActive()
            val check = requestJson(
                path = "/generate/check/$requestId",
                method = "GET"
            )
            if (check.optBoolean("faulted")) {
                throw IllegalStateException(
                    check.optString("fault_reason", "AI Horde generation failed.")
                )
            }
            if (check.optBoolean("done")) {
                val status = requestJson(
                    path = "/generate/status/$requestId",
                    method = "GET"
                )
                if (status.optBoolean("faulted")) {
                    throw IllegalStateException(
                        status.optString("fault_reason", "AI Horde generation failed.")
                    )
                }
                val generations = status.optJSONArray("generations")
                    ?: throw IllegalStateException("AI Horde returned no generations.")
                if (generations.length() == 0) {
                    throw IllegalStateException("AI Horde completed without an image.")
                }
                val generation = generations.getJSONObject(0)
                if (generation.optString("state") != "ok") {
                    throw IllegalStateException(
                        "AI Horde returned a non-successful image state."
                    )
                }
                val imageBytes = resolveImage(generation.optString("img"))
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(imageBytes, 0, imageBytes.size, bounds)
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                    throw IllegalStateException("AI Horde returned invalid image data.")
                }
                return MediaAiExecutionResult(
                    providerId = PROVIDER_ID,
                    mode = MediaAiExecutionMode.ONLINE,
                    outputs = listOf(
                        MediaAiOutput(
                            mimeType = detectMimeType(imageBytes),
                            bytes = imageBytes,
                            width = bounds.outWidth,
                            height = bounds.outHeight,
                            providerOperationId = requestId
                        )
                    ),
                    modelLabel = generation.optString("model").ifBlank { "AI Horde worker model" }
                )
            }
            val suggestedWaitSeconds = check.optInt("wait_time", DEFAULT_POLL_SECONDS)
                .coerceIn(MIN_POLL_SECONDS, MAX_POLL_SECONDS)
            delay(suggestedWaitSeconds * 1_000L)
        }
        throw IllegalStateException(
            "AI Horde queue exceeded the SuperIA waiting limit. The request may still expire on the provider."
        )
    }

    private fun resolveImage(value: String): ByteArray {
        require(value.isNotBlank()) { "AI Horde returned an empty image." }
        if (value.startsWith("https://", ignoreCase = true)) {
            return readUrl(value)
        }
        val encoded = value.substringAfter("base64,", value)
        require(encoded.length <= MAX_BASE64_IMAGE_CHARS) {
            "AI Horde base64 image exceeds the size limit."
        }
        return try {
            Base64.getMimeDecoder().decode(encoded)
        } catch (error: IllegalArgumentException) {
            throw IllegalStateException("AI Horde returned an unsupported image payload.", error)
        }
    }

    private fun requestJson(
        path: String,
        method: String,
        body: JSONObject? = null
    ): JSONObject {
        val connection = (URL(apiBaseUrl.trimEnd('/') + path).openConnection()
            as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
            setRequestProperty("apikey", anonymousApiKey)
            setRequestProperty(
                "Client-Agent",
                "SuperIA:0.1.0:https://github.com/damianoavvocato-star/SuperIA"
            )
            setRequestProperty("Accept", "application/json")
            if (body != null) {
                doOutput = true
                setRequestProperty("Content-Type", "application/json; charset=utf-8")
            }
        }
        try {
            if (body != null) {
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) {
                connection.inputStream
            } else {
                connection.errorStream
            }
            val text = stream?.use { it.readUtf8() }.orEmpty()
            if (statusCode !in 200..299) {
                val errorJson = runCatching { JSONObject(text) }.getOrNull()
                throw AiHordeHttpException(
                    statusCode,
                    errorJson?.optString("message")?.takeIf { it.isNotBlank() }
                        ?: "AI Horde returned HTTP $statusCode."
                )
            }
            return JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }

    private fun readUrl(imageUrl: String): ByteArray {
        require(imageUrl.startsWith("https://", ignoreCase = true)) {
            "AI Horde image URL must use HTTPS."
        }
        val connection = (URL(imageUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
        }
        try {
            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                throw AiHordeHttpException(
                    statusCode,
                    "Unable to download AI Horde image (HTTP $statusCode)."
                )
            }
            return connection.inputStream.use { input ->
                val output = ByteArrayOutputStream()
                val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                var total = 0
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    total += count
                    require(total <= MAX_IMAGE_BYTES) { "AI Horde image exceeds the size limit." }
                    output.write(buffer, 0, count)
                }
                output.toByteArray()
            }
        } finally {
            connection.disconnect()
        }
    }

    private fun detectMimeType(bytes: ByteArray): String = when {
        bytes.size >= 8 &&
            bytes[0] == 0x89.toByte() && bytes[1] == 0x50.toByte() -> "image/png"
        bytes.size >= 3 &&
            bytes[0] == 0xff.toByte() && bytes[1] == 0xd8.toByte() -> "image/jpeg"
        bytes.size >= 12 &&
            String(bytes, 0, 4, Charsets.US_ASCII) == "RIFF" &&
            String(bytes, 8, 4, Charsets.US_ASCII) == "WEBP" -> "image/webp"
        else -> throw IllegalStateException("AI Horde returned an unsupported image format.")
    }

    private fun InputStream.readUtf8(): String =
        bufferedReader(Charsets.UTF_8).use { it.readText() }

    companion object {
        const val PROVIDER_ID = "ai-horde-community"
        const val ANONYMOUS_API_KEY = "0000000000"
        const val DEFAULT_API_BASE_URL = "https://aihorde.net/api/v2"
        const val DEFAULT_IMAGE_SIZE = 512
        const val MIN_IMAGE_SIZE = 256
        const val MAX_IMAGE_SIZE = 1024
        const val IMAGE_SIZE_STEP = 64
        const val DEFAULT_STEPS = 20
        const val DEFAULT_CFG_SCALE = 7.5
        const val DEFAULT_POLL_SECONDS = 4
        const val MIN_POLL_SECONDS = 2
        const val MAX_POLL_SECONDS = 10
        const val DEFAULT_MAXIMUM_WAIT_MILLIS = 20 * 60 * 1_000L
        const val CONNECT_TIMEOUT_MILLIS = 20_000
        const val READ_TIMEOUT_MILLIS = 60_000
        const val MAX_IMAGE_BYTES = 12 * 1024 * 1024
        const val MAX_BASE64_IMAGE_CHARS = ((MAX_IMAGE_BYTES + 2) / 3) * 4 + 16
    }
}

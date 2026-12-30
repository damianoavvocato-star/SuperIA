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
 * Image editing reads only SuperIA-owned encrypted workspace assets through
 * an injected resolver. Source images are converted to bounded WebP payloads.
 */
class AiHordeImageProvider(
    private val apiBaseUrl: String = DEFAULT_API_BASE_URL,
    private val anonymousApiKey: String = ANONYMOUS_API_KEY,
    private val maximumWaitMillis: Long = DEFAULT_MAXIMUM_WAIT_MILLIS,
    private val sourceAssetReader: (suspend (String) -> ByteArray)? = null,
    private val sourceMaskReader: (suspend (String) -> ByteArray)? = null
) : MediaAiProvider {

    override val descriptor = MediaAiProviderDescriptor(
        id = PROVIDER_ID,
        displayName = "AI Horde – community image generation",
        mode = MediaAiExecutionMode.ONLINE,
        supportedOperations = buildSet {
            add(MediaAiOperation.TEXT_TO_IMAGE)
            if (sourceAssetReader != null) {
                add(MediaAiOperation.IMAGE_EDIT)
                add(MediaAiOperation.IMAGE_VARIATION)
            }
            if (sourceAssetReader != null && sourceMaskReader != null) {
                add(MediaAiOperation.IMAGE_INPAINT)
            }
        },
        requiresUserAuthentication = false,
        termsUrl = "https://aihorde.net/api/v2/documents/terms",
        privacyUrl = "https://aihorde.net/api/v2/documents/privacy"
    )

    override suspend fun execute(request: MediaAiRequest): Result<MediaAiExecutionResult> {
        val isTextToImage = request.operation == MediaAiOperation.TEXT_TO_IMAGE
        val isInpainting = request.operation == MediaAiOperation.IMAGE_INPAINT
        val isImageEdit = request.operation == MediaAiOperation.IMAGE_EDIT ||
            request.operation == MediaAiOperation.IMAGE_VARIATION || isInpainting
        if (!isTextToImage && !isImageEdit) {
            return Result.failure(UnsupportedOperationException(
                "AI Horde adapter does not support this requested image operation."
            ))
        }
        if (!request.userApprovedOnlineTransfer) {
            return Result.failure(SecurityException(
                "Online image generation requires explicit user approval."
            ))
        }
        if (isInpainting && request.maskAssetId.isNullOrBlank()) {
            return Result.failure(IllegalArgumentException("L'inpainting richiede una maschera salvata nel workspace."))
        }
        if (!isInpainting && request.maskAssetId != null) {
            return Result.failure(IllegalArgumentException("La maschera è ammessa soltanto per IMAGE_INPAINT."))
        }
        if (isTextToImage && request.inputAssetIds.isNotEmpty()) {
            return Result.failure(IllegalArgumentException("Text-to-image cannot include source assets."))
        }
        if (isImageEdit && (sourceAssetReader == null || request.inputAssetIds.size != 1)) {
            return Result.failure(IllegalArgumentException(
                "Photo editing requires exactly one image stored in this SuperIA workspace."
            ))
        }

        if (isInpainting && sourceMaskReader == null) {
            return Result.failure(IllegalArgumentException("L'inpainting richiede il lettore della maschera cifrata del workspace."))
        }

        return try {
            val result = withContext(Dispatchers.IO) {
                val source = if (isImageEdit) {
                    val sourceBytes = sourceAssetReader!!.invoke(request.inputAssetIds.single())
                    try {
                        val dimensions = readSourceDimensions(sourceBytes)
                        val webpBytes = encodeSourceImageAsWebp(sourceBytes)
                        try {
                            val encodedBounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                            BitmapFactory.decodeByteArray(webpBytes, 0, webpBytes.size, encodedBounds)
                            require(encodedBounds.outWidth > 0 && encodedBounds.outHeight > 0) {
                                "Impossibile verificare le dimensioni WebP della foto."
                            }
                            EncodedSourceImage(
                                base64 = Base64.getEncoder().encodeToString(webpBytes),
                                width = encodedBounds.outWidth,
                                height = encodedBounds.outHeight,
                                originalWidth = dimensions.first,
                                originalHeight = dimensions.second
                            )
                        } finally {
                            webpBytes.fill(0)
                        }
                    } finally {
                        sourceBytes.fill(0)
                    }
                } else null
                val mask = if (isInpainting) {
                    val maskBytes = sourceMaskReader!!.invoke(request.maskAssetId!!)
                    try {
                        val encodedMask = encodeMaskAsWebp(maskBytes, source!!.originalWidth, source.originalHeight, source.width, source.height)
                        try { Base64.getEncoder().encodeToString(encodedMask) } finally { encodedMask.fill(0) }
                    } finally { maskBytes.fill(0) }
                } else null
                val requestId = submit(request, source, mask)
                awaitResult(requestId)
            }
            Result.success(result)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Result.failure(error)
        }
    }

    private suspend fun submit(request: MediaAiRequest, source: EncodedSourceImage?, maskBase64: String?): String {
        val requestedDimensions = if (source != null &&
            request.requestedWidth == null && request.requestedHeight == null
        ) {
            fitDimensions(source.width, source.height)
        } else {
            fitDimensions(
                request.requestedWidth ?: source?.width ?: DEFAULT_IMAGE_SIZE,
                request.requestedHeight ?: source?.height ?: DEFAULT_IMAGE_SIZE
            )
        }
        val paintingWorkers = if (request.operation == MediaAiOperation.IMAGE_INPAINT) fetchPaintingWorkerNames() else null
        if (request.operation == MediaAiOperation.IMAGE_INPAINT && paintingWorkers.isNullOrEmpty()) {
            throw UnsupportedOperationException("AI Horde non segnala worker online compatibili con le maschere inpainting.")
        }
        val body = buildGenerationPayload(
            request,
            source?.base64,
            requestedDimensions.first,
            requestedDimensions.second,
            maskBase64,
            paintingWorkers
        )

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

    internal fun buildGenerationPayload(
        request: MediaAiRequest,
        sourceImageBase64: String? = null,
        width: Int = DEFAULT_IMAGE_SIZE,
        height: Int = DEFAULT_IMAGE_SIZE,
        sourceMaskBase64: String? = null,
        paintingWorkers: List<String>? = null
    ): JSONObject {
        val params = JSONObject()
            .put("width", width)
            .put("height", height)
            .put("steps", DEFAULT_STEPS)
            .put("cfg_scale", DEFAULT_CFG_SCALE)
            .put("n", 1)
            .put("karras", true)
        val body = JSONObject()
            .put("prompt", request.prompt)
            .put("params", params)
            .put("nsfw", false)
            .put("censor_nsfw", true)
            .put("shared", false)
            .put("models", org.json.JSONArray())
        if (request.operation == MediaAiOperation.IMAGE_EDIT ||
            request.operation == MediaAiOperation.IMAGE_VARIATION ||
            request.operation == MediaAiOperation.IMAGE_INPAINT
        ) {
            require(request.inputAssetIds.size == 1 && sourceImageBase64 != null) {
                "Photo editing requires one encoded source image."
            }
            body.put("source_image", sourceImageBase64)
            if (request.operation == MediaAiOperation.IMAGE_INPAINT) {
                require(!sourceMaskBase64.isNullOrBlank() && !paintingWorkers.isNullOrEmpty()) {
                    "Inpainting requires an encoded mask and at least one compatible worker."
                }
                body.put("source_processing", "inpainting")
                    .put("source_mask", sourceMaskBase64)
                    .put("workers", org.json.JSONArray(paintingWorkers))
                    .put("worker_blacklist", false)
            } else {
                body.put("source_processing", "img2img")
            }
            params.put("denoising_strength", DEFAULT_DENOISING_STRENGTH)
        }
        return body
    }

    private data class EncodedSourceImage(
        val base64: String,
        val width: Int,
        val height: Int,
        val originalWidth: Int,
        val originalHeight: Int
    )

    private fun fetchPaintingWorkerNames(): List<String> {
        val connection = (URL(apiBaseUrl.trimEnd('/') + "/workers?type=image").openConnection()
            as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
            setRequestProperty("apikey", anonymousApiKey)
            setRequestProperty("Client-Agent", "SuperIA:0.1.0:https://github.com/damianoavvocato-star/SuperIA")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val statusCode = connection.responseCode
            val stream = if (statusCode in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.use { it.readUtf8(MAX_WORKER_LIST_RESPONSE_BYTES) }.orEmpty()
            if (statusCode !in 200..299) throw AiHordeHttpException(statusCode, "AI Horde worker discovery returned HTTP $statusCode.")
            val workers = org.json.JSONArray(text)
            return buildList {
                for (index in 0 until workers.length()) {
                    val worker = workers.optJSONObject(index) ?: continue
                    val name = worker.optString("name").trim()
                    if (name.isNotEmpty() && worker.optBoolean("painting", false)) add(name)
                }
            }.distinct()
        } finally {
            connection.disconnect()
        }
    }

    private fun encodeMaskAsWebp(
        maskBytes: ByteArray,
        originalWidth: Int,
        originalHeight: Int,
        targetWidth: Int,
        targetHeight: Int
    ): ByteArray {
        require(maskBytes.isNotEmpty() && maskBytes.size <= MAX_SOURCE_ASSET_BYTES) {
            "La maschera supera il limite di elaborazione SuperIA."
        }
        val bitmap = BitmapFactory.decodeByteArray(maskBytes, 0, maskBytes.size)
            ?: throw IllegalArgumentException("La maschera salvata non è un'immagine leggibile.")
        try {
            require(
                (bitmap.width == originalWidth && bitmap.height == originalHeight) ||
                    (bitmap.width == targetWidth && bitmap.height == targetHeight)
            ) {
                "La maschera deve avere le dimensioni originali o quelle della foto preparata per AI."
            }
            val scaled = if (bitmap.width == targetWidth && bitmap.height == targetHeight) {
                bitmap
            } else {
                android.graphics.Bitmap.createScaledBitmap(bitmap, targetWidth, targetHeight, false)
            }
            val output = ByteArrayOutputStream()
            try {
                check(scaled.compress(android.graphics.Bitmap.CompressFormat.WEBP, 100, output)) {
                    "Conversione WebP della maschera non riuscita."
                }
            } finally {
                if (scaled !== bitmap) scaled.recycle()
            }
            val encoded = output.toByteArray()
            require(encoded.size <= MAX_SOURCE_IMAGE_BYTES) {
                "La maschera compressa supera il limite di 5 MiB del servizio."
            }
            return encoded
        } finally {
            bitmap.recycle()
        }
    }

    private fun readSourceDimensions(sourceBytes: ByteArray): Pair<Int, Int> {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(sourceBytes, 0, sourceBytes.size, bounds)
        require(bounds.outWidth > 0 && bounds.outHeight > 0) {
            "La foto sorgente non è un'immagine leggibile."
        }
        require(bounds.outWidth.toLong() * bounds.outHeight <= MAX_SOURCE_IMAGE_PIXELS) {
            "La foto sorgente supera il limite di risoluzione AI Horde."
        }
        return bounds.outWidth to bounds.outHeight
    }

    internal fun fitDimensions(sourceWidth: Int, sourceHeight: Int): Pair<Int, Int> {
        require(sourceWidth > 0 && sourceHeight > 0)
        val longestSide = maxOf(sourceWidth, sourceHeight)
        val shortestSide = minOf(sourceWidth, sourceHeight)
        // Fit large images to the provider's maximum edge. Only upscale when
        // the shorter edge is below the provider minimum; do not shrink normal
        // landscape/portrait photos merely to force their shorter edge to 256.
        val scale = if (shortestSide < MIN_IMAGE_SIZE) {
            minOf(
                MAX_IMAGE_SIZE.toDouble() / longestSide,
                MIN_IMAGE_SIZE.toDouble() / shortestSide
            )
        } else {
            minOf(1.0, MAX_IMAGE_SIZE.toDouble() / longestSide)
        }
        val width = (sourceWidth * scale).toInt()
            .coerceAtLeast(MIN_IMAGE_SIZE)
            .coerceAtMost(MAX_IMAGE_SIZE)
            .let { (it / IMAGE_SIZE_STEP) * IMAGE_SIZE_STEP }
            .coerceAtLeast(MIN_IMAGE_SIZE)
        val height = (sourceHeight * scale).toInt()
            .coerceAtLeast(MIN_IMAGE_SIZE)
            .coerceAtMost(MAX_IMAGE_SIZE)
            .let { (it / IMAGE_SIZE_STEP) * IMAGE_SIZE_STEP }
            .coerceAtLeast(MIN_IMAGE_SIZE)
        return width to height
    }

    internal fun encodeSourceImageAsWebp(sourceBytes: ByteArray): ByteArray {
        require(sourceBytes.isNotEmpty() && sourceBytes.size <= MAX_SOURCE_ASSET_BYTES) {
            "La foto sorgente supera il limite di elaborazione SuperIA."
        }
        val (sourceWidth, sourceHeight) = readSourceDimensions(sourceBytes)
        var sample = 1
        while (sourceWidth / sample > MAX_SOURCE_DIMENSION ||
            sourceHeight / sample > MAX_SOURCE_DIMENSION
        ) sample *= 2
        val bitmap = BitmapFactory.decodeByteArray(
            sourceBytes, 0, sourceBytes.size,
            BitmapFactory.Options().apply {
                inSampleSize = sample
                inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
            }
        ) ?: error("Impossibile decodificare la foto sorgente.")
        try {
            for (quality in intArrayOf(90, 82, 74, 66, 58)) {
                val output = ByteArrayOutputStream()
                check(bitmap.compress(android.graphics.Bitmap.CompressFormat.WEBP, quality, output)) {
                    "Conversione WebP della foto non riuscita."
                }
                val encoded = output.toByteArray()
                if (encoded.size <= MAX_SOURCE_IMAGE_BYTES) return encoded
            }
            throw IllegalArgumentException("La foto compressa supera il limite di 5 MiB del servizio.")
        } finally {
            if (!bitmap.isRecycled) bitmap.recycle()
        }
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
            "AI Horde queue exceeded the SuperIA waiting limit; its documented request lifetime is about 10 minutes."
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

    internal fun validatedImageUrl(imageUrl: String): URL {
        val parsedUrl = try {
            URL(imageUrl)
        } catch (error: Exception) {
            throw IllegalArgumentException("AI Horde returned an invalid image URL.", error)
        }
        require(
            parsedUrl.protocol.equals("https", ignoreCase = true) &&
                parsedUrl.host.isNotBlank() &&
                parsedUrl.userInfo == null &&
                (parsedUrl.port == -1 || parsedUrl.port == 443)
        ) {
            "AI Horde image URL must be a plain HTTPS URL without credentials or a non-standard port."
        }
        return parsedUrl
    }

    private fun readUrl(imageUrl: String): ByteArray {
        val connection = (validatedImageUrl(imageUrl).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = CONNECT_TIMEOUT_MILLIS
            readTimeout = READ_TIMEOUT_MILLIS
            // Do not let an image URL redirect this downloader to a different
            // host or protocol. A redirect is surfaced as an HTTP error.
            instanceFollowRedirects = false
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

    /**
     * Bound provider JSON responses before decoding them into Strings/JSON trees.
     * Worker listings and queue status are public remote input and must not be
     * allowed to consume unbounded memory on the device.
     */
    private fun InputStream.readUtf8(maxBytes: Int = MAX_JSON_RESPONSE_BYTES): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        var total = 0
        while (true) {
            val count = read(buffer)
            if (count < 0) break
            total += count
            require(total <= maxBytes) { "AI Horde response exceeds the SuperIA safety limit." }
            output.write(buffer, 0, count)
        }
        return output.toString(Charsets.UTF_8.name())
    }

    companion object {
        const val PROVIDER_ID = "ai-horde-community"
        const val ANONYMOUS_API_KEY = "0000000000"
        const val DEFAULT_API_BASE_URL = "https://aihorde.net/api/v2"
        const val DEFAULT_IMAGE_SIZE = 512
        const val MIN_IMAGE_SIZE = 256
        const val MAX_IMAGE_SIZE = 1024
        const val IMAGE_SIZE_STEP = 64
        const val DEFAULT_STEPS = 20
        const val DEFAULT_DENOISING_STRENGTH = 0.6
        const val MAX_SOURCE_ASSET_BYTES = 12 * 1024 * 1024
        const val MAX_SOURCE_IMAGE_BYTES = 5 * 1024 * 1024
        const val MAX_SOURCE_DIMENSION = 3_072
        const val MAX_SOURCE_IMAGE_PIXELS = 100_000_000L
        const val DEFAULT_CFG_SCALE = 7.5
        const val DEFAULT_POLL_SECONDS = 4
        const val MIN_POLL_SECONDS = 2
        const val MAX_POLL_SECONDS = 10
        const val DEFAULT_MAXIMUM_WAIT_MILLIS = 10 * 60 * 1_000L
        const val CONNECT_TIMEOUT_MILLIS = 20_000
        const val READ_TIMEOUT_MILLIS = 60_000
        const val MAX_IMAGE_BYTES = 12 * 1024 * 1024
        const val MAX_BASE64_IMAGE_CHARS = ((MAX_IMAGE_BYTES + 2) / 3) * 4 + 16
        const val MAX_JSON_RESPONSE_BYTES = MAX_BASE64_IMAGE_CHARS + 1 * 1024 * 1024
        const val MAX_WORKER_LIST_RESPONSE_BYTES = 2 * 1024 * 1024
    }
}

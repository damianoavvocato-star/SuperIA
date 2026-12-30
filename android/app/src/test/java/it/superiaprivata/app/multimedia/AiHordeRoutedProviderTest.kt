package it.superiaprivata.app.multimedia

import java.io.IOException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiHordeRoutedProviderTest {

    @Test
    fun mapsSuccessfulProviderResultToRoutingSuccess() = runBlocking {
        val expected = MediaAiExecutionResult(
            providerId = "test-horde",
            mode = MediaAiExecutionMode.ONLINE,
            outputs = listOf(
                MediaAiOutput(
                    mimeType = "image/png",
                    bytes = byteArrayOf(1, 2, 3),
                    width = 1,
                    height = 1
                )
            )
        )
        val routed = AiHordeRoutedProvider(FakeProvider(Result.success(expected)))

        val attempt = routed.executeSafely(request())

        assertTrue(attempt is MediaAiAttempt.Success)
        assertEquals(expected, (attempt as MediaAiAttempt.Success).result)
    }

    @Test
    fun classifiesNetworkFailureAsRetryable() = runBlocking {
        val routed = AiHordeRoutedProvider(
            FakeProvider(Result.failure(IOException("network unavailable")))
        )

        val attempt = routed.executeSafely(request())

        assertTrue(attempt is MediaAiAttempt.Failure)
        val failure = (attempt as MediaAiAttempt.Failure).failure
        assertEquals("test-horde", failure.providerId)
        assertTrue(failure.retryable)
        assertEquals(MediaAiAvailability.TEMPORARILY_UNAVAILABLE, failure.availability)
    }

    @Test
    fun retriesRateLimitAndServerErrorsButNotOtherClientErrors() = runBlocking {
        val rateLimited = AiHordeRoutedProvider(
            FakeProvider(Result.failure(AiHordeHttpException(429, "rate limited")))
        ).executeSafely(request())
        val serverError = AiHordeRoutedProvider(
            FakeProvider(Result.failure(AiHordeHttpException(503, "service unavailable")))
        ).executeSafely(request())
        val badRequest = AiHordeRoutedProvider(
            FakeProvider(Result.failure(AiHordeHttpException(400, "bad request")))
        ).executeSafely(request())
        val unauthorized = AiHordeRoutedProvider(
            FakeProvider(Result.failure(AiHordeHttpException(401, "unauthorized")))
        ).executeSafely(request())

        assertTrue((rateLimited as MediaAiAttempt.Failure).failure.retryable)
        assertTrue((serverError as MediaAiAttempt.Failure).failure.retryable)
        assertFalse((badRequest as MediaAiAttempt.Failure).failure.retryable)
        assertEquals(
            MediaAiAvailability.AUTHENTICATION_REQUIRED,
            (unauthorized as MediaAiAttempt.Failure).failure.availability
        )
    }

    @Test
    fun imageEditPayloadIncludesWebpSourceAndImg2ImgMode() {
        val request = MediaAiRequest(
            requestId = "image-edit-test",
            operation = MediaAiOperation.IMAGE_EDIT,
            prompt = "Make the sky warmer",
            inputAssetIds = listOf("source-asset"),
            userApprovedOnlineTransfer = true
        )
        val provider = AiHordeImageProvider(sourceAssetReader = { byteArrayOf(1) })

        val payload = provider.buildGenerationPayload(request, "d2VicA==")

        assertEquals("d2VicA==", payload.getString("source_image"))
        assertEquals("img2img", payload.getString("source_processing"))
        assertFalse(payload.getBoolean("shared"))
        assertEquals(
            AiHordeImageProvider.DEFAULT_DENOISING_STRENGTH,
            payload.getJSONObject("params").getDouble("denoising_strength"),
            0.0001
        )
        assertTrue(MediaAiOperation.IMAGE_EDIT in provider.descriptor.supportedOperations)
    }

    @Test
    fun fitsPhotoDimensionsWithoutSquaringPortraitOrLandscapeImages() {
        assertEquals(1024 to 768, AiHordeImageProvider().fitDimensions(4000, 3000))
        assertEquals(768 to 1024, AiHordeImageProvider().fitDimensions(3000, 4000))
        assertEquals(1024 to 576, AiHordeImageProvider().fitDimensions(1920, 1080))
        assertEquals(256 to 256, AiHordeImageProvider().fitDimensions(100, 100))
        assertEquals(512 to 256, AiHordeImageProvider().fitDimensions(200, 100))
        assertTrue(AiHordeImageProvider.MAX_SOURCE_IMAGE_PIXELS >= 50_000_000L)
    }

    @Test
    fun textToImagePayloadDoesNotContainSourceImage() {
        val request = MediaAiRequest(
            requestId = "text-image-test",
            operation = MediaAiOperation.TEXT_TO_IMAGE,
            prompt = "A quiet mountain lake",
            userApprovedOnlineTransfer = true
        )
        val payload = AiHordeImageProvider().buildGenerationPayload(request)

        assertFalse(payload.has("source_image"))
        assertFalse(payload.has("source_processing"))
        assertFalse(payload.getBoolean("shared"))
        assertFalse(MediaAiOperation.IMAGE_EDIT in AiHordeImageProvider().descriptor.supportedOperations)
    }

    @Test
    fun neverRetriesMissingConsent() = runBlocking {
        val routed = AiHordeRoutedProvider(
            FakeProvider(Result.failure(SecurityException("approval required")))
        )

        val attempt = routed.executeSafely(request(approved = false))

        assertTrue(attempt is MediaAiAttempt.Failure)
        val failure = (attempt as MediaAiAttempt.Failure).failure
        assertFalse(failure.retryable)
        assertEquals(MediaAiAvailability.DISABLED_BY_USER, failure.availability)
    }

    @Test
    fun unsupportedOperationIsNotRetried() = runBlocking {
        val routed = AiHordeRoutedProvider(
            FakeProvider(Result.failure(UnsupportedOperationException("not supported")))
        )

        val attempt = routed.executeSafely(request())

        assertTrue(attempt is MediaAiAttempt.Failure)
        val failure = (attempt as MediaAiAttempt.Failure).failure
        assertFalse(failure.retryable)
        assertEquals(MediaAiAvailability.NOT_SUPPORTED, failure.availability)
    }

    private fun request(approved: Boolean = true) = MediaAiRequest(
        requestId = "routing-test",
        operation = MediaAiOperation.TEXT_TO_IMAGE,
        prompt = "A quiet mountain lake",
        userApprovedOnlineTransfer = approved
    )

    private class FakeProvider(
        private val result: Result<MediaAiExecutionResult>
    ) : MediaAiProvider {
        override val descriptor = MediaAiProviderDescriptor(
            id = "test-horde",
            displayName = "Test provider",
            mode = MediaAiExecutionMode.ONLINE,
            supportedOperations = setOf(MediaAiOperation.TEXT_TO_IMAGE)
        )

        override suspend fun execute(request: MediaAiRequest): Result<MediaAiExecutionResult> =
            result
    }
}

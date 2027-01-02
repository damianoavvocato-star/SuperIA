package it.superiaprivata.app.multimedia

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiHordeImageProviderTest {
    private val provider = AiHordeImageProvider()

    private fun request(
        operation: MediaAiOperation = MediaAiOperation.TEXT_TO_IMAGE,
        approved: Boolean = false,
        inputAssets: List<String> = emptyList(),
        maskAssetId: String? = null
    ) = MediaAiRequest(
        requestId = "provider-test",
        operation = operation,
        prompt = "A quiet mountain lake at sunrise",
        inputAssetIds = inputAssets,
        maskAssetId = maskAssetId,
        userApprovedOnlineTransfer = approved
    )

    @Test
    fun descriptorAdvertisesOnlyCapabilitiesWithRequiredPhotoReader() {
        assertTrue(provider.descriptor.supports(MediaAiOperation.TEXT_TO_IMAGE))
        assertFalse(provider.descriptor.supports(MediaAiOperation.IMAGE_EDIT))
        assertFalse(provider.descriptor.supports(MediaAiOperation.OBJECT_REMOVE))

        val imageEditor = AiHordeImageProvider(sourceAssetReader = { byteArrayOf(1) })
        assertTrue(imageEditor.descriptor.supports(MediaAiOperation.IMAGE_EDIT))
        assertTrue(imageEditor.descriptor.supports(MediaAiOperation.IMAGE_VARIATION))
        assertFalse(imageEditor.descriptor.supports(MediaAiOperation.IMAGE_INPAINT))
        val maskedEditor = AiHordeImageProvider(
            sourceAssetReader = { byteArrayOf(1) },
            sourceMaskReader = { byteArrayOf(1) }
        )
        assertTrue(maskedEditor.descriptor.supports(MediaAiOperation.IMAGE_INPAINT))
    }

    @Test
    fun descriptorUsesAnonymousFreeCommunityMode() {
        assertEquals(MediaAiExecutionMode.ONLINE, provider.descriptor.mode)
        assertFalse(provider.descriptor.requiresUserAuthentication)
        assertEquals(
            AiHordeImageProvider.ANONYMOUS_API_KEY,
            "0000000000"
        )
    }

    @Test
    fun refusesOnlineRequestWithoutExplicitApprovalBeforeNetworkAccess() = runBlocking {
        val result = provider.execute(request(approved = false))

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is SecurityException)
    }

    @Test
    fun refusesImageEditWhenNoWorkspaceSourceResolverIsInjected() = runBlocking {
        val result = provider.execute(
            request(
                operation = MediaAiOperation.IMAGE_EDIT,
                approved = true,
                inputAssets = listOf("private-photo-asset")
            )
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun refusesSourceAssetsInsteadOfSilentlyIgnoringThem() = runBlocking {
        val result = provider.execute(
            request(approved = true, inputAssets = listOf("private-photo-asset"))
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun refusesInpaintingWhenEncryptedMaskReaderIsMissingBeforeNetworkAccess() = runBlocking {
        val result = provider.execute(
            request(
                operation = MediaAiOperation.IMAGE_INPAINT,
                approved = true,
                inputAssets = listOf("private-photo-asset"),
                maskAssetId = "mask-asset"
            )
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun inpaintingPayloadIncludesSourceMaskAndPaintingWorkerWhitelist() {
        val payload = provider.buildGenerationPayload(
            request(
                operation = MediaAiOperation.IMAGE_INPAINT,
                approved = true,
                inputAssets = listOf("private-photo-asset"),
                maskAssetId = "mask-asset"
            ),
            sourceImageBase64 = "c291cmNl",
            width = 768,
            height = 512,
            sourceMaskBase64 = "bWFzaw==",
            paintingWorkers = listOf("painting-worker-a", "painting-worker-b")
        )

        assertEquals("c291cmNl", payload.getString("source_image"))
        assertEquals("bWFzaw==", payload.getString("source_mask"))
        assertEquals("inpainting", payload.getString("source_processing"))
        assertFalse(payload.getBoolean("shared"))
        assertFalse(payload.getBoolean("worker_blacklist"))
        val workers = payload.getJSONArray("workers")
        assertEquals(2, workers.length())
        assertEquals("painting-worker-a", workers.getString(0))
        assertEquals("painting-worker-b", workers.getString(1))
    }

    @Test
    fun inpaintingPayloadRejectsMissingMaskOrCompatibleWorkers() {
        val error = runCatching {
            provider.buildGenerationPayload(
                request(
                    operation = MediaAiOperation.IMAGE_INPAINT,
                    approved = true,
                    inputAssets = listOf("private-photo-asset"),
                    maskAssetId = "mask-asset"
                ),
                sourceImageBase64 = "c291cmNl",
                width = 512,
                height = 512,
                sourceMaskBase64 = null,
                paintingWorkers = emptyList()
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }

    @Test
    fun textToImagePayloadDoesNotPublishToSharedGalleryAndKeepsSingleOutput() {
        val payload = provider.buildGenerationPayload(
            request(approved = true),
            width = 512,
            height = 512
        )

        assertEquals("A quiet mountain lake at sunrise", payload.getString("prompt"))
        assertFalse(payload.getBoolean("shared"))
        assertFalse(payload.getBoolean("nsfw"))
        assertTrue(payload.getBoolean("censor_nsfw"))
        assertEquals(1, payload.getJSONObject("params").getInt("n"))
        assertEquals(512, payload.getJSONObject("params").getInt("width"))
        assertEquals(512, payload.getJSONObject("params").getInt("height"))
        assertFalse(payload.has("source_image"))
        assertFalse(payload.has("source_processing"))
    }

    @Test
    fun imageEditPayloadIncludesEncodedSourceAndImg2ImgProcessing() {
        val payload = provider.buildGenerationPayload(
            request(
                operation = MediaAiOperation.IMAGE_EDIT,
                approved = true,
                inputAssets = listOf("private-photo-asset")
            ),
            sourceImageBase64 = "d2VicC1ieXRlcw==",
            width = 768,
            height = 512
        )
        val params = payload.getJSONObject("params")

        assertEquals("d2VicC1ieXRlcw==", payload.getString("source_image"))
        assertEquals("img2img", payload.getString("source_processing"))
        assertEquals(0.6, params.getDouble("denoising_strength"), 0.0001)
        assertEquals(768, params.getInt("width"))
        assertEquals(512, params.getInt("height"))
        assertFalse(payload.getBoolean("shared"))
    }

    @Test
    fun imageEditPayloadRejectsMissingSourceImage() {
        val error = runCatching {
            provider.buildGenerationPayload(
                request(
                    operation = MediaAiOperation.IMAGE_EDIT,
                    approved = true,
                    inputAssets = listOf("private-photo-asset")
                )
            )
        }.exceptionOrNull()

        assertTrue(error is IllegalArgumentException)
    }


    @Test
    fun acceptsOnlyPlainHttpsImageUrls() {
        assertEquals(
            "https://images.example.org/generated.webp",
            provider.validatedImageUrl("https://images.example.org/generated.webp").toExternalForm()
        )
        for (unsafe in listOf(
            "http://images.example.org/generated.webp",
            "https://user:password@images.example.org/generated.webp",
            "https://images.example.org:8443/generated.webp",
            "not a url"
        )) {
            assertTrue(
                "Expected URL to be rejected: $unsafe",
                runCatching { provider.validatedImageUrl(unsafe) }.isFailure
            )
        }
    }

    @Test
    fun jsonResponseBoundCanContainMaximumAllowedBase64Image() {
        assertTrue(
            AiHordeImageProvider.MAX_JSON_RESPONSE_BYTES >
                AiHordeImageProvider.MAX_BASE64_IMAGE_CHARS
        )
        assertTrue(
            AiHordeImageProvider.MAX_JSON_RESPONSE_BYTES <=
                AiHordeImageProvider.MAX_BASE64_IMAGE_CHARS + 1024 * 1024
        )
    }
}

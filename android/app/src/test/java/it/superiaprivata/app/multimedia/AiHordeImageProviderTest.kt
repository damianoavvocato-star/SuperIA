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
    fun refusesMaskInsteadOfPretendingToPerformInpainting() = runBlocking {
        val result = provider.execute(
            request(approved = true, maskAssetId = "mask-asset")
        )

        assertTrue(result.isFailure)
        assertTrue(result.exceptionOrNull() is UnsupportedOperationException)
    }
}

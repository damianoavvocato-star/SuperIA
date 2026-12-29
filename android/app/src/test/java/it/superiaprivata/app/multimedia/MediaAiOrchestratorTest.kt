package it.superiaprivata.app.multimedia

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaAiOrchestratorTest {
    private fun descriptor(
        id: String,
        mode: MediaAiExecutionMode,
        availability: MediaAiAvailability = MediaAiAvailability.AVAILABLE
    ) = MediaAiProviderDescriptor(
        id = id,
        displayName = id,
        mode = mode,
        supportedOperations = setOf(MediaAiOperation.IMAGE_EDIT),
        availability = availability
    )

    private class FakeProvider(
        override val descriptor: MediaAiProviderDescriptor,
        private val response: MediaAiAttempt
    ) : RoutedMediaAiProvider {
        var calls: Int = 0
            private set

        override suspend fun executeSafely(request: MediaAiRequest): MediaAiAttempt {
            calls++
            return response
        }
    }

    private fun request(approvedOnline: Boolean = false) = MediaAiRequest(
        requestId = "test-request",
        operation = MediaAiOperation.IMAGE_EDIT,
        prompt = "Change the sky",
        inputAssetIds = listOf("asset-original"),
        userApprovedOnlineTransfer = approvedOnline
    )

    private fun success(provider: MediaAiProviderDescriptor) =
        MediaAiAttempt.Success(
            MediaAiExecutionResult(
                providerId = provider.id,
                mode = provider.mode,
                outputs = listOf(
                    MediaAiOutput(
                        mimeType = "image/png",
                        bytes = byteArrayOf(1, 2, 3),
                        width = 64,
                        height = 64
                    )
                )
            )
        )

    @Test
    fun onlineProviderIsNotCalledWithoutExplicitTransferApproval() = runBlocking {
        val onlineDescriptor = descriptor("online-free", MediaAiExecutionMode.ONLINE)
        val online = FakeProvider(onlineDescriptor, success(onlineDescriptor))
        val orchestrator = MediaAiOrchestrator(listOf(online))

        val result = orchestrator.execute(request(approvedOnline = false))

        assertTrue(result is MediaAiOrchestrationResult.NoCompatibleProvider)
        assertEquals(0, online.calls)
    }

    @Test
    fun localProviderCanRunWithoutOnlineApproval() = runBlocking {
        val localDescriptor = descriptor("local-engine", MediaAiExecutionMode.ON_DEVICE)
        val local = FakeProvider(localDescriptor, success(localDescriptor))
        val orchestrator = MediaAiOrchestrator(listOf(local))

        val result = orchestrator.execute(request())

        assertTrue(result is MediaAiOrchestrationResult.Success)
        assertEquals(1, local.calls)
    }

    @Test
    fun retryableOnlineFailureCanFallBackToLocalProvider() = runBlocking {
        val onlineDescriptor = descriptor("online-free", MediaAiExecutionMode.ONLINE)
        val localDescriptor = descriptor("local-engine", MediaAiExecutionMode.ON_DEVICE)
        val online = FakeProvider(
            onlineDescriptor,
            MediaAiAttempt.Failure(
                MediaAiProviderFailure(
                    providerId = onlineDescriptor.id,
                    availability = MediaAiAvailability.QUOTA_EXHAUSTED,
                    message = "Provider quota exhausted",
                    retryable = true
                )
            )
        )
        val local = FakeProvider(localDescriptor, success(localDescriptor))
        val orchestrator = MediaAiOrchestrator(listOf(online, local))

        val result = orchestrator.execute(
            request(approvedOnline = true),
            MediaAiRoutingPreferences(preferredMode = MediaAiExecutionMode.ONLINE)
        )

        assertTrue(result is MediaAiOrchestrationResult.Success)
        assertEquals(1, online.calls)
        assertEquals(1, local.calls)
    }

    @Test
    fun unavailableProviderIsFilteredBeforeExecution() = runBlocking {
        val unavailableDescriptor = descriptor(
            "offline-provider",
            MediaAiExecutionMode.ON_DEVICE,
            MediaAiAvailability.TEMPORARILY_UNAVAILABLE
        )
        val unavailable = FakeProvider(unavailableDescriptor, success(unavailableDescriptor))
        val orchestrator = MediaAiOrchestrator(listOf(unavailable))

        val result = orchestrator.execute(request())

        assertTrue(result is MediaAiOrchestrationResult.NoCompatibleProvider)
        assertEquals(0, unavailable.calls)
    }
}

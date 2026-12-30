package it.superiaprivata.app.multimedia

import android.content.Context
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaAiWorkspaceFlowInstrumentedTest {

    @Test
    fun approvedPhotoEditRoutesMockOutputAndPersistsItWithoutReplacingOriginal() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val workspaceId = UUID.randomUUID().toString()
        val repository = MediaWorkspaceRepository(context, workspaceId)
        val originalBytes = createPng(80, 60, 0xff336699.toInt())
        val generatedBytes = createPng(80, 60, 0xffcc8844.toInt())

        val original = repository.importGenerated(
            MediaAiOutput(
                mimeType = "image/png",
                bytes = originalBytes,
                width = 80,
                height = 60,
                providerOperationId = "fixture-original"
            )
        )
        val fakeProvider = FakeOnlineImageProvider(generatedBytes)
        val request = MediaAiRequest(
            requestId = UUID.randomUUID().toString(),
            operation = MediaAiOperation.IMAGE_EDIT,
            prompt = "Warm the colors",
            inputAssetIds = listOf(original.id),
            userApprovedOnlineTransfer = true
        )

        val routed = MediaAiOrchestrator(listOf(fakeProvider)).execute(request)
        assertTrue(routed is MediaAiOrchestrationResult.Success)
        val success = routed as MediaAiOrchestrationResult.Success
        val result = success.result
        assertEquals(listOf("instrumented-fake-online"), success.attemptedProviderIds)

        val generated = repository.importGenerated(result.outputs.single())
        val reopened = repository.list()

        assertEquals(2, reopened.size)
        assertEquals(MediaAssetSource.GENERATED, generated.source)
        assertArrayEquals(originalBytes, repository.openDecrypted(original.id).use { it.readBytes() })
        assertArrayEquals(generatedBytes, repository.openDecrypted(generated.id).use { it.readBytes() })
        assertTrue(reopened.any { it.id == original.id })
        assertTrue(reopened.any { it.id == generated.id })
    }

    @Test
    fun onlinePhotoEditIsNotRoutedWithoutExplicitApproval() = runBlocking {
        val provider = FakeOnlineImageProvider(byteArrayOf(1, 2, 3))
        val request = MediaAiRequest(
            requestId = UUID.randomUUID().toString(),
            operation = MediaAiOperation.IMAGE_EDIT,
            prompt = "Edit photo",
            inputAssetIds = listOf("source"),
            userApprovedOnlineTransfer = false
        )

        val result = MediaAiOrchestrator(listOf(provider)).execute(request)

        assertTrue(result is MediaAiOrchestrationResult.NoCompatibleProvider)
        assertEquals(0, provider.calls)
    }

    private fun createPng(width: Int, height: Int, color: Int): ByteArray {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        return try {
            bitmap.eraseColor(color)
            ByteArrayOutputStream().also {
                check(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }.toByteArray()
        } finally {
            bitmap.recycle()
        }
    }

    private class FakeOnlineImageProvider(
        private val outputBytes: ByteArray
    ) : RoutedMediaAiProvider {
        var calls: Int = 0
            private set

        override val descriptor = MediaAiProviderDescriptor(
            id = "instrumented-fake-online",
            displayName = "Instrumented fake online image provider",
            mode = MediaAiExecutionMode.ONLINE,
            supportedOperations = setOf(MediaAiOperation.IMAGE_EDIT)
        )

        override suspend fun executeSafely(request: MediaAiRequest): MediaAiAttempt {
            calls++
            return MediaAiAttempt.Success(
                MediaAiExecutionResult(
                    providerId = descriptor.id,
                    mode = descriptor.mode,
                    outputs = listOf(
                        MediaAiOutput(
                            mimeType = "image/png",
                            bytes = outputBytes,
                            width = 80,
                            height = 60,
                            providerOperationId = "mock-edit"
                        )
                    ),
                    modelLabel = "instrumented mock"
                )
            )
        }
    }
}

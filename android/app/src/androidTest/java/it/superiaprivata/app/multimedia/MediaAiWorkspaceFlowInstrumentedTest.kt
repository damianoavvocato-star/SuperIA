package it.superiaprivata.app.multimedia

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import androidx.test.core.app.ApplicationProvider
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import androidx.test.ext.junit.runners.AndroidJUnit4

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
    fun approvedInpaintingReadsEncryptedSourceAndMaskThenPersistsOutputAndCleansMask() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repository = MediaWorkspaceRepository(context, UUID.randomUUID().toString())
        val originalBytes = createPng(80, 60, 0xff336699.toInt())
        val generatedBytes = createPng(80, 60, 0xffcc8844.toInt())
        val original = repository.importGenerated(
            MediaAiOutput("image/png", originalBytes, 80, 60, "fixture-inpainting-source")
        )
        val maskBitmap = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888)
        val maskBytes = try {
            maskBitmap.eraseColor(android.graphics.Color.BLACK)
            Canvas(maskBitmap).drawRect(
                12f, 10f, 38f, 34f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE }
            )
            ByteArrayOutputStream().also {
                assertTrue(maskBitmap.compress(Bitmap.CompressFormat.PNG, 100, it))
            }.toByteArray()
        } finally {
            maskBitmap.recycle()
        }
        val maskBitmapForImport = Bitmap.createBitmap(80, 60, Bitmap.Config.ARGB_8888)
        val mask = try {
            val decoded = android.graphics.BitmapFactory.decodeByteArray(maskBytes, 0, maskBytes.size)
                ?: error("Unable to decode fixture mask")
            try {
                decoded.copy(Bitmap.Config.ARGB_8888, false)
            } finally {
                decoded.recycle()
            }
        } finally {
            maskBitmapForImport.recycle()
        }
        val savedMask = try { repository.importAiMask(mask) } finally { mask.recycle() }

        val fakeProvider = FakeOnlineImageProvider(
            outputBytes = generatedBytes,
            sourceAssetReader = repository::readImageForAi,
            sourceMaskReader = repository::readMaskForAi
        )
        val request = MediaAiRequest(
            requestId = UUID.randomUUID().toString(),
            operation = MediaAiOperation.IMAGE_INPAINT,
            prompt = "Replace the selected area with flowers",
            inputAssetIds = listOf(original.id),
            maskAssetId = savedMask.id,
            userApprovedOnlineTransfer = true
        )

        val routed = MediaAiOrchestrator(listOf(fakeProvider)).execute(request)
        assertTrue(routed is MediaAiOrchestrationResult.Success)
        val success = routed as MediaAiOrchestrationResult.Success
        assertEquals(listOf("instrumented-fake-online"), success.attemptedProviderIds)
        assertEquals(MediaAiOperation.IMAGE_INPAINT, fakeProvider.lastOperation)
        assertArrayEquals(originalBytes, fakeProvider.readSourceBytes)
        assertTrue(fakeProvider.readMaskBytes!!.isNotEmpty())

        val generated = repository.importGenerated(success.result.outputs.single())
        repository.deleteAsset(savedMask.id)

        assertEquals(2, repository.list().size)
        assertTrue(repository.list().any { it.id == original.id })
        assertTrue(repository.list().any { it.id == generated.id })
        assertTrue(repository.list(includeInternal = true).none { it.id == savedMask.id })
        assertArrayEquals(originalBytes, repository.openDecrypted(original.id).use { it.readBytes() })
        assertArrayEquals(generatedBytes, repository.openDecrypted(generated.id).use { it.readBytes() })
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
        private val outputBytes: ByteArray,
        private val sourceAssetReader: ((String) -> ByteArray)? = null,
        private val sourceMaskReader: ((String) -> ByteArray)? = null
    ) : RoutedMediaAiProvider {
        var calls: Int = 0
            private set
        var lastOperation: MediaAiOperation? = null
            private set
        var readSourceBytes: ByteArray? = null
            private set
        var readMaskBytes: ByteArray? = null
            private set

        override val descriptor = MediaAiProviderDescriptor(
            id = "instrumented-fake-online",
            displayName = "Instrumented fake online image provider",
            mode = MediaAiExecutionMode.ONLINE,
            supportedOperations = setOf(MediaAiOperation.IMAGE_EDIT, MediaAiOperation.IMAGE_INPAINT)
        )

        override suspend fun executeSafely(request: MediaAiRequest): MediaAiAttempt {
            calls++
            lastOperation = request.operation
            request.inputAssetIds.firstOrNull()?.let { id ->
                sourceAssetReader?.let { readSourceBytes = it(id) }
            }
            request.maskAssetId?.let { id ->
                sourceMaskReader?.let { readMaskBytes = it(id) }
            }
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

package it.superiaprivata.app.multimedia

import android.content.Context
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.UUID
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaWorkspaceRepositoryInstrumentedTest {
    private lateinit var context: Context
    private lateinit var mediaRoot: File

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        mediaRoot = File(context.filesDir, "media")
        mediaRoot.deleteRecursively()
        assertTrue(mediaRoot.mkdirs())
    }

    @Test
    fun workspacesHaveIndependentPrivateMediaDirectories() {
        val firstId = UUID.randomUUID().toString()
        val secondId = UUID.randomUUID().toString()
        val first = MediaWorkspaceRepository(context, firstId)
        val second = MediaWorkspaceRepository(context, secondId)

        assertTrue(first.list().isEmpty())
        assertTrue(second.list().isEmpty())
        first.deleteAll()

        assertFalse(File(mediaRoot, firstId).exists())
        assertTrue(File(mediaRoot, secondId).isDirectory)
    }

    @Test
    fun generatedImageIsEncryptedAndPersistedInWorkspace() {
        val workspaceId = UUID.randomUUID().toString()
        val repository = MediaWorkspaceRepository(context, workspaceId)
        val png = Base64.decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/Z8sAAAAASUVORK5CYII=",
            Base64.DEFAULT
        )
        val output = MediaAiOutput(
            mimeType = "image/png",
            bytes = png,
            width = 1,
            height = 1,
            providerOperationId = "test-generation"
        )

        val saved = repository.importGenerated(output)

        assertEquals(MediaAssetSource.GENERATED, saved.source)
        assertEquals("image/png", saved.mimeType)
        assertEquals(1, repository.list().size)
        assertArrayEquals(png, repository.openDecrypted(saved.id).use { it.readBytes() })
        assertArrayEquals(png, repository.readImageForAi(saved.id))
        assertTrue(File(context.filesDir, "editor-exports").listFiles().orEmpty().isEmpty())
    }

    @Test
    fun generatedImageImportRejectsUnreadableBytesBeforeCreatingStagingFiles() {
        val repository = MediaWorkspaceRepository(context, UUID.randomUUID().toString())
        val result = runCatching {
            repository.importGenerated(
                MediaAiOutput(
                    mimeType = "image/png",
                    bytes = byteArrayOf(1, 2, 3, 4),
                    width = 1,
                    height = 1
                )
            )
        }

        assertTrue(result.isFailure)
        assertTrue(repository.list().isEmpty())
        assertTrue(File(context.filesDir, "editor-exports").listFiles().orEmpty().isEmpty())
    }

    @Test
    fun generatedImageImportRejectsMimeAndDimensionMetadataMismatch() {
        val repository = MediaWorkspaceRepository(context, UUID.randomUUID().toString())
        val png = Base64.decode(
            "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mP8/x8AAwMCAO+/Z8sAAAAASUVORK5CYII=",
            Base64.DEFAULT
        )
        val wrongMime = runCatching {
            repository.importGenerated(
                MediaAiOutput(
                    mimeType = "image/jpeg",
                    bytes = png,
                    width = 1,
                    height = 1
                )
            )
        }
        val wrongDimensions = runCatching {
            repository.importGenerated(
                MediaAiOutput(
                    mimeType = "image/png",
                    bytes = png,
                    width = 2,
                    height = 1
                )
            )
        }

        assertTrue(wrongMime.isFailure)
        assertTrue(wrongDimensions.isFailure)
        assertTrue(repository.list().isEmpty())
        assertTrue(File(context.filesDir, "editor-exports").listFiles().orEmpty().isEmpty())
    }

    @Test
    fun encryptedWorkspacePhotoCanBePreparedForAiWithoutChangingOriginal() {
        val workspaceId = UUID.randomUUID().toString()
        val repository = MediaWorkspaceRepository(context, workspaceId)
        val bitmap = android.graphics.Bitmap.createBitmap(
            96, 64, android.graphics.Bitmap.Config.ARGB_8888
        )
        val png = try {
            bitmap.eraseColor(android.graphics.Color.rgb(90, 130, 170))
            java.io.ByteArrayOutputStream().also {
                assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
            }.toByteArray()
        } finally {
            bitmap.recycle()
        }
        val saved = repository.importGenerated(
            MediaAiOutput(
                mimeType = "image/png",
                bytes = png,
                width = 96,
                height = 64,
                providerOperationId = "workspace-ai-source-test"
            )
        )
        val provider = AiHordeImageProvider(sourceAssetReader = repository::readImageForAi)

        val sourceBytes = repository.readImageForAi(saved.id)
        val encoded = provider.encodeSourceImageAsWebp(sourceBytes)
        val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
        android.graphics.BitmapFactory.decodeByteArray(encoded, 0, encoded.size, bounds)

        assertEquals(96, bounds.outWidth)
        assertEquals(64, bounds.outHeight)
        assertEquals("WEBP", String(encoded, 8, 4, Charsets.US_ASCII))
        assertArrayEquals(png, repository.openDecrypted(saved.id).use { it.readBytes() })
        assertEquals(1, repository.list().size)
    }

    @Test
    fun inpaintingMaskIsEncryptedHiddenFromGalleryListAndReadableOnlyAsMask() {
        val repository = MediaWorkspaceRepository(context, UUID.randomUUID().toString())
        val bitmap = android.graphics.Bitmap.createBitmap(
            48, 32, android.graphics.Bitmap.Config.ARGB_8888
        )
        val png = try {
            bitmap.eraseColor(android.graphics.Color.BLACK)
            android.graphics.Canvas(bitmap).drawRect(
                8f, 6f, 24f, 20f,
                android.graphics.Paint().apply { color = android.graphics.Color.WHITE }
            )
            java.io.ByteArrayOutputStream().also {
                assertTrue(bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
            }.toByteArray()
        } finally {
            bitmap.recycle()
        }

        val mask = android.graphics.BitmapFactory.decodeByteArray(png, 0, png.size)
        val saved = try { repository.importAiMask(mask) } finally { mask.recycle() }

        assertEquals(MediaAssetSource.AI_MASK, saved.source)
        assertTrue(repository.list().isEmpty())
        assertEquals(1, repository.list(includeInternal = true).size)
        val encryptedMaskBytes = repository.readMaskForAi(saved.id)
        assertArrayEquals(encryptedMaskBytes, repository.openDecrypted(saved.id).use { it.readBytes() })
        val reopenedMask = android.graphics.BitmapFactory.decodeByteArray(
            encryptedMaskBytes, 0, encryptedMaskBytes.size
        )
        try {
            assertEquals(android.graphics.Color.WHITE, reopenedMask.getPixel(12, 10))
            assertEquals(android.graphics.Color.BLACK, reopenedMask.getPixel(40, 28))
        } finally {
            reopenedMask.recycle()
            encryptedMaskBytes.fill(0)
        }
        assertTrue(runCatching { repository.readImageForAi(saved.id) }.isFailure)
    }

    @Test
    fun deleteAssetRemovesOnlySelectedInternalMaskAndKeepsOtherWorkspaceAssets() {
        val repository = MediaWorkspaceRepository(context, UUID.randomUUID().toString())
        val bitmap = android.graphics.Bitmap.createBitmap(
            8, 8, android.graphics.Bitmap.Config.ARGB_8888
        )
        val mask = try {
            bitmap.eraseColor(android.graphics.Color.WHITE)
            bitmap
        } catch (error: Exception) {
            bitmap.recycle()
            throw error
        }
        val savedMask = try { repository.importAiMask(mask) } finally { mask.recycle() }
        val otherBitmap = android.graphics.Bitmap.createBitmap(
            8, 8, android.graphics.Bitmap.Config.ARGB_8888
        )
        val otherImage = try {
            otherBitmap.eraseColor(android.graphics.Color.BLUE)
            java.io.ByteArrayOutputStream().also {
                assertTrue(otherBitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it))
            }.toByteArray()
        } finally {
            otherBitmap.recycle()
        }
        val savedImage = repository.importGenerated(
            MediaAiOutput("image/png", otherImage, 8, 8)
        )

        repository.deleteAsset(savedMask.id)

        assertTrue(repository.list().any { it.id == savedImage.id })
        assertFalse(repository.list(includeInternal = true).any { it.id == savedMask.id })
        assertArrayEquals(otherImage, repository.openDecrypted(savedImage.id).use { it.readBytes() })
        repository.deleteAsset(savedMask.id)
        assertTrue(repository.list().any { it.id == savedImage.id })
    }

    @Test
    fun cleanupRefusesUnknownFilesAndPreservesThem() {
        val workspaceId = UUID.randomUUID().toString()
        val repository = MediaWorkspaceRepository(context, workspaceId)
        val unknown = File(mediaRoot, "$workspaceId/keep.tmp").apply { writeText("preserve") }

        val result = runCatching { repository.deleteAll() }

        assertTrue(result.isFailure)
        assertEquals("preserve", unknown.readText())
        assertTrue(unknown.parentFile!!.isDirectory)
    }

    @Test
    fun cleanupRemovesOnlyWorkspaceOwnedEncryptedArchives() {
        val workspaceId = UUID.randomUUID().toString()
        val otherWorkspaceId = UUID.randomUUID().toString()
        val repository = MediaWorkspaceRepository(context, workspaceId)
        val mediaArchive = File(mediaRoot, "$workspaceId/${UUID.randomUUID()}.media.enc")
            .apply { writeBytes(byteArrayOf(1, 2, 3)) }
        val metadataArchive = File(mediaRoot, "$workspaceId/${UUID.randomUUID()}.meta.enc")
            .apply { writeBytes(byteArrayOf(4, 5, 6)) }
        val backupArchive = File(mediaRoot, "$workspaceId/${UUID.randomUUID()}.media.enc.bak")
            .apply { writeBytes(byteArrayOf(9, 8, 7)) }
        val otherArchive = File(mediaRoot, "$otherWorkspaceId/${UUID.randomUUID()}.media.enc")
        assertTrue(otherArchive.parentFile!!.mkdirs())
        otherArchive.writeBytes(byteArrayOf(7, 8, 9))

        repository.deleteAll()

        assertFalse(mediaArchive.exists())
        assertFalse(metadataArchive.exists())
        assertFalse(backupArchive.exists())
        assertTrue(otherArchive.exists())
    }
}

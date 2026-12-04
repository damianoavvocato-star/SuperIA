package it.superiaprivata.app.multimedia

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import java.io.File
import java.util.UUID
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

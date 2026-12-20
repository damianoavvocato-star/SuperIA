package it.superiaprivata.app.multimedia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaAssetTest {
    @Test
    fun classifiesSupportedMediaByMimeType() {
        assertEquals(MediaKind.IMAGE, asset(mimeType = "image/jpeg").mediaKind)
        assertEquals(MediaKind.VIDEO, asset(mimeType = "video/mp4").mediaKind)
        assertEquals(MediaKind.AUDIO, asset(mimeType = "audio/mpeg").mediaKind)
        assertEquals(MediaKind.OTHER, asset(mimeType = "application/pdf").mediaKind)
    }

    @Test
    fun preservesWorkspaceOwnershipAndOrigin() {
        val media = asset(
            workspaceId = "project-42",
            source = MediaAssetSource.CAMERA,
            state = MediaAssetState.PROCESSING
        )

        assertEquals("project-42", media.workspaceId)
        assertEquals(MediaAssetSource.CAMERA, media.source)
        assertEquals(MediaAssetState.PROCESSING, media.state)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsFileSystemPathsInsteadOfContentUris() {
        asset(contentUri = "/sdcard/DCIM/photo.jpg")
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeFileSizes() {
        asset(sizeBytes = -1L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidMimeTypes() {
        asset(mimeType = "not-a-mime-type")
    }

    @Test
    fun supportsUnknownAndPositiveDurationMetadata() {
        assertNull(asset().durationMs)
        assertEquals(12_345L, asset(durationMs = 12_345L).durationMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsZeroDuration() {
        asset(durationMs = 0L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNegativeDuration() {
        asset(durationMs = -1L)
    }

    private fun asset(
        workspaceId: String = "chat-1",
        contentUri: String = "content://it.superiaprivata.app.media/item-1",
        mimeType: String = "image/jpeg",
        sizeBytes: Long = 1024L,
        source: MediaAssetSource = MediaAssetSource.PHOTO_PICKER,
        state: MediaAssetState = MediaAssetState.READY,
        durationMs: Long? = null
    ) = MediaAsset(
        id = "item-1",
        workspaceId = workspaceId,
        contentUri = contentUri,
        mimeType = mimeType,
        sizeBytes = sizeBytes,
        createdAtEpochMs = 1L,
        source = source,
        state = state,
        durationMs = durationMs
    )
}

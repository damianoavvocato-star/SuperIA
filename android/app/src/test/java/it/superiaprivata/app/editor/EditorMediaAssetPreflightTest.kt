package it.superiaprivata.app.editor

import it.superiaprivata.app.multimedia.MediaAsset
import it.superiaprivata.app.multimedia.MediaAssetSource
import it.superiaprivata.app.multimedia.MediaAssetState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EditorMediaAssetPreflightTest {
    private fun clip(
        id: String = "clip-1",
        assetId: String = "asset-1",
        kind: EditorMediaKind = EditorMediaKind.VIDEO,
        sourceStartMs: Long = 0L,
        durationMs: Long = 1_000L
    ) = EditorClip(id, assetId, kind, 0L, durationMs, sourceStartMs = sourceStartMs)

    private fun asset(
        id: String = "asset-1",
        workspaceId: String = "workspace-a",
        mime: String = "video/mp4",
        state: MediaAssetState = MediaAssetState.READY,
        durationMs: Long? = 2_000L
    ) = MediaAsset(
        id = id,
        workspaceId = workspaceId,
        contentUri = "content://media/$id",
        mimeType = mime,
        sizeBytes = 10L,
        createdAtEpochMs = 1L,
        source = MediaAssetSource.IMPORTED,
        state = state,
        durationMs = durationMs
    )

    @Test fun resolvesEachClipToItsReadyAsset() {
        val resolved = EditorMediaAssetPreflight.resolve(
            listOf(clip(), clip("clip-2", "asset-2", EditorMediaKind.IMAGE)),
            listOf(asset(), asset("asset-2", mime = "image/jpeg", durationMs = null))
        )
        assertEquals(setOf("clip-1", "clip-2"), resolved.keys)
        assertEquals("asset-2", resolved.getValue("clip-2").id)
    }

    @Test fun rejectsMissingAndDuplicateAssetIds() {
        assertThrows(IllegalArgumentException::class.java) {
            EditorMediaAssetPreflight.resolve(listOf(clip()), emptyList())
        }
        assertThrows(IllegalArgumentException::class.java) {
            EditorMediaAssetPreflight.resolve(listOf(clip()), listOf(asset(), asset()))
        }
    }

    @Test fun rejectsAssetsThatAreNotReady() {
        assertThrows(IllegalArgumentException::class.java) {
            EditorMediaAssetPreflight.resolve(
                listOf(clip()),
                listOf(asset(state = MediaAssetState.PROCESSING))
            )
        }
    }

    @Test fun rejectsMimeTypeThatDoesNotMatchClipKind() {
        assertThrows(IllegalArgumentException::class.java) {
            EditorMediaAssetPreflight.resolve(
                listOf(clip(kind = EditorMediaKind.VIDEO)),
                listOf(asset(mime = "image/jpeg"))
            )
        }
    }

    @Test fun rejectsAssetsFromDifferentChatWorkspaces() {
        assertThrows(IllegalArgumentException::class.java) {
            EditorMediaAssetPreflight.resolve(
                listOf(clip(), clip("clip-2", "asset-2", EditorMediaKind.AUDIO)),
                listOf(asset(), asset("asset-2", workspaceId = "workspace-b", mime = "audio/aac"))
            )
        }
    }

    @Test fun rejectsSourceRangesBeyondKnownMediaDuration() {
        assertThrows(IllegalArgumentException::class.java) {
            EditorMediaAssetPreflight.resolve(
                listOf(clip(sourceStartMs = 1_500L, durationMs = 1_000L)),
                listOf(asset(durationMs = 2_000L))
            )
        }
    }

    @Test fun rejectsNonzeroStillImageSourceOffset() {
        assertThrows(IllegalArgumentException::class.java) {
            EditorMediaAssetPreflight.resolve(
                listOf(clip(kind = EditorMediaKind.IMAGE, sourceStartMs = 10L)),
                listOf(asset(mime = "image/jpeg", durationMs = null))
            )
        }
    }
}

package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class EditorProjectTest {
    private fun clip(
        id: String = "clip-1",
        startMs: Long = 0L,
        durationMs: Long = 3_000L
    ) = EditorClip(
        id = id,
        assetId = "media-1",
        kind = EditorMediaKind.VIDEO,
        startMs = startMs,
        durationMs = durationMs
    )

    @Test
    fun projectDurationUsesLatestClipEndAcrossTracks() {
        val project = EditorProject(
            id = "project-1",
            name = "Test",
            tracks = listOf(
                EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(clip())),
                EditorTrack("audio", "Audio", EditorMediaKind.AUDIO,
                    listOf(clip("clip-2", startMs = 2_000L, durationMs = 4_000L)))
            )
        )
        assertEquals(6_000L, project.durationMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun projectRejectsDuplicateTrackIds() {
        EditorProject(
            id = "project-1",
            name = "Test",
            tracks = listOf(
                EditorTrack("same", "Video", EditorMediaKind.VIDEO),
                EditorTrack("same", "Audio", EditorMediaKind.AUDIO)
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun projectRejectsDuplicateClipIdsAcrossTracks() {
        EditorProject(
            id = "project-1",
            name = "Test",
            tracks = listOf(
                EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(clip())),
                EditorTrack("audio", "Audio", EditorMediaKind.AUDIO,
                    listOf(clip(id = "clip-1")))
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun clipRejectsUnsupportedTransition() {
        clip().copy(transitionAfter = "unknown")
    }

    @Test(expected = IllegalArgumentException::class)
    fun clipRejectsKeyframeOutsideClipDuration() {
        clip().copy(keyframes = listOf(
            EditorKeyframe(3_001L, EditorKeyframeProperty.OPACITY, 1.0)
        ))
    }

    @Test
    fun keyframeEvaluatorInterpolatesAndHoldsEdges() {
        val points = listOf(
            EditorKeyframe(0L, EditorKeyframeProperty.OPACITY, 0.0),
            EditorKeyframe(1_000L, EditorKeyframeProperty.OPACITY, 1.0)
        )
        assertEquals(0.0, EditorKeyframeEvaluator.valueAt(
            points, EditorKeyframeProperty.OPACITY, 0L)!!, 0.0001)
        assertEquals(0.5, EditorKeyframeEvaluator.valueAt(
            points, EditorKeyframeProperty.OPACITY, 500L)!!, 0.0001)
        assertEquals(1.0, EditorKeyframeEvaluator.valueAt(
            points, EditorKeyframeProperty.OPACITY, 2_000L)!!, 0.0001)
        assertNull(EditorKeyframeEvaluator.valueAt(
            points, EditorKeyframeProperty.SCALE, 500L))
    }
}

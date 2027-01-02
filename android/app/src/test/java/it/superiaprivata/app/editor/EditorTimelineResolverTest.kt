package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorTimelineResolverTest {
    private fun clip(
        id: String,
        kind: EditorMediaKind = EditorMediaKind.VIDEO,
        start: Long,
        duration: Long,
        sourceStart: Long = 0L,
        speed: Double = 1.0
    ) = EditorClip(
        id = id,
        assetId = "asset-$id",
        kind = kind,
        startMs = start,
        durationMs = duration,
        sourceStartMs = sourceStart,
        speed = speed
    )

    private fun project(vararg tracks: EditorTrack) = EditorProject(
        id = "resolver-project",
        name = "Resolver test",
        tracks = tracks.toList()
    )

    @Test
    fun resolvesClipAndSourcePositionWithSpeed() {
        val project = project(
            EditorTrack(
                "video", "Video", EditorMediaKind.VIDEO,
                listOf(clip("v1", start = 1_000L, duration = 4_000L, sourceStart = 500L, speed = 2.0))
            )
        )

        val resolved = EditorTimelineResolver.resolveAt(project, 2_250L)
        val active = resolved.activeClips.single()

        assertEquals("v1", active.clipId)
        assertEquals(1_250L, active.clipLocalPositionMs)
        assertEquals(3_000L, active.sourcePositionMs)
        assertFalse(resolved.isVisualGap)
    }

    @Test
    fun timelineGapHasNoActiveVisualClip() {
        val project = project(
            EditorTrack(
                "video", "Video", EditorMediaKind.VIDEO,
                listOf(clip("v1", start = 0L, duration = 1_000L))
            )
        )

        val resolved = EditorTimelineResolver.resolveAt(project, 1_500L)

        assertTrue(resolved.activeClips.isEmpty())
        assertTrue(resolved.isVisualGap)
    }

    @Test
    fun overlappingClipsRemainActiveTogether() {
        val project = project(
            EditorTrack(
                "video", "Video", EditorMediaKind.VIDEO,
                listOf(
                    clip("v1", start = 0L, duration = 3_000L),
                    clip("v2", start = 2_000L, duration = 3_000L)
                )
            )
        )

        val resolved = EditorTimelineResolver.resolveAt(project, 2_500L)

        assertEquals(listOf("v1", "v2"), resolved.activeClips.map { it.clipId })
    }

    @Test
    fun mutedTrackDoesNotContributeClips() {
        val project = project(
            EditorTrack(
                "video", "Video", EditorMediaKind.VIDEO,
                listOf(clip("v1", start = 0L, duration = 5_000L)),
                muted = true
            )
        )

        val resolved = EditorTimelineResolver.resolveAt(project, 500L)

        assertTrue(resolved.activeClips.isEmpty())
        assertFalse(resolved.isVisualGap)
    }

    @Test
    fun imageOnlyTrackReportsVisualGapsBeforeAndAfterTheImage() {
        val project = project(
            EditorTrack(
                "images", "Images", EditorMediaKind.IMAGE,
                listOf(clip("still", EditorMediaKind.IMAGE, start = 1_000L, duration = 2_000L))
            )
        )

        val before = EditorTimelineResolver.resolveAt(project, 500L)
        val during = EditorTimelineResolver.resolveAt(project, 1_500L)
        val after = EditorTimelineResolver.resolveAt(project, 3_000L)

        assertTrue(before.isVisualGap)
        assertFalse(during.isVisualGap)
        assertTrue(after.isVisualGap)
    }

    @Test
    fun visualClipKindIsRecognizedEvenWhenTrackLabelDiffers() {
        val project = project(
            EditorTrack(
                "mixed", "Mixed", EditorMediaKind.AUDIO,
                listOf(clip("visual", EditorMediaKind.VIDEO, start = 0L, duration = 1_000L))
            )
        )

        assertFalse(EditorTimelineResolver.resolveAt(project, 500L).isVisualGap)
        assertTrue(EditorTimelineResolver.resolveAt(project, 1_500L).isVisualGap)
    }

    @Test
    fun imageKeepsFixedSourcePositionWhileItsTimelineTimeAdvances() {
        val project = project(
            EditorTrack(
                "video", "Video", EditorMediaKind.VIDEO,
                listOf(clip("photo", EditorMediaKind.IMAGE, start = 0L, duration = 5_000L, sourceStart = 120L, speed = 2.0))
            )
        )

        val active = EditorTimelineResolver.resolveAt(project, 3_000L).activeClips.single()

        assertEquals(3_000L, active.clipLocalPositionMs)
        assertEquals(120L, active.sourcePositionMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeTimelinePositionIsRejected() {
        EditorTimelineResolver.resolveAt(project(), -1L)
    }
}

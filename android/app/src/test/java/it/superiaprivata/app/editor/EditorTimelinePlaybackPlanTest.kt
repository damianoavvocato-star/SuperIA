package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorTimelinePlaybackPlanTest {
    private fun clip(id: String, kind: EditorMediaKind = EditorMediaKind.VIDEO, start: Long, duration: Long, source: Long = 0L, speed: Double = 1.0) =
        EditorClip(id, "asset-$id", kind, start, duration, sourceStartMs = source, speed = speed)

    private fun project(vararg tracks: EditorTrack) =
        EditorProject("playback-plan", "Playback plan", tracks = tracks.toList())

    @Test
    fun partitionsTimelineAtEveryClipBoundaryAndPreservesGaps() {
        val project = project(
            EditorTrack("v", "Video", EditorMediaKind.VIDEO, listOf(
                clip("first", start = 0L, duration = 1_000L),
                clip("second", start = 2_000L, duration = 1_000L)
            ))
        )

        val plan = EditorTimelinePlaybackPlan.build(project)

        assertEquals(3_000L, plan.durationMs)
        assertEquals(listOf(0L to 1_000L, 1_000L to 2_000L, 2_000L to 3_000L),
            plan.segments.map { it.startMs to it.endMs })
        assertEquals("first", plan.segments[0].activeClips.single().clipId)
        assertTrue(plan.segments[1].isVisualGap)
        assertTrue(plan.segments[1].activeClips.isEmpty())
        assertEquals("second", plan.segments[2].activeClips.single().clipId)
    }

    @Test
    fun delayedFirstClipCreatesLeadingGapFromTimelineZero() {
        val project = project(
            EditorTrack("v", "Video", EditorMediaKind.VIDEO, listOf(
                clip("late", start = 2_500L, duration = 1_000L)
            ))
        )

        val plan = EditorTimelinePlaybackPlan.build(project)

        assertEquals(2_500L to 3_500L, plan.durationMs.let { plan.segments.last().startMs to it })
        assertEquals(0L, plan.segments.first().startMs)
        assertTrue(plan.segments.first().isVisualGap)
        assertTrue(plan.segmentAt(1_000L)!!.activeClips.isEmpty())
        assertEquals("late", plan.segmentAt(2_500L)!!.activeClips.single().clipId)
    }

    @Test
    fun overlappingClipsShareOneSegmentWithCorrectSourceOffsets() {
        val project = project(
            EditorTrack("v", "Video", EditorMediaKind.VIDEO, listOf(
                clip("a", start = 0L, duration = 3_000L, source = 100L, speed = 2.0),
                clip("b", start = 2_000L, duration = 2_000L, source = 500L)
            ))
        )

        val plan = EditorTimelinePlaybackPlan.build(project)
        val overlap = plan.segmentAt(2_500L)!!

        assertEquals(2_000L, overlap.startMs)
        assertEquals(3_000L, overlap.endMs)
        assertEquals(listOf("a", "b"), overlap.activeClips.map { it.clipId })
        // Positions are resolved at the segment start (2,000 ms), not at the lookup point (2,500 ms).
        assertEquals(listOf(4_100L, 500L), overlap.activeClips.map { it.sourcePositionMs })
    }

    @Test
    fun adjacentClipsSwitchAtHalfOpenBoundary() {
        val project = project(
            EditorTrack("v", "Video", EditorMediaKind.VIDEO, listOf(
                clip("a", start = 0L, duration = 1_000L),
                clip("b", start = 1_000L, duration = 1_000L)
            ))
        )

        val plan = EditorTimelinePlaybackPlan.build(project)

        assertEquals("b", plan.segmentAt(1_000L)!!.activeClips.single().clipId)
        assertNull(plan.segmentAt(2_000L))
    }

    @Test
    fun mutedTrackDoesNotExtendOrSplitPlaybackPlan() {
        val project = project(
            EditorTrack("v", "Video", EditorMediaKind.VIDEO, listOf(clip("v1", start = 0L, duration = 2_000L))),
            EditorTrack("muted", "Muted", EditorMediaKind.AUDIO, listOf(clip("a1", EditorMediaKind.AUDIO, start = 500L, duration = 9_000L)), muted = true)
        )

        val plan = EditorTimelinePlaybackPlan.build(project)

        assertEquals(2_000L, plan.durationMs)
        assertEquals(1, plan.segments.size)
        assertFalse(plan.segments.single().isVisualGap)
    }

    @Test
    fun emptyProjectProducesEmptyPlan() {
        val plan = EditorTimelinePlaybackPlan.build(project())

        assertEquals(0L, plan.durationMs)
        assertTrue(plan.segments.isEmpty())
        assertNull(plan.segmentAt(0L))
    }

    @Test(expected = IllegalArgumentException::class)
    fun negativeLookupPositionIsRejected() {
        EditorTimelinePlaybackPlan.build(project()).segmentAt(-1L)
    }
}

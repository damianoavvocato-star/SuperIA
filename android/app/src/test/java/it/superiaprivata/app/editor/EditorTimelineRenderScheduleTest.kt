package it.superiaprivata.app.editor

import org.junit.Assert.*
import org.junit.Test

class EditorTimelineRenderScheduleTest {
    private fun clip(
        id: String,
        kind: EditorMediaKind = EditorMediaKind.VIDEO,
        start: Long,
        duration: Long,
        transition: Long = 0L,
        keyframes: List<EditorKeyframe> = emptyList()
    ) = EditorClip(
        id = id,
        assetId = "asset-$id",
        kind = kind,
        startMs = start,
        durationMs = duration,
        transitionAfterMs = transition,
        keyframes = keyframes
    )

    private fun project(vararg tracks: EditorTrack) = EditorProject(
        id = "render-schedule-project",
        name = "Render schedule test",
        tracks = tracks.toList()
    )

    @Test
    fun partitionsAtClipBoundariesTransitionStartAndKeyframes() {
        val project = project(
            EditorTrack("base", "Base", EditorMediaKind.VIDEO, listOf(
                clip(
                    "base-clip",
                    start = 0,
                    duration = 3_000,
                    transition = 1_000,
                    keyframes = listOf(
                        EditorKeyframe(500, EditorKeyframeProperty.SCALE, 1.2),
                        EditorKeyframe(1_500, EditorKeyframeProperty.OPACITY, 0.5)
                    )
                )
            )),
            EditorTrack("overlay", "Overlay", EditorMediaKind.VIDEO, listOf(
                clip("overlay-clip", start = 1_000, duration = 3_000)
            ))
        )

        val schedule = EditorTimelineRenderSchedule.build(project)

        assertEquals(4_000L, schedule.durationMs)
        assertEquals(
            listOf(0L, 500L, 1_000L, 1_500L, 2_000L, 3_000L, 4_000L),
            listOf(schedule.segments.first().startMs) + schedule.segments.map { it.endMs }
        )
        val overlap = schedule.segmentAt(1_250)!!
        assertEquals(setOf("base-clip", "overlay-clip"), overlap.startInstructions.visualLayers.map { it.clipId }.toSet())
        assertEquals(2_000L, schedule.segmentAt(2_000)!!.startMs)
    }

    @Test
    fun preservesLeadingAndInternalVisualGapsAsSegments() {
        val project = project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("first", start = 1_000, duration = 1_000),
                clip("last", start = 3_000, duration = 1_000)
            ))
        )

        val schedule = EditorTimelineRenderSchedule.build(project)

        assertEquals(4_000L, schedule.durationMs)
        assertTrue(schedule.segmentAt(0)!!.startInstructions.isVisualGap)
        assertTrue(schedule.segmentAt(2_000)!!.startInstructions.isVisualGap)
        assertFalse(schedule.segmentAt(3_000)!!.startInstructions.isVisualGap)
    }

    @Test
    fun transitionProgressIsSampledAtSegmentEdges() {
        val project = project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("fade-out", start = 0, duration = 2_000, transition = 1_000)
            ))
        )

        val schedule = EditorTimelineRenderSchedule.build(project)
        val transitionSegment = schedule.segmentAt(1_000)!!
        val start = transitionSegment.startInstructions.visualLayers.single()
        val end = transitionSegment.endInstructions.visualLayers.single()

        assertEquals(0.0, start.outgoingTransitionProgress, 0.0001)
        assertTrue(end.outgoingTransitionProgress > 0.99)
        assertEquals("fade", start.outgoingTransition)
    }

    @Test
    fun samplesKeyframeValuesAtTheirTimelineBoundary() {
        val project = project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip(
                    "animated",
                    start = 500,
                    duration = 2_000,
                    keyframes = listOf(
                        EditorKeyframe(0, EditorKeyframeProperty.SCALE, 1.0),
                        EditorKeyframe(1_000, EditorKeyframeProperty.SCALE, 2.0)
                    )
                )
            ))
        )

        val schedule = EditorTimelineRenderSchedule.build(project)
        val atKeyframe = schedule.segmentAt(1_500)!!.startInstructions.visualLayers.single()

        assertEquals(2.0, atKeyframe.scale, 0.0001)
    }

    @Test
    fun mutedTracksDoNotExtendOrPopulateSchedule() {
        val project = project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("active", start = 0, duration = 1_000)
            )),
            EditorTrack("muted", "Muted", EditorMediaKind.VIDEO, listOf(
                clip("ignored", start = 0, duration = 9_000)
            ), muted = true)
        )

        val schedule = EditorTimelineRenderSchedule.build(project)

        assertEquals(1_000L, schedule.durationMs)
        assertTrue(schedule.segments.flatMap { it.startInstructions.visualLayers }
            .none { it.clipId == "ignored" })
    }

    @Test
    fun emptyProjectHasNoSegmentsAndNoDuration() {
        val schedule = EditorTimelineRenderSchedule.build(project())

        assertEquals(0L, schedule.durationMs)
        assertTrue(schedule.segments.isEmpty())
        assertNull(schedule.segmentAt(0))
    }
}

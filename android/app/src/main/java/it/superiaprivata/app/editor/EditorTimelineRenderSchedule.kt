package it.superiaprivata.app.editor

/**
 * Renderer-neutral schedule for a complete timeline.
 *
 * Segment boundaries are inserted at clip starts/ends, transition starts and
 * keyframe timestamps. The schedule preserves parallel active layers and gaps;
 * it is a deterministic render plan, not a decoder, compositor, audio mixer or
 * MP4 exporter.
 */
data class EditorTimelineRenderSegment(
    val startMs: Long,
    val endMs: Long,
    val startInstructions: EditorTimelineRenderInstructions,
    val endInstructions: EditorTimelineRenderInstructions
) {
    val durationMs: Long get() = endMs - startMs

    init {
        require(startMs >= 0L)
        require(endMs > startMs)
        require(startInstructions.positionMs == startMs)
        require(endInstructions.positionMs == endMs - 1L)
    }
}

data class EditorTimelineRenderSchedule(
    val projectId: String,
    val durationMs: Long,
    val segments: List<EditorTimelineRenderSegment>
) {
    init {
        require(projectId.isNotBlank())
        require(durationMs >= 0L)
        require(segments.zipWithNext().all { (left, right) -> left.endMs == right.startMs })
        require(segments.isEmpty() || segments.first().startMs == 0L)
        require(segments.isEmpty() || segments.last().endMs == durationMs)
        require(segments.all { it.endMs <= durationMs })
    }

    fun segmentAt(positionMs: Long): EditorTimelineRenderSegment? {
        require(positionMs >= 0L)
        if (positionMs >= durationMs) return null
        return segments.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs }
    }

    companion object {
        fun build(project: EditorProject): EditorTimelineRenderSchedule {
            val activeTracks = project.tracks.filterNot { it.muted }
            val activeClips = activeTracks.flatMap { it.clips }
            val duration = activeClips.maxOfOrNull { it.endMs } ?: 0L
            if (duration == 0L) return EditorTimelineRenderSchedule(project.id, 0L, emptyList())

            val boundaries = sortedSetOf(0L, duration)
            activeClips.forEach { clip ->
                boundaries += clip.startMs
                boundaries += clip.endMs
                if (clip.transitionAfterMs > 0L) {
                    boundaries += clip.endMs - clip.transitionAfterMs
                }
                clip.keyframes.forEach { keyframe ->
                    val timelineTime = Math.addExact(clip.startMs, keyframe.timeMs)
                    if (timelineTime in 0L..duration) boundaries += timelineTime
                }
            }

            val ordered = boundaries.toList()
            val segments = ordered.zipWithNext().mapNotNull { (start, end) ->
                if (end <= start) return@mapNotNull null
                EditorTimelineRenderSegment(
                    startMs = start,
                    endMs = end,
                    startInstructions = EditorTimelineRenderInstructionResolver.resolveAt(project, start),
                    endInstructions = EditorTimelineRenderInstructionResolver.resolveAt(project, end - 1L)
                )
            }
            return EditorTimelineRenderSchedule(project.id, duration, segments)
        }
    }
}

package it.superiaprivata.app.editor

/**
 * Immutable, renderer-neutral partition of the active timeline.
 *
 * Every segment spans a half-open interval during which the set of active clips
 * is constant. A renderer can use the resolved source positions at the segment
 * start and the clip speed to schedule decoding. This class does not render,
 * mix, composite, or seek a Media3 player.
 */
data class EditorTimelinePlaybackSegment(
    val startMs: Long,
    val endMs: Long,
    val activeClipsByTrack: Map<String, List<EditorResolvedClip>>,
    val isVisualGap: Boolean
) {
    val durationMs: Long get() = endMs - startMs
    val activeClips: List<EditorResolvedClip> get() = activeClipsByTrack.values.flatten()

    init {
        require(startMs >= 0L)
        require(endMs > startMs)
    }
}

data class EditorTimelinePlaybackPlan(
    val projectId: String,
    val durationMs: Long,
    val segments: List<EditorTimelinePlaybackSegment>
) {
    init {
        require(projectId.isNotBlank())
        require(durationMs >= 0L)
        require(segments.zipWithNext().all { (left, right) -> left.endMs == right.startMs })
        require(segments.all { it.endMs <= durationMs })
    }

    /** Returns the segment containing [positionMs], or null outside active timeline bounds. */
    fun segmentAt(positionMs: Long): EditorTimelinePlaybackSegment? {
        require(positionMs >= 0L) { "Timeline position cannot be negative" }
        if (positionMs >= durationMs) return null
        return segments.firstOrNull { positionMs >= it.startMs && positionMs < it.endMs }
    }

    companion object {
        fun build(project: EditorProject): EditorTimelinePlaybackPlan {
            val activeClips = project.tracks.filterNot { it.muted }.flatMap { it.clips }
            val boundaries = activeClips
                .flatMap { listOf(it.startMs, it.endMs) }
                .distinct()
                .sorted()
            if (boundaries.size < 2) {
                return EditorTimelinePlaybackPlan(project.id, 0L, emptyList())
            }

            val segments = boundaries.zipWithNext().mapNotNull { (start, end) ->
                if (end <= start) return@mapNotNull null
                val resolved = EditorTimelineResolver.resolveAt(project, start)
                EditorTimelinePlaybackSegment(
                    startMs = start,
                    endMs = end,
                    activeClipsByTrack = resolved.activeClipsByTrack,
                    isVisualGap = resolved.isVisualGap
                )
            }
            return EditorTimelinePlaybackPlan(
                projectId = project.id,
                durationMs = boundaries.last(),
                segments = segments
            )
        }
    }
}

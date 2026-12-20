package it.superiaprivata.app.editor

/**
 * Resolves which clips are active at a timeline timestamp and the corresponding
 * source timestamp. This is timeline math only; it does not decode or render media.
 */
data class EditorResolvedClip(
    val trackId: String,
    val clipId: String,
    val kind: EditorMediaKind,
    val timelinePositionMs: Long,
    val clipLocalPositionMs: Long,
    val sourcePositionMs: Long,
    val speed: Double
)

data class EditorTimelinePosition(
    val positionMs: Long,
    val activeClipsByTrack: Map<String, List<EditorResolvedClip>>,
    val isVisualGap: Boolean
) {
    val activeClips: List<EditorResolvedClip>
        get() = activeClipsByTrack.values.flatten()
}

object EditorTimelineResolver {
    /**
     * A clip is active on the half-open interval [startMs, endMs).
     * Overlapping clips remain active together; callers decide how to composite them.
     * Muted tracks are omitted. An empty visual result marks a genuine visual gap.
     */
    fun resolveAt(project: EditorProject, positionMs: Long): EditorTimelinePosition {
        require(positionMs >= 0L) { "Timeline position cannot be negative" }

        val activeByTrack = linkedMapOf<String, List<EditorResolvedClip>>()
        project.tracks.filterNot { it.muted }.forEach { track ->
            val active = track.clips.asSequence()
                .filter { positionMs >= it.startMs && positionMs < it.endMs }
                .sortedBy { it.startMs }
                .map { clip ->
                    val localPosition = positionMs - clip.startMs
                    val advancedSourcePosition = (localPosition.toDouble() * clip.speed)
                        .coerceAtMost(Long.MAX_VALUE.toDouble())
                        .toLong()
                    val sourcePosition = if (clip.kind == EditorMediaKind.IMAGE) {
                        clip.sourceStartMs
                    } else {
                        safeAdd(clip.sourceStartMs, advancedSourcePosition)
                    }
                    EditorResolvedClip(
                        trackId = track.id,
                        clipId = clip.id,
                        kind = clip.kind,
                        timelinePositionMs = positionMs,
                        clipLocalPositionMs = localPosition,
                        sourcePositionMs = sourcePosition,
                        speed = clip.speed
                    )
                }
                .toList()
            if (active.isNotEmpty()) activeByTrack[track.id] = active
        }

        // A visual track may contain either video or still-image clips.
        // Derive visual presence from clip media kinds, not only the track label.
        val hasVisualTrack = project.tracks
            .filterNot { it.muted }
            .any { track -> track.clips.any { it.kind == EditorMediaKind.VIDEO || it.kind == EditorMediaKind.IMAGE } }
        val hasActiveVisual = activeByTrack.values.flatten().any {
            it.kind == EditorMediaKind.VIDEO || it.kind == EditorMediaKind.IMAGE
        }

        return EditorTimelinePosition(
            positionMs = positionMs,
            activeClipsByTrack = activeByTrack,
            isVisualGap = hasVisualTrack && !hasActiveVisual
        )
    }

    private fun safeAdd(left: Long, right: Long): Long =
        if (Long.MAX_VALUE - left < right) Long.MAX_VALUE else left + right
}

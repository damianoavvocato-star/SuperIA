package it.superiaprivata.app.editor

/**
 * Resolves project-timeline subtitle cues against a clip-local Media3 timestamp.
 *
 * Media3 supplies the timestamp in microseconds relative to the edited item.
 * The clip's timeline start is added to resolve the project-wide cue interval.
 */
internal object EditorSubtitleTimeline {
    fun textAt(
        cues: List<EditorSubtitleCue>,
        clipStartMs: Long,
        presentationTimeUs: Long
    ): String {
        require(clipStartMs >= 0L) { "Clip start cannot be negative." }
        if (presentationTimeUs < 0L) return ""
        val projectTimeMs = Math.addExact(clipStartMs, presentationTimeUs / 1_000L)
        return cues.asSequence()
            .filter { projectTimeMs >= it.startMs && projectTimeMs < it.endMs }
            .sortedBy { it.startMs }
            .joinToString("\n") { it.text }
    }

    fun overlapsClip(
        cues: List<EditorSubtitleCue>,
        clipStartMs: Long,
        clipDurationMs: Long
    ): Boolean {
        require(clipStartMs >= 0L && clipDurationMs > 0L)
        val clipEndMs = Math.addExact(clipStartMs, clipDurationMs)
        return cues.any { it.startMs < clipEndMs && it.endMs > clipStartMs }
    }
}

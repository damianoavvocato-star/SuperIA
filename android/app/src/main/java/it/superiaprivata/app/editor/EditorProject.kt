package it.superiaprivata.app.editor

/**
 * Native SuperIA editing model, independently implemented from the migration
 * specification. It contains timeline metadata only; it does not render media.
 */
enum class EditorMediaKind { VIDEO, IMAGE, AUDIO, TEXT }
enum class EditorKeyframeProperty { POSITION_X, POSITION_Y, SCALE, ROTATION, OPACITY }

data class EditorKeyframe(
    val timeMs: Long,
    val property: EditorKeyframeProperty,
    val value: Double
) {
    init {
        require(timeMs >= 0L) { "Keyframe time cannot be negative" }
        require(value.isFinite()) { "Keyframe value must be finite" }
    }
}

data class EditorColorGrade(
    val exposure: Double = 0.0,
    val contrast: Double = 1.0,
    val saturation: Double = 1.0,
    val temperature: Double = 0.0,
    val tint: Double = 0.0,
    val highlights: Double = 0.0,
    val shadows: Double = 0.0
) {
    init {
        require(exposure in -5.0..5.0)
        require(contrast in 0.0..2.0)
        require(saturation in 0.0..2.0)
        require(temperature in -100.0..100.0)
        require(tint in -100.0..100.0)
        require(highlights in -1.0..1.0)
        require(shadows in -1.0..1.0)
    }
}

data class EditorClip(
    val id: String,
    /** ID of a media asset owned by the current SuperIA chat workspace. */
    val assetId: String,
    val kind: EditorMediaKind,
    val startMs: Long,
    val durationMs: Long,
    val sourceStartMs: Long = 0L,
    val title: String = "",
    val speed: Double = 1.0,
    val transitionAfterMs: Long = 0L,
    val transitionAfter: String = "fade",
    val keyframes: List<EditorKeyframe> = emptyList(),
    val colorGrade: EditorColorGrade = EditorColorGrade()
) {
    val endMs: Long get() = Math.addExact(startMs, durationMs)

    init {
        require(id.isNotBlank()) { "Clip ID must not be blank" }
        require(assetId.isNotBlank()) { "Clip asset ID must not be blank" }
        require(startMs >= 0L && durationMs > 0L)
        require(sourceStartMs >= 0L)
        require(speed.isFinite() && speed in 0.25..4.0)
        require(transitionAfterMs in 0L..10_000L)
        require(transitionAfter in ALLOWED_TRANSITIONS)
        require(transitionAfterMs <= durationMs)
        require(keyframes.all { it.timeMs <= durationMs }) {
            "Keyframes must be within the clip duration"
        }
    }

    companion object {
        val ALLOWED_TRANSITIONS = setOf(
            "fade", "wipeleft", "wiperight", "slideleft", "slideright",
            "circleopen", "circleclose", "dissolve"
        )
    }
}

data class EditorTrack(
    val id: String,
    val name: String,
    val kind: EditorMediaKind,
    val clips: List<EditorClip> = emptyList(),
    val muted: Boolean = false,
    val locked: Boolean = false
) {
    init {
        require(id.isNotBlank())
        require(name.isNotBlank())
        require(clips.map { it.id }.distinct().size == clips.size) {
            "Clip IDs must be unique within a track"
        }
    }
}

data class EditorProject(
    val id: String,
    val name: String,
    val width: Int = 1080,
    val height: Int = 1920,
    val fps: Int = 30,
    val tracks: List<EditorTrack> = emptyList(),
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    /** Imported/generated subtitle cues, stored as editable project metadata. */
    val subtitles: List<EditorSubtitleCue> = emptyList()
) {
    init {
        require(id.isNotBlank() && name.isNotBlank())
        require(schemaVersion == CURRENT_SCHEMA_VERSION) {
            "Unsupported editor project schema version: $schemaVersion"
        }
        require(width in 1..16_384 && height in 1..16_384)
        require(fps in 1..120)
        require(tracks.map { it.id }.distinct().size == tracks.size) {
            "Track IDs must be unique"
        }
        val allClipIds = tracks.flatMap { it.clips }.map { it.id }
        require(allClipIds.distinct().size == allClipIds.size) {
            "Clip IDs must be unique across the project"
        }
        require(subtitles.map { it.id }.distinct().size == subtitles.size) {
            "Subtitle cue IDs must be unique within the project"
        }
        require(subtitles.zipWithNext().all { (a, b) -> b.startMs >= a.startMs }) {
            "Subtitle cues must be ordered by start time"
        }
    }

    val durationMs: Long
        get() = tracks.flatMap { it.clips }.maxOfOrNull { it.endMs } ?: 0L

    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
    }
}

/** Linear clip-local interpolation; duplicate timestamps use the last input point. */
object EditorKeyframeEvaluator {
    fun valueAt(
        keyframes: List<EditorKeyframe>,
        property: EditorKeyframeProperty,
        timeMs: Long
    ): Double? {
        require(timeMs >= 0L)
        val points = keyframes.filter { it.property == property }
            .sortedBy { it.timeMs }
            .fold(mutableListOf<EditorKeyframe>()) { result, point ->
                if (result.lastOrNull()?.timeMs == point.timeMs) {
                    result[result.lastIndex] = point
                } else {
                    result += point
                }
                result
            }
        if (points.isEmpty()) return null
        if (timeMs <= points.first().timeMs) return points.first().value
        if (timeMs >= points.last().timeMs) return points.last().value

        for (index in 1 until points.size) {
            val right = points[index]
            if (timeMs <= right.timeMs) {
                val left = points[index - 1]
                val fraction = (timeMs - left.timeMs).toDouble() /
                    (right.timeMs - left.timeMs).toDouble()
                return left.value + (right.value - left.value) * fraction
            }
        }
        return points.last().value
    }
}

package it.superiaprivata.app.editor

/**
 * Pure editing operations for the timeline model. These operations only update
 * project metadata; media bytes are not modified and no rendering is performed.
 */
object EditorProjectEditor {
    fun moveClip(
        project: EditorProject,
        clipId: String,
        newStartMs: Long
    ): EditorProject {
        require(newStartMs >= 0L) { "La posizione non può essere negativa." }
        val (trackIndex, clipIndex, track, clip) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        val updated = clip.copy(startMs = newStartMs)
        return replaceClip(project, trackIndex, clipIndex, updated)
    }

    fun trimClipStart(
        project: EditorProject,
        clipId: String,
        newStartMs: Long
    ): EditorProject {
        require(newStartMs >= 0L) { "L'inizio non può essere negativo." }
        val (trackIndex, clipIndex, track, clip) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        val delta = newStartMs - clip.startMs
        require(delta >= 0L) { "Per estendere la clip usare un'operazione dedicata." }
        require(delta < clip.durationMs) { "Il taglio eliminerebbe tutta la clip." }
        val sourceDelta = (delta.toDouble() * clip.speed).toLong()
        val updated = clip.copy(
            startMs = newStartMs,
            durationMs = clip.durationMs - delta,
            sourceStartMs = Math.addExact(clip.sourceStartMs, sourceDelta),
            keyframes = clip.keyframes.mapNotNull { keyframe ->
                if (keyframe.timeMs < delta) null
                else keyframe.copy(timeMs = keyframe.timeMs - delta)
            }
        )
        return replaceClip(project, trackIndex, clipIndex, updated)
    }

    fun trimClipEnd(
        project: EditorProject,
        clipId: String,
        newEndMs: Long
    ): EditorProject {
        val (trackIndex, clipIndex, track, clip) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        require(newEndMs > clip.startMs) { "La clip deve mantenere una durata positiva." }
        require(newEndMs <= clip.endMs) { "Per estendere la clip usare un'operazione dedicata." }
        val newDuration = newEndMs - clip.startMs
        val updated = clip.copy(
            durationMs = newDuration,
            transitionAfterMs = minOf(clip.transitionAfterMs, newDuration),
            keyframes = clip.keyframes.filter { it.timeMs <= newDuration }
        )
        return replaceClip(project, trackIndex, clipIndex, updated)
    }

    fun splitClip(
        project: EditorProject,
        clipId: String,
        splitAtMs: Long,
        rightClipId: String
    ): EditorProject {
        require(rightClipId.isNotBlank()) { "L'ID della nuova clip è obbligatorio." }
        require(project.tracks.flatMap { it.clips }.none { it.id == rightClipId }) {
            "Esiste già una clip con questo ID."
        }
        val (trackIndex, clipIndex, track, clip) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        require(splitAtMs > clip.startMs && splitAtMs < clip.endMs) {
            "Il punto di divisione deve essere interno alla clip."
        }
        val leftDuration = splitAtMs - clip.startMs
        val rightDuration = clip.durationMs - leftDuration
        val sourceDelta = (leftDuration.toDouble() * clip.speed).toLong()
        val left = clip.copy(
            durationMs = leftDuration,
            transitionAfterMs = 0L,
            keyframes = clip.keyframes.filter { it.timeMs < leftDuration }
        )
        val right = clip.copy(
            id = rightClipId,
            startMs = splitAtMs,
            durationMs = rightDuration,
            sourceStartMs = Math.addExact(clip.sourceStartMs, sourceDelta),
            transitionAfterMs = clip.transitionAfterMs.coerceAtMost(rightDuration),
            keyframes = clip.keyframes.mapNotNull { keyframe ->
                if (keyframe.timeMs < leftDuration) null
                else keyframe.copy(timeMs = keyframe.timeMs - leftDuration)
            }
        )
        val clips = track.clips.toMutableList().apply {
            this[clipIndex] = left
            add(clipIndex + 1, right)
        }
        return replaceTrack(project, trackIndex, track.copy(clips = clips))
    }

    fun removeClip(project: EditorProject, clipId: String): EditorProject {
        val (trackIndex, _, track, _) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        return replaceTrack(
            project,
            trackIndex,
            track.copy(clips = track.clips.filterNot { it.id == clipId })
        )
    }

    /** Set the transition to the following clip, clamping values to model limits. */
    fun setTransitionAfter(
        project: EditorProject,
        clipId: String,
        durationMs: Long,
        type: String = "fade"
    ): EditorProject {
        val (trackIndex, clipIndex, track, clip) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        val safeType = type.takeIf { it in EditorClip.ALLOWED_TRANSITIONS } ?: "fade"
        val safeDuration = durationMs.coerceIn(0L, minOf(10_000L, clip.durationMs))
        return replaceClip(
            project, trackIndex, clipIndex,
            clip.copy(transitionAfterMs = safeDuration, transitionAfter = safeType)
        )
    }

    /** Duplicate a clip while preserving its edit metadata and using a fresh ID. */
    fun duplicateClip(
        project: EditorProject,
        clipId: String,
        newClipId: String,
        offsetMs: Long = 0L
    ): EditorProject {
        require(newClipId.isNotBlank()) { "L'ID della copia è obbligatorio." }
        require(project.tracks.flatMap { it.clips }.none { it.id == newClipId }) {
            "Esiste già una clip con questo ID."
        }
        val (trackIndex, _, track, source) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        val requestedStart = try {
            Math.addExact(source.startMs, offsetMs)
        } catch (_: ArithmeticException) {
            if (offsetMs >= 0L) Long.MAX_VALUE else Long.MIN_VALUE
        }
        val safeStart = requestedStart.coerceIn(0L, Long.MAX_VALUE - source.durationMs)
        val duplicate = source.copy(
            id = newClipId,
            startMs = safeStart,
            title = if (source.title.isBlank()) "Copia" else "${source.title} (copia)"
        )
        val clips = (track.clips + duplicate).sortedBy { it.startMs }
        return replaceTrack(project, trackIndex, track.copy(clips = clips))
    }

    /** Delete a clip; ripple mode shifts later clips left on the same track. */
    fun deleteClip(
        project: EditorProject,
        clipId: String,
        ripple: Boolean = false
    ): EditorProject {
        val (trackIndex, _, track, target) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        val clips = track.clips.filterNot { it.id == clipId }.map { clip ->
            if (ripple && clip.startMs >= target.endMs) {
                clip.copy(startMs = (clip.startMs - target.durationMs).coerceAtLeast(0L))
            } else clip
        }.sortedBy { it.startMs }
        return replaceTrack(project, trackIndex, track.copy(clips = clips))
    }

    /** Add a clip to an unlocked track, rejecting duplicate project-wide IDs. */
    fun addClip(
        project: EditorProject,
        trackId: String,
        clip: EditorClip
    ): EditorProject {
        require(project.tracks.flatMap { it.clips }.none { it.id == clip.id }) {
            "Esiste già una clip con questo ID."
        }
        val (trackIndex, track) = locateTrack(project, trackId)
        require(!track.locked) { "La traccia è bloccata." }
        return replaceTrack(
            project, trackIndex,
            track.copy(clips = (track.clips + clip).sortedBy { it.startMs })
        )
    }

    fun setClipColorGrade(
        project: EditorProject,
        clipId: String,
        colorGrade: EditorColorGrade
    ): EditorProject {
        val (trackIndex, clipIndex, track, clip) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        return replaceClip(project, trackIndex, clipIndex, clip.copy(colorGrade = colorGrade))
    }

    /** Add or replace the keyframe for the same property and timestamp. */
    fun setClipKeyframe(
        project: EditorProject,
        clipId: String,
        keyframe: EditorKeyframe
    ): EditorProject {
        val (trackIndex, clipIndex, track, clip) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        require(keyframe.timeMs <= clip.durationMs) { "Il keyframe supera la durata della clip." }
        val points = (clip.keyframes.filterNot {
            it.property == keyframe.property && it.timeMs == keyframe.timeMs
        } + keyframe).sortedWith(compareBy<EditorKeyframe> { it.timeMs }.thenBy { it.property.name })
        return replaceClip(project, trackIndex, clipIndex, clip.copy(keyframes = points))
    }

    fun removeClipKeyframe(
        project: EditorProject,
        clipId: String,
        timeMs: Long,
        property: EditorKeyframeProperty
    ): EditorProject {
        require(timeMs >= 0L)
        val (trackIndex, clipIndex, track, clip) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        val points = clip.keyframes.filterNot { it.timeMs == timeMs && it.property == property }
        return replaceClip(project, trackIndex, clipIndex, clip.copy(keyframes = points))
    }

    fun setTrackMuted(project: EditorProject, trackId: String, muted: Boolean): EditorProject {
        val (trackIndex, track) = locateTrack(project, trackId)
        return replaceTrack(project, trackIndex, track.copy(muted = muted))
    }

    fun setTrackLocked(project: EditorProject, trackId: String, locked: Boolean): EditorProject {
        val (trackIndex, track) = locateTrack(project, trackId)
        return replaceTrack(project, trackIndex, track.copy(locked = locked))
    }

    fun setClipSpeed(project: EditorProject, clipId: String, speed: Double): EditorProject {
        val (trackIndex, clipIndex, track, clip) = locate(project, clipId)
        require(!track.locked) { "La traccia è bloccata." }
        val safeSpeed = if (speed.isFinite()) speed.coerceIn(0.25, 4.0) else 1.0
        return replaceClip(project, trackIndex, clipIndex, clip.copy(speed = safeSpeed))
    }

    private fun locateTrack(project: EditorProject, trackId: String): Pair<Int, EditorTrack> {
        require(trackId.isNotBlank())
        val index = project.tracks.indexOfFirst { it.id == trackId }
        require(index >= 0) { "Traccia non trovata: $trackId" }
        return index to project.tracks[index]
    }

    private data class Located(
        val trackIndex: Int,
        val clipIndex: Int,
        val track: EditorTrack,
        val clip: EditorClip
    )

    private fun locate(project: EditorProject, clipId: String): Located {
        require(clipId.isNotBlank())
        project.tracks.forEachIndexed { trackIndex, track ->
            val clipIndex = track.clips.indexOfFirst { it.id == clipId }
            if (clipIndex >= 0) {
                return Located(trackIndex, clipIndex, track, track.clips[clipIndex])
            }
        }
        throw IllegalArgumentException("Clip non trovata: $clipId")
    }

    private fun replaceClip(
        project: EditorProject,
        trackIndex: Int,
        clipIndex: Int,
        clip: EditorClip
    ): EditorProject {
        val track = project.tracks[trackIndex]
        val clips = track.clips.toMutableList().apply { this[clipIndex] = clip }
        return replaceTrack(project, trackIndex, track.copy(clips = clips))
    }

    private fun replaceTrack(
        project: EditorProject,
        trackIndex: Int,
        track: EditorTrack
    ): EditorProject {
        val tracks = project.tracks.toMutableList().apply { this[trackIndex] = track }
        return project.copy(tracks = tracks)
    }
}

/** In-memory undo/redo history for one editing session. */
class EditorHistory(initialProject: EditorProject) {
    private val undoStack = ArrayDeque<EditorProject>()
    private val redoStack = ArrayDeque<EditorProject>()

    var current: EditorProject = initialProject
        private set

    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun apply(operation: (EditorProject) -> EditorProject): EditorProject {
        val next = operation(current)
        if (next != current) {
            undoStack.addLast(current)
            current = next
            redoStack.clear()
        }
        return current
    }

    fun undo(): EditorProject {
        if (undoStack.isNotEmpty()) {
            redoStack.addLast(current)
            current = undoStack.removeLast()
        }
        return current
    }

    fun redo(): EditorProject {
        if (redoStack.isNotEmpty()) {
            undoStack.addLast(current)
            current = redoStack.removeLast()
        }
        return current
    }
}

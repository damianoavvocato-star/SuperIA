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
            keyframes = clip.keyframes.filter { it.timeMs <= leftDuration }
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

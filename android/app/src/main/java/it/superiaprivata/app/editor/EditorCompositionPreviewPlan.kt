package it.superiaprivata.app.editor

/**
 * Describes the safe subset that Media3 CompositionPlayer can preview today:
 * one gap-free visual sequence and at most one gap-free audio sequence.
 * Multi-layer compositing, transitions and per-clip effects remain explicitly unsupported.
 */
data class EditorCompositionPreviewPlan(
    val projectId: String,
    val durationMs: Long,
    val visualTrackId: String?,
    val visualClips: List<EditorClip>,
    val audioTrackId: String?,
    val audioClips: List<EditorClip>,
    val unsupportedReasons: List<String>
) {
    val isSupported: Boolean get() = unsupportedReasons.isEmpty() && visualClips.isNotEmpty()

    companion object {
        fun build(project: EditorProject): EditorCompositionPreviewPlan {
            val reasons = linkedSetOf<String>()
            val visualTracks = project.tracks.filter {
                !it.muted && it.kind == EditorMediaKind.VIDEO && it.clips.isNotEmpty()
            }
            val audioTracks = project.tracks.filter {
                !it.muted && it.kind == EditorMediaKind.AUDIO && it.clips.isNotEmpty()
            }
            if (visualTracks.size > 1) reasons += "La preview attuale supporta una sola traccia visiva."
            if (audioTracks.size > 1) reasons += "La preview attuale supporta una sola traccia audio."
            val visualTrack = visualTracks.singleOrNull()
            val audioTrack = audioTracks.singleOrNull()
            val visualClips = visualTrack?.clips.orEmpty().sortedWith(
                compareBy<EditorClip> { it.startMs }.thenBy { it.id }
            )
            val audioClips = audioTrack?.clips.orEmpty().sortedWith(
                compareBy<EditorClip> { it.startMs }.thenBy { it.id }
            )

            // Validate effects on every active track, even when the track count itself
            // already makes the preview unsupported. Never hide a second limitation.
            visualTracks.flatMap { it.clips }.forEach { clip ->
                if (clip.kind != EditorMediaKind.VIDEO && clip.kind != EditorMediaKind.IMAGE) {
                    reasons += "La traccia visiva contiene un elemento non supportato."
                }
                if (clip.speed != 1.0) reasons += "La variazione di velocità non è ancora supportata nella preview."
                if (clip.transitionAfterMs > 0L) reasons += "Le transizioni non sono ancora supportate nella preview."
                if (clip.keyframes.isNotEmpty() || clip.colorGrade != EditorColorGrade()) {
                    reasons += "Keyframe e regolazioni colore non sono ancora applicati nella preview."
                }
            }

            if (visualClips.isEmpty()) reasons += "Aggiungi almeno un video o una foto alla traccia visiva."
            var visualCursor = 0L
            visualClips.forEach { clip ->
                if (clip.startMs != visualCursor) {
                    reasons += if (clip.startMs > visualCursor) {
                        "Sono presenti intervalli vuoti nella traccia visiva."
                    } else {
                        "Sono presenti sovrapposizioni nella traccia visiva."
                    }
                }
                visualCursor = maxOf(visualCursor, clip.endMs)
            }

            audioTracks.flatMap { it.clips }.forEach { clip ->
                if (clip.kind != EditorMediaKind.AUDIO) reasons += "La traccia audio contiene un elemento non supportato."
                if (clip.speed != 1.0) reasons += "La variazione di velocità audio non è ancora supportata."
                if (clip.transitionAfterMs > 0L || clip.keyframes.isNotEmpty() || clip.colorGrade != EditorColorGrade()) {
                    reasons += "Effetti, transizioni e keyframe audio non sono ancora supportati nella preview."
                }
            }
            var audioCursor = 0L
            audioClips.forEach { clip ->
                if (clip.startMs != audioCursor) reasons += "La traccia audio deve essere continua e iniziare da zero: CompositionPlayer non supporta intervalli vuoti."
                audioCursor = maxOf(audioCursor, clip.endMs)
            }

            project.tracks.filterNot { it.muted }.flatMap { it.clips }
                .filter { it.kind == EditorMediaKind.TEXT }
                .forEach { reasons += "I livelli di testo non sono ancora supportati nella preview." }

            return EditorCompositionPreviewPlan(
                projectId = project.id,
                durationMs = project.durationMs,
                visualTrackId = visualTrack?.id,
                visualClips = visualClips,
                audioTrackId = audioTrack?.id,
                audioClips = audioClips,
                unsupportedReasons = reasons.toList()
            )
        }
    }
}

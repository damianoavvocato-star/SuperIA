package it.superiaprivata.app.editor

/** A gap-free visual sequence; different tracks may overlap each other. */
data class EditorCompositionPreviewTrackPlan(
    val trackId: String,
    val clips: List<EditorClip>,
    val durationMs: Long
)

/** Multiple continuous visual sequences and at most one continuous audio sequence. */
data class EditorCompositionPreviewPlan(
    val projectId: String,
    val durationMs: Long,
    val visualTracks: List<EditorCompositionPreviewTrackPlan>,
    val audioTrackId: String?,
    val audioClips: List<EditorClip>,
    val unsupportedReasons: List<String>
) {
    val isSupported: Boolean
        get() = unsupportedReasons.isEmpty() && visualTracks.isNotEmpty()
    val visualClips: List<EditorClip>
        get() = visualTracks.flatMap { it.clips }
    val visualTrackId: String?
        get() = visualTracks.singleOrNull()?.trackId

    companion object {
        fun build(project: EditorProject): EditorCompositionPreviewPlan {
            val reasons = linkedSetOf<String>()
            val visualTracks = project.tracks.filter { track ->
                !track.muted && track.clips.any {
                    it.kind == EditorMediaKind.VIDEO || it.kind == EditorMediaKind.IMAGE
                }
            }
            val audioTracks = project.tracks.filter { track ->
                !track.muted && track.clips.any { it.kind == EditorMediaKind.AUDIO }
            }
            if (audioTracks.size > 1) {
                reasons += "La preview attuale supporta una sola traccia audio."
            }

            fun validateSourceRange(clip: EditorClip) {
                if (clip.kind == EditorMediaKind.IMAGE && clip.sourceStartMs != 0L) {
                    reasons += "Il ritaglio temporale di una foto non è supportato: la posizione sorgente deve essere zero."
                }
                if (runCatching { Math.addExact(clip.sourceStartMs, clip.durationMs) }.isFailure) {
                    reasons += "Intervallo sorgente non valido: la durata supera i limiti consentiti."
                }
            }

            val visualPlans = visualTracks.map { track ->
                val clips = track.clips.sortedWith(
                    compareBy<EditorClip> { it.startMs }.thenBy { it.id }
                )
                var cursor = 0L
                clips.forEach { clip ->
                    if (clip.kind != EditorMediaKind.VIDEO && clip.kind != EditorMediaKind.IMAGE) {
                        reasons += "La traccia visiva contiene un elemento non supportato."
                    }
                    validateSourceRange(clip)
                    if (clip.speed != 1.0) reasons += "La variazione di velocità non è ancora supportata nella preview."
                    if (clip.transitionAfterMs > 0L) reasons += "Le transizioni non sono ancora supportate nella preview."
                    if (clip.keyframes.isNotEmpty() || clip.colorGrade != EditorColorGrade()) {
                        reasons += "Keyframe e regolazioni colore non sono ancora applicati nella preview."
                    }
                    if (clip.startMs != cursor) {
                        reasons += if (clip.startMs > cursor) {
                            "Sono presenti intervalli vuoti in una traccia visiva."
                        } else {
                            "Sono presenti sovrapposizioni nella stessa traccia visiva."
                        }
                    }
                    cursor = maxOf(cursor, runCatching { clip.endMs }.getOrElse {
                        reasons += "La durata di una traccia visiva supera i limiti consentiti."
                        cursor
                    })
                }
                EditorCompositionPreviewTrackPlan(track.id, clips, cursor)
            }

            val visualDuration = visualPlans.maxOfOrNull { it.durationMs } ?: 0L
            if (visualPlans.isEmpty()) reasons += "Aggiungi almeno un video o una foto a una traccia visiva."
            if (project.subtitles.isNotEmpty() && visualPlans.size > 1) {
                reasons += "I sottotitoli nella preview sono supportati solo con una traccia visiva."
            }
            if (project.subtitles.isNotEmpty() && visualPlans.any { track ->
                    track.clips.any { clip ->
                        clip.speed != 1.0 && EditorSubtitleTimeline.overlapsClip(
                            project.subtitles, clip.startMs, clip.durationMs
                        )
                    }
                }) {
                reasons += "I sottotitoli su clip con velocità variabile non sono supportati nella preview."
            }

            val audioTrack = audioTracks.singleOrNull()
            val audioClips = audioTrack?.clips.orEmpty().sortedWith(
                compareBy<EditorClip> { it.startMs }.thenBy { it.id }
            )
            audioTrack?.clips?.forEach { clip ->
                if (clip.kind != EditorMediaKind.AUDIO) reasons += "La traccia audio contiene un elemento non supportato."
                validateSourceRange(clip)
                if (clip.speed != 1.0) reasons += "La variazione di velocità audio non è ancora supportata."
                if (clip.transitionAfterMs > 0L || clip.keyframes.isNotEmpty() ||
                    clip.colorGrade != EditorColorGrade()
                ) {
                    reasons += "Effetti, transizioni e keyframe audio non sono ancora supportati nella preview."
                }
            }
            var audioCursor = 0L
            audioClips.forEach { clip ->
                if (clip.startMs != audioCursor) {
                    reasons += "La traccia audio deve essere continua e iniziare da zero: CompositionPlayer non supporta intervalli vuoti."
                }
                audioCursor = maxOf(audioCursor, runCatching { clip.endMs }.getOrElse {
                    reasons += "La durata della traccia audio supera i limiti consentiti."
                    audioCursor
                })
            }
            if (audioClips.isNotEmpty() && audioCursor > visualDuration) {
                reasons += "La traccia audio supera la durata complessiva delle tracce visive."
            }

            return EditorCompositionPreviewPlan(
                projectId = project.id,
                durationMs = visualDuration,
                visualTracks = visualPlans,
                audioTrackId = audioTrack?.id,
                audioClips = audioClips,
                unsupportedReasons = reasons.toList()
            )
        }
    }
}

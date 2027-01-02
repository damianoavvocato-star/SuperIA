package it.superiaprivata.app.editor

/**
 * Export-ready track plan for Media3 Transformer multi-sequence composition.
 *
 * Different tracks become independent sequences and can overlap each other.
 * Within each track, clips must form a continuous sequence starting at zero.
 * This avoids pretending that unsupported gaps, transitions or keyframes render.
 */
data class EditorMedia3TrackPlan(
    val trackId: String,
    val isVisual: Boolean,
    val clips: List<EditorClip>,
    val durationMs: Long
)

data class EditorMultiTrackCompositionPlan(
    val projectId: String,
    val visualDurationMs: Long,
    val tracks: List<EditorMedia3TrackPlan>,
    val unsupportedReasons: List<String>
) {
    val isSupported: Boolean
        get() = unsupportedReasons.isEmpty() && tracks.any { it.isVisual }

    val clips: List<EditorClip>
        get() = tracks.flatMap { it.clips }

    companion object {
        fun build(project: EditorProject): EditorMultiTrackCompositionPlan {
            val reasons = linkedSetOf<String>()
            val trackPlans = mutableListOf<EditorMedia3TrackPlan>()

            project.tracks.filterNot { it.muted }.forEach { track ->
                if (track.clips.isEmpty()) return@forEach

                val clips = track.clips.sortedWith(
                    compareBy<EditorClip> { it.startMs }.thenBy { it.id }
                )
                val kinds = clips.map { it.kind }.toSet()
                val hasVisual = kinds.any {
                    it == EditorMediaKind.VIDEO || it == EditorMediaKind.IMAGE
                }
                val hasAudio = EditorMediaKind.AUDIO in kinds
                val hasText = EditorMediaKind.TEXT in kinds

                if (hasText || (hasVisual && hasAudio) || (!hasVisual && !hasAudio)) {
                    reasons += "La traccia ${track.name} contiene tipi di media non combinabili in un'unica sequenza."
                    return@forEach
                }

                var cursor = 0L
                clips.forEach { clip ->
                    if (clip.kind == EditorMediaKind.TEXT) {
                        reasons += "I livelli di testo non sono ancora renderizzati nell'esportazione."
                    }
                    if (clip.startMs != cursor) {
                        reasons += if (clip.startMs > cursor) {
                            "La traccia ${track.name} contiene intervalli vuoti non ancora supportati."
                        } else {
                            "La traccia ${track.name} contiene clip sovrapposte: separale su tracce distinte."
                        }
                    }
                    cursor = maxOf(cursor, runCatching { clip.endMs }.getOrElse {
                        reasons += "La durata della traccia ${track.name} supera i limiti consentiti."
                        cursor
                    })
                    if (clip.kind == EditorMediaKind.IMAGE && clip.sourceStartMs != 0L) {
                        reasons += "Il ritaglio temporale delle fotografie non è supportato."
                    }
                    val sourceDurationMs = clip.durationMs.toDouble() * clip.speed
                    if (!sourceDurationMs.isFinite() || sourceDurationMs > Long.MAX_VALUE.toDouble() ||
                        runCatching {
                            Math.addExact(
                                clip.sourceStartMs,
                                if (clip.kind == EditorMediaKind.IMAGE) clip.durationMs else sourceDurationMs.toLong()
                            )
                        }.isFailure
                    ) {
                        reasons += "Intervallo sorgente non valido per la clip ${clip.id}."
                    }
                    if (clip.kind == EditorMediaKind.IMAGE && clip.speed != 1.0) {
                        reasons += "La variazione di velocità si applica solo a video e audio."
                    }
                    if (clip.transitionAfterMs > 0L) {
                        reasons += "Le transizioni non sono ancora applicate nell'esportazione."
                    }
                    val unsupportedKeyframes = clip.keyframes.filter { keyframe ->
                        keyframe.property != EditorKeyframeProperty.SCALE &&
                            keyframe.property != EditorKeyframeProperty.ROTATION &&
                            keyframe.property != EditorKeyframeProperty.POSITION_X &&
                            keyframe.property != EditorKeyframeProperty.POSITION_Y &&
                            keyframe.property != EditorKeyframeProperty.OPACITY
                    }
                    if (unsupportedKeyframes.isNotEmpty()) {
                        reasons += "I keyframe non supportati non sono ancora applicati nell'esportazione."
                    }
                    if (clip.keyframes.any { keyframe ->
                            (keyframe.property == EditorKeyframeProperty.OPACITY && keyframe.value !in 0.0..1.0) ||
                                (keyframe.property == EditorKeyframeProperty.SCALE && keyframe.value !in 0.1..10.0) ||
                                (keyframe.property == EditorKeyframeProperty.ROTATION && keyframe.value !in -3600.0..3600.0) ||
                                (keyframe.property == EditorKeyframeProperty.POSITION_X && kotlin.math.abs(keyframe.value) > project.width.toDouble()) ||
                                (keyframe.property == EditorKeyframeProperty.POSITION_Y && kotlin.math.abs(keyframe.value) > project.height.toDouble())
                        }) {
                        reasons += "Un keyframe di scala, rotazione o posizione supera i limiti sicuri di esportazione."
                    }
                    if (clip.colorGrade.highlights != 0.0 || clip.colorGrade.shadows != 0.0) {
                        reasons += "Le regolazioni selettive di alte luci e ombre richiedono ancora uno shader dedicato."
                    }
                }
                trackPlans += EditorMedia3TrackPlan(
                    trackId = track.id,
                    isVisual = hasVisual,
                    clips = clips,
                    durationMs = cursor
                )
            }

            val visualTracks = trackPlans.filter { it.isVisual }
            if (project.subtitles.isNotEmpty() && visualTracks.size > 1) {
                reasons += "I sottotitoli su più tracce video non sono ancora supportati: esportazione bloccata per evitare duplicazioni."
            }
            if (project.subtitles.isNotEmpty() && visualTracks.any { track ->
                    track.clips.any { clip ->
                        clip.speed != 1.0 && EditorSubtitleTimeline.overlapsClip(
                            project.subtitles, clip.startMs, clip.durationMs
                        )
                    }
                }) {
                reasons += "I sottotitoli su clip con velocità variabile non sono ancora supportati."
            }

            val visualDuration = visualTracks.maxOfOrNull { it.durationMs } ?: 0L
            if (trackPlans.none { it.isVisual }) {
                reasons += "Aggiungi almeno una traccia video o fotografica."
            }
            if (trackPlans.filterNot { it.isVisual }.any { it.durationMs > visualDuration }) {
                reasons += "Una traccia audio supera la durata complessiva delle tracce visive."
            }

            return EditorMultiTrackCompositionPlan(
                projectId = project.id,
                visualDurationMs = visualDuration,
                tracks = trackPlans,
                unsupportedReasons = reasons.toList()
            )
        }
    }
}

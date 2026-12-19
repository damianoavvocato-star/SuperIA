package it.superiaprivata.app.editor

/**
 * Renderer-facing instructions for one exact timeline position.
 *
 * These immutable values describe which video/image layers and audio sources
 * should be active. They deliberately do not claim to decode, composite, mix,
 * apply transitions, or export media; those tasks belong to a renderer.
 */
data class EditorVisualLayerInstruction(
    val trackId: String,
    val trackOrder: Int,
    val clipId: String,
    val assetId: String,
    val kind: EditorMediaKind,
    val sourcePositionMs: Long,
    val speed: Double,
    val positionX: Double,
    val positionY: Double,
    val scale: Double,
    val rotation: Double,
    val opacity: Double,
    val colorGrade: EditorColorGrade,
    val outgoingTransition: String?,
    val outgoingTransitionProgress: Double,
    val incomingTransition: String?,
    val incomingTransitionProgress: Double
)

data class EditorAudioLayerInstruction(
    val trackId: String,
    val trackOrder: Int,
    val clipId: String,
    val assetId: String,
    val sourcePositionMs: Long,
    val speed: Double
)

data class EditorTimelineRenderInstructions(
    val projectId: String,
    val positionMs: Long,
    val visualLayers: List<EditorVisualLayerInstruction>,
    val audioLayers: List<EditorAudioLayerInstruction>,
    val unsupportedClipIds: List<String>,
    val isVisualGap: Boolean
)

object EditorTimelineRenderInstructionResolver {
    fun resolveAt(project: EditorProject, positionMs: Long): EditorTimelineRenderInstructions {
        val resolved = EditorTimelineResolver.resolveAt(project, positionMs)
        val visualLayers = mutableListOf<EditorVisualLayerInstruction>()
        val audioLayers = mutableListOf<EditorAudioLayerInstruction>()
        val unsupported = mutableListOf<String>()

        project.tracks.forEachIndexed { trackOrder, track ->
            if (track.muted) return@forEachIndexed
            val active = resolved.activeClipsByTrack[track.id].orEmpty()
            active.forEach { position ->
                val clip = track.clips.first { it.id == position.clipId }
                when (clip.kind) {
                    EditorMediaKind.VIDEO, EditorMediaKind.IMAGE -> {
                        val local = position.clipLocalPositionMs
                        val transitionDuration = clip.transitionAfterMs
                        val transitionProgress = if (transitionDuration > 0L &&
                            local >= clip.durationMs - transitionDuration
                        ) {
                            ((local - (clip.durationMs - transitionDuration)).toDouble() /
                                transitionDuration.toDouble()).coerceIn(0.0, 1.0)
                        } else 0.0

                        // An incoming transition is paired only when the previous clip's
                        // declared overlap ends exactly where this clip begins.
                        val incoming = track.clips.asSequence()
                            .filter { previous ->
                                previous.id != clip.id &&
                                    (previous.kind == EditorMediaKind.VIDEO || previous.kind == EditorMediaKind.IMAGE) &&
                                    previous.transitionAfterMs > 0L &&
                                    previous.endMs > clip.startMs &&
                                    previous.endMs - previous.transitionAfterMs == clip.startMs
                            }
                            .maxByOrNull { it.startMs }
                        val incomingDuration = incoming?.transitionAfterMs ?: 0L
                        val incomingStart = incoming?.let { it.endMs - incomingDuration } ?: 0L
                        val incomingProgress = if (incomingDuration > 0L) {
                            ((position.timelinePositionMs - incomingStart).toDouble() /
                                incomingDuration.toDouble()).coerceIn(0.0, 1.0)
                        } else 0.0

                        fun keyframe(property: EditorKeyframeProperty, default: Double) =
                            EditorKeyframeEvaluator.valueAt(clip.keyframes, property, local) ?: default

                        visualLayers += EditorVisualLayerInstruction(
                            trackId = track.id,
                            trackOrder = trackOrder,
                            clipId = clip.id,
                            assetId = clip.assetId,
                            kind = clip.kind,
                            sourcePositionMs = position.sourcePositionMs,
                            speed = position.speed,
                            positionX = keyframe(EditorKeyframeProperty.POSITION_X, 0.0),
                            positionY = keyframe(EditorKeyframeProperty.POSITION_Y, 0.0),
                            scale = keyframe(EditorKeyframeProperty.SCALE, 1.0),
                            rotation = keyframe(EditorKeyframeProperty.ROTATION, 0.0),
                            opacity = keyframe(EditorKeyframeProperty.OPACITY, 1.0).coerceIn(0.0, 1.0),
                            colorGrade = clip.colorGrade,
                            outgoingTransition = clip.transitionAfter.takeIf { transitionDuration > 0L },
                            outgoingTransitionProgress = transitionProgress,
                            incomingTransition = incoming?.transitionAfter,
                            incomingTransitionProgress = incomingProgress
                        )
                    }
                    EditorMediaKind.AUDIO -> {
                        audioLayers += EditorAudioLayerInstruction(
                            trackId = track.id,
                            trackOrder = trackOrder,
                            clipId = clip.id,
                            assetId = clip.assetId,
                            sourcePositionMs = position.sourcePositionMs,
                            speed = position.speed
                        )
                    }
                    EditorMediaKind.TEXT -> unsupported += clip.id
                }
            }
        }

        return EditorTimelineRenderInstructions(
            projectId = project.id,
            positionMs = positionMs,
            visualLayers = visualLayers,
            audioLayers = audioLayers,
            unsupportedClipIds = unsupported,
            isVisualGap = resolved.isVisualGap
        )
    }
}

package it.superiaprivata.app.editor

import androidx.media3.common.C
import androidx.media3.common.OverlaySettings
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence

/**
 * Isolated Media3 prototype for a single visual track made of contiguous clips.
 *
 * Each clip is represented by its own video-only sequence. addGap() positions
 * the clip on the composition timeline; Media3 represents gap frames as black,
 * so the compositor assigns alpha zero before that clip starts. Sequences are
 * registered newest-first because the first sequence is the top overlay.
 *
 * The incoming clip fades over the still-opaque outgoing clip. This is the
 * standard source-over alpha blend: incoming alpha p leaves outgoing weight
 * (1-p). Applying complementary alpha to both inputs would not produce a
 * linear crossfade with source-over compositing.
 *
 * This prototype is intentionally not wired into the production exporter.
 * Real MP4 frame validation and preview parity are required before promotion.
 */
data class EditorCrossfadePrototypeSequence(
    val clipId: String,
    val startMs: Long,
    val endMs: Long,
    val incomingTransitionStartMs: Long?,
    val incomingTransitionDurationMs: Long
)

class EditorCrossfadePrototypePlan private constructor(
    val sequencesInCompositorOrder: List<EditorCrossfadePrototypeSequence>
) {
    fun alphaAt(inputId: Int, presentationTimeUs: Long): Float {
        val sequence = sequencesInCompositorOrder.getOrNull(inputId) ?: return 0f
        val timeUs = presentationTimeUs.coerceAtLeast(0L)
        val startUs = Math.multiplyExact(sequence.startMs, 1_000L)
        val endUs = Math.multiplyExact(sequence.endMs, 1_000L)
        if (timeUs < startUs || timeUs >= endUs) return 0f

        val incomingStartMs = sequence.incomingTransitionStartMs
        if (incomingStartMs != null && sequence.incomingTransitionDurationMs > 0L) {
            val transitionStartUs = Math.multiplyExact(incomingStartMs, 1_000L)
            val transitionDurationUs = Math.multiplyExact(
                sequence.incomingTransitionDurationMs, 1_000L
            )
            if (timeUs >= transitionStartUs &&
                timeUs - transitionStartUs < transitionDurationUs
            ) {
                return ((timeUs - transitionStartUs).toDouble() /
                    transitionDurationUs.toDouble()).coerceIn(0.0, 1.0).toFloat()
            }
        }
        return 1f
    }

    companion object {
        fun build(clips: List<EditorClip>): EditorCrossfadePrototypePlan {
            require(clips.size >= 2) { "Il prototipo richiede almeno due clip visive." }
            require(clips.map { it.id }.toSet().size == clips.size) {
                "Gli identificativi delle clip devono essere univoci."
            }
            val ordered = clips.sortedWith(compareBy<EditorClip> { it.startMs }.thenBy { it.id })
            require(ordered.first().startMs == 0L) {
                "La prima clip deve iniziare a zero."
            }

            val ends = ordered.map { clip ->
                require(clip.kind == EditorMediaKind.VIDEO || clip.kind == EditorMediaKind.IMAGE) {
                    "Il prototipo accetta soltanto clip video o immagini."
                }
                require(clip.startMs >= 0L && clip.durationMs > 0L) {
                    "Intervallo temporale non valido per " + clip.id + "."
                }
                require(clip.transitionAfterMs in 0L..clip.durationMs) {
                    "Durata transizione non valida per " + clip.id + "."
                }
                Math.addExact(clip.startMs, clip.durationMs)
            }

            for (index in 0 until ordered.lastIndex) {
                val current = ordered[index]
                val expectedNextStart = ends[index] - current.transitionAfterMs
                require(ordered[index + 1].startMs == expectedNextStart) {
                    "Le clip devono essere contigue oppure sovrapposte esattamente per la transizione dichiarata."
                }
                val next = ordered[index + 1]
                require(current.transitionAfterMs == 0L || next.startMs < ends[index]) {
                    "La transizione dichiarata non crea una sovrapposizione."
                }
            }
            require(ordered.last().transitionAfterMs == 0L) {
                "L'ultima clip non può dichiarare una transizione verso una clip inesistente."
            }

            ordered.forEachIndexed { index, clip ->
                val incomingDuration = if (index == 0) 0L else ordered[index - 1].transitionAfterMs
                require(incomingDuration <= clip.durationMs - clip.transitionAfterMs) {
                    "Le transizioni in entrata e in uscita si sovrappongono sulla clip " + clip.id + "."
                }
            }

            val sequencePlans = ordered.mapIndexed { index, clip ->
                val previous = ordered.getOrNull(index - 1)
                val incomingDuration = previous?.transitionAfterMs ?: 0L
                val incomingStart = if (incomingDuration > 0L) clip.startMs else null
                EditorCrossfadePrototypeSequence(
                    clipId = clip.id,
                    startMs = clip.startMs,
                    endMs = ends[index],
                    incomingTransitionStartMs = incomingStart,
                    incomingTransitionDurationMs = incomingDuration
                )
            }.sortedByDescending { it.startMs }

            return EditorCrossfadePrototypePlan(sequencePlans)
        }
    }
}

/** Media3 composition builder for the isolated two-or-more clip prototype. */
@OptIn(UnstableApi::class)
internal fun buildEditorCrossfadePrototypeComposition(
    inputs: List<Pair<EditorClip, EditedMediaItem>>,
    plan: EditorCrossfadePrototypePlan,
    outputWidth: Int,
    outputHeight: Int
): Composition {
    require(outputWidth > 0 && outputHeight > 0) { "Dimensioni output non valide." }
    val inputsById = inputs.associateBy { it.first.id }
    require(inputsById.size == inputs.size &&
        inputsById.keys == plan.sequencesInCompositorOrder.map { it.clipId }.toSet()
    ) { "Le clip fornite non corrispondono al piano di transizione." }

    // Every layer must span the same composition duration. A leading gap aligns
    // the clip's start; a trailing gap keeps shorter layers alive until the
    // timeline ends. The compositor must discard both gap regions by returning
    // alpha zero for timestamps outside the corresponding clip interval.
    val compositionEndMs = plan.sequencesInCompositorOrder.maxOf { it.endMs }
    val sequences = plan.sequencesInCompositorOrder.map { sequence ->
        val clipInput = requireNotNull(inputsById[sequence.clipId])
        val builder = EditedMediaItemSequence.Builder(setOf(C.TRACK_TYPE_VIDEO))
        if (sequence.startMs > 0L) {
            builder.addGap(Math.multiplyExact(sequence.startMs, 1_000L))
        }
        builder.addItem(clipInput.second)
        val trailingGapMs = compositionEndMs - sequence.endMs
        if (trailingGapMs > 0L) {
            builder.addGap(Math.multiplyExact(trailingGapMs, 1_000L))
        }
        builder.build()
    }

    val compositorSettings = object : VideoCompositorSettings {
        override fun getOutputSize(inputSizes: List<Size>): Size =
            Size(outputWidth, outputHeight)

        override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): OverlaySettings =
            StaticOverlaySettings.Builder()
                .setAlphaScale(plan.alphaAt(inputId, presentationTimeUs))
                .build()
    }

    return Composition.Builder(sequences)
        .setVideoCompositorSettings(compositorSettings)
        .build()
}

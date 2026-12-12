package it.superiaprivata.app.editor

import android.graphics.Matrix
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Effects
import androidx.media3.effect.MatrixTransformation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import it.superiaprivata.app.multimedia.MediaAsset
import java.io.File

/**
 * Builds one Media3 sequence per active editor track.
 *
 * Independent visual sequences are composited by Transformer; independent
 * audio sequences are mixed into the single output audio track. The plan
 * rejects unsupported per-track gaps and effects before this function runs.
 */
@OptIn(UnstableApi::class)
internal fun buildMultiTrackMedia3Composition(
    project: EditorProject,
    plan: EditorMultiTrackCompositionPlan,
    assets: List<MediaAsset>,
    files: Map<String, File>
): Composition {
    require(plan.isSupported) {
        plan.unsupportedReasons.joinToString(" ").ifBlank { "Composizione non supportata." }
    }
    val assetsByClip = EditorMediaAssetPreflight.resolve(plan.clips, assets)

    val sequences = plan.tracks.map { track ->
        val editedItems = track.clips.map { clip ->
            val asset = assetsByClip[clip.id] ?: error("Asset non trovato per ${clip.id}.")
            val file = files[asset.id] ?: error("Copia temporanea non disponibile per ${clip.id}.")
            require(file.isFile && file.length() > 0L) {
                "La copia temporanea della clip ${clip.id} è assente o vuota."
            }

            val sourceEnd = Math.addExact(clip.sourceStartMs, clip.durationMs)
            val mediaBuilder = MediaItem.Builder()
                .setMediaId(clip.id)
                .setUri(Uri.fromFile(file))
            if (clip.kind == EditorMediaKind.IMAGE) {
                mediaBuilder.setImageDurationMs(clip.durationMs)
            } else {
                mediaBuilder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.sourceStartMs)
                        .setEndPositionMs(sourceEnd)
                        .build()
                )
            }

            EditedMediaItem.Builder(mediaBuilder.build())
                .setDurationUs(Math.multiplyExact(clip.durationMs, 1_000L))
                .apply {
                    if (track.isVisual) {
                        setRemoveAudio(true)
                        if (clip.kind == EditorMediaKind.IMAGE) setFrameRate(project.fps)
                        buildClipTransformEffects(clip, project.width, project.height)?.let(::setEffects)
                    } else {
                        setRemoveVideo(true)
                    }
                }
                .build()
        }
        EditedMediaItemSequence.Builder(editedItems).build()
    }

    return Composition.Builder(sequences).build()
}


/**
 * Apply the clip-local scale and rotation keyframes during Media3 export.
 * Position and opacity keyframes remain rejected by the export planner until
 * their coordinate and compositing semantics are implemented and tested.
 */
@OptIn(UnstableApi::class)
private fun buildClipTransformEffects(clip: EditorClip, frameWidth: Int, frameHeight: Int): Effects? {
    val hasScaleOrRotation = clip.keyframes.any {
        it.property == EditorKeyframeProperty.SCALE ||
            it.property == EditorKeyframeProperty.ROTATION ||
            it.property == EditorKeyframeProperty.POSITION_X ||
            it.property == EditorKeyframeProperty.POSITION_Y
    }
    if (!hasScaleOrRotation) return null

    val transformation = MatrixTransformation { presentationTimeUs ->
        val localTimeMs = (presentationTimeUs / 1_000L).coerceAtLeast(0L)
        val scale = EditorKeyframeEvaluator.valueAt(
            clip.keyframes, EditorKeyframeProperty.SCALE, localTimeMs
        ) ?: 1.0
        val rotation = EditorKeyframeEvaluator.valueAt(
            clip.keyframes, EditorKeyframeProperty.ROTATION, localTimeMs
        ) ?: 0.0
        // Editor position keyframes are pixel offsets from the frame center.
        // Media3 matrices use normalized device coordinates in [-1, 1].
        val positionX = EditorKeyframeEvaluator.valueAt(
            clip.keyframes, EditorKeyframeProperty.POSITION_X, localTimeMs
        ) ?: 0.0
        val positionY = EditorKeyframeEvaluator.valueAt(
            clip.keyframes, EditorKeyframeProperty.POSITION_Y, localTimeMs
        ) ?: 0.0
        Matrix().apply {
            postScale(scale.toFloat(), scale.toFloat())
            postRotate(rotation.toFloat())
            postTranslate(
                editorPositionToNdcX(positionX, frameWidth),
                editorPositionToNdcY(positionY, frameHeight)
            )
        }
    }
    return Effects(emptyList(), listOf(transformation))
}

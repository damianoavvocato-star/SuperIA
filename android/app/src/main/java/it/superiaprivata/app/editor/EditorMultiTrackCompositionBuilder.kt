package it.superiaprivata.app.editor

import android.graphics.Matrix
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.OverlaySettings
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Effects
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.StaticOverlaySettings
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

            val sourceDurationMs = if (clip.kind == EditorMediaKind.IMAGE) {
                clip.durationMs
            } else {
                (clip.durationMs.toDouble() * clip.speed).toLong()
            }
            val sourceEnd = Math.addExact(clip.sourceStartMs, sourceDurationMs)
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
                .apply {
                    if (clip.kind != EditorMediaKind.IMAGE && clip.speed != 1.0) {
                        val clipSpeed = clip.speed.toFloat()
                        setSpeed(object : SpeedProvider {
                            override fun getSpeed(presentationTimeUs: Long): Float = clipSpeed
                            override fun getNextSpeedChangeTimeUs(timeUs: Long): Long = C.TIME_UNSET
                        })
                    }
                    if (clip.kind == EditorMediaKind.IMAGE) {
                        setDurationUs(Math.multiplyExact(clip.durationMs, 1_000L))
                    }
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

    return Composition.Builder(sequences)
        .setVideoCompositorSettings(EditorVideoCompositorSettings(project.width, project.height, plan))
        .build()
}


/** Apply clip-local scale, rotation and pixel-position keyframes during Media3 export. */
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


/**
 * Editor keyframe positions are pixel offsets from the project-frame center.
 * Media3 MatrixTransformation operates in normalized device coordinates:
 * x/y range from -1 to 1, with positive y pointing up.
 */
internal fun editorPositionToNdcX(positionPx: Double, frameWidth: Int): Float {
    require(positionPx.isFinite()) { "Position X must be finite." }
    require(frameWidth > 0) { "Frame width must be positive." }
    return (2.0 * positionPx / frameWidth.toDouble()).toFloat()
}

internal fun editorPositionToNdcY(positionPx: Double, frameHeight: Int): Float {
    require(positionPx.isFinite()) { "Position Y must be finite." }
    require(frameHeight > 0) { "Frame height must be positive." }
    return (-2.0 * positionPx / frameHeight.toDouble()).toFloat()
}


/**
 * Fixes the exported canvas to the editor project's dimensions instead of
 * inheriting the dimensions of whichever input sequence Media3 registers first.
 *
 * The planner preserves project track order when registering visual sequences.
 * The exact top/bottom z-order is version- and compositor-dependent and must be
 * verified with rendered fixtures before the editor exposes layer-order guarantees.
 */
internal class EditorVideoCompositorSettings(
    private val frameWidth: Int,
    private val frameHeight: Int,
    private val plan: EditorMultiTrackCompositionPlan? = null
) : VideoCompositorSettings {
    init {
        require(frameWidth > 0) { "Frame width must be positive." }
        require(frameHeight > 0) { "Frame height must be positive." }
    }

    override fun getOutputSize(inputSizes: List<Size>): Size =
        Size(frameWidth, frameHeight)

    override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): OverlaySettings {
        val visualTrack = plan?.tracks?.filter { it.isVisual }?.getOrNull(inputId)
            ?: return StaticOverlaySettings.Builder().build()
        val trackTimeMs = (presentationTimeUs / 1_000L).coerceAtLeast(0L)
        var clipStartMs = 0L
        val activeClip = visualTrack.clips.firstOrNull { clip ->
            val contains = trackTimeMs >= clipStartMs &&
                trackTimeMs < clipStartMs + clip.durationMs
            clipStartMs += clip.durationMs
            contains
        } ?: return StaticOverlaySettings.Builder().build()
        val activeClipStartMs = visualTrack.clips.takeWhile { it.id != activeClip.id }
            .sumOf { it.durationMs }
        val clipLocalTimeMs = (trackTimeMs - activeClipStartMs).coerceAtLeast(0L)
        val alpha = (EditorKeyframeEvaluator.valueAt(
            activeClip.keyframes, EditorKeyframeProperty.OPACITY, clipLocalTimeMs
        ) ?: 1.0).coerceIn(0.0, 1.0)
        return StaticOverlaySettings.Builder()
            .setAlphaScale(alpha.toFloat())
            .build()
    }
}

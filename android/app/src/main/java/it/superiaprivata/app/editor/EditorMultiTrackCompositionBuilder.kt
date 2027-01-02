package it.superiaprivata.app.editor

import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Typeface
import android.text.SpannableString
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.audio.SpeedProvider
import androidx.media3.common.OverlaySettings
import androidx.media3.common.VideoCompositorSettings
import androidx.media3.common.util.Size
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Effects
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.TextOverlay
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import it.superiaprivata.app.multimedia.MediaAsset
import java.io.File

/**
 * Keeps visual sequences contiguous and in project order before audio-only
 * sequences. VideoCompositorSettings input IDs address video compositor inputs;
 * placing audio-only sequences last also keeps IDs stable if the implementation
 * maps them by composition sequence position.
 */
internal fun orderMedia3CompositionTracks(
    tracks: List<EditorMedia3TrackPlan>
): List<EditorMedia3TrackPlan> =
    tracks.filter { it.isVisual } + tracks.filterNot { it.isVisual }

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

    val sequences = orderMedia3CompositionTracks(plan.tracks).map { track ->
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
                        buildClipVideoEffects(
                            clip, project.width, project.height, project.subtitles
                        )?.let(::setEffects)
                    } else {
                        setRemoveVideo(true)
                        // Normalize every decoded audio input to the PCM format required
                        // by Media3's composition mixer. The direct AAC integration test
                        // verifies this conversion path; without it the production AAC
                        // sequence can stall before the muxer receives its first sample.
                        setEffects(
                            Effects(
                                listOf(androidx.media3.common.audio.ToInt16PcmAudioProcessor()),
                                emptyList()
                            )
                        )
                    }
                }
                .build()
        }
        val trackTypes = if (track.isVisual) {
            setOf(C.TRACK_TYPE_VIDEO)
        } else {
            setOf(C.TRACK_TYPE_AUDIO)
        }
        EditedMediaItemSequence.Builder(trackTypes)
            .addItems(editedItems)
            .build()
    }

    val visualSequenceCount = orderMedia3CompositionTracks(plan.tracks).count { it.isVisual }
    val compositionBuilder = Composition.Builder(sequences)
    // Media3's SingleInputVideoGraph has no VideoCompositor and rejects even
    // harmless compositor settings. Only configure the compositor when two
    // or more visual sequences actually need composition.
    if (visualSequenceCount > 1) {
        compositionBuilder.setVideoCompositorSettings(
            EditorVideoCompositorSettings(project.width, project.height, plan)
        )
    }
    return compositionBuilder.build()
}


/**
 * Applies supported color controls and clip-local geometric keyframes during Media3 export.
 * Highlights/shadows remain planner-gated until a dedicated tone-curve shader is added.
 */
@OptIn(UnstableApi::class)
internal fun buildClipVideoEffects(
    clip: EditorClip,
    frameWidth: Int,
    frameHeight: Int,
    subtitleCues: List<EditorSubtitleCue>
): Effects? {
    val videoEffects = mutableListOf<Effect>()
    val grade = clip.colorGrade
    val color = grade.toMedia3ColorParameters()
    if (grade.exposure != 0.0) videoEffects += Brightness(color.brightness)
    if (grade.contrast != 1.0) videoEffects += Contrast(color.contrast)
    if (grade.saturation != 1.0) {
        videoEffects += HslAdjustment.Builder()
            .adjustSaturation(color.saturationAdjustment)
            .build()
    }
    if (grade.temperature != 0.0 || grade.tint != 0.0) {
        videoEffects += RgbAdjustment.Builder()
            .setRedScale(color.redScale)
            .setGreenScale(color.greenScale)
            .setBlueScale(color.blueScale)
            .build()
    }

    val hasTransform = clip.keyframes.any {
        it.property == EditorKeyframeProperty.SCALE ||
            it.property == EditorKeyframeProperty.ROTATION ||
            it.property == EditorKeyframeProperty.POSITION_X ||
            it.property == EditorKeyframeProperty.POSITION_Y
    }
    if (hasTransform) {
        videoEffects += MatrixTransformation { presentationTimeUs ->
            val localTimeMs = (presentationTimeUs / 1_000L).coerceAtLeast(0L)
            val scale = EditorKeyframeEvaluator.valueAt(
                clip.keyframes, EditorKeyframeProperty.SCALE, localTimeMs
            ) ?: 1.0
            val rotation = EditorKeyframeEvaluator.valueAt(
                clip.keyframes, EditorKeyframeProperty.ROTATION, localTimeMs
            ) ?: 0.0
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
    }
    if (EditorSubtitleTimeline.overlapsClip(subtitleCues, clip.startMs, clip.durationMs)) {
        videoEffects += OverlayEffect(listOf(object : TextOverlay() {
            override fun getText(presentationTimeUs: Long): SpannableString {
                val text = EditorSubtitleTimeline.textAt(
                    subtitleCues, clip.startMs, presentationTimeUs
                )
                return SpannableString(text).apply {
                    if (text.isNotEmpty()) {
                        setSpan(
                            ForegroundColorSpan(Color.WHITE), 0, length,
                            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        setSpan(
                            BackgroundColorSpan(Color.argb(190, 0, 0, 0)), 0, length,
                            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        setSpan(
                            StyleSpan(Typeface.BOLD), 0, length,
                            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                        setSpan(
                            RelativeSizeSpan(0.42f), 0, length,
                            SpannableString.SPAN_EXCLUSIVE_EXCLUSIVE
                        )
                    }
                }
            }

            override fun getOverlaySettings(presentationTimeUs: Long): OverlaySettings =
                StaticOverlaySettings.Builder()
                    .setBackgroundFrameAnchor(0f, -0.82f)
                    .setOverlayFrameAnchor(0f, -0.82f)
                    .build()
        }))
    }
    return if (videoEffects.isEmpty()) null else Effects(emptyList(), videoEffects)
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

    internal fun alphaAt(inputId: Int, presentationTimeUs: Long): Float {
        val visualTrack = plan?.tracks?.filter { it.isVisual }?.getOrNull(inputId)
            ?: return 1.0f
        val trackTimeMs = (presentationTimeUs / 1_000L).coerceAtLeast(0L)
        var clipStartMs = 0L
        val activeClip = visualTrack.clips.firstOrNull { clip ->
            val contains = trackTimeMs >= clipStartMs &&
                trackTimeMs < clipStartMs + clip.durationMs
            clipStartMs += clip.durationMs
            contains
        } ?: return 1.0f
        val activeClipStartMs = visualTrack.clips.takeWhile { it.id != activeClip.id }
            .sumOf { it.durationMs }
        val clipLocalTimeMs = (trackTimeMs - activeClipStartMs).coerceAtLeast(0L)
        return ((EditorKeyframeEvaluator.valueAt(
            activeClip.keyframes, EditorKeyframeProperty.OPACITY, clipLocalTimeMs
        ) ?: 1.0).coerceIn(0.0, 1.0)).toFloat()
    }

    override fun getOverlaySettings(inputId: Int, presentationTimeUs: Long): OverlaySettings =
        StaticOverlaySettings.Builder()
            .setAlphaScale(alphaAt(inputId, presentationTimeUs))
            .build()
}

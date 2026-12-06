package it.superiaprivata.app.editor

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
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

package it.superiaprivata.app.editor

import android.content.Context
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.CompositionPlayer
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import it.superiaprivata.app.multimedia.MediaAsset
import it.superiaprivata.app.multimedia.MediaWorkspaceRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Real Media3 composition preview for the supported subset: one contiguous visual
 * sequence (video and still images) plus at most one audio sequence.
 * Unsupported timeline structures are rejected instead of being silently flattened.
 */
@OptIn(UnstableApi::class)
@Composable
fun EditorTimelineCompositionPreview(
    project: EditorProject,
    mediaAssets: List<MediaAsset>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val plan = remember(project) { EditorCompositionPreviewPlan.build(project) }
    val assetSignature = remember(mediaAssets) {
        mediaAssets.joinToString("|") { "${it.id}:${it.mimeType}:${it.durationMs}" }
    }
    val player = remember(project.id, assetSignature) {
        CompositionPlayer.Builder(context).build()
    }
    var temporaryFiles by remember(project.id, assetSignature) { mutableStateOf<List<File>>(emptyList()) }
    var status by remember(project.id, assetSignature) {
        mutableStateOf(
            if (!plan.isSupported) plan.unsupportedReasons.joinToString(" ")
            else "Preparazione composizione multimediale…"
        )
    }

    LaunchedEffect(project.id, plan, assetSignature) {
        temporaryFiles.forEach { runCatching { it.delete() } }
        temporaryFiles = emptyList()
        if (!plan.isSupported) {
            status = plan.unsupportedReasons.joinToString(" ")
            return@LaunchedEffect
        }

        val created = mutableListOf<File>()
        try {
            val filesByAsset = withContext(Dispatchers.IO) {
                val clips = plan.visualClips + plan.audioClips
                val assets = clips.map { clip ->
                    clip to (mediaAssets.firstOrNull { it.id == clip.assetId }
                        ?: error("File originale non trovato nell'archivio della chat."))
                }
                val result = linkedMapOf<String, File>()
                assets.forEach { (_, asset) ->
                    currentCoroutineContext().ensureActive()
                    if (asset.id !in result) {
                        val file = decryptAssetToCache(context, asset)
                        created += file
                        result[asset.id] = file
                    }
                }
                result
            }
            temporaryFiles = created.toList()
            val composition = buildMedia3Composition(project, plan, mediaAssets, filesByAsset)
            player.setComposition(composition)
            player.prepare()
            player.playWhenReady = false
            status = "Composizione pronta · video/foto in sequenza e traccia audio sincronizzata"
        } catch (cancelled: CancellationException) {
            created.forEach { runCatching { it.delete() } }
            throw cancelled
        } catch (error: Exception) {
            created.forEach { runCatching { it.delete() } }
            temporaryFiles = emptyList()
            status = "Preview non disponibile: ${error.message ?: "file non leggibile o formato non supportato"}"
        }
    }

    DisposableEffect(player, assetSignature) {
        onDispose {
            player.release()
            temporaryFiles.forEach { runCatching { it.delete() } }
        }
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text("ANTEPRIMA COMPOSIZIONE MEDIA3", style = MaterialTheme.typography.labelLarge)
            if (plan.isSupported) {
                AndroidView(
                    factory = { viewContext ->
                        PlayerView(viewContext).apply {
                            useController = true
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            this.player = player
                        }
                    },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 190.dp, max = 300.dp),
                    update = { it.player = player }
                )
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "Preview reale Media3 per una traccia visiva continua e una traccia audio. Sovrapposizioni video, pause visive, transizioni, velocità, keyframe e mix di più tracce sono ancora esclusi.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(UnstableApi::class)
private fun buildMedia3Composition(
    project: EditorProject,
    plan: EditorCompositionPreviewPlan,
    assets: List<MediaAsset>,
    files: Map<String, File>
): Composition {
    fun editedItem(clip: EditorClip, audioOnly: Boolean): EditedMediaItem {
        val asset = assets.firstOrNull { it.id == clip.assetId }
            ?: error("Asset non trovato.")
        val file = files[asset.id] ?: error("Copia temporanea non disponibile.")
        val mime = asset.mimeType.lowercase()
        if (audioOnly && !mime.startsWith("audio/") && !mime.startsWith("video/")) {
            error("Il file della traccia audio non contiene un formato audio riconosciuto.")
        }
        if (!audioOnly && clip.kind == EditorMediaKind.VIDEO && !mime.startsWith("video/")) {
            error("Un clip video non punta a un file video.")
        }
        if (!audioOnly && clip.kind == EditorMediaKind.IMAGE && !mime.startsWith("image/")) {
            error("Un clip immagine non punta a un'immagine.")
        }
        val sourceEnd = Math.addExact(clip.sourceStartMs, clip.durationMs)
        asset.durationMs?.let { actual ->
            require(sourceEnd <= actual) { "Il taglio supera la durata del file originale." }
        }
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
        val mediaItem = mediaBuilder.build()
        val sourceDurationMs = maxOf(asset.durationMs ?: sourceEnd, sourceEnd)
        val edited = EditedMediaItem.Builder(mediaItem)
            .setDurationUs(Math.multiplyExact(sourceDurationMs, 1_000L))
            .apply {
                if (audioOnly) setRemoveVideo(true) else setRemoveAudio(true)
                if (clip.kind == EditorMediaKind.IMAGE) setFrameRate(project.fps)
            }
            .build()
        return edited
    }

    val visualItems = plan.visualClips.map { editedItem(it, audioOnly = false) }
    val visualSequence = EditedMediaItemSequence.Builder(visualItems).build()
    val sequences = mutableListOf(visualSequence)

    if (plan.audioClips.isNotEmpty()) {
        val audioBuilder = EditedMediaItemSequence.Builder()
        var cursorMs = 0L
        plan.audioClips.forEach { clip ->
            val gapMs = clip.startMs - cursorMs
            require(gapMs >= 0L) { "La traccia audio contiene sovrapposizioni." }
            if (gapMs > 0L) audioBuilder.addGap(Math.multiplyExact(gapMs, 1_000L))
            audioBuilder.addItem(editedItem(clip, audioOnly = true))
            cursorMs = clip.endMs
        }
        sequences += audioBuilder.build()
    }
    return Composition.Builder(sequences).build()
}

private suspend fun decryptAssetToCache(context: Context, asset: MediaAsset): File =
    withContext(Dispatchers.IO) {
        val temporary = File.createTempFile("superia-composition-", ".media", context.cacheDir)
        try {
            val repository = MediaWorkspaceRepository(context, asset.workspaceId)
            repository.openDecrypted(asset.id).use { input ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val count = input.read(buffer)
                        if (count < 0) break
                        output.write(buffer, 0, count)
                    }
                    output.flush()
                }
            }
            temporary
        } catch (error: Exception) {
            runCatching { temporary.delete() }
            throw error
        }
    }
}

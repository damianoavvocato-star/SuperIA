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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.MultipleInputVideoGraph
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
 * Real Media3 composition preview for multiple contiguous visual sequences
 * (video/photo layers) plus at most one audio sequence.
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
        mediaAssets.joinToString("|") { "${it.id}:${it.workspaceId}:${it.mimeType}:${it.sizeBytes}:${it.durationMs}:${it.state}" }
    }
    val player = remember(project, assetSignature) {
        CompositionPlayer.Builder(context)
            .setVideoGraphFactory(MultipleInputVideoGraph.Factory())
            .build()
    }
    var temporaryFiles by remember(project, assetSignature) { mutableStateOf<List<File>>(emptyList()) }
    val latestTemporaryFiles by rememberUpdatedState(temporaryFiles)
    var status by remember(project, assetSignature) {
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
                val assetsByClip = EditorMediaAssetPreflight.resolve(clips, mediaAssets)
                val result = linkedMapOf<String, File>()
                assetsByClip.values.distinctBy { it.id }.forEach { asset ->
                    currentCoroutineContext().ensureActive()
                    val file = decryptAssetToCache(context, asset)
                    created += file
                    result[asset.id] = file
                }
                result
            }
            temporaryFiles = created.toList()
            val composition = buildMedia3Composition(project, plan, mediaAssets, filesByAsset)
            player.setComposition(composition)
            player.playWhenReady = false
            status = "Composizione pronta · " + plan.visualTracks.size + " livelli video/foto" +
                if (plan.audioClips.isNotEmpty()) " + audio sincronizzato" else ""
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
            latestTemporaryFiles.forEach { runCatching { it.delete() } }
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
                "Anteprima multitraccia Media3: video e foto possono sovrapporsi in base all'ordine delle tracce. Pause interne, transizioni, velocità, keyframe, colore e testo restano esclusi.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(UnstableApi::class)
internal fun buildMedia3Composition(
    project: EditorProject,
    plan: EditorCompositionPreviewPlan,
    assets: List<MediaAsset>,
    files: Map<String, File>
): Composition {
    val allClips = plan.visualClips + plan.audioClips
    val assetsByClip = EditorMediaAssetPreflight.resolve(allClips, assets)

    fun editedItem(clip: EditorClip, audioOnly: Boolean): EditedMediaItem {
        val asset = assetsByClip[clip.id] ?: error("Asset non trovato.")
        val file = files[asset.id] ?: error("Copia temporanea non disponibile.")
        require(file.isFile && file.length() > 0L) {
            "La copia temporanea del file è assente o vuota."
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
        return EditedMediaItem.Builder(mediaBuilder.build())
            .setDurationUs(Math.multiplyExact(clip.durationMs, 1_000L))
            .apply {
                if (audioOnly) {
                    setRemoveVideo(true)
                } else {
                    setRemoveAudio(true)
                    if (clip.kind == EditorMediaKind.IMAGE) setFrameRate(project.fps)
                    buildClipVideoEffects(
                        clip, project.width, project.height, project.subtitles
                    )?.let(::setEffects)
                }
            }
            .build()
    }

    // One sequence per visual track; the order follows the timeline track order.
    val sequences = plan.visualTracks.map { track ->
        EditedMediaItemSequence.Builder(
            track.clips.map { editedItem(it, audioOnly = false) }
        ).build()
    }.toMutableList()

    if (plan.audioClips.isNotEmpty()) {
        sequences += EditedMediaItemSequence.Builder(
            plan.audioClips.map { editedItem(it, audioOnly = true) }
        ).build()
    }

    return Composition.Builder(sequences)
        .setVideoCompositorSettings(EditorVideoCompositorSettings(project.width, project.height))
        .build()
}

internal suspend fun decryptAssetToCache(context: Context, asset: MediaAsset): File =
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
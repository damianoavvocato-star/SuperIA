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
import androidx.media3.exoplayer.ExoPlayer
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
 * Sequential preview of the video clips in one visual track.
 *
 * This first pass concatenates video assets in timeline order. It does not yet
 * reproduce timeline gaps, overlaps, transitions, image stills, or separate audio tracks.
 */
@Composable
fun EditorTimelineVideoSequence(
    project: EditorProject,
    mediaAssets: List<MediaAsset>,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val videoClips = remember(project, mediaAssets) {
        project.tracks.asSequence()
            .filter { it.kind == EditorMediaKind.VIDEO && !it.muted }
            .flatMap { track -> track.clips.asSequence() }
            .filter { it.kind == EditorMediaKind.VIDEO }
            .sortedWith(compareBy<EditorClip> { it.startMs }.thenBy { it.id })
            .mapNotNull { clip ->
                mediaAssets.firstOrNull { it.id == clip.assetId }
                    ?.takeIf { it.mimeType.startsWith("video/") }
                    ?.let { clip to it }
            }
            .toList()
    }
    val signature = remember(videoClips) { videoClips.joinToString("|") { it.first.id + ":" + it.second.id } }
    val player = remember(project.id, signature) { ExoPlayer.Builder(context).build() }
    var temporaryFiles by remember(project.id, signature) { mutableStateOf<List<File>>(emptyList()) }
    var status by remember(project.id, signature) {
        mutableStateOf(if (videoClips.isEmpty()) "Aggiungi almeno due video alla traccia visiva per creare un'anteprima in sequenza." else "Preparazione dei video…")
    }

    LaunchedEffect(project.id, signature) {
        temporaryFiles.forEach { runCatching { it.delete() } }
        temporaryFiles = emptyList()
        if (videoClips.isEmpty()) {
            status = "Nessun video disponibile nella traccia visiva."
            return@LaunchedEffect
        }

        val created = mutableListOf<File>()
        try {
            val files = withContext(Dispatchers.IO) {
                videoClips.map { (_, asset) ->
                    currentCoroutineContext().ensureActive()
                    decryptVideoToCache(context, asset).also { created += it }
                }
            }
            temporaryFiles = files
            player.setMediaItems(files.map { MediaItem.fromUri(Uri.fromFile(it)) })
            player.prepare()
            player.playWhenReady = false
            val hasNonVideoVisuals = project.tracks.any { track ->
                track.kind == EditorMediaKind.VIDEO && track.clips.any { it.kind == EditorMediaKind.IMAGE }
            }
            status = buildString {
                append("${files.size} video in sequenza · anteprima provvisoria")
                if (hasNonVideoVisuals) append(" · le foto non sono incluse")
                append(" · pause e intervalli della timeline non sono ancora rispettati")
            }
        } catch (cancelled: CancellationException) {
            created.forEach { runCatching { it.delete() } }
            throw cancelled
        } catch (error: Exception) {
            created.forEach { runCatching { it.delete() } }
            status = "Anteprima sequenza non disponibile: ${error.message ?: "file non leggibile o spazio insufficiente"}"
        }
    }

    DisposableEffect(player, signature) {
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
            Text("ANTEPRIMA SEQUENZA VIDEO", style = MaterialTheme.typography.labelLarge)
            if (videoClips.isNotEmpty()) {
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
                "Questa è una riproduzione concatenata dei soli video: non è ancora il rendering fedele della timeline. Gli originali e gli archivi cifrati non vengono modificati.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private suspend fun decryptVideoToCache(context: Context, asset: MediaAsset): File =
    withContext(Dispatchers.IO) {
        val temporary = File.createTempFile("superia-sequence-", ".media", context.cacheDir)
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

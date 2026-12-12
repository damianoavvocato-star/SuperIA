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
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import it.superiaprivata.app.multimedia.MediaAsset
import it.superiaprivata.app.multimedia.MediaWorkspaceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Plays one imported audio/video asset from a temporary decrypted copy in the app-private cache.
 * The encrypted source remains untouched; the temporary plaintext is deleted when this player leaves composition.
 */
@Composable
fun EditorMediaPlayer(
    asset: MediaAsset,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val player = remember(asset.id) { ExoPlayer.Builder(context).build() }
    var temporaryFile by remember(asset.id) { mutableStateOf<File?>(null) }
    var status by remember(asset.id) { mutableStateOf("Preparazione riproduzione…") }

    LaunchedEffect(asset.id) {
        status = "Verifica e preparazione del file cifrato…"
        val result = runCatching {
            withContext(Dispatchers.IO) { decryptToPrivateCache(context, asset) }
        }
        result.onSuccess { file ->
            temporaryFile = file
            player.setMediaItem(MediaItem.fromUri(Uri.fromFile(file)))
            player.prepare()
            player.playWhenReady = false
            status = "Pronto · premi Riproduci"
        }.onFailure { error ->
            status = "Riproduzione non disponibile: ${error.message ?: "file non leggibile o spazio insufficiente"}"
        }
    }

    DisposableEffect(player, asset.id) {
        onDispose {
            player.release()
            temporaryFile?.let { runCatching { it.delete() } }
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
            Text(
                if (asset.mimeType.startsWith("video/")) "RIPRODUZIONE VIDEO" else "RIPRODUZIONE AUDIO",
                style = MaterialTheme.typography.labelLarge
            )
            AndroidView(
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        useController = true
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        this.player = player
                    }
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp, max = 300.dp),
                update = { it.player = player }
            )
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(
                "La riproduzione usa una copia temporanea nella cache privata dell'app. L'originale e l'archivio cifrato non vengono modificati.",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private suspend fun decryptToPrivateCache(context: Context, asset: MediaAsset): File {
    return withContext(Dispatchers.IO) {
        val temporary = File.createTempFile("superia-playback-", ".media", context.cacheDir)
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
            // Reading to EOF verifies the AES-GCM authentication tag before playback starts.
            temporary
        } catch (error: Exception) {
            runCatching { temporary.delete() }
            throw error
        }
    }
}

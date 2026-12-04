package it.superiaprivata.app.editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import it.superiaprivata.app.multimedia.MediaAsset
import it.superiaprivata.app.multimedia.MediaWorkspaceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.Image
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.io.File

/**
 * Shows a still-frame preview decoded from the encrypted workspace copy.
 * It deliberately does not claim to play video or render an edited timeline.
 */
@Composable
fun EditorMediaPreview(
    asset: MediaAsset?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var bitmap by remember(asset?.id) { mutableStateOf<Bitmap?>(null) }
    var status by remember(asset?.id) {
        mutableStateOf(if (asset == null) "Seleziona una clip per vedere l'anteprima." else "Caricamento anteprima…")
    }

    LaunchedEffect(asset?.id) {
        bitmap = null
        if (asset == null) {
            status = "Seleziona una clip per vedere l'anteprima."
        } else {
            val result = runCatching {
                withContext(Dispatchers.IO) { decodePreview(context, asset) }
            }
            bitmap = result.getOrNull()
            status = when {
                result.isFailure -> "Anteprima non disponibile: ${result.exceptionOrNull()?.message ?: "file non leggibile"}"
                bitmap != null -> if (asset.mimeType.startsWith("video/")) {
                    "Fotogramma di anteprima · riproduzione video non ancora disponibile"
                } else {
                    "Anteprima immagine"
                }
                asset.mimeType.startsWith("audio/") -> "File audio selezionato · riproduzione audio in preparazione"
                else -> "Formato archiviato; anteprima non ancora supportata"
            }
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
            Text("ANTEPRIMA", style = MaterialTheme.typography.labelLarge)
            bitmap?.let {
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "Anteprima del contenuto selezionato",
                    modifier = Modifier.fillMaxWidth().heightIn(max = 280.dp),
                    contentScale = ContentScale.Fit
                )
            }
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            asset?.let {
                Text(
                    "${it.mimeType} · ${(it.sizeBytes / (1024L * 1024L)).coerceAtLeast(1L)} MB",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

private fun decodePreview(context: Context, asset: MediaAsset): Bitmap? {
    val repository = MediaWorkspaceRepository(context, asset.workspaceId)
    return when {
        asset.mimeType.startsWith("image/") -> decodeImage(context, repository, asset)
        asset.mimeType.startsWith("video/") -> decodeVideo(context, repository, asset)
        else -> null
    }
}

private fun decodeImage(context: Context, repository: MediaWorkspaceRepository, asset: MediaAsset): Bitmap? {
    val temporary = File.createTempFile("superia-image-preview-", ".media", context.cacheDir)
    return try {
        // Drain the decrypted AES-GCM stream to EOF before decoding so its authentication tag is checked.
        repository.openDecrypted(asset.id).use { input ->
            temporary.outputStream().use { output -> input.copyTo(output, DEFAULT_BUFFER_SIZE) }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(temporary.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / sample > 1600 || bounds.outHeight / sample > 1600) sample *= 2
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeFile(temporary.absolutePath, options)
    } finally {
        runCatching { temporary.delete() }
    }
}

private fun decodeVideo(context: Context, repository: MediaWorkspaceRepository, asset: MediaAsset): Bitmap? {
    val temporary = File.createTempFile("superia-preview-", ".media", context.cacheDir)
    val retriever = MediaMetadataRetriever()
    return try {
        repository.openDecrypted(asset.id).use { input ->
            temporary.outputStream().use { output ->
                input.copyTo(output, DEFAULT_BUFFER_SIZE)
            }
        }
        retriever.setDataSource(temporary.absolutePath)
        retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
    } finally {
        runCatching { retriever.release() }
        runCatching { temporary.delete() }
    }
}

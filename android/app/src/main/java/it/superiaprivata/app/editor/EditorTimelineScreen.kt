package it.superiaprivata.app.editor

import android.content.Intent
import androidx.core.content.FileProvider
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import java.util.UUID
import it.superiaprivata.app.multimedia.MediaAsset
import kotlin.math.roundToInt

/**
 * Minimal native timeline surface for an editing session.
 *
 * It edits timeline metadata, previews encrypted media, and exports the supported
 * continuous-track subset to an app-private MP4 that can be shared by the user.
 * The caller owns persistence and connects the project to the active chat workspace.
 */
@Composable
fun EditorTimelineScreen(
    initialProject: EditorProject,
    mediaAssets: List<MediaAsset> = emptyList(),
    modifier: Modifier = Modifier,
    onProjectChanged: (EditorProject) -> Unit = {},
    onClose: () -> Unit = {}
) {
    var project by remember(initialProject.id) { mutableStateOf(initialProject) }
    var selectedClipId by remember(initialProject.id) { mutableStateOf<String?>(null) }
    var message by remember(initialProject.id) { mutableStateOf<String?>(null) }
    var exportStatus by remember(initialProject.id) { mutableStateOf<String?>(null) }
    var exporting by remember(initialProject.id) { mutableStateOf(false) }
    var exportedFile by remember(initialProject.id) { mutableStateOf<java.io.File?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val previewPlan = remember(project) { EditorCompositionPreviewPlan.build(project) }
    val history = remember(initialProject.id) { EditorHistory(initialProject) }
    val selected = project.tracks.asSequence()
        .flatMap { it.clips.asSequence() }
        .firstOrNull { it.id == selectedClipId }
    val selectedAsset = selected?.let { clip -> mediaAssets.firstOrNull { it.id == clip.assetId } }

    fun applyEdit(operation: (EditorProject) -> EditorProject) {
        runCatching { history.apply(operation) }
            .onSuccess {
                project = it
                onProjectChanged(it)
                message = null
            }
            .onFailure { message = it.message ?: "Operazione non riuscita." }
    }

    Surface(modifier = modifier, color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(project.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Text(
                        "Timeline · ${formatDuration(project.durationMs)} · ${project.fps} fps",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(onClick = onClose) { Text("Chiudi") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        project = history.undo()
                        selectedClipId = null
                        onProjectChanged(project)
                        message = null
                    },
                    enabled = history.canUndo
                ) { Text("Annulla") }
                OutlinedButton(
                    onClick = {
                        project = history.redo()
                        selectedClipId = null
                        onProjectChanged(project)
                        message = null
                    },
                    enabled = history.canRedo
                ) { Text("Ripeti") }
            }

            val estimatedDurations = project.tracks.flatMap { it.clips }
                .filter { it.title.contains("durata stimata") }
            if (estimatedDurations.isNotEmpty()) {
                Text(
                    "${estimatedDurations.size} clip non hanno una durata leggibile: per ora usano 5 secondi provvisori. Puoi regolarle nella timeline.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (project.tracks.flatMap { it.clips }.any { it.title.contains("Foto") }) {
                Text(
                    "Le foto partono da 5 secondi, modificabili nella timeline; video e audio usano la durata rilevata quando disponibile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text("TRACCE", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            if (project.tracks.isEmpty()) {
                Text(
                    "Nessuna traccia ancora. Importa una foto, un video o un audio nella chat per preparare il progetto.",
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                val scroll = rememberScrollState()
                Column(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(scroll),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(start = 112.dp),
                        horizontalArrangement = Arrangement.spacedBy(0.dp)
                    ) {
                        val rulerEnd = (project.durationMs / 1000L).coerceAtLeast(10L)
                        (0L..rulerEnd step 5L).forEach { second ->
                            Box(modifier = Modifier.width(140.dp)) {
                                Text("${second}s", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                    project.tracks.forEach { track ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.width(104.dp)) {
                                Text(track.name, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                                Text(
                                    track.kind.name.lowercase().replaceFirstChar { it.uppercase() } +
                                        if (track.locked) " · bloccata" else "",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.height(58.dp),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                track.clips.sortedBy { it.startMs }.forEach { clip ->
                                    val clipWidth = ((clip.durationMs / 1000.0) * 28.0)
                                        .roundToInt().coerceIn(76, 260)
                                    val isSelected = clip.id == selectedClipId
                                    Card(
                                        modifier = Modifier
                                            .width(clipWidth.dp)
                                            .height(50.dp)
                                            .clickable { selectedClipId = clip.id },
                                        shape = RoundedCornerShape(8.dp),
                                        colors = CardDefaults.cardColors(
                                            containerColor = if (isSelected)
                                                MaterialTheme.colorScheme.primaryContainer
                                            else MaterialTheme.colorScheme.surfaceVariant
                                        )
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                clip.title.ifBlank { clip.kind.name },
                                                maxLines = 1,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                            Text(
                                                formatDuration(clip.durationMs),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            EditorMediaPreview(asset = selectedAsset)
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        "SOTTOTITOLI · ${project.subtitles.size}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                    if (project.subtitles.isEmpty()) {
                        Text(
                            "Nessun sottotitolo importato. I file SRT e VTT potranno essere caricati e modificati qui.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        project.subtitles.take(8).forEach { cue ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    "${formatDuration(cue.startMs)}–${formatDuration(cue.endMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(cue.text, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        if (project.subtitles.size > 8) {
                            Text(
                                "Altri ${project.subtitles.size - 8} sottotitoli",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
            EditorTimelineCompositionPreview(project = project, mediaAssets = mediaAssets)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = previewPlan.isSupported && !exporting,
                    onClick = {
                        scope.launch {
                            exporting = true
                            exportStatus = "Esportazione MP4 in corso…"
                            exportedFile = null
                            try {
                                val file = EditorCompositionExporter(context).export(project, mediaAssets)
                                exportedFile = file
                                exportStatus = "MP4 creato nell'archivio privato della chat."
                            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                                throw cancelled
                            } catch (error: Exception) {
                                exportStatus = "Esportazione non riuscita: ${error.message ?: "errore multimediale"}"
                            } finally {
                                exporting = false
                            }
                        }
                    }
                ) { Text(if (exporting) "Esportazione…" else "Esporta MP4") }
                exportedFile?.takeIf { it.isFile }?.let { file ->
                    OutlinedButton(onClick = {
                        val uri = FileProvider.getUriForFile(
                            context, "${context.packageName}.fileprovider", file
                        )
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "video/mp4"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(share, "Condividi video"))
                    }) { Text("Condividi") }
                }
            }
            exportStatus?.let { Text(it, style = MaterialTheme.typography.bodySmall) }

            selected?.let { clip ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Clip selezionata: ${clip.title.ifBlank { clip.id }}", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Inizio ${formatDuration(clip.startMs)} · durata ${formatDuration(clip.durationMs)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                enabled = project.tracks.none { track -> track.clips.any { it.id == clip.id } && track.locked },
                                onClick = {
                                    applyEdit { EditorProjectEditor.moveClip(it, clip.id, clip.startMs + 1_000L) }
                                }
                            ) { Text("+1 s") }
                            OutlinedButton(
                                enabled = clip.durationMs > 1_000L,
                                onClick = {
                                    applyEdit {
                                        EditorProjectEditor.trimClipEnd(it, clip.id, clip.endMs - 1_000L)
                                    }
                                }
                            ) { Text("Taglia 1 s") }
                            OutlinedButton(
                                enabled = clip.durationMs > 1_000L,
                                onClick = {
                                    applyEdit {
                                        EditorProjectEditor.splitClip(
                                            it, clip.id, clip.startMs + clip.durationMs / 2L,
                                            "clip-${UUID.randomUUID()}"
                                        )
                                    }
                                }
                            ) { Text("Dividi") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Button(onClick = {
                                applyEdit { EditorProjectEditor.removeClip(it, clip.id) }
                                selectedClipId = null
                            }) { Text("Elimina clip") }
                        }
                    }
                }
            }

            message?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Text(
                "Anteprima ed esportazione MP4 supportano una sola sequenza visiva continua (video e foto) e al massimo una traccia audio continua. Intervalli vuoti, sovrapposizioni, più livelli, transizioni ed effetti avanzati sono ancora esclusi.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun formatDuration(milliseconds: Long): String {
    val safe = milliseconds.coerceAtLeast(0L)
    val minutes = safe / 60_000L
    val seconds = (safe % 60_000L) / 1_000L
    val millis = safe % 1_000L
    return "%02d:%02d.%03d".format(minutes, seconds, millis)
}

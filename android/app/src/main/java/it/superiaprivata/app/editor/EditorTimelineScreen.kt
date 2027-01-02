package it.superiaprivata.app.editor

import android.content.Intent
import android.net.Uri
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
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
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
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
    var editingSubtitleId by remember(initialProject.id) { mutableStateOf<String?>(null) }
    var colorGradeDraft by remember(initialProject.id) { mutableStateOf<EditorColorGrade?>(null) }
    var keyframeProperty by remember(initialProject.id) { mutableStateOf(EditorKeyframeProperty.SCALE) }
    var keyframeValue by remember(initialProject.id) { mutableStateOf(1.0) }
    var clipDurationDraft by remember { mutableStateOf<Long?>(null) }
    var subtitleText by remember(initialProject.id) { mutableStateOf("") }
    var subtitleStart by remember(initialProject.id) { mutableStateOf("") }
    var subtitleEnd by remember(initialProject.id) { mutableStateOf("") }
    var subtitleDialogError by remember(initialProject.id) { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val previewPlan = remember(project) { EditorCompositionPreviewPlan.build(project) }
    val history = remember(initialProject.id) { EditorHistory(initialProject) }
    fun applyEdit(operation: (EditorProject) -> EditorProject) {
        runCatching { history.apply(operation) }
            .onSuccess {
                project = it
                onProjectChanged(it)
                message = null
            }
            .onFailure { message = it.message ?: "Operazione non riuscita." }
    }
    val importSubtitleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) runCatching {
            val content = readSubtitleContent(context, uri)
            val name = uri.lastPathSegment.orEmpty().lowercase()
            val format = when {
                name.endsWith(".vtt") || content.trimStart().startsWith("WEBVTT") -> EditorSubtitleFormat.WEBVTT
                else -> EditorSubtitleFormat.SRT
            }
            val imported = EditorSubtitleFileCodec.parse(content, format).mapIndexed { index, cue ->
                cue.copy(id = "import-${UUID.randomUUID()}-$index")
            }
            applyEdit { it.copy(subtitles = (it.subtitles + imported).sortedBy { cue -> cue.startMs }) }
            exportStatus = "Importati ${imported.size} sottotitoli."
        }.onFailure { message = "Importazione non riuscita: ${it.message ?: "file non valido"}" }
    }
    val exportSubtitleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/plain")) { uri ->
        if (uri != null) runCatching {
            val format = if (uri.lastPathSegment.orEmpty().lowercase().endsWith(".vtt")) EditorSubtitleFormat.WEBVTT else EditorSubtitleFormat.SRT
            val data = EditorSubtitleFileCodec.serialize(project.subtitles, format).toByteArray(Charsets.UTF_8)
            context.contentResolver.openOutputStream(uri)?.use { it.write(data) } ?: error("Impossibile creare il file.")
            exportStatus = "Sottotitoli ${format.name} esportati."
        }.onFailure { message = "Esportazione non riuscita: ${it.message ?: "errore di scrittura"}" }
    }
    val selected = project.tracks.asSequence()
        .flatMap { it.clips.asSequence() }
        .firstOrNull { it.id == selectedClipId }
    val selectedAsset = selected?.let { clip -> mediaAssets.firstOrNull { it.id == clip.assetId } }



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
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Torna alla chat")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(project.name, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Timeline · ${formatDuration(project.durationMs)} · ${project.fps} fps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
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
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            applyEdit { EditorProjectEditor.setTrackMuted(it, track.id, !track.muted) }
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 5.dp, vertical = 0.dp)
                                    ) { Text(if (track.muted) "Audio off" else "Audio on", style = MaterialTheme.typography.labelSmall) }
                                    OutlinedButton(
                                        onClick = {
                                            applyEdit { EditorProjectEditor.setTrackLocked(it, track.id, !track.locked) }
                                        },
                                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 5.dp, vertical = 0.dp)
                                    ) { Text(if (track.locked) "Sblocca" else "Blocca", style = MaterialTheme.typography.labelSmall) }
                                }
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
                                            .clickable { selectedClipId = clip.id; colorGradeDraft = null; clipDurationDraft = null },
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
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { importSubtitleLauncher.launch(arrayOf("text/*", "application/octet-stream")) }) { Text("Importa SRT/VTT") }
                        OutlinedButton(enabled = project.subtitles.isNotEmpty(), onClick = { exportSubtitleLauncher.launch("sottotitoli.srt") }) { Text("Esporta SRT") }
                        OutlinedButton(enabled = project.subtitles.isNotEmpty(), onClick = { exportSubtitleLauncher.launch("sottotitoli.vtt") }) { Text("Esporta VTT") }
                    }
                    if (project.subtitles.isEmpty()) {
                        Text("Importa un file .srt o .vtt; potrai modificare o eliminare ogni battuta ed esportare di nuovo i sottotitoli.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        project.subtitles.forEach { cue ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${formatDuration(cue.startMs)}–${formatDuration(cue.endMs)}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(cue.text, style = MaterialTheme.typography.bodySmall)
                                }
                                OutlinedButton(onClick = {
                                    editingSubtitleId = cue.id
                                    subtitleText = cue.text
                                    subtitleStart = cue.startMs.toString()
                                    subtitleEnd = cue.endMs.toString()
                                    subtitleDialogError = null
                                }) { Text("Modifica") }
                                OutlinedButton(onClick = { applyEdit { current -> current.copy(subtitles = current.subtitles.filterNot { it.id == cue.id }) } }) { Text("Elimina") }
                            }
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
                    val selectedTrack = project.tracks.firstOrNull { track -> track.clips.any { it.id == clip.id } }
                    val clipLocked = selectedTrack?.locked == true
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Clip selezionata: ${clip.title.ifBlank { clip.id }}", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Inizio ${formatDuration(clip.startMs)} · durata ${formatDuration(clip.durationMs)}",
                            style = MaterialTheme.typography.bodySmall
                        )
                        if (clip.durationMs > 500L) {
                            val trimDuration = (clipDurationDraft ?: clip.durationMs).coerceIn(500L, clip.durationMs)
                            Text("Regola durata · ${formatDuration(trimDuration)}", style = MaterialTheme.typography.labelLarge)
                            Slider(
                                value = trimDuration.toFloat(),
                                onValueChange = { clipDurationDraft = it.toLong().coerceIn(500L, clip.durationMs) },
                                onValueChangeFinished = {
                                    val duration = clipDurationDraft ?: clip.durationMs
                                    applyEdit { EditorProjectEditor.trimClipEnd(it, clip.id, clip.startMs + duration) }
                                    clipDurationDraft = null
                                },
                                valueRange = 500f..clip.durationMs.toFloat(),
                                enabled = !clipLocked
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            OutlinedButton(
                                enabled = !clipLocked && clip.startMs >= 1_000L,
                                onClick = {
                                    applyEdit { EditorProjectEditor.moveClip(it, clip.id, clip.startMs - 1_000L) }
                                }
                            ) { Text("-1 s") }
                            OutlinedButton(
                                enabled = !clipLocked,
                                onClick = {
                                    applyEdit { EditorProjectEditor.moveClip(it, clip.id, clip.startMs + 1_000L) }
                                }
                            ) { Text("+1 s") }
                            OutlinedButton(
                                enabled = !clipLocked && clip.durationMs > 1_000L,
                                onClick = {
                                    applyEdit {
                                        EditorProjectEditor.trimClipEnd(it, clip.id, clip.endMs - 1_000L)
                                    }
                                }
                            ) { Text("Taglia 1 s") }
                            OutlinedButton(
                                enabled = !clipLocked && clip.durationMs > 1_000L,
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
                            OutlinedButton(
                                enabled = !clipLocked,
                                onClick = {
                                    applyEdit {
                                        EditorProjectEditor.duplicateClip(it, clip.id, "clip-${UUID.randomUUID()}", clip.durationMs)
                                    }
                                }
                            ) { Text("Duplica") }
                            OutlinedButton(
                                enabled = !clipLocked,
                                onClick = {
                                    applyEdit { EditorProjectEditor.deleteClip(it, clip.id, ripple = true) }
                                    selectedClipId = null
                                }
                            ) { Text("Elimina e chiudi spazio") }
                            Button(
                                enabled = !clipLocked,
                                onClick = {
                                    applyEdit { EditorProjectEditor.removeClip(it, clip.id) }
                                    selectedClipId = null
                                }
                            ) { Text("Elimina clip") }
                        }
                        Text("Velocità · ${"%.2f".format(clip.speed)}×", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0.5, 1.0, 1.5, 2.0, 4.0).forEach { speed ->
                                OutlinedButton(
                                    enabled = !clipLocked && clip.speed != speed,
                                    onClick = { applyEdit { EditorProjectEditor.setClipSpeed(it, clip.id, speed) } },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                                ) { Text("${speed}×") }
                            }
                        }
                        val transitions = listOf("fade", "wipeleft", "wiperight", "slideleft", "slideright", "dissolve")
                        val transitionIndex = transitions.indexOf(clip.transitionAfter).coerceAtLeast(0)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Transizione: ${clip.transitionAfter}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            OutlinedButton(
                                enabled = !clipLocked,
                                onClick = {
                                    val next = transitions[(transitionIndex + 1) % transitions.size]
                                    applyEdit { EditorProjectEditor.setTransitionAfter(it, clip.id, clip.transitionAfterMs, next) }
                                }
                            ) { Text("Cambia") }
                            OutlinedButton(
                                enabled = !clipLocked,
                                onClick = {
                                    val nextDuration = if (clip.transitionAfterMs == 0L) 500L else (clip.transitionAfterMs + 500L).coerceAtMost(clip.durationMs)
                                    applyEdit { EditorProjectEditor.setTransitionAfter(it, clip.id, nextDuration, clip.transitionAfter) }
                                }
                            ) { Text(if (clip.transitionAfterMs == 0L) "Attiva 0,5 s" else "Durata +0,5 s") }
                        }
                        if (clip.transitionAfterMs > 0L) {
                            Text(
                                "Transizione salvata come impostazione, ma non ancora applicata al rendering o all'esportazione MP4.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        val grade = colorGradeDraft ?: clip.colorGrade
                        Text("Regolazione colore", style = MaterialTheme.typography.labelLarge)
                        listOf(
                            Triple("Esposizione", grade.exposure, -5.0..5.0),
                            Triple("Contrasto", grade.contrast, 0.0..2.0),
                            Triple("Saturazione", grade.saturation, 0.0..2.0),
                            Triple("Temperatura", grade.temperature, -100.0..100.0),
                            Triple("Tinta", grade.tint, -100.0..100.0),
                            Triple("Luci", grade.highlights, -1.0..1.0),
                            Triple("Ombre", grade.shadows, -1.0..1.0)
                        ).forEach { (label, value, range) ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(label, modifier = Modifier.width(92.dp), style = MaterialTheme.typography.bodySmall)
                                Slider(
                                    value = value.toFloat(),
                                    onValueChange = { next ->
                                        colorGradeDraft = when (label) {
                                            "Esposizione" -> grade.copy(exposure = next.toDouble())
                                            "Contrasto" -> grade.copy(contrast = next.toDouble())
                                            "Saturazione" -> grade.copy(saturation = next.toDouble())
                                            "Temperatura" -> grade.copy(temperature = next.toDouble())
                                            "Tinta" -> grade.copy(tint = next.toDouble())
                                            "Luci" -> grade.copy(highlights = next.toDouble())
                                            else -> grade.copy(shadows = next.toDouble())
                                        }
                                    },
                                    onValueChangeFinished = {
                                        val updated = colorGradeDraft ?: grade
                                        applyEdit { EditorProjectEditor.setClipColorGrade(it, clip.id, updated) }
                                        colorGradeDraft = null
                                    },
                                    valueRange = range.start.toFloat()..range.endInclusive.toFloat(),
                                    enabled = !clipLocked,
                                    modifier = Modifier.weight(1f)
                                )
                                Text("%.1f".format(value), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        val keyframeRange = when (keyframeProperty) {
                            EditorKeyframeProperty.POSITION_X -> -project.width.toDouble()..project.width.toDouble()
                            EditorKeyframeProperty.POSITION_Y -> -project.height.toDouble()..project.height.toDouble()
                            EditorKeyframeProperty.SCALE -> 0.1..5.0
                            EditorKeyframeProperty.ROTATION -> -360.0..360.0
                            EditorKeyframeProperty.OPACITY -> 0.0..1.0
                        }
                        val keyframeLabel = when (keyframeProperty) {
                            EditorKeyframeProperty.POSITION_X -> "Spostamento X (px)"
                            EditorKeyframeProperty.POSITION_Y -> "Spostamento Y (px)"
                            EditorKeyframeProperty.SCALE -> "Scala"
                            EditorKeyframeProperty.ROTATION -> "Rotazione (°)"
                            EditorKeyframeProperty.OPACITY -> "Opacità"
                        }
                        Text("Animazione e keyframe", style = MaterialTheme.typography.labelLarge)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(keyframeLabel, modifier = Modifier.weight(1f), style = MaterialTheme.typography.bodySmall)
                            OutlinedButton(
                                enabled = !clipLocked,
                                onClick = {
                                    val all = EditorKeyframeProperty.values()
                                    keyframeProperty = all[(all.indexOf(keyframeProperty) + 1) % all.size]
                                    keyframeValue = when (keyframeProperty) {
                                        EditorKeyframeProperty.SCALE, EditorKeyframeProperty.OPACITY -> 1.0
                                        else -> 0.0
                                    }
                                }
                            ) { Text("Cambia proprietà") }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Slider(
                                value = keyframeValue.coerceIn(keyframeRange.start, keyframeRange.endInclusive).toFloat(),
                                onValueChange = { keyframeValue = it.toDouble() },
                                valueRange = keyframeRange.start.toFloat()..keyframeRange.endInclusive.toFloat(),
                                enabled = !clipLocked,
                                modifier = Modifier.weight(1f)
                            )
                            Text("%.2f".format(keyframeValue), style = MaterialTheme.typography.labelSmall)
                        }
                        OutlinedButton(
                            enabled = !clipLocked && clip.durationMs > 1L,
                            onClick = {
                                val time = clip.durationMs / 2L
                                applyEdit {
                                    EditorProjectEditor.setClipKeyframe(
                                        it, clip.id, EditorKeyframe(time, keyframeProperty, keyframeValue)
                                    )
                                }
                            }
                        ) { Text("Aggiungi / aggiorna al centro clip") }
                        clip.keyframes.forEach { point ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    "${point.property.name} · ${formatDuration(point.timeMs)} · ${"%.2f".format(point.value)}",
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall
                                )
                                OutlinedButton(
                                    enabled = !clipLocked,
                                    onClick = {
                                        applyEdit {
                                            EditorProjectEditor.removeClipKeyframe(it, clip.id, point.timeMs, point.property)
                                        }
                                    },
                                    contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) { Text("Rimuovi") }
                            }
                        }
                    }
                }
            }

            message?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            editingSubtitleId?.let { cueId ->
                AlertDialog(
                    onDismissRequest = { editingSubtitleId = null },
                    title = { Text("Modifica sottotitolo") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = subtitleStart, onValueChange = { subtitleStart = it.filter(Char::isDigit) }, label = { Text("Inizio (ms)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                            OutlinedTextField(value = subtitleEnd, onValueChange = { subtitleEnd = it.filter(Char::isDigit) }, label = { Text("Fine (ms)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                            OutlinedTextField(value = subtitleText, onValueChange = { subtitleText = it }, label = { Text("Testo") }, minLines = 2)
                            subtitleDialogError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    },
                    confirmButton = {
                        Button(onClick = {
                            runCatching {
                                val updated = EditorSubtitleCue(cueId, subtitleStart.toLong(), subtitleEnd.toLong(), subtitleText)
                                applyEdit { current -> current.copy(subtitles = current.subtitles.map { cue -> if (cue.id == cueId) updated else cue }.sortedBy { cue -> cue.startMs }) }
                                editingSubtitleId = null
                            }.onFailure { subtitleDialogError = it.message ?: "Valori non validi." }
                        }) { Text("Salva") }
                    },
                    dismissButton = { OutlinedButton(onClick = { editingSubtitleId = null }) { Text("Annulla") } }
                )
            }
            Text(
                "Anteprima ed esportazione MP4 supportano più tracce visive sovrapposte e più sequenze audio, purché ogni traccia sia continua. Le transizioni non sono ancora renderizzate; i sottotitoli sono limitati a una sola traccia visiva e a clip senza variazioni di velocità. Verifica sempre l'esito dell'esportazione prima di condividere il video.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

private fun readSubtitleContent(context: Context, uri: Uri): String {
    val maxBytes = 5_000_000
    val output = java.io.ByteArrayOutputStream()
    context.contentResolver.openInputStream(uri)?.use { input ->
        val buffer = ByteArray(8_192)
        var total = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= maxBytes) { "Il file supera il limite di 5 MB." }
            output.write(buffer, 0, count)
        }
    } ?: error("Impossibile leggere il file selezionato.")
    return output.toByteArray().toString(Charsets.UTF_8)
}

private fun formatDuration(milliseconds: Long): String {
    val safe = milliseconds.coerceAtLeast(0L)
    val minutes = safe / 60_000L
    val seconds = (safe % 60_000L) / 1_000L
    val millis = safe % 1_000L
    return "%02d:%02d.%03d".format(minutes, seconds, millis)
}

package it.superiaprivata.app.editor

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.ExportException
import it.superiaprivata.app.multimedia.MediaAsset
import it.superiaprivata.app.multimedia.MediaAssetState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * MP4 export for exactly the subset accepted by EditorCompositionPreviewPlan.
 * Unsupported timelines fail before any plaintext media is created.
 *
 * Output is app-private and scoped to the owning chat. It is not automatically
 * published to the gallery; a later share/export UI must do that explicitly.
 */
@OptIn(UnstableApi::class)
class EditorCompositionExporter(context: Context) {
    private val appContext = context.applicationContext

    suspend fun export(project: EditorProject, assets: List<MediaAsset>): File {
        val plan = EditorCompositionPreviewPlan.build(project)
        require(plan.isSupported) {
            plan.unsupportedReasons.joinToString(" ").ifBlank { "Composizione non supportata." }
        }

        val requiredClips = plan.visualClips + plan.audioClips
        val requiredAssets = requiredClips.map { clip ->
            val matches = assets.filter { it.id == clip.assetId }
            require(matches.size == 1) {
                if (matches.isEmpty()) "File originale non trovato nell'archivio della chat."
                else "Archivio non valido: ID del file duplicato."
            }
            clip to matches.single()
        }
        require(requiredAssets.all { (_, asset) -> asset.state == MediaAssetState.READY }) {
            "Uno o più file non sono ancora pronti per l'esportazione."
        }
        requiredAssets.forEach { (clip, asset) ->
            val mime = normalizeEditorMimeType(asset.mimeType)
            when (clip.kind) {
                EditorMediaKind.VIDEO -> require(mime.startsWith("video/")) {
                    "Il clip video non corrisponde a un file video."
                }
                EditorMediaKind.IMAGE -> require(mime.startsWith("image/")) {
                    "Il clip immagine non corrisponde a un'immagine."
                }
                EditorMediaKind.AUDIO -> require(
                    mime.startsWith("audio/") || mime.startsWith("video/")
                ) { "La traccia audio non contiene un formato audio riconosciuto." }
                else -> error("Tipo di clip non supportato nell'esportazione.")
            }
            val sourceEnd = Math.addExact(clip.sourceStartMs, clip.durationMs)
            asset.durationMs?.let { actual ->
                require(sourceEnd <= actual) {
                    "Il taglio supera la durata del file originale."
                }
            }
        }
        val workspaceIds = requiredAssets.map { it.second.workspaceId }.distinct()
        require(workspaceIds.size == 1) { "La composizione deve usare file della stessa chat." }
        val workspaceId = UUID.fromString(workspaceIds.single()).toString()
        val exportDirectory = File(appContext.filesDir, "editor-exports/$workspaceId")
        check(exportDirectory.canonicalFile.parentFile?.canonicalFile ==
            File(appContext.filesDir, "editor-exports").canonicalFile) {
            "Percorso esportazione non valido."
        }
        check(exportDirectory.exists() || exportDirectory.mkdirs()) {
            "Impossibile creare la cartella privata delle esportazioni."
        }
        val output = File(exportDirectory, "${UUID.randomUUID()}.mp4")
        val temporaryInputs = mutableListOf<File>()

        return try {
            val filesByAsset = withContext(Dispatchers.IO) {
                val result = linkedMapOf<String, File>()
                requiredAssets.forEach { (_, asset) ->
                    if (asset.id !in result) {
                        val decrypted = decryptAssetToCache(appContext, asset)
                        temporaryInputs += decrypted
                        result[asset.id] = decrypted
                    }
                }
                result
            }
            val composition = buildMedia3Composition(project, plan, assets, filesByAsset)
            withContext(Dispatchers.Main.immediate) {
                exportComposition(composition, output)
            }
            check(output.isFile && output.length() > 0L) {
                "L'esportazione non ha prodotto un file MP4 valido."
            }
            output
        } catch (cancelled: CancellationException) {
            output.delete()
            throw cancelled
        } catch (error: Exception) {
            output.delete()
            throw error
        } finally {
            temporaryInputs.forEach { runCatching { it.delete() } }
        }
    }

    private suspend fun exportComposition(composition: Composition, output: File) =
        suspendCancellableCoroutine<Unit> { continuation ->
            val mainHandler = Handler(Looper.getMainLooper())
            val listener = object : Transformer.Listener {
                override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                    if (continuation.isActive) continuation.resume(Unit)
                    else output.delete()
                }

                override fun onError(
                    composition: Composition,
                    exportResult: ExportResult,
                    exportException: ExportException
                ) {
                    output.delete()
                    if (continuation.isActive) continuation.resumeWithException(exportException)
                }
            }
            val transformer = Transformer.Builder(appContext)
                .addListener(listener)
                .build()

            continuation.invokeOnCancellation {
                mainHandler.post {
                    runCatching { transformer.cancel() }
                    output.delete()
                }
            }
            try {
                transformer.start(composition, output.absolutePath)
            } catch (error: Exception) {
                output.delete()
                if (continuation.isActive) continuation.resumeWithException(error)
            }
        }

    companion object {
        /** Validate the app-owned export directory before a chat is deleted. */
        fun preflightWorkspaceExports(context: Context, workspaceId: String) {
            val id = UUID.fromString(workspaceId).toString()
            val root = File(context.applicationContext.filesDir, "editor-exports")
            val directory = File(root, id)
            if (!directory.exists()) return
            require(directory.canonicalFile.parentFile?.canonicalFile == root.canonicalFile) {
                "Cartella esportazioni non valida."
            }
            val files = requireNotNull(directory.listFiles()) {
                "Impossibile verificare la cartella esportazioni: nessun elemento è stato eliminato."
            }
            require(files.all {
                it.isFile && it.name.matches(Regex("[0-9a-fA-F-]{36}\\.mp4"))
            }) {
                "La cartella esportazioni contiene file non riconosciuti: nessun elemento è stato eliminato."
            }
        }

        /** Delete only MP4 files generated by this chat, never source media. */
        fun deleteWorkspaceExports(context: Context, workspaceId: String) {
            preflightWorkspaceExports(context, workspaceId)
            val root = File(context.applicationContext.filesDir, "editor-exports")
            val directory = File(root, UUID.fromString(workspaceId).toString())
            if (!directory.exists()) return
            val files = requireNotNull(directory.listFiles()) {
                "Impossibile leggere la cartella esportazioni: nessun elemento è stato eliminato."
            }
            files.forEach { file ->
                check(file.delete() || !file.exists()) {
                    "Impossibile eliminare un'esportazione della chat."
                }
            }
            check(directory.delete() || !directory.exists()) {
                "Impossibile rimuovere la cartella esportazioni della chat."
            }
        }
    }
}

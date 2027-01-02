package it.superiaprivata.app.editor

import it.superiaprivata.app.multimedia.MediaAsset
import it.superiaprivata.app.multimedia.MediaAssetState

/**
 * Validates every source asset before any decrypted temporary file is created.
 * The same preflight is used by preview and export so they cannot disagree about
 * which files belong to a timeline or whether a source range is safe.
 */
internal object EditorMediaAssetPreflight {
    fun resolve(
        clips: List<EditorClip>,
        assets: List<MediaAsset>
    ): Map<String, MediaAsset> {
        require(clips.isNotEmpty()) { "La composizione non contiene clip multimediali." }
        val byClipId = linkedMapOf<String, MediaAsset>()
        clips.forEach { clip ->
            val matches = assets.filter { it.id == clip.assetId }
            require(matches.size == 1) {
                if (matches.isEmpty()) "File originale non trovato nell'archivio della chat."
                else "Archivio non valido: ID del file duplicato."
            }
            val asset = matches.single()
            require(asset.state == MediaAssetState.READY) {
                "Uno o più file non sono ancora pronti per l'anteprima o l'esportazione."
            }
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
                EditorMediaKind.TEXT -> error("I livelli di testo non sono sorgenti multimediali.")
            }
            if (clip.kind == EditorMediaKind.IMAGE) {
                require(clip.sourceStartMs == 0L) {
                    "Il ritaglio temporale di una foto non è supportato."
                }
            }
            val sourceEnd = Math.addExact(clip.sourceStartMs, clip.durationMs)
            asset.durationMs?.let { actual ->
                require(sourceEnd <= actual) {
                    "Il taglio supera la durata del file originale."
                }
            }
            byClipId[clip.id] = asset
        }
        require(byClipId.values.map { it.workspaceId }.distinct().size == 1) {
            "La composizione deve usare file della stessa chat."
        }
        return byClipId
    }
}

package it.superiaprivata.app.chat

import it.superiaprivata.app.editor.EditorClip
import it.superiaprivata.app.editor.EditorMediaKind
import it.superiaprivata.app.editor.EditorProject
import it.superiaprivata.app.editor.EditorTrack
import it.superiaprivata.app.multimedia.MediaAsset
import it.superiaprivata.app.multimedia.MediaKind
import it.superiaprivata.app.multimedia.MediaAssetState

enum class ChatCapability { NONE, VIDEO_MONTAGE, VIDEO_GENERATION, IMAGE_GENERATION }

/** Local routing: media-generation requests must never be treated as text-only tasks. */
object ChatCapabilityRouter {
    fun route(request: String): ChatCapability {
        val text = request.lowercase()
            .replace('à', 'a').replace('è', 'e').replace('é', 'e')
            .replace('ì', 'i').replace('ò', 'o').replace('ù', 'u')
        val learningRequest = listOf("come posso imparare", "come si", "spiegami", "insegnami", "tutorial").any(text::contains)
        if (learningRequest) return ChatCapability.NONE
        val video = listOf("video", "filmato", "clip").any(text::contains)
        val image = listOf("immagine", "foto", "illustrazione", "picture", "image").any(text::contains)
        val editAction = listOf("monta", "montaggio", "montare", "montami", "taglia", "ritaglia",
            "unisci", "unire", "modifica", "modificare", "editing", "edit", "transizione",
            "sottotitoli", "clip insieme").any(text::contains)
        val createAction = listOf("crea", "creare", "genera", "generare", "realizza",
            "realizzare", "produci", "produrre", "fammi", "fai").any(text::contains)
        if (video && editAction) return ChatCapability.VIDEO_MONTAGE
        if (video && createAction && image) return ChatCapability.VIDEO_MONTAGE
        if (video && createAction) return ChatCapability.VIDEO_GENERATION
        if (image && createAction) return ChatCapability.IMAGE_GENERATION
        return ChatCapability.NONE
    }
}

/** Adds newly imported assets to the native timeline without duplicating existing clips. */
object ChatMediaProjectBuilder {
    fun addAssets(existing: EditorProject?, workspaceId: String, projectName: String, assets: List<MediaAsset>): EditorProject {
        val base = existing ?: EditorProject(id = "workspace-$workspaceId", name = projectName.ifBlank { "Progetto SuperIA" })
        val knownIds = base.tracks.flatMap { it.clips }.mapTo(mutableSetOf()) { it.assetId }
        val fresh = assets.filter { it.state == MediaAssetState.READY && it.mediaKind in setOf(MediaKind.IMAGE, MediaKind.VIDEO, MediaKind.AUDIO) && it.id !in knownIds }
        if (fresh.isEmpty()) return base

        val visual = base.tracks.firstOrNull { it.id == "visual-track" } ?: EditorTrack("visual-track", "Video e foto", EditorMediaKind.VIDEO)
        val audio = base.tracks.firstOrNull { it.id == "audio-track" } ?: EditorTrack("audio-track", "Audio", EditorMediaKind.AUDIO)
        val visualClips = visual.clips.toMutableList()
        val audioClips = audio.clips.toMutableList()
        var visualCursor = visualClips.maxOfOrNull { it.endMs } ?: 0L
        var audioCursor = audioClips.maxOfOrNull { it.endMs } ?: 0L

        fresh.forEach { item ->
            val duration = item.durationMs ?: 5_000L
            when (item.mediaKind) {
                MediaKind.IMAGE, MediaKind.VIDEO -> {
                    val isImage = item.mediaKind == MediaKind.IMAGE
                    val index = visualClips.size + 1
                    visualClips += EditorClip(
                        id = "asset-${item.id}", assetId = item.id,
                        kind = if (isImage) EditorMediaKind.IMAGE else EditorMediaKind.VIDEO,
                        startMs = visualCursor, durationMs = duration,
                        title = when {
                            isImage -> "Foto $index"
                            item.durationMs == null -> "Video $index · durata stimata"
                            else -> "Video $index"
                        }
                    )
                    visualCursor = Math.addExact(visualCursor, duration)
                }
                MediaKind.AUDIO -> {
                    val index = audioClips.size + 1
                    audioClips += EditorClip(
                        id = "asset-${item.id}", assetId = item.id, kind = EditorMediaKind.AUDIO,
                        startMs = audioCursor, durationMs = duration,
                        title = if (item.durationMs == null) "Audio $index · durata stimata" else "Audio $index"
                    )
                    audioCursor = Math.addExact(audioCursor, duration)
                }
                MediaKind.OTHER -> Unit
            }
        }
        val tracks = base.tracks.filterNot { it.id == "visual-track" || it.id == "audio-track" }.toMutableList()
        if (visualClips.isNotEmpty()) tracks += visual.copy(clips = visualClips)
        if (audioClips.isNotEmpty()) tracks += audio.copy(clips = audioClips)
        return base.copy(tracks = tracks)
    }
}

package it.superiaprivata.app.chat

import it.superiaprivata.app.editor.EditorClip
import it.superiaprivata.app.editor.EditorMediaKind
import it.superiaprivata.app.editor.EditorProject
import it.superiaprivata.app.editor.EditorTrack
import it.superiaprivata.app.multimedia.MediaAsset
import it.superiaprivata.app.multimedia.MediaKind
import it.superiaprivata.app.multimedia.MediaAssetState
import it.superiaprivata.app.multimedia.MultimediaIntentRouter
import it.superiaprivata.app.multimedia.MultimediaTaskIntent
import it.superiaprivata.app.multimedia.MultimediaTaskType

enum class ChatCapability { NONE, VIDEO_MONTAGE, VIDEO_GENERATION, IMAGE_GENERATION, IMAGE_EDIT }

/** Main-chat bridge: task detection is shared with the multimedia workspace. */
object ChatCapabilityRouter {
    fun multimediaIntent(request: String): MultimediaTaskIntent =
        MultimediaIntentRouter.detect(request)

    fun route(request: String): ChatCapability = when (multimediaIntent(request).type) {
        MultimediaTaskType.VIDEO_EDITING -> ChatCapability.VIDEO_MONTAGE
        MultimediaTaskType.VIDEO_GENERATION -> ChatCapability.VIDEO_GENERATION
        MultimediaTaskType.IMAGE_GENERATION -> ChatCapability.IMAGE_GENERATION
        MultimediaTaskType.IMAGE_EDITING, MultimediaTaskType.PHOTO_RESTORATION -> ChatCapability.IMAGE_EDIT
        else -> ChatCapability.NONE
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

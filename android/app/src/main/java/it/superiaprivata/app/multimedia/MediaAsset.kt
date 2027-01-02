package it.superiaprivata.app.multimedia

/**
 * Metadata for a media item owned by a SuperIA chat workspace.
 *
 * The URI is an app-managed content URI, not a filesystem path. The actual
 * bytes remain in app-private storage or in a provider granted by Android.
 */
data class MediaAsset(
    val id: String,
    val workspaceId: String,
    val contentUri: String,
    val mimeType: String,
    val sizeBytes: Long,
    val createdAtEpochMs: Long,
    val source: MediaAssetSource,
    val state: MediaAssetState = MediaAssetState.READY,
    /** Actual duration for audio/video, null when unavailable or not applicable. */
    val durationMs: Long? = null
) {
    init {
        require(id.isNotBlank()) { "Media asset ID must not be blank" }
        require(workspaceId.isNotBlank()) { "Workspace ID must not be blank" }
        require(contentUri.startsWith("content://")) { "Media URI must be a content URI" }
        require(mimeType.matches(Regex("^[a-zA-Z0-9!#$&^_.+-]+/[a-zA-Z0-9!#$&^_.+-]+$"))) {
            "A valid MIME type is required"
        }
        require(sizeBytes >= 0L) { "Media size cannot be negative" }
        require(createdAtEpochMs >= 0L) { "Creation time cannot be negative" }
        require(durationMs == null || durationMs > 0L) { "Media duration must be positive when known" }
    }

    val mediaKind: MediaKind
        get() = when {
            mimeType.startsWith("image/") -> MediaKind.IMAGE
            mimeType.startsWith("video/") -> MediaKind.VIDEO
            mimeType.startsWith("audio/") -> MediaKind.AUDIO
            else -> MediaKind.OTHER
        }
}

enum class MediaKind { IMAGE, VIDEO, AUDIO, OTHER }
enum class MediaAssetSource { CAMERA, PHOTO_PICKER, GENERATED, IMPORTED, AI_MASK }
enum class MediaAssetState { IMPORTING, READY, PROCESSING, FAILED }

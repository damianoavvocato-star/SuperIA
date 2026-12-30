package it.superiaprivata.app.multimedia

/**
 * Provider-neutral contracts for SuperIA's hybrid image/media AI pipeline.
 *
 * These contracts describe capabilities and execution results only. They do
 * not contain provider credentials, endpoints, networking code or billing
 * behavior. Real adapters must be independently reviewed before integration.
 */
enum class MediaAiExecutionMode {
    ON_DEVICE,
    ONLINE
}

enum class MediaAiOperation {
    TEXT_TO_IMAGE,
    IMAGE_EDIT,
    IMAGE_INPAINT,
    OBJECT_INSERT,
    OBJECT_REMOVE,
    BACKGROUND_REPLACE,
    BACKGROUND_EXTEND,
    IMAGE_COMPOSITION,
    IMAGE_VARIATION,
    IMAGE_UPSCALE,
    IMAGE_RESTORE
}

enum class MediaAiAvailability {
    AVAILABLE,
    TEMPORARILY_UNAVAILABLE,
    QUOTA_EXHAUSTED,
    AUTHENTICATION_REQUIRED,
    DISABLED_BY_USER,
    NOT_SUPPORTED
}

/**
 * Public capability description for a local engine or an online provider.
 * Do not put secrets, access tokens or user content in this structure.
 */
data class MediaAiProviderDescriptor(
    val id: String,
    val displayName: String,
    val mode: MediaAiExecutionMode,
    val supportedOperations: Set<MediaAiOperation>,
    val availability: MediaAiAvailability = MediaAiAvailability.AVAILABLE,
    val maximumInputImages: Int = 1,
    val maximumOutputWidth: Int? = null,
    val maximumOutputHeight: Int? = null,
    val requiresUserAuthentication: Boolean = false,
    val termsUrl: String? = null,
    val privacyUrl: String? = null
) {
    init {
        require(id.isNotBlank())
        require(displayName.isNotBlank())
        require(maximumInputImages > 0)
        require(maximumOutputWidth == null || maximumOutputWidth > 0)
        require(maximumOutputHeight == null || maximumOutputHeight > 0)
        require(termsUrl == null || termsUrl.startsWith("https://"))
        require(privacyUrl == null || privacyUrl.startsWith("https://"))
    }

    fun supports(operation: MediaAiOperation): Boolean =
        availability == MediaAiAvailability.AVAILABLE &&
            operation in supportedOperations
}

/**
 * A request references assets already managed by SuperIA's media workspace.
 * The adapter resolves these references through an injected asset gateway;
 * it must not invent storage paths or overwrite the source assets.
 */
data class MediaAiRequest(
    val requestId: String,
    val operation: MediaAiOperation,
    val prompt: String,
    val inputAssetIds: List<String> = emptyList(),
    val maskAssetId: String? = null,
    val outputMimeType: String = "image/png",
    val requestedWidth: Int? = null,
    val requestedHeight: Int? = null,
    val userApprovedOnlineTransfer: Boolean = false
) {
    init {
        require(requestId.isNotBlank())
        require(prompt.isNotBlank() || operation == MediaAiOperation.IMAGE_UPSCALE ||
            operation == MediaAiOperation.IMAGE_RESTORE)
        require(inputAssetIds.none { it.isBlank() })
        require(maskAssetId == null || maskAssetId.isNotBlank())
        require(outputMimeType in setOf("image/png", "image/jpeg", "image/webp"))
        require(requestedWidth == null || requestedWidth > 0)
        require(requestedHeight == null || requestedHeight > 0)
    }
}

data class MediaAiOutput(
    val mimeType: String,
    val bytes: ByteArray,
    val width: Int,
    val height: Int,
    val providerOperationId: String? = null
) {
    init {
        require(mimeType in setOf("image/png", "image/jpeg", "image/webp"))
        require(bytes.isNotEmpty())
        require(width > 0 && height > 0)
    }
}

/**
 * A provider adapter returns bytes and metadata; the orchestrator is
 * responsible for importing accepted output into the encrypted workspace.
 */
data class MediaAiExecutionResult(
    val providerId: String,
    val mode: MediaAiExecutionMode,
    val outputs: List<MediaAiOutput>,
    val modelLabel: String? = null
) {
    init {
        require(providerId.isNotBlank())
        require(outputs.isNotEmpty())
    }
}

data class MediaAiProviderFailure(
    val providerId: String,
    val availability: MediaAiAvailability,
    val message: String,
    val retryable: Boolean
) {
    init {
        require(providerId.isNotBlank())
        require(message.isNotBlank())
    }
}

/**
 * Provider adapter contract. Implementations must enforce their own terms and
 * quotas; SuperIA must never rotate identities or credentials to evade them.
 */
interface MediaAiProvider {
    val descriptor: MediaAiProviderDescriptor

    suspend fun execute(request: MediaAiRequest): Result<MediaAiExecutionResult>
}

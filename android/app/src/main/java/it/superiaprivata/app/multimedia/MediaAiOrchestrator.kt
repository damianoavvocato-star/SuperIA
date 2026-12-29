package it.superiaprivata.app.multimedia

/**
 * Deterministic provider selection and compliant fallback for media AI.
 *
 * The orchestrator has no network stack and no credentials. Providers are
 * injected by the application composition root. The caller remains
 * responsible for importing accepted output into the media workspace.
 */
data class MediaAiRoutingPreferences(
    val preferredMode: MediaAiExecutionMode? = null,
    val allowOnline: Boolean = true,
    val allowOnDevice: Boolean = true,
    val allowFallback: Boolean = true
)

sealed interface MediaAiAttempt {
    data class Success(val result: MediaAiExecutionResult) : MediaAiAttempt
    data class Failure(val failure: MediaAiProviderFailure) : MediaAiAttempt
}

interface RoutedMediaAiProvider {
    val descriptor: MediaAiProviderDescriptor
    suspend fun executeSafely(request: MediaAiRequest): MediaAiAttempt
}

sealed interface MediaAiOrchestrationResult {
    data class Success(
        val result: MediaAiExecutionResult,
        val attemptedProviderIds: List<String>
    ) : MediaAiOrchestrationResult

    data class NoCompatibleProvider(
        val operation: MediaAiOperation,
        val reason: String
    ) : MediaAiOrchestrationResult

    data class AllProvidersFailed(
        val failures: List<MediaAiProviderFailure>
    ) : MediaAiOrchestrationResult
}

class MediaAiOrchestrator(
    providers: List<RoutedMediaAiProvider>
) {
    private val providers = providers.toList()

    /**
     * Online providers are never attempted unless the user has explicitly
     * approved transmission for this request. A paid adapter must not be
     * registered as an eligible free provider by the application.
     */
    suspend fun execute(
        request: MediaAiRequest,
        preferences: MediaAiRoutingPreferences = MediaAiRoutingPreferences()
    ): MediaAiOrchestrationResult {
        val candidates = providers
            .filter { provider ->
                val descriptor = provider.descriptor
                descriptor.supports(request.operation) &&
                    when (descriptor.mode) {
                        MediaAiExecutionMode.ON_DEVICE ->
                            preferences.allowOnDevice
                        MediaAiExecutionMode.ONLINE ->
                            preferences.allowOnline &&
                                request.userApprovedOnlineTransfer
                    }
            }
            .sortedWith(
                compareBy<RoutedMediaAiProvider> {
                    if (preferences.preferredMode == null ||
                        it.descriptor.mode == preferences.preferredMode
                    ) 0 else 1
                }.thenBy { it.descriptor.displayName }
            )

        if (candidates.isEmpty()) {
            val reason = if (providers.any {
                    it.descriptor.mode == MediaAiExecutionMode.ONLINE &&
                        it.descriptor.supports(request.operation)
                } && !request.userApprovedOnlineTransfer) {
                "Online processing requires explicit approval for this request."
            } else {
                "No enabled provider supports this operation."
            }
            return MediaAiOrchestrationResult.NoCompatibleProvider(
                request.operation,
                reason
            )
        }

        val attempted = mutableListOf<String>()
        val failures = mutableListOf<MediaAiProviderFailure>()

        for ((index, provider) in candidates.withIndex()) {
            if (index > 0 && !preferences.allowFallback) break

            val descriptor = provider.descriptor
            attempted += descriptor.id
            when (val attempt = provider.executeSafely(request)) {
                is MediaAiAttempt.Success -> {
                    val result = attempt.result
                    // Prevent adapters from misreporting their execution source.
                    if (result.providerId != descriptor.id ||
                        result.mode != descriptor.mode
                    ) {
                        failures += MediaAiProviderFailure(
                            providerId = descriptor.id,
                            availability = MediaAiAvailability.NOT_SUPPORTED,
                            message = "Provider returned inconsistent identity metadata.",
                            retryable = false
                        )
                        break
                    }
                    return MediaAiOrchestrationResult.Success(
                        result = result,
                        attemptedProviderIds = attempted
                    )
                }

                is MediaAiAttempt.Failure -> {
                    failures += attempt.failure
                    // Do not retry permanent failures or account/consent errors.
                    if (!attempt.failure.retryable ||
                        attempt.failure.availability == MediaAiAvailability.AUTHENTICATION_REQUIRED ||
                        attempt.failure.availability == MediaAiAvailability.DISABLED_BY_USER
                    ) break
                }
            }
        }

        return MediaAiOrchestrationResult.AllProvidersFailed(failures)
    }
}

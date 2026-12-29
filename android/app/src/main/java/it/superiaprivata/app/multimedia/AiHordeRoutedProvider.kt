package it.superiaprivata.app.multimedia

import java.io.IOException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Adapts the low-level AI Horde client to SuperIA's provider-routing contract.
 * Network interruptions are retryable; consent, capability and input errors
 * are permanent and must never trigger an automatic retry.
 */
class AiHordeRoutedProvider(
    private val delegate: MediaAiProvider = AiHordeImageProvider()
) : RoutedMediaAiProvider {

    override val descriptor: MediaAiProviderDescriptor
        get() = delegate.descriptor

    override suspend fun executeSafely(request: MediaAiRequest): MediaAiAttempt {
        return when (val result = delegate.execute(request)) {
            is Result<*> -> {
                result.fold(
                    onSuccess = { output -> MediaAiAttempt.Success(output) },
                    onFailure = { error ->
                        val permanent = error is SecurityException ||
                            error is UnsupportedOperationException ||
                            error is IllegalArgumentException
                        val transientNetwork = error is IOException ||
                            error is SocketException ||
                            error is SocketTimeoutException ||
                            error is UnknownHostException
                        MediaAiAttempt.Failure(
                            MediaAiProviderFailure(
                                providerId = descriptor.id,
                                availability = if (permanent) {
                                    when (error) {
                                        is SecurityException -> MediaAiAvailability.DISABLED_BY_USER
                                        else -> MediaAiAvailability.NOT_SUPPORTED
                                    }
                                } else {
                                    MediaAiAvailability.TEMPORARILY_UNAVAILABLE
                                },
                                message = error.message ?: "AI Horde request failed.",
                                retryable = transientNetwork
                            )
                        )
                    }
                )
            }
        }
    }
}

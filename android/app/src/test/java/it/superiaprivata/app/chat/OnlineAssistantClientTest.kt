package it.superiaprivata.app.chat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import java.net.HttpURLConnection
import java.net.URL
import java.io.ByteArrayOutputStream
import java.io.ByteArrayInputStream
import java.io.InputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class OnlineAssistantClientTest {
    @Test
    fun streamRecoveryScheduleAllowsMoreThanFiveMinutesOfTransientNetworkRecovery() {
        val delays = OnlineAssistantClient.streamRecoveryDelayScheduleMs()
        assertEquals(18, delays.size)
        assertTrue(delays.sum() >= 5 * 60 * 1_000L)
        assertEquals(2_000L, delays.first())
        assertEquals(20_000L, delays.last())
    }


    @Test
    fun openRouterLinkStartRejectsPlainHttpBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.startOpenRouterLink(
                    OnlineConnectionConfig("http://example.test", "device-token")
                )
            }
        }
    }

    @Test
    fun openRouterStatusRequiresConfiguredDeviceToken() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.openRouterLinkStatus(
                    OnlineConnectionConfig("https://example.test", "")
                )
            }
        }
    }

    @Test
    fun openRouterDisconnectRequiresConfiguredDeviceToken() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.disconnectOpenRouter(
                    OnlineConnectionConfig("https://example.test", "")
                )
            }
        }
    }

    @Test
    fun streamingRefusesPlainHttpBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("http://example.test", "test-token"),
                    "Ciao"
                ) {}
            }
        }
    }

    @Test
    fun streamingRequiresDeviceCredentials() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://example.test", ""),
                    "Ciao"
                ) {}
            }
        }
    }

    @Test
    fun streamingRejectsOversizedPromptBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://example.test", "test-token"),
                    "x".repeat(32_001)
                ) {}
            }
        }
    }


    @Test
    fun streamingRejectsInvalidRequestIdBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://example.test", "test-token"),
                    "Ciao",
                    requestId = "not-a-uuid"
                ) {}
            }
        }
    }

    @Test
    fun healthCheckAlsoRejectsPlainHttp() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.checkHealth("http://example.test")
            }
        }
    }

    @Test
    fun authenticatedReadinessRejectsPlainHttp() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.checkOnlineReadiness(
                    OnlineConnectionConfig("http://example.test", "test-token")
                )
            }
        }
    }

    @Test
    fun readinessRejectsBackendThatDoesNotDeclareFreeOnlyMode() {
        val raw = """{"mode":"standard","paid_fallback":false,"providers":[]}"""
        assertThrows(IllegalArgumentException::class.java) {
            OnlineAssistantClient.parseProviderReadiness(raw)
        }
    }

    @Test
    fun readinessRejectsAnyPaidFallbackConfiguration() {
        val raw = """{"mode":"free-only","paid_fallback":true,"providers":[]}"""
        assertThrows(IllegalArgumentException::class.java) {
            OnlineAssistantClient.parseProviderReadiness(raw)
        }
    }

    @Test
    fun readinessRejectsMissingProviderList() {
        val raw = """{"mode":"free-only","paid_fallback":false}"""
        assertThrows(IllegalStateException::class.java) {
            OnlineAssistantClient.parseProviderReadiness(raw)
        }
    }

    @Test
    fun readinessAcceptsFreeOnlyBackendAndReportsAvailableProvider() {
        val raw = """{"mode":"free-only","paid_fallback":false,"providers":[{"id":"groq","enabled":true,"available":true,"state":"ready"}]}"""
        val result = OnlineAssistantClient.parseProviderReadiness(raw)
        assertTrue(result.contains("groq"))
        assertTrue(result.contains("quota gratuita effettiva"))
    }

    @Test
    fun readinessReportsCooldownWithoutClaimingProviderAvailable() {
        val raw = """{"mode":"free-only","paid_fallback":false,"providers":[{"id":"groq","enabled":true,"available":false,"state":"cooldown","cooldown_seconds":45}]}"""
        val result = OnlineAssistantClient.parseProviderReadiness(raw)
        assertTrue(result.contains("temporaneamente in pausa"))
        assertTrue(result.contains("groq"))
        assertTrue(result.contains("45 s"))
    }

    @Test
    fun readinessReportsWhenNoFreeProviderIsConfigured() {
        val raw = """{"mode":"free-only","paid_fallback":false,"providers":[{"id":"groq","enabled":false,"available":false,"state":"not_configured","cooldown_seconds":0}]}"""
        val result = OnlineAssistantClient.parseProviderReadiness(raw)
        assertTrue(result.contains("nessun provider gratuito è configurato"))
    }

    @Test
    fun authenticatedReadinessRequiresDeviceToken() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.checkOnlineReadiness(
                    OnlineConnectionConfig("https://example.test", "")
                )
            }
        }
    }

    @Test
    fun streamingRejectsEndpointWithQueryBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://example.test?token=unsafe", "test-token"),
                    "Ciao"
                ) {}
            }
        }
    }

    @Test
    fun streamingRejectsEndpointWithUserInfoBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://user:password@example.test", "test-token"),
                    "Ciao"
                ) {}
            }
        }
    }

    @Test
    fun streamingRejectsEndpointWithFragmentBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://example.test/#unsafe", "test-token"),
                    "Ciao"
                ) {}
            }
        }
    }

    @Test
    fun streamingRejectsBlankPromptBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://example.test", "test-token"),
                    "   "
                ) {}
            }
        }
    }


    @Test
    fun tokenRotationRefusesPlainHttpBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.rotate(
                    OnlineConnectionConfig("http://example.test", "device-token")
                )
            }
        }
    }

    @Test
    fun tokenRotationRequiresCurrentDeviceToken() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.rotate(
                    OnlineConnectionConfig("https://example.test", "")
                )
            }
        }
    }

    @Test
    fun selfRevocationRefusesPlainHttpBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.revoke(
                    OnlineConnectionConfig("http://example.test", "device-token")
                )
            }
        }
    }

    @Test
    fun selfRevocationRequiresCurrentDeviceToken() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.revoke(
                    OnlineConnectionConfig("https://example.test", "")
                )
            }
        }
    }


    @Test
    fun tokenRotationRejectsEndpointWithQueryBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.rotate(
                    OnlineConnectionConfig("https://example.test?token=unsafe", "device-token")
                )
            }
        }
    }

    @Test
    fun selfRevocationRejectsEndpointWithUserInfoBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.revoke(
                    OnlineConnectionConfig("https://user:password@example.test", "device-token")
                )
            }
        }
    }

    @Test
    fun streamingRejectsEndpointWithQueryParameters() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://example.test?token=unsafe", "test-token"),
                    "Ciao"
                ) {}
            }
        }
    }

    @Test
    fun streamingRejectsEndpointContainingUserInfo() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://user:password@example.test", "test-token"),
                    "Ciao"
                ) {}
            }
        }
    }

    @Test
    fun streamingRejectsEndpointContainingFragment() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://example.test/#unsafe", "test-token"),
                    "Ciao"
                ) {}
            }
        }
    }



    @Test
    fun sseParserCollectsDeltasAndIgnoresHeartbeatComments() = runBlocking {
        val deltas = mutableListOf<String>()
        val stream = """
            : keep-alive

            event: delta
            data: {"text":"Ciao "}

            : keep-alive

            event: delta
            data: {"text":"mondo"}

            event: done
            data: {"provider":"fake","model":"fake-model"}

        """.trimIndent() + "\n\n"
        val answer = OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) { deltas += it }
        assertEquals("Ciao mondo", answer)
        assertEquals(listOf("Ciao ", "mondo"), deltas)
    }

    @Test
    fun sseParserCombinesMultipleDataLinesIntoOneEvent() = runBlocking {
        val deltas = mutableListOf<String>()
        val stream = """
            event: delta
            data: {"text":
            data: "Ciao mondo"}

            event: done
            data: {"provider":"fake"}

        """.trimIndent() + "\n\n"
        val answer = OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) { deltas += it }
        assertEquals("Ciao mondo", answer)
        assertEquals(listOf("Ciao mondo"), deltas)
    }

    @Test
    fun sseParserDoesNotDispatchUnterminatedEventAtEof() {
        val deltas = mutableListOf<String>()
        val stream = """
            event: delta
            data: {"text":"non ancora completo"}
        """.trimIndent()
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) { deltas += it }
            }
        }
        assertEquals(emptyList<String>(), deltas)
        assertEquals(
            "Il backend ha chiuso il flusso senza completare la risposta.",
            error.message
        )
    }

    @Test
    fun sseParserSurfacesErrorAfterPreservingReceivedDeltas() {
        val deltas = mutableListOf<String>()
        val stream = """
            event: delta
            data: {"text":"testo parziale"}

            event: error
            data: {"message":"Provider interrotto"}

        """.trimIndent() + "\n\n"
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) { deltas += it }
            }
        }
        assertEquals(listOf("testo parziale"), deltas)
        assertEquals("Provider interrotto", error.message)
    }

    @Test
    fun sseParserRejectsEndOfStreamWithoutDoneAndKeepsPartialOutput() {
        val stream = """
            event: delta
            data: {"text":"parziale"}
        """.trimIndent() + "\n\n"
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals(
            "Connessione interrotta: il testo parziale è stato conservato. Puoi riprendere la richiesta.",
            error.message
        )
    }

    @Test
    fun sseParserAcceptsCarriageReturnOnlyLineEndings() = runBlocking {
        val stream = "event: delta\rdata: " + """{"text":"CR-only"}""" + "\r\revent: done\rdata: {}\r\r"
        val deltas = mutableListOf<String>()
        val answer = OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) { deltas += it }
        assertEquals("CR-only", answer)
        assertEquals(listOf("CR-only"), deltas)
    }

    @Test
    fun sseParserEnforcesResponseLimitUsingUtf8BytesNotCharacterCount() {
        val piece = "é".repeat(40 * 1024)
        val event = "event: delta\ndata: " + """{"text":"$piece"}""" + "\n\n"
        val stream = event + event + "event: done\ndata: {}\n\n"
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals("La risposta online supera il limite di sicurezza di 128 KiB.", error.message)
    }

    @Test
    fun sseParserAcceptsCrLfLineEndings() = runBlocking {
        val stream = "event: delta\r\ndata: {\"text\":\"CRLF\"}\r\n\r\nevent: done\r\ndata: {}\r\n\r\n"
        val deltas = mutableListOf<String>()
        val answer = OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) { deltas += it }
        assertEquals("CRLF", answer)
        assertEquals(listOf("CRLF"), deltas)
    }

    @Test
    fun sseParserIgnoresUnknownSseFields() = runBlocking {
        val stream = "id: 42\nretry: 1500\nx-custom: ignored\nevent: delta\ndata: {\"text\":\"ok\"}\n\nevent: done\ndata: {}\n\n"
        val deltas = mutableListOf<String>()
        val answer = OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) { deltas += it }
        assertEquals("ok", answer)
        assertEquals(listOf("ok"), deltas)
    }

    @Test
    fun sseParserRejectsAnOversizedLineBeforeAllocatingItFully() {
        val stream = "x".repeat(128 * 1024 + 1)
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals("Il backend ha inviato una riga SSE troppo lunga.", error.message)
    }

    @Test
    fun sseParserRejectsAnOversizedEventBeforeDispatch() {
        val oversizedText = "x".repeat(64 * 1024)
        val stream = "event: delta\ndata: {\"text\":\"$oversizedText\"}\n\nevent: done\ndata: {}\n\n"
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals("Il backend ha inviato un evento SSE troppo grande.", error.message)
    }

    @Test
    fun sseParserRejectsAResponseLargerThanTheConfiguredLimit() = runBlocking {
        val piece = "x".repeat(40 * 1024)
        val event = "event: delta\ndata: {\"text\":\"$piece\"}\n\n"
        val stream = event + event + event + event + "event: done\ndata: {}\n\n"
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals("La risposta online supera il limite di sicurezza di 128 KiB.", error.message)
    }

    @Test
    fun sseParserRejectsUnsupportedEventTypes() {
        val stream = "event: telemetry\ndata: {\"status\":\"working\"}\n\nevent: delta\ndata: {\"text\":\"ok\"}\n\nevent: done\ndata: {}\n\n"
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals("Il backend ha inviato un evento SSE non supportato.", error.message)
    }

    @Test
    fun sseParserDoesNotIgnoreExplicitlyEmptyDoneData() {
        val stream = "event: done\ndata:\n\n"
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals("Il backend ha inviato un evento di completamento non valido.", error.message)
    }

    @Test
    fun sseParserRejectsEmptyDoneEvent() {
        val stream = """
            event: done
            data: {}
        """.trimIndent() + "\n\n"
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals("Il backend ha restituito una risposta vuota.", error.message)
    }



    @Test
    fun sseParserKeepsEarlierDeltaWhenFollowingEventIsMalformed() {
        val deltas = mutableListOf<String>()
        val stream = """
            event: delta
            data: {"text":"prima parte"}

            event: delta
            data: {"text":}

        """.trimIndent() + "\n\n"
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) { deltas += it }
            }
        }
        assertEquals(listOf("prima parte"), deltas)
        assertEquals("Il backend ha inviato un frammento SSE non valido.", error.message)
    }

    @Test
    fun sseParserRejectsMalformedDeltaInsteadOfSilentlyDroppingIt() {
        val stream = """
            event: delta
            data: {"text":}

            event: done
            data: {"provider":"fake"}

        """.trimIndent()
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals("Il backend ha inviato un frammento SSE non valido.", error.message)
    }

    @Test
    fun sseParserRejectsDeltaWithoutStringText() {
        val stream = """
            event: delta
            data: {"text":42}

            event: done
            data: {}

        """.trimIndent()
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals("Il backend ha inviato un frammento SSE senza testo valido.", error.message)
    }

    @Test
    fun sseParserRejectsMalformedCompletionEvent() {
        val stream = """
            event: delta
            data: {"text":"risposta"}

            event: done
            data: {invalid}

        """.trimIndent() + "\n\n"
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
        assertEquals("Il backend ha inviato un evento di completamento non valido.", error.message)
    }

    @Test
    fun sseJsonFieldParserUnescapesControlCharactersAndUnicode() {
        val value = OnlineAssistantClient.extractJsonStringField(
            """{"text":"riga\n\"citazione\" \u00E8"}""",
            "text"
        )
        assertEquals("riga\n\"citazione\" è", value)
    }

    @Test
    fun sseJsonFieldParserRejectsMalformedOrMissingFields() {
        assertEquals(null, OnlineAssistantClient.extractJsonStringField("""{"text":}""", "text"))
        assertEquals(null, OnlineAssistantClient.extractJsonStringField("""{"other":"value"}""", "text"))
    }



    @Test
    fun streamingRejectsUnsupportedStructuredMessageRoleBeforeOpeningConnection() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://example.test", "test-token"),
                    listOf(ChatPromptMessage("tool", "Risultato non ammesso"))
                ) {}
            }
        }
    }

    @Test
    fun streamingRejectsStructuredConversationOverTotalCharacterLimit() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.stream(
                    OnlineConnectionConfig("https://example.test", "test-token"),
                    listOf(
                        ChatPromptMessage("user", "x".repeat(20_000)),
                        ChatPromptMessage("assistant", "y".repeat(12_001))
                    )
                ) {}
            }
        }
    }


    @Test
    fun cancellingStreamCoroutineDisconnectsBlockingHttpConnection() {
        var disconnected = false
        val connection = object : HttpURLConnection(URL("https://example.test")) {
            override fun disconnect() { disconnected = true }
            override fun usingProxy(): Boolean = false
            override fun connect() {}
        }
        val job = Job()
        val handle = registerDisconnectOnCancellation(job, connection)

        job.cancel()

        assertTrue("La connessione deve essere chiusa quando si annulla lo stream", disconnected)
        handle.dispose()
    }

    @Test
    fun normalStreamCompletionDoesNotDisconnectFromCancellationHook() {
        var disconnected = false
        val connection = object : HttpURLConnection(URL("https://example.test")) {
            override fun disconnect() { disconnected = true }
            override fun usingProxy(): Boolean = false
            override fun connect() {}
        }
        val job = Job()
        val handle = registerDisconnectOnCancellation(job, connection)

        job.complete()

        assertEquals(false, disconnected)
        handle.dispose()
    }


    @Test
    fun cancellingStreamWhileSseReadIsBlockedDisconnectsConnection() = runBlocking {
        val readStarted = CountDownLatch(1)
        val disconnectSignal = CountDownLatch(1)
        val disconnected = AtomicBoolean(false)
        val fakeConnection = object : HttpURLConnection(URL("https://example.test/api/v1/chat/stream")) {
            override fun connect() {}
            override fun usingProxy(): Boolean = false
            override fun disconnect() {
                disconnected.set(true)
                disconnectSignal.countDown()
            }
            override fun getOutputStream() = ByteArrayOutputStream()
            override fun getResponseCode(): Int = 200
            override fun getContentType(): String = "text/event-stream; charset=utf-8"
            override fun getInputStream(): InputStream = object : InputStream() {
                override fun read(): Int {
                    readStarted.countDown()
                    disconnectSignal.await()
                    return -1
                }
            }
        }

        val task = async(Dispatchers.Default) {
            OnlineAssistantClient.streamInternal(
                OnlineConnectionConfig("https://example.test", "test-token"),
                listOf(ChatPromptMessage("user", "Ciao")),
                java.util.UUID.randomUUID().toString(),
                { fakeConnection }
            ) {}
        }

        assertTrue("Lo stream deve entrare nella lettura SSE", readStarted.await(3, TimeUnit.SECONDS))
        task.cancel()
        assertTrue("La cancellazione deve sbloccare subito la lettura SSE", disconnectSignal.await(2, TimeUnit.SECONDS))
        task.cancelAndJoin()
        assertTrue("La connessione deve risultare disconnessa", disconnected.get())
    }


    @Test
    fun backendErrorDetailRemovesControlCharactersAndCapsLength() {
        val sanitized = OnlineAssistantClient.sanitizeBackendErrorDetail("errore\u0000\u0007\nseconda riga")
        assertEquals("errore\nseconda riga", sanitized)
        assertEquals(
            OnlineAssistantClient.MAX_BACKEND_ERROR_DETAIL_CHARACTERS,
            OnlineAssistantClient.sanitizeBackendErrorDetail("x".repeat(500)).length
        )
    }

    @Test
    fun backendHttpErrorBodyIsReadOnlyUpToConfiguredByteLimit() {
        val oversized = ByteArrayInputStream("x".repeat(100_000).toByteArray(Charsets.UTF_8))
        val bounded = OnlineAssistantClient.readBoundedHttpErrorBody(oversized)
        assertEquals(OnlineAssistantClient.MAX_HTTP_ERROR_BODY_BYTES, bounded.toByteArray(Charsets.UTF_8).size)
        assertEquals("x".repeat(OnlineAssistantClient.MAX_HTTP_ERROR_BODY_BYTES), bounded)
        assertEquals(100_000 - OnlineAssistantClient.MAX_HTTP_ERROR_BODY_BYTES, oversized.available())
    }

    @Test
    fun streamingRejectsSuccessfulHttpResponseWithNonSseContentType() {
        val fakeConnection = object : HttpURLConnection(URL("https://example.test/api/v1/chat/stream")) {
            override fun connect() {}
            override fun usingProxy(): Boolean = false
            override fun disconnect() {}
            override fun getOutputStream() = ByteArrayOutputStream()
            override fun getInputStream() = ByteArrayInputStream(
                """event: delta
data: {"text":"not an SSE response"}

event: done
data: {}

""".toByteArray(Charsets.UTF_8)
            )
            override fun getResponseCode(): Int = 200
            override fun getContentType(): String = "text/html; charset=utf-8"
        }

        val error = assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.streamInternal(
                    OnlineConnectionConfig("https://example.test", "device-secret"),
                    listOf(ChatPromptMessage("user", "Ciao")),
                    java.util.UUID.randomUUID().toString(),
                    { fakeConnection }
                ) {}
            }
        }
        assertEquals(
            "Il backend ha restituito un formato inatteso: è richiesto uno stream text/event-stream.",
            error.message
        )
    }

    @Test
    fun streamingPostsAuthenticatedConversationAndConsumesServerSentEvents() = runBlocking {
        Dispatchers.setMain(Dispatchers.Unconfined)
        try {
        val requestId = java.util.UUID.randomUUID().toString()
        val output = ByteArrayOutputStream()
        var requestedUrl: URL? = null
        var requestedMethod = ""
        var authorization = ""
        var accept = ""
        val response = listOf("event: delta", "data: {\"text\":\"Risposta online\"}", "", "event: done", "data: {}", "", "").joinToString("\n")
        val fakeConnection = object : HttpURLConnection(URL("https://example.test/api/v1/chat/stream")) {
            override fun connect() {}
            override fun usingProxy(): Boolean = false
            override fun disconnect() {}
            override fun getOutputStream() = output
            override fun getInputStream() = ByteArrayInputStream(response.toByteArray(Charsets.UTF_8))
            override fun getResponseCode(): Int = 200
            override fun getContentType(): String = "text/event-stream; charset=utf-8"
            override fun setRequestMethod(method: String) {
                requestedMethod = method
                super.setRequestMethod(method)
            }
            override fun setRequestProperty(key: String, value: String) {
                when (key.lowercase()) {
                    "authorization" -> authorization = value
                    "accept" -> accept = value
                }
                super.setRequestProperty(key, value)
            }
        }

        val deltas = mutableListOf<String>()
        val answer = OnlineAssistantClient.streamInternal(
            OnlineConnectionConfig("https://example.test", "device-secret"),
            listOf(
                ChatPromptMessage("system", "Sei SuperIA."),
                ChatPromptMessage("user", "Ciao")
            ),
            requestId,
            { url -> requestedUrl = url; fakeConnection }
        ) { deltas += it }

        val body = output.toString(Charsets.UTF_8.name())
        assertEquals("https://example.test/api/v1/chat/stream", requestedUrl.toString())
        assertEquals("POST", requestedMethod)
        assertEquals("Bearer device-secret", authorization)
        assertEquals("text/event-stream", accept)
        assertTrue(body.contains("\"request_id\":\"$requestId\""))
        assertTrue(body.contains("\"role\":\"system\""))
        assertTrue(body.contains("\"content\":\"Ciao\""))
        assertEquals("Risposta online", answer)
        assertEquals(listOf("Risposta online"), deltas)
        } finally {
            Dispatchers.resetMain()
        }
    }


    @Test
    fun sseParserAcceptsExactly128KiBUtf8AcrossMultipleEvents() {
        val chunk = "x".repeat(32 * 1024)
        val stream = buildString {
            repeat(4) {
                append("event: delta\n")
                append("""data: {"text":"$chunk"}""")
                append("\n\n")
            }
            append("event: done\ndata: {}\n\n")
        }
        val answer = runBlocking {
            OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
        }
        assertEquals(128 * 1024, answer.toByteArray(Charsets.UTF_8).size)
    }

    @Test
    fun sseParserRejectsUtf8ResponseAbove128KiBEvenWhenCharacterCountIsLower() {
        val chunk = "€".repeat(21_846)
        assertTrue(chunk.length < 128 * 1024)
        assertTrue(chunk.toByteArray(Charsets.UTF_8).size * 2 > 128 * 1024)
        val stream = buildString {
            repeat(2) {
                append("event: delta\n")
                append("""data: {"text":"$chunk"}""")
                append("\n\n")
            }
            append("event: done\ndata: {}\n\n")
        }
        assertThrows(IllegalStateException::class.java) {
            runBlocking {
                OnlineAssistantClient.consumeSseEvents(stream.reader().buffered()) {}
            }
        }
    }
    @Test
    fun freeResearchClientsRejectPlainHttpBeforeNetwork() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { OnlineResearchClient.searchWeb(OnlineConnectionConfig("http://example.test", "token"), "ricerca prova") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { OnlineResearchClient.searchScholarly(OnlineConnectionConfig("http://example.test", "token"), "ricerca prova") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { OnlineResearchClient.readUrl(OnlineConnectionConfig("http://example.test", "token"), "https://example.org") }
        }
    }

    @Test
    fun freeResearchClientsRequirePairedDeviceCredentials() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { OnlineResearchClient.searchWeb(OnlineConnectionConfig("https://example.test", ""), "ricerca prova") }
        }
    }

    @Test
    fun freeResearchClientsRejectTooShortQueriesBeforeNetwork() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { OnlineResearchClient.searchScholarly(OnlineConnectionConfig("https://example.test", "token"), "x") }
        }
    }


    @Test
    fun crossrefAndWikipediaClientsValidateQueriesBeforeNetwork() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { OnlineResearchClient.searchCrossref(OnlineConnectionConfig("https://example.test", "token"), "x") }
        }
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { OnlineResearchClient.searchWikipedia(OnlineConnectionConfig("https://example.test", "token"), "x") }
        }
    }



    @Test
    fun arxivClientValidatesQueryBeforeNetwork() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { OnlineResearchClient.searchArxiv(OnlineConnectionConfig("https://example.test", "token"), "x") }
        }
    }


    @Test
    fun anonymousHordePayloadIncludesContextFitAndFullConversation() {
        val payload = buildAnonymousHordeChatPayload(
            listOf(ChatPromptMessage("system", "Rispondi in italiano"), ChatPromptMessage("user", "Ciao")),
            listOf("model-a", "model-b")
        )
        assertEquals("truncate_oldest", payload.getJSONObject("horde").getString("context_fit"))
        assertFalse(payload.getJSONObject("horde").getBoolean("include_reasoning"))
        assertEquals(2, payload.getJSONArray("messages").length())
        assertEquals("Ciao", payload.getJSONArray("messages").getJSONObject(1).getString("content"))
        assertEquals("model-a", payload.getJSONArray("models").getString(0))
        assertTrue(payload.getBoolean("stream"))
    }

    @Test
    fun anonymousHordePrefersModelsWithLowerQueuePerOnlineWorker() {
        val models = selectAvailableHordeChatModels(
            """{"data":[
                {"id":"busy-model","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":1,"queued":20}},
                {"id":"fast-model","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":2,"queued":0.2}},
                {"id":"backup-model","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":1,"queued":2}}
            ]}"""
        )
        assertEquals(listOf("fast-model", "backup-model", "busy-model"), models)
    }

    @Test
    fun anonymousHordeSkipsMalformedOfflineAndIncompatibleModels() {
        val models = selectAvailableHordeChatModels(
            """{"data":[
                {},
                {"id":null},
                {"id":"offline","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":0,"queued":0}},
                {"id":"no-temperature","supported_parameters":["max_tokens"],"x_horde":{"workers":3,"queued":0}},
                {"id":"  model-valid  ","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":1,"queued":1}}
            ]}"""
        )
        assertEquals(listOf("model-valid"), models)
    }

    @Test
    fun anonymousHordeLimitsModelFallbackListToFiveDistinctModels() {
        val cards = (1..7).joinToString(",") { index ->
            """{"id":"model-$index","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":1,"queued":$index}}"""
        }
        assertEquals(
            listOf("model-1", "model-2", "model-3", "model-4", "model-5"),
            selectAvailableHordeChatModels("""{"data":[$cards]}""")
        )
    }

    @Test
    fun anonymousHordeRejectsEmptyOrMalformedModelCatalog() {
        assertThrows(IllegalStateException::class.java) {
            selectAvailableHordeChatModels("""{"data":[]}""")
        }
        assertThrows(IllegalStateException::class.java) {
            selectAvailableHordeChatModels("""{"models":[]}""")
        }
        assertThrows(IllegalStateException::class.java) {
            selectAvailableHordeChatModels(
                """{"data":[{"id":"offline","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":0,"queued":0}}]}"""
            )
        }
    }

    @Test
    fun chatFailuresAreTranslatedIntoSafeActionableItalianMessages() {
        assertTrue(friendlyChatFailure(java.net.SocketTimeoutException("Read timed out"))
            .contains("impiegando troppo tempo"))
        assertTrue(friendlyChatFailure(IllegalStateException("AI Horde HTTP 429: rate limit"))
            .contains("richieste gratuite"))
        assertTrue(friendlyChatFailure(IllegalStateException("No eligible worker"))
            .contains("modelli gratuiti disponibili"))
        assertTrue(friendlyChatFailure(IllegalStateException("AI Horde ha interrotto la risposta"))
            .contains("testo ricevuto è conservato"))
        assertTrue(friendlyChatFailure(java.io.IOException("Connection reset"))
            .contains("connessione Internet"))
    }

    @Test
    fun chatFailuresNeverExposeRawProviderDetails() {
        val message = friendlyChatFailure(IllegalStateException("secret-token internal provider payload"))
        assertFalse(message.contains("secret-token"))
        assertFalse(message.contains("provider payload"))
        assertTrue(message.contains("messaggio è conservato"))
    }

    @Test
    fun anonymousHordeSseCollectsOpenAiCompatibleDeltasAndDoneMarker() = runBlocking {
        val deltas = mutableListOf<String>()
        val stream = """
            : keep-alive

            data: {"choices":[{"delta":{"content":"Ciao "},"finish_reason":null}]}

            data: {"choices":[{"delta":{"content":"SuperIA"},"finish_reason":null}]}

            data: [DONE]

        """.trimIndent() + "\n"
        val answer = consumeOpenAiChatSse(stream.reader().buffered()) { deltas += it }
        assertEquals("Ciao SuperIA", answer)
        assertEquals(listOf("Ciao ", "SuperIA"), deltas)
    }

    @Test
    fun anonymousHordeSseStopsAtDoneAndIgnoresTrailingProviderData() = runBlocking {
        val stream = """
            data: {"choices":[{"delta":{"content":"Risposta completa"}}]}

            data: [DONE]

            data: this trailing payload must never be parsed

        """.trimIndent() + "\n"
        val deltas = mutableListOf<String>()
        val answer = consumeOpenAiChatSse(stream.reader().buffered()) { deltas += it }
        assertEquals("Risposta completa", answer)
        assertEquals(listOf("Risposta completa"), deltas)
    }

    @Test
    fun anonymousHordeSseSurfacesProviderErrorsWithoutRetry() {
        val stream = """data: {"error":{"message":"No eligible worker"}}

"""
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking { consumeOpenAiChatSse(stream.reader().buffered()) {} }
        }
        assertEquals("No eligible worker", error.message)
    }

    @Test
    fun anonymousHordeSseRejectsMissingDoneMarker() {
        val stream = """data: {"choices":[{"delta":{"content":"parziale"}}]}

"""
        val error = assertThrows(IllegalStateException::class.java) {
            runBlocking { consumeOpenAiChatSse(stream.reader().buffered()) {} }
        }
        assertTrue(error.message!!.contains("interrotto"))
    }

    @Test
    fun anonymousHordeRejectsEmptyConversationBeforeNetwork() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking { OnlineAssistantClient.streamAnonymousHorde(emptyList()) {} }
        }
    }

    @Test
    fun anonymousHordeRejectsOversizedConversationBeforeNetwork() {
        assertThrows(IllegalArgumentException::class.java) {
            runBlocking {
                OnlineAssistantClient.streamAnonymousHorde(
                    listOf(ChatPromptMessage("user", "x".repeat(32_001))
                )) {}
            }
        }
    }




    @Test
    fun anonymousHordeDiscoversModelsAndPostsTheEntireMultiTurnConversation() = runBlocking {
        Dispatchers.setMain(Dispatchers.Unconfined)
        try {
            class RecordingConnection(
                url: URL,
                private val response: String,
                private val responseType: String
            ) : HttpURLConnection(url) {
                val requestBody = ByteArrayOutputStream()
                val requestHeaders = mutableMapOf<String, String>()
                override fun connect() {}
                override fun usingProxy(): Boolean = false
                override fun disconnect() {}
                override fun getOutputStream() = requestBody
                override fun getInputStream() = ByteArrayInputStream(response.toByteArray(Charsets.UTF_8))
                override fun getResponseCode(): Int = 200
                override fun getContentType(): String = responseType
                override fun setRequestProperty(key: String, value: String) {
                    requestHeaders[key.lowercase()] = value
                    super.setRequestProperty(key, value)
                }
            }

            val modelResponse = """{"data":[{"id":"free-model","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":2,"queued":0}}]}"""
            val chatResponse = "data: " + """{"choices":[{"delta":{"content":"Ricordo il primo turno"},"finish_reason":null}]}""" + "\n\ndata: [DONE]\n\n"
            val opened = mutableListOf<RecordingConnection>()
            val deltas = mutableListOf<String>()
            val answer = OnlineAssistantClient.streamAnonymousHordeInternal(
                listOf(
                    ChatPromptMessage("system", "Sei SuperIA."),
                    ChatPromptMessage("user", "Mi chiamo Luca."),
                    ChatPromptMessage("assistant", "Piacere, Luca."),
                    ChatPromptMessage("user", "Come mi chiamo?")
                ),
                { url ->
                    val connection = if (url.path.endsWith("/models")) {
                        RecordingConnection(url, modelResponse, "application/json")
                    } else {
                        RecordingConnection(url, chatResponse, "text/event-stream; charset=utf-8")
                    }
                    opened += connection
                    connection
                }
            ) { deltas += it }

            assertEquals("Ricordo il primo turno", answer)
            assertEquals(listOf(answer), deltas)
            assertEquals(2, opened.size)
            assertTrue(opened[0].url.path.endsWith("/v1/models"))
            assertTrue(opened[1].url.path.endsWith("/v1/chat/completions"))
            assertEquals("Bearer 0000000000", opened[0].requestHeaders["authorization"])
            assertEquals("Bearer 0000000000", opened[1].requestHeaders["authorization"])
            assertEquals("application/json", opened[0].requestHeaders["accept"])
            assertEquals("text/event-stream", opened[1].requestHeaders["accept"])

            val payload = org.json.JSONObject(opened[1].requestBody.toString(Charsets.UTF_8.name()))
            assertEquals("free-model", payload.getJSONArray("models").getString(0))
            val messages = payload.getJSONArray("messages")
            assertEquals(4, messages.length())
            assertEquals("system", messages.getJSONObject(0).getString("role"))
            assertEquals("Mi chiamo Luca.", messages.getJSONObject(1).getString("content"))
            assertEquals("assistant", messages.getJSONObject(2).getString("role"))
            assertEquals("Come mi chiamo?", messages.getJSONObject(3).getString("content"))
            assertEquals("truncate_oldest", payload.getJSONObject("horde").getString("context_fit"))
            assertFalse(payload.getJSONObject("horde").getBoolean("include_reasoning"))
            assertTrue(payload.getBoolean("stream"))
        } finally {
            Dispatchers.resetMain()
        }
    }


    @Test
    fun promptBuilderConversationIsForwardedToAnonymousPayloadWithoutFlatteningTurns() {
        val history = listOf(
            ChatLine(101L, "Mi chiamo Luca.", "user"),
            ChatLine(102L, "Piacere, Luca. Come posso aiutarti?", "assistant"),
            ChatLine(103L, "Sto lavorando a SuperIA.", "user")
        )
        val latestQuestion = "Come mi chiamo?"
        val preparedMessages = ChatPromptBuilder.buildMessages(
            history = history,
            newPrompt = latestQuestion,
            documentContext = "Nota: il progetto è un'app Android.",
            memorySummary = "Il nome del progetto è SuperIA."
        )

        val payload = buildAnonymousHordeChatPayload(preparedMessages, listOf("free-model"))
        val transmitted = payload.getJSONArray("messages")

        assertEquals(preparedMessages.size, transmitted.length())
        preparedMessages.forEachIndexed { index, expected ->
            val actual = transmitted.getJSONObject(index)
            assertEquals(expected.role, actual.getString("role"))
            assertEquals(expected.content, actual.getString("content"))
        }
        assertEquals("user", transmitted.getJSONObject(transmitted.length() - 1).getString("role"))
        assertEquals(latestQuestion, transmitted.getJSONObject(transmitted.length() - 1).getString("content"))
        assertTrue(preparedMessages.any { it.role == "assistant" && it.content.contains("Piacere, Luca") })
        assertTrue(preparedMessages.any { it.content.contains("Nota: il progetto") })
        assertTrue(preparedMessages.any { it.content.contains("Il nome del progetto è SuperIA") })
    }

    @Test
    fun anonymousHordeKeepsUnknownQueueModelsBehindMeasuredWorkersAndDeduplicatesIds() {
        val models = selectAvailableHordeChatModels(
            """{"data":[
                {"id":"unknown-load","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":1}},
                {"id":"measured-load","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":1,"queued":0}},
                {"id":"measured-load","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":8,"queued":0}},
                {"id":"invalid-queue","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":2,"queued":-1}}
            ]}"""
        )

        assertEquals(listOf("measured-load", "unknown-load", "invalid-queue"), models)
    }

    @Test
    fun anonymousHordeDoesNotLetAnIneligibleDuplicateHideAUsableModel() {
        val models = selectAvailableHordeChatModels(
            """{"data":[
                {"id":"shared-model","supported_parameters":["max_tokens"],"x_horde":{"workers":4,"queued":0}},
                {"id":"shared-model","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":2,"queued":1}},
                {"id":"other-model","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":1,"queued":3}}
            ]}"""
        )
        assertEquals(listOf("shared-model", "other-model"), models)
    }

    @Test
    fun interruptedAuthenticatedStreamsAreMarkedRecoverable() {
        assertTrue(OnlineAssistantClient.isRecoverableStreamFailure(java.io.IOException("Connection reset")))
        assertTrue(OnlineAssistantClient.isRecoverableStreamFailure(IllegalStateException("Questa richiesta è già in elaborazione.")))
        assertTrue(OnlineAssistantClient.isRecoverableStreamFailure(IllegalStateException("Il flusso si è interrotto. Il testo già ricevuto resta visibile.")))
        assertTrue(OnlineAssistantClient.isRecoverableStreamFailure(IllegalStateException("Connessione interrotta: il testo parziale è stato conservato.")))
    }

    @Test
    fun permanentValidationErrorsAreNotRetried() {
        assertFalse(OnlineAssistantClient.isRecoverableStreamFailure(IllegalArgumentException("Endpoint HTTPS non valido.")))
        assertFalse(OnlineAssistantClient.isRecoverableStreamFailure(IllegalStateException("Questo ID richiesta è già associato a un contenuto diverso.")))
        assertFalse(OnlineAssistantClient.isRecoverableStreamFailure(IllegalStateException("Provider gratuito non disponibile.")))
    }

    @Test
    fun anonymousHordeRejectsModelFallbackLimitsOutsideSupportedRange() {
        assertThrows(IllegalArgumentException::class.java) {
            selectAvailableHordeChatModels(
                """{"data":[{"id":"model","supported_parameters":["max_tokens","temperature"],"x_horde":{"workers":1,"queued":0}}]}""",
                6
            )
        }
    }
}

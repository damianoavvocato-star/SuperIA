package it.superiaprivata.app.chat

import android.content.Context
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import it.superiaprivata.app.editor.EditorClip
import it.superiaprivata.app.editor.EditorMediaKind
import it.superiaprivata.app.editor.EditorProject
import it.superiaprivata.app.editor.EditorTrack
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.nio.charset.StandardCharsets
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ChatHistoryStoreInstrumentedTest {
    private lateinit var context: Context
    private lateinit var store: ChatHistoryStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        store = ChatHistoryStore(context)
        store.clear()
        store.clearProjectMemory()
        context.getSharedPreferences("superia_private_chat", Context.MODE_PRIVATE)
            .edit().clear().commit()
        context.getSharedPreferences("superia_workspace_migration", Context.MODE_PRIVATE)
            .edit().clear().commit()
        ChatHistoryStore(context, LEGACY_WORKSPACE_ID).apply {
            clear()
            clearProjectMemory()
        }
    }

    @Test
    fun editorProjectIsEncryptedAndScopedToItsWorkspace() {
        val workspaceId = java.util.UUID.randomUUID().toString()
        val otherWorkspaceId = java.util.UUID.randomUUID().toString()
        val workspaceStore = ChatHistoryStore(context, workspaceId)
        val otherWorkspaceStore = ChatHistoryStore(context, otherWorkspaceId)
        val expected = EditorProject(
            id = "workspace-$workspaceId",
            name = "Montaggio privato",
            tracks = listOf(
                EditorTrack(
                    id = "video",
                    name = "Video",
                    kind = EditorMediaKind.VIDEO,
                    clips = listOf(
                        EditorClip(
                            id = "clip-1",
                            assetId = "asset-1",
                            kind = EditorMediaKind.VIDEO,
                            startMs = 0L,
                            durationMs = 4_500L,
                            title = "Ripresa riservata"
                        )
                    )
                )
            )
        )

        workspaceStore.saveEditorProject(expected)

        val archive = File(context.filesDir, "editor_project_$workspaceId.enc")
        val raw = String(archive.readBytes(), StandardCharsets.ISO_8859_1)
        assertFalse(raw.contains("Montaggio privato"))
        assertFalse(raw.contains("Ripresa riservata"))
        assertEquals(expected, workspaceStore.loadEditorProject())
        assertNull(otherWorkspaceStore.loadEditorProject())

        workspaceStore.deleteWorkspaceData()
        assertFalse(archive.exists())
        assertNull(workspaceStore.loadEditorProject())
    }

    @Test
    fun persistsMoreThanOneHundredMessagesAndPendingState() {
        val expected = (0 until 160).map { index ->
            ChatLine(
                id = index.toLong(),
                text = "messaggio riservato $index",
                role = if (index == 159 || index % 2 == 0) "user" else "assistant",
                pending = index == 159
            )
        }

        store.save(expected)

        assertEquals(expected, ChatHistoryStore(context).load())
    }

    @Test
    fun recoversPreviousTranscriptWhenAtomicFileBackupIsTheOnlyCopy() {
        val expected = listOf(
            ChatLine(501L, "cronologia precedente da recuperare", "user"),
            ChatLine(502L, "risposta precedente", "assistant")
        )
        store.save(expected)

        val base = File(context.filesDir, "conversation_history.enc")
        val backup = File(base.absolutePath + ".bak")
        assertTrue("L'archivio principale deve esistere dopo il salvataggio", base.exists())
        assertTrue(base.copyTo(backup, overwrite = true).exists())
        assertTrue("Simula l'interruzione dopo il backup e prima del nuovo file", base.delete())

        assertEquals(expected, ChatHistoryStore(context).load())
        assertTrue("AtomicFile deve ripristinare il file principale", base.exists())
        assertFalse("Il backup recuperato deve essere consumato", backup.exists())
    }

    @Test
    fun explicitClearRemovesAtomicFileBackupsAndPreventsDataResurrection() {
        val transcript = listOf(ChatLine(601L, "da cancellare definitivamente", "user"))
        store.save(transcript)
        store.saveProjectMemory("memoria da cancellare definitivamente")

        val transcriptBase = File(context.filesDir, "conversation_history.enc")
        val memoryBase = File(context.filesDir, "project_memory.enc")
        val transcriptBackup = File(transcriptBase.absolutePath + ".bak")
        val memoryBackup = File(memoryBase.absolutePath + ".bak")
        transcriptBase.copyTo(transcriptBackup, overwrite = true)
        memoryBase.copyTo(memoryBackup, overwrite = true)

        store.clear()
        store.clearProjectMemory()

        assertFalse("La cancellazione cronologia deve rimuovere anche il backup", transcriptBackup.exists())
        assertFalse("La cancellazione memoria deve rimuovere anche il backup", memoryBackup.exists())
        assertTrue(ChatHistoryStore(context).load().isEmpty())
        assertEquals("", ChatHistoryStore(context).loadProjectMemory())
    }

    @Test
    fun transcriptIsEncryptedAtRest() {
        val secret = "testo-che-non-deve-essere-leggibile"
        store.save(listOf(ChatLine(1L, secret, "user")))

        val archive = File(context.filesDir, "conversation_history.enc")
        val raw = String(archive.readBytes(), StandardCharsets.ISO_8859_1)

        assertFalse(raw.contains(secret))
        assertEquals(secret, store.load().single().text)
    }

    @Test
    fun projectMemoryIsEncryptedAtRest() {
        val secret = "memoria-progetto-riservata"
        store.saveProjectMemory(secret)

        val archive = File(context.filesDir, "project_memory.enc")
        val raw = String(archive.readBytes(), StandardCharsets.ISO_8859_1)

        assertFalse(raw.contains(secret))
        assertEquals(secret, store.loadProjectMemory())
    }

    @Test
    fun corruptedProjectMemoryFailsClosedInsteadOfReturningGarbage() {
        store.clearProjectMemory()
        File(context.filesDir, "project_memory.enc").writeBytes(ByteArray(64) { (it * 3).toByte() })

        var failed = false
        try {
            store.loadProjectMemory()
        } catch (_: Exception) {
            failed = true
        }

        assertTrue("Una memoria di progetto alterata non deve essere accettata", failed)
    }

    @Test
    fun missingKeystoreKeyFailsClosedWithoutDestroyingEncryptedProjectMemory() {
        store.saveProjectMemory("memoria privata da preservare")
        val archive = File(context.filesDir, "project_memory.enc")
        val originalBytes = archive.readBytes()

        KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
            deleteEntry("superia_chat_history_aes")
        }

        var failed = false
        try {
            store.loadProjectMemory()
        } catch (_: Exception) {
            failed = true
        }

        assertTrue("La perdita della chiave non deve restituire memoria vuota", failed)
        assertNull(
            "La lettura non deve ricreare una chiave incompatibile",
            KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
                .getKey("superia_chat_history_aes", null)
        )
        assertArrayEquals("L'archivio cifrato deve restare intatto", originalBytes, archive.readBytes())
    }

    @Test
    fun recoversProjectMemoryWhenAtomicFileBackupIsTheOnlyCopy() {
        val expected = "memoria progetto precedente da recuperare"
        store.saveProjectMemory(expected)

        val base = File(context.filesDir, "project_memory.enc")
        val backup = File(base.absolutePath + ".bak")
        assertTrue("La memoria cifrata deve esistere dopo il salvataggio", base.exists())
        assertTrue(base.copyTo(backup, overwrite = true).exists())
        assertTrue("Simula l'interruzione dopo il backup e prima del nuovo file", base.delete())

        assertEquals(expected, ChatHistoryStore(context).loadProjectMemory())
        assertTrue("AtomicFile deve ripristinare il file principale", base.exists())
        assertFalse("Il backup recuperato deve essere consumato", backup.exists())
    }

    @Test
    fun projectMemoryCanBeSavedLoadedAndCleared() {
        store.saveProjectMemory("decisione privata del progetto")

        assertEquals("decisione privata del progetto", store.loadProjectMemory())

        store.clearProjectMemory()

        assertEquals("", store.loadProjectMemory())
    }

    @Test
    fun migratesLegacyEncryptedSharedPreferencesAndRemovesOldCopy() {
        store.save(emptyList()) // Creates the Android Keystore key used by the legacy format.
        store.clear()
        val legacyLine = ChatLine(7L, "messaggio legacy", "user", pending = true)
        val legacyJson = JSONArray().put(
            JSONObject()
                .put("id", legacyLine.id)
                .put("text", legacyLine.text)
                .put("role", legacyLine.role)
                .put("pending", legacyLine.pending)
        ).toString().toByteArray(StandardCharsets.UTF_8)

        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val key = keyStore.getKey("superia_chat_history_aes", null) as SecretKey
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val legacyPacked = cipher.iv + cipher.doFinal(legacyJson)
        val preferences = context.getSharedPreferences("superia_private_chat", Context.MODE_PRIVATE)
        assertTrue(
            preferences.edit()
                .putString("encrypted_history", Base64.encodeToString(legacyPacked, Base64.NO_WRAP))
                .commit()
        )

        assertEquals(listOf(legacyLine), store.load())
        assertNull(preferences.getString("encrypted_history", null))
        assertEquals(listOf(legacyLine), ChatHistoryStore(context).load())
    }

    @Test
    fun corruptedArchiveFailsClosedInsteadOfReturningGarbage() {
        store.clear()
        File(context.filesDir, "conversation_history.enc").writeBytes(ByteArray(64) { it.toByte() })

        var failed = false
        try {
            store.load()
        } catch (_: Exception) {
            failed = true
        }

        assertTrue("Un archivio alterato non deve essere accettato come cronologia valida", failed)
    }


    @Test
    fun missingKeystoreKeyFailsClosedWithoutDestroyingEncryptedArchive() {
        store.save(listOf(ChatLine(77L, "contenuto da preservare", "user")))
        val archive = File(context.filesDir, "conversation_history.enc")
        val originalBytes = archive.readBytes()

        KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
            deleteEntry("superia_chat_history_aes")
        }

        var failed = false
        try {
            store.load()
        } catch (_: Exception) {
            failed = true
        }

        assertTrue("La perdita della chiave non deve produrre una cronologia vuota o corrotta", failed)
        assertNull(
            "La lettura non deve creare silenziosamente una nuova chiave incompatibile",
            KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
                .getKey("superia_chat_history_aes", null)
        )
        assertArrayEquals("Il file cifrato originale deve restare intatto", originalBytes, archive.readBytes())
    }

    @Test
    fun concurrentStoreInstancesSerializeAtomicTranscriptWrites() {
        // Exercise the first-use race: both instances may need to create the Keystore key.
        KeyStore.getInstance("AndroidKeyStore").apply {
            load(null)
            deleteEntry("superia_chat_history_aes")
        }
        val firstStore = ChatHistoryStore(context)
        val secondStore = ChatHistoryStore(context)
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)
        val firstTranscript = (0 until 80).map { ChatLine(it.toLong(), "prima-$it", "user") }
        val secondTranscript = (100 until 180).map { ChatLine(it.toLong(), "seconda-$it", "assistant") }
        try {
            val firstWrite = executor.submit {
                start.await()
                firstStore.save(firstTranscript)
            }
            val secondWrite = executor.submit {
                start.await()
                secondStore.save(secondTranscript)
            }
            start.countDown()
            firstWrite.get(30, TimeUnit.SECONDS)
            secondWrite.get(30, TimeUnit.SECONDS)
            val restored = ChatHistoryStore(context).load()
            assertTrue(restored == firstTranscript || restored == secondTranscript)
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun concurrentArchiveReadersObserveOnlyCompleteTranscripts() {
        // A dedicated workspace prevents slow test workers from touching the shared legacy archive.
        val workspaceId = java.util.UUID.randomUUID().toString()
        val writer = ChatHistoryStore(context, workspaceId)
        val reader = ChatHistoryStore(context, workspaceId)
        val initial = listOf(ChatLine(1L, "iniziale", "user"))
        val replacement = (0 until 120).map {
            ChatLine(it.toLong(), "aggiornamento-$it", if (it % 2 == 0) "user" else "assistant")
        }
        writer.save(initial)
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)
        try {
            val write = executor.submit {
                start.await()
                repeat(8) { writer.save(replacement) }
            }
            val read = executor.submit {
                start.await()
                repeat(16) {
                    val snapshot = reader.load()
                    assertTrue(snapshot == initial || snapshot == replacement)
                }
            }
            start.countDown()
            write.get(120, TimeUnit.SECONDS)
            read.get(120, TimeUnit.SECONDS)
            assertEquals(replacement, reader.load())
        } finally {
            executor.shutdownNow()
            if (executor.awaitTermination(30, TimeUnit.SECONDS)) {
                writer.clear()
                writer.clearProjectMemory()
            }
        }
    }

    @Test
    fun concurrentProjectMemoryReadsAndWritesRemainValid() {
        val writer = ChatHistoryStore(context)
        val reader = ChatHistoryStore(context)
        val first = "memoria iniziale"
        val replacement = "memoria aggiornata con contenuto completo"
        writer.saveProjectMemory(first)
        val start = CountDownLatch(1)
        val executor = Executors.newFixedThreadPool(2)
        try {
            val write = executor.submit {
                start.await()
                repeat(20) { writer.saveProjectMemory(replacement) }
            }
            val read = executor.submit {
                start.await()
                repeat(40) {
                    val snapshot = reader.loadProjectMemory()
                    assertTrue(snapshot == first || snapshot == replacement)
                }
            }
            start.countDown()
            write.get(30, TimeUnit.SECONDS)
            read.get(30, TimeUnit.SECONDS)
            assertEquals(replacement, reader.loadProjectMemory())
        } finally {
            executor.shutdownNow()
        }
    }

    @Test
    fun pendingRequestIdSurvivesStoreRecreationForSafeRetry() {
        val requestId = "9b3f3a2e-5a90-4b9f-8f7e-6c0d4d5e2a11"
        val pending = ChatLine(
            id = 901L,
            text = "Continua la risposta interrotta",
            role = "user",
            pending = true,
            requestId = requestId,
            requestMessages = listOf(
                ChatPromptMessage("system", "Rispondi in italiano."),
                ChatPromptMessage("user", "Mi chiamo Luca."),
                ChatPromptMessage("assistant", "Piacere, Luca."),
                ChatPromptMessage("user", "Continua la risposta interrotta")
            )
        )
        store.save(listOf(pending))

        // A new store instance verifies archive recovery in the same Android process; it does not simulate process death.
        val reopenedStore = ChatHistoryStore(context)
        val restored = reopenedStore.load().single()

        assertEquals(requestId, restored.requestId)
        assertTrue(restored.pending)
        assertEquals(pending.text, restored.text)
        assertEquals(pending.id, restored.id)
        assertEquals(pending.requestMessages, restored.requestMessages)
        assertEquals(4, restored.requestMessages!!.size)
        assertEquals("Mi chiamo Luca.", restored.requestMessages!![1].content)
        assertEquals("Piacere, Luca.", restored.requestMessages!![2].content)
        assertEquals("Continua la risposta interrotta", restored.requestMessages!!.last().content)
    }

    @Test
    fun retryReusesTheSameRequestIdAndCreatesOneOnlyForLegacyEntries() {
        val existing = "9b3f3a2e-5a90-4b9f-8f7e-6c0d4d5e2a11"
        assertEquals(existing, requestIdForRetry(existing))
        val upgraded = requestIdForRetry(null)
        assertEquals(upgraded, requestIdForRetry(upgraded))
        assertTrue(runCatching { java.util.UUID.fromString(upgraded) }.isSuccess)
    }

    @Test
    fun retryStreamReplacesOldPartialOutputThenAppendsOnlyNewDeltas() {
        val partial = "Questa è una risposta interrotta"
        val firstReplayDelta = "Questa è la risposta ripresa"
        val secondReplayDelta = " e completata."
        val afterFirst = mergeRetryStreamDelta(partial, firstReplayDelta, false)
        val afterSecond = mergeRetryStreamDelta(afterFirst, secondReplayDelta, true)

        assertEquals(firstReplayDelta, afterFirst)
        assertEquals("Questa è la risposta ripresa e completata.", afterSecond)
        assertFalse(afterSecond.contains(partial))
    }

    @Test
    fun legacyPendingRequestWithoutIdRemainsReadableAndCanBeUpgraded() {
        // Ensure the device-bound key exists even if another test removed it first.
        store.save(emptyList())
        val legacyJson = JSONArray().put(
            JSONObject()
                .put("id", 902L)
                .put("text", "Richiesta precedente")
                .put("role", "user")
                .put("pending", true)
        ).toString().toByteArray(StandardCharsets.UTF_8)
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        val key = keyStore.getKey("superia_chat_history_aes", null) as SecretKey
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val packed = cipher.iv + cipher.doFinal(legacyJson)
        File(context.filesDir, "conversation_history.enc").writeBytes(packed)

        val restored = ChatHistoryStore(context).load().single()
        assertTrue(restored.pending)
        assertNull(restored.requestId)

        val upgradedId = "0f5e8f75-6e12-4b3b-a0f6-efce3e8a0d55"
        store.save(listOf(restored.copy(requestId = upgradedId)))
        assertEquals(upgradedId, ChatHistoryStore(context).load().single().requestId)
    }
    @Test
    fun duplicatePendingRequestIdsAreRejectedBeforeReplacingArchive() {
        val original = listOf(ChatLine(910L, "cronologia valida", "user"))
        store.save(original)
        val duplicateId = "7a6d3c12-8c4e-4f20-9f15-2e7c3d4a5b60"
        val first = ChatLine(
            id = 911L,
            text = "prima richiesta",
            role = "user",
            pending = true,
            requestId = duplicateId,
            requestMessages = listOf(ChatPromptMessage("user", "prima richiesta"))
        )
        val second = ChatLine(
            id = 912L,
            text = "seconda richiesta",
            role = "user",
            pending = true,
            requestId = duplicateId,
            requestMessages = listOf(ChatPromptMessage("user", "seconda richiesta"))
        )

        var rejected = false
        try {
            store.save(listOf(first, second))
        } catch (_: IllegalArgumentException) {
            rejected = true
        }

        assertTrue("Due richieste pendenti non possono condividere lo stesso UUID", rejected)
        assertEquals("La cronologia precedente deve restare intatta", original, ChatHistoryStore(context).load())
    }

    @Test
    fun retryPayloadCannotBePersistedOnCompletedMessage() {
        val completedWithPayload = ChatLine(
            id = 913L,
            text = "richiesta già completata",
            role = "user",
            pending = false,
            requestId = "8b7e4d23-9d5f-4021-a026-3f8d4e5b6c71",
            requestMessages = listOf(ChatPromptMessage("user", "richiesta già completata"))
        )

        var rejected = false
        try {
            store.save(listOf(completedWithPayload))
        } catch (_: IllegalArgumentException) {
            rejected = true
        }

        assertTrue("Il payload temporaneo deve appartenere solo a richieste pendenti", rejected)
        assertTrue(ChatHistoryStore(context).load().isEmpty())
    }

    @Test
    fun retryPayloadMustMatchPendingUserMessage() {
        val mismatched = ChatLine(
            id = 914L,
            text = "testo visibile",
            role = "user",
            pending = true,
            requestId = "9c8f5e34-0e6a-4132-b137-4a9e5f6c7d82",
            requestMessages = listOf(ChatPromptMessage("user", "payload differente"))
        )

        var rejected = false
        try {
            store.save(listOf(mismatched))
        } catch (_: IllegalArgumentException) {
            rejected = true
        }

        assertTrue("Il payload immutabile deve corrispondere alla riga utente pendente", rejected)
        assertTrue(ChatHistoryStore(context).load().isEmpty())
    }


    @Test
    fun legacyMigrationCopiesEncryptedArchivesAndRetainsSourceAcrossRetries() {
        val transcript = listOf(
            ChatLine(701L, "conversazione storica", "user", pending = true,
                requestId = java.util.UUID.randomUUID().toString(),
                requestMessages = listOf(ChatPromptMessage("user", "conversazione storica")))
        )
        val memory = "decisioni del progetto precedente"
        store.save(transcript)
        store.saveProjectMemory(memory)
        val sourceTranscript = File(context.filesDir, "conversation_history.enc").readBytes()
        val sourceMemory = File(context.filesDir, "project_memory.enc").readBytes()

        val workspace = ChatWorkspaceMigration.migrate(context)
        val destination = ChatHistoryStore(context, workspace.id)
        val destinationTranscriptFile = File(
            context.filesDir, "conversation_history_${workspace.id}.enc"
        )
        val destinationMemoryFile = File(
            context.filesDir, "project_memory_${workspace.id}.enc"
        )

        assertEquals(LEGACY_WORKSPACE_ID, workspace.id)
        assertEquals(transcript, destination.load())
        assertEquals(memory, destination.loadProjectMemory())
        assertArrayEquals(sourceTranscript, destinationTranscriptFile.readBytes())
        assertArrayEquals(sourceMemory, destinationMemoryFile.readBytes())
        assertArrayEquals(sourceTranscript, File(context.filesDir, "conversation_history.enc").readBytes())
        assertArrayEquals(sourceMemory, File(context.filesDir, "project_memory.enc").readBytes())

        ChatWorkspaceMigration.migrate(context)
        assertEquals(transcript, destination.load())
        assertEquals(memory, destination.loadProjectMemory())
        assertArrayEquals(sourceTranscript, File(context.filesDir, "conversation_history.enc").readBytes())
        assertArrayEquals(sourceMemory, File(context.filesDir, "project_memory.enc").readBytes())
    }

    @Test
    fun workspaceArchivesKeepTranscriptsAndMemoryIndependentFromEachOtherAndLegacy() {
        val legacyTranscript = listOf(ChatLine(900L, "cronologia legacy intatta", "user"))
        store.save(legacyTranscript)
        store.saveProjectMemory("memoria legacy intatta")

        val firstId = java.util.UUID.randomUUID().toString()
        val secondId = java.util.UUID.randomUUID().toString()
        val first = ChatHistoryStore(context, firstId)
        val second = ChatHistoryStore(context, secondId)
        val firstTranscript = listOf(ChatLine(1L, "solo progetto uno", "user"))
        val secondTranscript = listOf(ChatLine(1L, "solo progetto due", "user"))

        first.save(firstTranscript)
        first.saveProjectMemory("memoria uno")
        second.save(secondTranscript)
        second.saveProjectMemory("memoria due")

        assertEquals(firstTranscript, ChatHistoryStore(context, firstId).load())
        assertEquals(secondTranscript, ChatHistoryStore(context, secondId).load())
        assertEquals("memoria uno", ChatHistoryStore(context, firstId).loadProjectMemory())
        assertEquals("memoria due", ChatHistoryStore(context, secondId).loadProjectMemory())
        assertEquals(legacyTranscript, ChatHistoryStore(context).load())
        assertEquals("memoria legacy intatta", ChatHistoryStore(context).loadProjectMemory())
        assertTrue(File(context.filesDir, "conversation_history_$firstId.enc").exists())
        assertTrue(File(context.filesDir, "conversation_history_$secondId.enc").exists())
    }

    @Test
    fun workspaceStoreCannotRunLegacyCleanup() {
        val workspace = ChatHistoryStore(context, java.util.UUID.randomUUID().toString())
        var rejected = false
        try {
            workspace.clearLegacyLocalHistoryOnce()
        } catch (_: IllegalStateException) {
            rejected = true
        }
        assertTrue("La pulizia legacy non deve essere invocabile da uno workspace", rejected)
    }
}

package it.superiaprivata.app.chat

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import android.content.Context
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import org.json.JSONObject

@RunWith(AndroidJUnit4::class)
class ChatWorkspaceStoreInstrumentedTest {
    private lateinit var context: Context
    private lateinit var store: ChatWorkspaceStore

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        val file = File(context.filesDir, "chat_workspaces.enc")
        file.delete()
        File(file.absolutePath + ".bak").delete()
        context.getSharedPreferences("superia_workspace_migration", Context.MODE_PRIVATE)
            .edit().clear().commit()
        ChatHistoryStore(context).apply {
            clear()
            clearProjectMemory()
        }
        ChatHistoryStore(context, LEGACY_WORKSPACE_ID).apply {
            clear()
            clearProjectMemory()
        }
        store = ChatWorkspaceStore(context)
    }

    @Test
    fun generatedTitleUsesFirstMessageAndLimitsLength() {
        assertEquals("Ciao SuperIA", generatedChatTitle("  \"Ciao   SuperIA!\"  "))
        assertEquals("Nuova chat", generatedChatTitle("   "))
        assertEquals(46, generatedChatTitle("a".repeat(80)).length)
        assertEquals("a".repeat(45) + "…", generatedChatTitle("a".repeat(80)))
    }

    @Test
    fun createsIndependentChatAndProjectEntriesAndPersistsThem() {
        val chat = store.create("Videogioco")
        val project = store.create("Montaggio video", ChatWorkspace.Kind.PROJECT)

        val restored = ChatWorkspaceStore(context).list()

        assertEquals(2, restored.size)
        assertTrue(restored.any { it.id == chat.id && it.kind == ChatWorkspace.Kind.CHAT })
        assertTrue(restored.any { it.id == project.id && it.kind == ChatWorkspace.Kind.PROJECT })
        assertTrue(chat.id != project.id)
    }


    @Test
    fun switchingBetweenChatsRestoresOnlyEachChatsOwnConversationHistory() {
        val first = store.create("Prima chat")
        val second = store.create("Seconda chat")
        val firstHistory = ChatHistoryStore(context, first.id)
        val secondHistory = ChatHistoryStore(context, second.id)

        firstHistory.save(listOf(
            ChatLine(101L, "Messaggio della prima chat", "user"),
            ChatLine(102L, "Risposta della prima chat", "assistant")
        ))
        secondHistory.save(listOf(
            ChatLine(201L, "Messaggio della seconda chat", "user"),
            ChatLine(202L, "Risposta della seconda chat", "assistant")
        ))

        // Recreate both stores, as happens when the user changes the selected chat.
        val restoredFirst = ChatHistoryStore(context, first.id).load()
        val restoredSecond = ChatHistoryStore(context, second.id).load()

        assertEquals(listOf("Messaggio della prima chat", "Risposta della prima chat"), restoredFirst.map { it.text })
        assertEquals(listOf("Messaggio della seconda chat", "Risposta della seconda chat"), restoredSecond.map { it.text })
        assertTrue(restoredFirst.none { it.text.contains("seconda") })
        assertTrue(restoredSecond.none { it.text.contains("prima") })
    }

    @Test
    fun appRestartRestoresWorkspaceTitlePendingRequestAndFrozenPayload() {
        val chat = store.create("Nuova chat")
        val firstMessage = "Crea un piano dettagliato per il mio progetto"
        store.rename(chat.id, generatedChatTitle(firstMessage))

        val requestId = "123e4567-e89b-42d3-a456-426614174000"
        val frozenPayload = listOf(
            ChatPromptMessage("system", "Contesto già preparato prima dell'interruzione"),
            ChatPromptMessage("user", firstMessage)
        )
        val pendingHistory = listOf(
            ChatLine(301L, firstMessage, "user", pending = true, requestId = requestId, requestMessages = frozenPayload),
            ChatLine(302L, "Risposta parziale già ricevuta", "assistant")
        )
        ChatHistoryStore(context, chat.id).save(pendingHistory)

        // Simulate process recreation: no in-memory store or workspace object is reused.
        val restoredWorkspace = ChatWorkspaceStore(context).list().single { it.id == chat.id }
        val restoredHistory = ChatHistoryStore(context, restoredWorkspace.id).load()

        assertEquals(firstMessage, restoredWorkspace.title)
        assertEquals(pendingHistory, restoredHistory)
        assertTrue(restoredHistory.first().pending)
        assertEquals(requestId, restoredHistory.first().requestId)
        assertEquals(frozenPayload, restoredHistory.first().requestMessages)
        assertEquals("Risposta parziale già ricevuta", restoredHistory.last().text)
    }

    @Test
    fun retryReusesRequestIdAndReplacesPartialOutputBeforeAppendingReplayChunks() {
        val requestId = java.util.UUID.randomUUID().toString()

        assertEquals(requestId, requestIdForRetry(requestId))

        val stalePartial = "Risposta parziale prima dell'interruzione"
        val replayFirstChunk = "Risposta completa dall'inizio"
        val replaySecondChunk = " e continua."

        val afterFirstChunk = mergeRetryStreamDelta(
            stalePartial,
            replayFirstChunk,
            hasReceivedNewOutput = false
        )
        val afterSecondChunk = mergeRetryStreamDelta(
            afterFirstChunk,
            replaySecondChunk,
            hasReceivedNewOutput = true
        )

        assertEquals(replayFirstChunk, afterFirstChunk)
        assertEquals(replayFirstChunk + replaySecondChunk, afterSecondChunk)
        assertFalse(afterSecondChunk.contains(stalePartial))
    }

    @Test
    fun renameAndArchiveAffectOnlySelectedWorkspace() {
        val first = store.create("Prima chat")
        val second = store.create("Seconda chat")

        store.rename(first.id, "Gioco strategico")
        store.setArchived(first.id, true)

        assertEquals("Gioco strategico", store.list().single { it.id == first.id }.title)
        assertTrue(store.list().single { it.id == first.id }.archived)
        assertFalse(store.list(includeArchived = false).any { it.id == first.id })
        assertTrue(store.list(includeArchived = false).any { it.id == second.id })
    }

    @Test
    fun permanentDeletionRemovesOnlySelectedWorkspaceAndPreservesLegacyAndOtherChat() {
        val legacy = store.ensureLegacyWorkspace()
        val target = store.create("Da eliminare")
        val other = store.create("Da conservare")

        ChatHistoryStore(context, legacy.id).save(listOf(ChatLine(1L, "cronologia storica", "user")))
        ChatHistoryStore(context, target.id).apply {
            save(listOf(ChatLine(2L, "segreto da eliminare", "user")))
            saveProjectMemory("memoria da eliminare")
        }
        File(context.filesDir, "conversation_history_${target.id}.enc").copyTo(
            File(context.filesDir, "conversation_history_${target.id}.enc.bak"),
            overwrite = true
        )
        File(context.filesDir, "project_memory_${target.id}.enc").copyTo(
            File(context.filesDir, "project_memory_${target.id}.enc.bak"),
            overwrite = true
        )
        ChatHistoryStore(context, other.id).apply {
            save(listOf(ChatLine(3L, "segreto da conservare", "user")))
            saveProjectMemory("memoria da conservare")
        }
        val targetMediaDir = File(context.filesDir, "media/${target.id}").apply { mkdirs() }
        val targetMediaId = writeEncryptedMediaAsset(target.id, targetMediaDir, "immagine-target")
        val targetMediaCopy = File(targetMediaDir, "$targetMediaId.media.enc")
        val targetMediaMetadata = File(targetMediaDir, "$targetMediaId.meta.enc")
        val otherMediaDir = File(context.filesDir, "media/${other.id}").apply { mkdirs() }
        val otherMediaId = writeEncryptedMediaAsset(other.id, otherMediaDir, "immagine-altro")
        val otherMediaCopy = File(otherMediaDir, "$otherMediaId.media.enc")

        val result = ChatWorkspaceDeletion.delete(context, target.id)

        assertEquals(other.id, result.activeWorkspaceId)
        assertFalse(store.list().any { it.id == target.id })
        assertTrue(store.list().any { it.id == other.id })
        assertTrue(store.list().any { it.id == legacy.id })
        assertTrue(ChatHistoryStore(context, target.id).load().isEmpty())
        assertEquals("", ChatHistoryStore(context, target.id).loadProjectMemory())
        assertEquals("segreto da conservare", ChatHistoryStore(context, other.id).load().single().text)
        assertEquals("memoria da conservare", ChatHistoryStore(context, other.id).loadProjectMemory())
        assertEquals("cronologia storica", ChatHistoryStore(context, legacy.id).load().single().text)
        assertFalse(File(context.filesDir, "conversation_history_${target.id}.enc").exists())
        assertFalse(File(context.filesDir, "project_memory_${target.id}.enc").exists())
        assertFalse(File(context.filesDir, "conversation_history_${target.id}.enc.bak").exists())
        assertFalse(File(context.filesDir, "project_memory_${target.id}.enc.bak").exists())
        assertFalse(File(context.filesDir, "documents/${target.id}").exists())
        assertFalse(targetMediaCopy.exists())
        assertFalse(targetMediaMetadata.exists())
        assertTrue(otherMediaCopy.exists())
    }

    @Test
    fun legacyWorkspaceCannotBeDeletedBeforeMigrationVerification() {
        val legacy = store.ensureLegacyWorkspace()
        ChatHistoryStore(context, legacy.id).save(listOf(ChatLine(4L, "non eliminare", "user")))

        assertTrue(runCatching { ChatWorkspaceDeletion.delete(context, legacy.id) }.isFailure)
        assertTrue(store.list().any { it.id == legacy.id })
        assertEquals("non eliminare", ChatHistoryStore(context, legacy.id).load().single().text)
    }

    @Test
    fun migratedLegacyWorkspaceCanBeDeletedAndIsNotRecreatedOnStartup() {
        val source = ChatHistoryStore(context)
        val expected = listOf(ChatLine(40L, "vecchia conversazione da eliminare", "user"))
        source.save(expected)
        source.saveProjectMemory("memoria legacy da eliminare")

        val legacy = ChatWorkspaceMigration.migrate(context)
        assertEquals(expected, ChatHistoryStore(context, legacy.id).load())
        assertEquals("memoria legacy da eliminare", ChatHistoryStore(context, legacy.id).loadProjectMemory())
        // The live workspace may diverge from the retained migration copy after use.
        ChatHistoryStore(context, legacy.id).apply {
            save(expected + ChatLine(41L, "messaggio successivo alla migrazione", "user"))
            saveProjectMemory("memoria aggiornata")
        }

        val result = ChatWorkspaceDeletion.delete(context, legacy.id)

        assertEquals(result.activeWorkspaceId, ChatWorkspaceMigration.migrate(context).id)
        assertFalse(store.list().any { it.id == legacy.id })
        assertFalse(File(context.filesDir, "conversation_history.enc").exists())
        assertFalse(File(context.filesDir, "project_memory.enc").exists())
        assertFalse(File(context.filesDir, "conversation_history_${legacy.id}.enc").exists())
        assertFalse(File(context.filesDir, "project_memory_${legacy.id}.enc").exists())
    }

    @Test
    fun workspaceIndexIsEncryptedAtRest() {
        val secretTitle = "Titolo progetto riservato"
        store.create(secretTitle)

        val raw = String(
            File(context.filesDir, "chat_workspaces.enc").readBytes(),
            Charsets.ISO_8859_1
        )

        assertFalse(raw.contains(secretTitle))
        assertEquals(secretTitle, store.list().single().title)
    }

    @Test
    fun corruptedIndexFailsClosedInsteadOfReturningAnEmptyWorkspaceList() {
        File(context.filesDir, "chat_workspaces.enc").writeBytes(ByteArray(64) { (it * 7).toByte() })

        var failed = false
        try {
            store.list()
        } catch (_: Exception) {
            failed = true
        }

        assertTrue("Un indice alterato non deve essere interpretato come archivio vuoto", failed)
    }

    @Test
    fun invalidTitleAndUnknownWorkspaceAreRejected() {
        var blankRejected = false
        try {
            store.create("   ")
        } catch (_: IllegalArgumentException) {
            blankRejected = true
        }
        assertTrue(blankRejected)

        var missingRejected = false
        try {
            store.rename(java.util.UUID.randomUUID().toString(), "Nuovo titolo")
        } catch (_: IllegalStateException) {
            missingRejected = true
        }
        assertTrue(missingRejected)
    }
    private fun writeEncryptedMediaAsset(workspaceId: String, directory: File, sourceName: String): String {
        val key = mediaKey()
        val id = java.util.UUID.randomUUID().toString()
        val clear = byteArrayOf(1, 2, 3)
        val mediaCipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
        File(directory, "$id.media.enc").writeBytes(mediaCipher.iv + mediaCipher.doFinal(clear))
        val metadata = JSONObject()
            .put("id", id)
            .put("workspaceId", workspaceId)
            .put("sourceUri", "content://test/$sourceName")
            .put("mimeType", "image/png")
            .put("sizeBytes", clear.size)
            .put("createdAtEpochMs", System.currentTimeMillis())
            .put("source", "PHOTO_PICKER")
            .put("state", "READY")
            .toString().toByteArray(Charsets.UTF_8)
        val metadataCipher = Cipher.getInstance("AES/GCM/NoPadding").apply { init(Cipher.ENCRYPT_MODE, key) }
        File(directory, "$id.meta.enc").writeBytes(metadataCipher.iv + metadataCipher.doFinal(metadata))
        return id
    }

    private fun mediaKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey("superia_media_assets_aes", null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                "superia_media_assets_aes",
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setKeySize(256)
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }


}

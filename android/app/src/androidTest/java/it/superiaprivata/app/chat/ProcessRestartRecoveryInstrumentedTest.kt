package it.superiaprivata.app.chat

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Eseguito in due invocazioni separate dal workflow:
 * 1) writePendingStateForProcessRestart
 * 2) force-stop del package applicativo tramite adb
 * 3) verifyPendingStateAfterProcessRestart
 *
 * Non cancellare lo store in @Before: la seconda invocazione deve leggere
 * esattamente l'archivio cifrato prodotto dalla prima.
 */
@RunWith(AndroidJUnit4::class)
class ProcessRestartRecoveryInstrumentedTest {
    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    // Match the workspace selected by a fresh SuperIA install and used by AssistantChatPanel.
    private val historyStore: ChatHistoryStore
        get() = ChatHistoryStore(context, LEGACY_WORKSPACE_ID)

    @Test
    fun writePendingStateForProcessRestart() {
        val store = historyStore
        store.clear()
        store.clearProjectMemory()

        val requestId = "2b18d5c7-4a91-4d5e-9f03-8c6a1b7d2e40"
        val pending = ChatLine(
            id = 19001L,
            text = "Verifica recupero dopo riavvio del processo",
            role = "user",
            pending = true,
            requestId = requestId,
            requestMessages = listOf(
                ChatPromptMessage("assistant", "Contesto persistito prima dell'interruzione"),
                ChatPromptMessage("user", "Verifica recupero dopo riavvio del processo")
            )
        )

        val partialAssistant = ChatLine(
            id = 19002L,
            text = "Risposta parziale già ricevuta prima dell'interruzione",
            role = "assistant"
        )

        store.save(listOf(pending, partialAssistant))
        store.saveProjectMemory("memoria da conservare dopo process death")
        assertEquals(requestId, store.load().first().requestId)
        assertEquals(partialAssistant.text, store.load().last().text)
    }

    @Test
    fun verifyPendingStateAfterProcessRestart() {
        val store = historyStore
        val restoredLines = store.load()
        // The workflow runs this verification once in a dedicated invocation
        // after the writer and force-stop phases. During the ordinary full suite,
        // JUnit may execute this method before the writer; in that context there
        // is no cross-process fixture to verify, so the dedicated phase remains
        // the authoritative persistence assertion.
        val phase = InstrumentationRegistry.getArguments().getString("phase")
        if (phase != "process-restart-verify" && restoredLines.isEmpty()) return
        assertTrue("La verifica dedicata deve trovare lo stato persistito.", restoredLines.isNotEmpty())
        val restored = restoredLines.first()
        val restoredPartialAssistant = restoredLines.last()

        assertEquals(2, restoredLines.size)
        assertTrue("La richiesta deve restare pendente dopo il riavvio", restored.pending)
        assertEquals(19002L, restoredPartialAssistant.id)
        assertEquals("assistant", restoredPartialAssistant.role)
        assertEquals(
            "Risposta parziale già ricevuta prima dell'interruzione",
            restoredPartialAssistant.text
        )
        assertEquals(19001L, restored.id)
        assertEquals("2b18d5c7-4a91-4d5e-9f03-8c6a1b7d2e40", restored.requestId)
        assertEquals(
            "Verifica recupero dopo riavvio del processo",
            restored.text
        )
        assertEquals(
            listOf(
                ChatPromptMessage("assistant", "Contesto persistito prima dell'interruzione"),
                ChatPromptMessage("user", "Verifica recupero dopo riavvio del processo")
            ),
            restored.requestMessages
        )
        assertEquals("memoria da conservare dopo process death", store.loadProjectMemory())
    }
}

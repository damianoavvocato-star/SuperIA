package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatResearchIntentTest {
    @Test fun explicitItalianWebRequestsTriggerResearch() {
        assertTrue(ChatResearchIntent.requiresWebResearch("Cerca sul web le ultime novità su Android"))
        assertTrue(ChatResearchIntent.requiresWebResearch("Verifica online le fonti aggiornate"))
        assertTrue(ChatResearchIntent.requiresWebResearch("Quali sono le ultime notizie di oggi?"))
    }

    @Test fun explicitEnglishWebRequestsTriggerResearch() {
        assertTrue(ChatResearchIntent.requiresWebResearch("Search the web for current Android news"))
        assertTrue(ChatResearchIntent.requiresWebResearch("Please look this up online"))
    }

    @Test fun ordinaryQuestionsDoNotTriggerResearch() {
        assertFalse(ChatResearchIntent.requiresWebResearch("Spiegami come funziona Android"))
        assertFalse(ChatResearchIntent.requiresWebResearch("Scrivi una poesia"))
        assertFalse(ChatResearchIntent.requiresWebResearch(""))
    }

    @Test fun researchContextIsInsertedBeforeTheLatestQuestion() {
        val original = listOf(
            ChatPromptMessage("user", "Domanda precedente"),
            ChatPromptMessage("assistant", "Risposta precedente"),
            ChatPromptMessage("user", "Cerca sul web questo argomento")
        )
        val result = ChatResearchIntent.appendResearchContext(
            original,
            listOf(WebResearchHit("Fonte", "https://example.org", "Estratto verificabile", 0.9))
        )
        assertEquals("Cerca sul web questo argomento", result.last().content)
        assertTrue(result.any { it.content.contains("Risultati della ricerca web") })
        assertTrue(result.any { it.content.contains("https://example.org") })
    }

    @Test fun researchContextNeverExceedsPromptBudgetOrDropsLatestQuestion() {
        val latest = "Q".repeat(30_000)
        val result = ChatResearchIntent.appendResearchContext(
            listOf(ChatPromptMessage("user", "old"), ChatPromptMessage("user", latest)),
            listOf(WebResearchHit("Fonte", "https://example.org", "E".repeat(2_000), 1.0))
        )
        assertEquals(latest, result.last().content)
        assertTrue(result.sumOf { it.content.length } <= ChatPromptBuilder.MAX_TOTAL_PROMPT_CHARACTERS)
    }

    @Test fun researchFailureIsDisclosedToTheAssistant() {
        val result = ChatResearchIntent.appendResearchContext(
            listOf(ChatPromptMessage("user", "Cerca online")),
            emptyList(),
            failure = "Backend non disponibile"
        )
        assertTrue(result.any { it.content.contains("non è riuscita") })
    }
}

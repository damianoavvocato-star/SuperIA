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

    @Test fun explicitScientificRequestsTriggerScholarlyResearch() {
        assertTrue(ChatResearchIntent.requiresScholarlyResearch("Cerca studi scientifici sui benefici del sonno"))
        assertTrue(ChatResearchIntent.requiresScholarlyResearch("Trova articoli scientifici sulla fotosintesi"))
        assertTrue(ChatResearchIntent.requiresScholarlyResearch("Search arxiv for recent papers on robotics"))
    }

    @Test fun ordinaryRequestsDoNotTriggerScholarlyResearch() {
        assertFalse(ChatResearchIntent.requiresScholarlyResearch("Spiegami la fotosintesi"))
        assertFalse(ChatResearchIntent.requiresScholarlyResearch("Scrivi un articolo divulgativo"))
    }

    @Test fun formattedScientificContextIsInsertedBeforeLatestQuestionAndBounded() {
        val latest = ChatPromptMessage("user", "Cerca studi scientifici sul sonno")
        val original = listOf(ChatPromptMessage("user", "Prima domanda"), latest)
        val formatted = "Pubblicazioni scientifiche\\nStudio A\\nhttps://example.org"
        val result = ChatResearchIntent.appendFormattedResearchContext(original, formatted)
        assertEquals(latest.content, result.last().content)
        assertTrue(result.any { it.content.contains("Pubblicazioni scientifiche") })
        assertTrue(result.any { it.content.contains("https://example.org") })
        val bounded = ChatResearchIntent.appendFormattedResearchContext(
            listOf(ChatPromptMessage("user", "Q".repeat(30_000))),
            "X".repeat(8_000)
        )
        assertEquals(1, bounded.size)
        assertTrue(bounded.sumOf { it.content.length } <= ChatPromptBuilder.MAX_TOTAL_PROMPT_CHARACTERS)
    }

    @Test fun scholarlyResearchFailureIsDisclosed() {
        val result = ChatResearchIntent.appendFormattedResearchContext(
            listOf(ChatPromptMessage("user", "Cerca studi scientifici")),
            "",
            failure = "Backend non disponibile"
        )
        assertTrue(result.any { it.content.contains("Ricerca scientifica non riuscita") })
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
    @Test fun weatherFailureUsesWeatherSpecificDisclosure() {
        val result = ChatResearchIntent.appendFormattedResearchContext(
            listOf(ChatPromptMessage("user", "Meteo a Roma")),
            "",
            failure = "Servizio temporaneamente non disponibile",
            failureLabel = "Consultazione meteo non riuscita"
        )
        assertTrue(result.any { it.content.contains("Consultazione meteo non riuscita") })
        assertFalse(result.any { it.content.contains("Ricerca scientifica non riuscita") })
    }

    @Test fun weatherQuestionsExtractTheNamedLocation() {
        assertEquals("Mazara del Vallo", ChatResearchIntent.weatherLocation("Che tempo fa a Mazara del Vallo?"))
        assertEquals("Roma", ChatResearchIntent.weatherLocation("meteo a Roma"))
        assertEquals("Monterosso al Mare", ChatResearchIntent.weatherLocation("Previsioni meteo a Monterosso al Mare!"))
        assertEquals(null, ChatResearchIntent.weatherLocation("Che tempo fa?"))
        assertEquals(null, ChatResearchIntent.weatherLocation("Il clima mediterraneo è mite"))
    }
    @Test fun newsRequestsExtractTopicAndAvoidGenericQuestions() {
        assertEquals("elezioni italiane", ChatResearchIntent.newsQuery("Ultime notizie su elezioni italiane?"))
        assertEquals("tecnologia", ChatResearchIntent.newsQuery("notizie di oggi su tecnologia"))
        assertEquals("climate change", ChatResearchIntent.newsQuery("latest news about climate change"))
        assertEquals(null, ChatResearchIntent.newsQuery("Quali sono le notizie più importanti?"))
        assertEquals(false, ChatResearchIntent.requiresNews("Spiegami come funziona il giornalismo"))
    }

    @Test fun trafficQuestionsExtractTheRoadOrPlace() {
        assertEquals("A10 Genova-Ventimiglia", ChatResearchIntent.trafficQuery("Traffico su A10 Genova-Ventimiglia?"))
        assertEquals("Monterosso al Mare", ChatResearchIntent.trafficQuery("situazione traffico su Monterosso al Mare"))
        assertEquals("A1", ChatResearchIntent.trafficQuery("traffic on A1"))
        assertEquals(null, ChatResearchIntent.trafficQuery("Come si forma il traffico?"))
        assertEquals("A12", ChatResearchIntent.trafficQuery("Com'è il traffico sull'A12?"))
        assertEquals("A10", ChatResearchIntent.trafficQuery("C'è traffico su A10?"))
    }

}
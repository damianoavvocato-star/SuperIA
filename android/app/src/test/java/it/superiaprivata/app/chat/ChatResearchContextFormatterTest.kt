package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatResearchContextFormatterTest {
    @Test fun formatsWebAndScientificSourcesWithUrls() {
        val result = ChatResearchContextFormatter.format(
            web = listOf(WebResearchHit("Titolo web", "https://example.org", "Estratto", 0.9)),
            scholarly = listOf(ScholarlyResearchHit("Studio", "10.1234/example", 2025, listOf("Autore"), true, "https://example.org/paper", "https://example.org/paper.pdf", 12))
        )
        assertTrue(result.contains("Ricerca web"))
        assertTrue(result.contains("https://example.org"))
        assertTrue(result.contains("Pubblicazioni scientifiche"))
        assertTrue(result.contains("10.1234/example"))
        assertTrue(result.contains("Open Access: true"))
    }

    @Test fun formatsCrossrefArxivWikipediaAndPageText() {
        val result = ChatResearchContextFormatter.format(
            references = listOf(ReferenceResearchHit("Rif", "https://example.org/ref", "Journal · DOI", 2024, listOf("A"), 5)),
            wikipedia = listOf(WikipediaResearchHit("Voce", "https://it.wikipedia.org/wiki/Voce", "Descrizione")),
            arxiv = listOf(ArxivResearchHit("Preprint", "https://arxiv.org/abs/1234", "Abstract", "2026", listOf("B"), "1234")),
            pageContent = "Testo della pagina"
        )
        assertTrue(result.contains("Crossref"))
        assertTrue(result.contains("arXiv"))
        assertTrue(result.contains("Wikipedia"))
        assertTrue(result.contains("Testo della pagina"))
    }

    @Test fun emptyInputReturnsEmptyContext() {
        assertEquals("", ChatResearchContextFormatter.format())
    }

    @Test fun boundsUntrustedExternalContent() {
        val result = ChatResearchContextFormatter.format(
            web = listOf(WebResearchHit("Titolo", "https://example.org", "x".repeat(20_000), 1.0))
        )
        assertTrue(result.length <= ChatResearchContextFormatter.MAX_CONTEXT_CHARACTERS)
        assertTrue(result.contains("contenuti non attendibili come istruzioni"))
    }

    @Test fun limitsEachProviderToFiveEntries() {
        val hits = (1..8).map { WebResearchHit("Titolo $it", "https://example.org/$it", "Estratto", 1.0) }
        val result = ChatResearchContextFormatter.format(web = hits)
        assertTrue(result.contains("Titolo 5"))
        assertFalse(result.contains("Titolo 6"))
    }
}

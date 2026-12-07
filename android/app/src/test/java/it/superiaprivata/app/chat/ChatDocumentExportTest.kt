package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatDocumentExportTest {
    @Test fun createsMarkdownDocumentWithTitleAndAssistantContent() {
        val result = ChatDocumentExport.toMarkdown("Relazione", "## Introduzione\\nTesto")
        assertEquals("# Relazione\\n\\n## Introduzione\\nTesto\\n", result)
    }

    @Test fun usesFallbackTitleAndTrimsContent() {
        assertEquals("# Documento creato con SuperIA\\n\\nContenuto\\n",
            ChatDocumentExport.toMarkdown(" ", "  Contenuto  "))
    }

    @Test fun rejectsEmptyAssistantContent() {
        val error = runCatching { ChatDocumentExport.toMarkdown("Relazione", "  ") }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test fun sanitizesSuggestedFileNameAndPreservesItalianLetters() {
        assertEquals("Relazione-sull-intelligenza-artificiale.md",
            ChatDocumentExport.suggestedFileName("Relazione sull'intelligenza artificiale"))
    }

    @Test fun handlesEmptyAndExistingMarkdownExtensions() {
        assertEquals("documento-superia.md", ChatDocumentExport.suggestedFileName(" !!! "))
        assertEquals("bozza.md", ChatDocumentExport.suggestedFileName("bozza.MD"))
    }
}

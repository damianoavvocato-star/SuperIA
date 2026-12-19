package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatDocumentImagePromptContextTest {
    @Test fun exposesOnlyDistinctImageHandlesBeforeLatestUserRequest() {
        val messages = listOf(
            ChatPromptMessage("user", "Ciao"),
            ChatPromptMessage("assistant", "Dimmi pure"),
            ChatPromptMessage("user", "Prepara una relazione con le foto")
        )
        val result = ChatDocumentImagePromptContext.appendAvailableImages(
            messages,
            listOf("immagine-42", "immagine-84", "immagine-42")
        )
        assertEquals("Prepara una relazione con le foto", result.last().content)
        assertTrue(result[result.lastIndex - 1].content.contains("immagine-42"))
        assertTrue(result[result.lastIndex - 1].content.contains("immagine-84"))
        assertTrue(result[result.lastIndex - 1].content.contains("attachment:NOME_ESATTO"))
    }

    @Test fun doesNotModifyMessagesWhenNoImagesAreAvailable() {
        val messages = listOf(ChatPromptMessage("user", "Test"))
        assertEquals(messages, ChatDocumentImagePromptContext.appendAvailableImages(messages, emptyList()))
    }
}

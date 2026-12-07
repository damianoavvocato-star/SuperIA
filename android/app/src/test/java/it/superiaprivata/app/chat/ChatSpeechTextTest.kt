package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSpeechTextTest {
    @Test
    fun recognizesItalianAndEnglishReadAloudCommands() {
        assertTrue(ChatSpeechText.isReadAloudRequest("Leggi questo testo ad alta voce"))
        assertTrue(ChatSpeechText.isReadAloudRequest("Puoi leggimi ad alta voce?"))
        assertTrue(ChatSpeechText.isReadAloudRequest("Please read this aloud"))
        assertTrue(!ChatSpeechText.isReadAloudRequest("Riassumi questo testo"))
        assertTrue(!ChatSpeechText.isReadAloudRequest("Leggi questo testo e spiegamelo"))
    }

    @Test
    fun keepsShortItalianTextReadable() {
        assertEquals(
            listOf("Ciao, come stai?"),
            ChatSpeechText.chunks("Ciao, come stai?")
        )
    }

    @Test
    fun removesCommonMarkdownNoiseAndKeepsLinkLabel() {
        assertEquals(
            listOf("Titolo Una frase con enfasi. Apri documentazione link"),
            ChatSpeechText.chunks("## Titolo\nUna frase con **enfasi**. [Apri documentazione](https://example.com) https://example.com")
        )
    }

    @Test
    fun splitsLongTextAtWordBoundaries() {
        val chunks = ChatSpeechText.chunks("uno due tre quattro cinque", maxChars = 8)
        assertEquals(listOf("uno due", "tre", "quattro", "cinque"), chunks)
        assertTrue(chunks.all { it.length <= 8 })
    }

    @Test
    fun splitsSingleOversizedTokenWithoutDroppingCharacters() {
        val token = "x".repeat(21)
        val chunks = ChatSpeechText.chunks(token, maxChars = 8)
        assertEquals(listOf("xxxxxxxx", "xxxxxxxx", "xxxxx"), chunks)
        assertEquals(token, chunks.joinToString(""))
    }

    @Test
    fun emptyTextProducesNoSpeechAndCodeBlockGetsShortPlaceholder() {
        assertTrue(ChatSpeechText.chunks("  ").isEmpty())
        assertEquals(listOf("blocco di codice"), ChatSpeechText.chunks("```kotlin\nval x = 1\n```"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsNonPositiveChunkLimit() {
        ChatSpeechText.chunks("testo", maxChars = 0)
    }
}

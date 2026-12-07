package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ChatProjectIntentRouterTest {
    @Test fun recognizesExplicitGameCreationRequests() {
        val intent = ChatProjectIntentRouter.detect("Crea un gioco strategico per Android")
        assertEquals("Gioco", intent?.projectType)
        assertEquals("Gioco · gioco strategico per Android", intent?.suggestedTitle)
    }

    @Test fun recognizesAndroidAppCreationRequests() {
        val intent = ChatProjectIntentRouter.detect("Voglio creare un'app per gestire le spese")
        assertEquals("App Android", intent?.projectType)
        assertEquals(true, intent?.suggestedTitle?.startsWith("App · "))
    }

    @Test fun recognizesSoftwareAndWebsiteProjects() {
        assertEquals("Progetto software", ChatProjectIntentRouter.detect("Sviluppa un sito web per la mia attività")?.projectType)
        assertEquals("Progetto software", ChatProjectIntentRouter.detect("Realizza un programma per catalogare libri")?.projectType)
    }

    @Test fun doesNotTurnHowToQuestionsIntoNewProjects() {
        assertNull(ChatProjectIntentRouter.detect("Come posso creare un gioco strategico?"))
        assertNull(ChatProjectIntentRouter.detect("Spiegami come sviluppare un'app Android"))
    }

    @Test fun ordinaryConversationDoesNotCreateAProject() {
        assertNull(ChatProjectIntentRouter.detect("Ciao, come stai?"))
        assertNull(ChatProjectIntentRouter.detect("Quali sono i migliori giochi strategici?"))
    }
}

package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Test

class ChatCapabilityRouterTest {
    @Test fun recognizesItalianVideoMontageRequests() {
        assertEquals(ChatCapability.VIDEO_MONTAGE, ChatCapabilityRouter.route("Crea un montaggio con queste foto e video"))
        assertEquals(ChatCapability.VIDEO_MONTAGE, ChatCapabilityRouter.route("Unisci questi clip e aggiungi transizioni"))
        assertEquals(ChatCapability.VIDEO_MONTAGE, ChatCapabilityRouter.route("Modifica il video e taglia l'inizio"))
    }
    @Test fun recognizesVideoGenerationSeparatelyFromEditing() {
        assertEquals(ChatCapability.VIDEO_GENERATION, ChatCapabilityRouter.route("Genera un video da questo testo"))
    }
    @Test fun recognizesImageGeneration() {
        assertEquals(ChatCapability.IMAGE_GENERATION, ChatCapabilityRouter.route("Crea un'immagine di un paesaggio"))
    }
    @Test fun leavesOrdinaryConversationOnTheChatPath() {
        assertEquals(ChatCapability.NONE, ChatCapabilityRouter.route("Come posso imparare a montare video?"))
        assertEquals(ChatCapability.NONE, ChatCapabilityRouter.route("Ciao, come stai?"))
    }
}

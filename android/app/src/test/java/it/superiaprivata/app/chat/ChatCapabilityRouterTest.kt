package it.superiaprivata.app.chat

import org.junit.Assert.assertEquals
import org.junit.Test
import it.superiaprivata.app.multimedia.MediaAsset
import it.superiaprivata.app.multimedia.MediaAssetSource

class ChatCapabilityRouterTest {
    @Test fun recognizesItalianVideoMontageRequests() {
        assertEquals(ChatCapability.VIDEO_MONTAGE, ChatCapabilityRouter.route("Crea un montaggio con queste foto e video"))
        assertEquals(ChatCapability.VIDEO_MONTAGE, ChatCapabilityRouter.route("Unisci questi clip e aggiungi transizioni"))
        assertEquals(ChatCapability.VIDEO_MONTAGE, ChatCapabilityRouter.route("Modifica il video e taglia l'inizio"))
    }
    @Test fun recognizesVideoGenerationSeparatelyFromEditing() {
        assertEquals(ChatCapability.VIDEO_GENERATION, ChatCapabilityRouter.route("Genera un video da questo testo"))
    }
    @Test fun recognizesPhotoEditingAndRestoration() {
        assertEquals(ChatCapability.IMAGE_EDIT, ChatCapabilityRouter.route("Modifica questa foto e cambia lo sfondo"))
        assertEquals(ChatCapability.IMAGE_EDIT, ChatCapabilityRouter.route("Restaura questa vecchia foto"))
    }

    @Test fun recognizesImageGeneration() {
        assertEquals(ChatCapability.IMAGE_GENERATION, ChatCapabilityRouter.route("Crea un'immagine di un paesaggio"))
    }
    @Test fun leavesOrdinaryConversationOnTheChatPath() {
        assertEquals(ChatCapability.NONE, ChatCapabilityRouter.route("Come posso imparare a montare video?"))
        assertEquals(ChatCapability.NONE, ChatCapabilityRouter.route("Ciao, come stai?"))
    }
    @Test fun montageLearningQuestionDoesNotOpenTheEditor() {
        assertEquals(ChatCapability.NONE, ChatCapabilityRouter.route("Come posso imparare a montare video?"))
    }

    @Test fun mediaProjectBuilderAddsVisualAssetsInSequenceAndAvoidsDuplicates() {
        val first = MediaAsset("11111111-1111-4111-8111-111111111111", "workspace", "content://media/1", "image/jpeg", 100, 1, MediaAssetSource.IMPORTED)
        val second = MediaAsset("22222222-2222-4222-8222-222222222222", "workspace", "content://media/2", "video/mp4", 200, 2, MediaAssetSource.IMPORTED, durationMs = 8_000)
        val project = ChatMediaProjectBuilder.addAssets(null, "workspace", "Test", listOf(first, second))
        val clips = project.tracks.single { it.id == "visual-track" }.clips
        assertEquals(2, clips.size)
        assertEquals(0L, clips[0].startMs)
        assertEquals(5_000L, clips[0].durationMs)
        assertEquals(5_000L, clips[1].startMs)
        val repeated = ChatMediaProjectBuilder.addAssets(project, "workspace", "Test", listOf(first, second))
        assertEquals(2, repeated.tracks.single { it.id == "visual-track" }.clips.size)
    }

}


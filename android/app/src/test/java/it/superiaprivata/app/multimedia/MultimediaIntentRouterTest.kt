package it.superiaprivata.app.multimedia

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MultimediaIntentRouterTest {
    @Test fun recognizesImageCreationAndEditing() {
        assertEquals(MultimediaTaskType.IMAGE_GENERATION, MultimediaIntentRouter.detect("Crea un'immagine di una città romana").type)
        val edit = MultimediaIntentRouter.detect("Modifica questa foto e cambia lo sfondo")
        assertEquals(MultimediaTaskType.IMAGE_EDITING, edit.type)
        assertTrue(edit.requiresUserMedia)
    }

    @Test fun recognizesVideoProductionAndEditing() {
        assertEquals(MultimediaTaskType.VIDEO_GENERATION, MultimediaIntentRouter.detect("Genera un video promozionale").type)
        val edit = MultimediaIntentRouter.detect("Monta questi video e aggiungi transizioni")
        assertEquals(MultimediaTaskType.VIDEO_EDITING, edit.type)
        assertTrue(edit.requiresUserMedia)
    }

    @Test fun recognizesTranslationSubtitlesAndDubbing() {
        assertEquals(MultimediaTaskType.VIDEO_TRANSLATION, MultimediaIntentRouter.detect("Traduci questo video in italiano").type)
        assertEquals(MultimediaTaskType.SUBTITLING, MultimediaIntentRouter.detect("Aggiungi sottotitoli al filmato").type)
        assertEquals(MultimediaTaskType.DUBBING, MultimediaIntentRouter.detect("Fai il doppiaggio di questo video").type)
    }

    @Test fun recognizesCreativeFormats() {
        assertEquals(MultimediaTaskType.DOCUMENTARY, MultimediaIntentRouter.detect("Realizza un documentario").type)
        assertEquals(MultimediaTaskType.SOCIAL_CONTENT, MultimediaIntentRouter.detect("Prepara un Reel per Instagram").type)
        assertEquals(MultimediaTaskType.PRESENTATION_OR_SLIDESHOW, MultimediaIntentRouter.detect("Crea una presentazione con queste foto").type)
        assertEquals(MultimediaTaskType.LIVE_STREAMING, MultimediaIntentRouter.detect("Organizza una diretta streaming").type)
        assertEquals(MultimediaTaskType.EDUCATIONAL_TUTORIAL, MultimediaIntentRouter.detect("Prepara un video formativo").type)
    }

    @Test fun specificCreativeFormatsTakePriorityOverGenericMediaCreation() {
        assertEquals(
            MultimediaTaskType.SOCIAL_CONTENT,
            MultimediaIntentRouter.detect("Crea un video per Instagram").type
        )
        assertEquals(
            MultimediaTaskType.PRESENTATION_OR_SLIDESHOW,
            MultimediaIntentRouter.detect("Crea una presentazione con foto").type
        )
    }

    @Test fun learningQuestionsStayInNormalChat() {
        assertEquals(MultimediaTaskType.NONE, MultimediaIntentRouter.detect("Come posso imparare a montare video?").type)
        assertEquals(MultimediaTaskType.NONE, MultimediaIntentRouter.detect("Spiegami come si restaura una foto").type)
    }

    @Test fun intentDetectionDoesNotClaimThatAProviderIsConnected() {
        val intent = MultimediaIntentRouter.detect("Crea un video da questo testo")
        assertFalse(intent.requiresUserMedia)
        assertEquals("video", intent.outputLabel)
    }
}

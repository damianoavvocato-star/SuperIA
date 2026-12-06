package it.superiaprivata.app.multimedia

/**
 * High-level intent detected from a natural-language request in the main chat.
 * Detection is deliberately separate from execution: an intent is not proof
 * that a generation provider or an export engine is available.
 */
enum class MultimediaTaskType {
    IMAGE_GENERATION,
    IMAGE_EDITING,
    PHOTO_RESTORATION,
    VIDEO_GENERATION,
    VIDEO_EDITING,
    VIDEO_TRANSLATION,
    SUBTITLING,
    DUBBING,
    SOCIAL_CONTENT,
    PRESENTATION_OR_SLIDESHOW,
    LIVE_STREAMING,
    EDUCATIONAL_TUTORIAL,
    DOCUMENTARY,
    NONE
}

data class MultimediaTaskIntent(
    val type: MultimediaTaskType,
    val requiresUserMedia: Boolean,
    val outputLabel: String
)

/**
 * Recognizes common photo/video production requests in Italian and English.
 * Questions asking only how to learn something stay on the normal chat path.
 */
object MultimediaIntentRouter {
    fun detect(request: String): MultimediaTaskIntent {
        val text = normalize(request)
        val learning = listOf(
            "come posso imparare", "come si fa", "come faccio a",
            "spiegami", "insegnami", "tutorial su come"
        ).any(text::contains)
        if (learning) return intent(MultimediaTaskType.NONE)

        val translate = hasAny(text, "traduci", "tradurre", "translation", "translate", "in italiano", "in inglese") &&
            hasAny(text, "video", "filmato", "audio", "voce", "sottotitoli", "film")
        if (translate) return intent(MultimediaTaskType.VIDEO_TRANSLATION, requiresMedia = true)

        val dubbing = hasAny(text, "doppi", "doppiaggio", "voice over", "voiceover", "clona la voce", "sintesi vocale")
        if (dubbing) return intent(MultimediaTaskType.DUBBING, requiresMedia = true)

        val subtitles = hasAny(text, "sottotitoli", "subtitles", "trascrivi", "trascrizione")
        if (subtitles) return intent(MultimediaTaskType.SUBTITLING, requiresMedia = true)

        val restore = hasAny(text, "restaura", "restaurare", "ripara", "colorizza", "colora questa foto", "migliora la qualita della foto")
        if (restore) return intent(MultimediaTaskType.PHOTO_RESTORATION, requiresMedia = true)

        val image = hasAny(text, "foto", "immagine", "immagini", "illustrazione", "picture", "image", "grafica")
        val video = hasAny(text, "video", "filmato", "clip", "film", "reel", "short")
        val edit = hasAny(text, "modifica", "modificare", "monta", "montaggio", "montare", "taglia", "ritaglia",
            "unisci", "aggiungi", "rimuovi", "cambia sfondo", "migliora", "editing", "edit")
        val create = hasAny(text, "crea", "creare", "genera", "generare", "realizza", "realizzare",
            "produci", "produrre", "fammi", "fai", "prepara", "costruisci")

        if (video && edit) return intent(MultimediaTaskType.VIDEO_EDITING, requiresMedia = true)
        if (image && edit) return intent(MultimediaTaskType.IMAGE_EDITING, requiresMedia = true)

        // Specific production formats must win over generic "create video/image"
        // matching (e.g. "Prepara un Reel per Instagram").
        if (hasAny(text, "slideshow", "presentazione", "presentazioni", "diapositiva")) {
            return intent(MultimediaTaskType.PRESENTATION_OR_SLIDESHOW, requiresMedia = image || video)
        }
        if (hasAny(text, "diretta", "live streaming", "streaming live", "trasmetti in diretta")) {
            return intent(MultimediaTaskType.LIVE_STREAMING)
        }
        if (hasAny(text, "documentario", "reportage", "inchiesta video")) {
            return intent(MultimediaTaskType.DOCUMENTARY, requiresMedia = image || video)
        }
        if (hasAny(text, "tutorial", "lezione video", "corso video", "video formativo")) {
            return intent(MultimediaTaskType.EDUCATIONAL_TUTORIAL, requiresMedia = image || video)
        }
        if (hasAny(text, "social", "tiktok", "instagram", "youtube", "reels", "shorts", "spot pubblicitario", "pubblicita")) {
            return intent(MultimediaTaskType.SOCIAL_CONTENT, requiresMedia = image || video)
        }

        if (image && create) return intent(MultimediaTaskType.IMAGE_GENERATION)
        if (video && create) return intent(MultimediaTaskType.VIDEO_GENERATION)
        return intent(MultimediaTaskType.NONE)
    }

    private fun intent(type: MultimediaTaskType, requiresMedia: Boolean = false) =
        MultimediaTaskIntent(type, requiresMedia, when (type) {
            MultimediaTaskType.IMAGE_GENERATION -> "immagine"
            MultimediaTaskType.IMAGE_EDITING -> "foto modificata"
            MultimediaTaskType.PHOTO_RESTORATION -> "foto restaurata"
            MultimediaTaskType.VIDEO_GENERATION -> "video"
            MultimediaTaskType.VIDEO_EDITING -> "video montato"
            MultimediaTaskType.VIDEO_TRANSLATION -> "video tradotto"
            MultimediaTaskType.SUBTITLING -> "video con sottotitoli"
            MultimediaTaskType.DUBBING -> "video doppiato"
            MultimediaTaskType.SOCIAL_CONTENT -> "contenuto social"
            MultimediaTaskType.PRESENTATION_OR_SLIDESHOW -> "presentazione"
            MultimediaTaskType.LIVE_STREAMING -> "diretta streaming"
            MultimediaTaskType.EDUCATIONAL_TUTORIAL -> "tutorial"
            MultimediaTaskType.DOCUMENTARY -> "documentario"
            MultimediaTaskType.NONE -> ""
        })

    private fun hasAny(text: String, vararg terms: String) = terms.any(text::contains)

    private fun normalize(value: String): String = value.lowercase()
        .replace('à', 'a').replace('á', 'a')
        .replace('è', 'e').replace('é', 'e')
        .replace('ì', 'i').replace('í', 'i')
        .replace('ò', 'o').replace('ó', 'o')
        .replace('ù', 'u').replace('ú', 'u')
}

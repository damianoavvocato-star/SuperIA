package it.superiaprivata.app.chat

/** Clear first-turn intent to start a real software/game project workspace. */
data class ChatProjectBuildIntent(
    val suggestedTitle: String,
    val projectType: String
)

object ChatProjectIntentRouter {
    private val targetPattern = Regex(
        """\b(gioco|videogioco|game|app|applicazione|software|programma|programmino|sito web|website)\b""",
        RegexOption.IGNORE_CASE
    )
    private val creationPattern = Regex(
        """\b(crea|creare|creami|realizza|realizzare|sviluppa|sviluppare|costruisci|costruire|progetta|progettare|prepara|avvia|inizia|facciamo|voglio|vorrei|fammi|genera)\b""",
        RegexOption.IGNORE_CASE
    )
    private val explanatoryQuestionPattern = Regex(
        """^\s*(come posso|come si fa|spiegami come|vorrei sapere come)\b""",
        RegexOption.IGNORE_CASE
    )

    fun detect(request: String): ChatProjectBuildIntent? {
        val normalized = request.trim().replace(Regex("""\s+"""), " ")
        if (normalized.isBlank() || explanatoryQuestionPattern.containsMatchIn(normalized)) return null
        if (!creationPattern.containsMatchIn(normalized) || !targetPattern.containsMatchIn(normalized)) return null

        val isGame = Regex("""\b(gioco|videogioco|game)\b""", RegexOption.IGNORE_CASE)
            .containsMatchIn(normalized)
        val isApp = Regex("""\b(app|applicazione)\b""", RegexOption.IGNORE_CASE)
            .containsMatchIn(normalized)
        val projectType = when {
            isGame && isApp -> "Gioco e app"
            isGame -> "Gioco"
            isApp -> "App Android"
            else -> "Progetto software"
        }

        val subject = normalized
            .replace(
                Regex(
                    """^(per favore\s+)?(voglio|vorrei)\s+(che tu\s+)?(crei|creare|realizzi|realizzare|sviluppi|sviluppare|costruisca|costruire)\s+""",
                    RegexOption.IGNORE_CASE
                ),
                ""
            )
            .replace(
                Regex(
                    """^(per favore\s+)?(crea|creami|realizza|sviluppa|costruisci|progetta|prepara|avvia|genera|facciamo)\s+""",
                    RegexOption.IGNORE_CASE
                ),
                ""
            )
            .replace(Regex("""^(un|uno|una|il|lo|la)\s+""", RegexOption.IGNORE_CASE), "")
            .trim()
            .trimEnd('.', '?', '!', ':', ';')
            .ifBlank { normalized }

        val prefix = when (projectType) {
            "Gioco" -> "Gioco · "
            "App Android" -> "App · "
            "Gioco e app" -> "Gioco e app · "
            else -> "Software · "
        }
        val available = (48 - prefix.length).coerceAtLeast(8)
        val compactSubject = if (subject.length > available) {
            subject.take(available - 1).trimEnd() + "…"
        } else subject
        return ChatProjectBuildIntent(prefix + compactSubject, projectType)
    }
}

package it.superiaprivata.app.chat

/**
 * Prepares assistant Markdown for Android's speech engine. Android TTS engines
 * have a small per-utterance input limit, so long replies are split at word
 * boundaries and queued without truncating the message.
 */
internal object ChatSpeechText {
    const val MAX_UTTERANCE_CHARS = 3_500

    fun isReadAloudRequest(request: String): Boolean {
        val normalized = request.lowercase(java.util.Locale.ROOT)
        return listOf(
            "leggi ad alta voce",
            "leggi questo testo ad alta voce",
            "leggilo ad alta voce",
            "leggimi ad alta voce",
            "pronuncia ad alta voce",
            "read aloud",
            "read this aloud",
            "speak this aloud"
        ).any { phrase -> normalized.contains(phrase) }
    }

    fun chunks(markdown: String, maxChars: Int = MAX_UTTERANCE_CHARS): List<String> {
        require(maxChars > 0) { "Il limite della frase deve essere positivo." }
        val clean = markdown
            .replace(Regex("(?s)```.*?```"), " blocco di codice ")
            .replace(Regex("`([^`]+)`"), "$1")
            .replace(Regex("\\[([^\\]]+)]\\((?:https?://)[^)]+\\)"), "$1")
            .replace(Regex("https?://\\S+"), " link ")
            .replace(Regex("(?m)^\\s{0,3}[-*+]\\s+"), "")
            .replace(Regex("[*_>#~|]"), " ")
            .replace(Regex("\\s+([.,!?;:])"), "$1")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (clean.isBlank()) return emptyList()

        val result = mutableListOf<String>()
        val current = StringBuilder()
        clean.split(' ').forEach { word ->
            if (word.length > maxChars) {
                if (current.isNotEmpty()) {
                    result += current.toString()
                    current.setLength(0)
                }
                word.chunked(maxChars).forEach { result.add(it) }
            } else if (current.isEmpty()) {
                current.append(word)
            } else if (current.length + 1 + word.length <= maxChars) {
                current.append(' ').append(word)
            } else {
                result += current.toString()
                current.setLength(0)
                current.append(word)
            }
        }
        if (current.isNotEmpty()) result += current.toString()
        return result
    }
}

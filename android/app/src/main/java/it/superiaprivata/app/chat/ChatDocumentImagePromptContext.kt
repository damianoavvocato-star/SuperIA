package it.superiaprivata.app.chat

/** Gives the model exact attachment handles it may reference in exported documents. */
object ChatDocumentImagePromptContext {
    fun appendAvailableImages(
        messages: List<ChatPromptMessage>,
        imageNames: List<String>
    ): List<ChatPromptMessage> {
        if (messages.isEmpty() || imageNames.isEmpty()) return messages
        val uniqueNames = imageNames.distinct().take(10)
        if (uniqueNames.isEmpty()) return messages
        val context = buildString {
            appendLine("Immagini disponibili negli allegati del progetto corrente (riferimenti verificati, non inventare altri nomi):")
            uniqueNames.forEachIndexed { index, name ->
                appendLine("${index + 1}. $name")
            }
            append("Se l'utente chiede di inserire una di queste immagini in un documento, puoi collocarla nel punto appropriato con una riga Markdown esatta: ![descrizione](attachment:NOME_ESATTO). Usa soltanto i nomi elencati. Le immagini non richiamate saranno comunque aggiunte in fondo all'esportazione PDF/DOCX.")
        }
        val bounded = messages.toMutableList()
        val latest = bounded.removeAt(bounded.lastIndex)
        val available = (ChatPromptBuilder.MAX_TOTAL_PROMPT_CHARACTERS - latest.content.length).coerceAtLeast(0)
        if (context.length > available) return messages
        while (bounded.isNotEmpty() &&
            bounded.sumOf { it.content.length } + latest.content.length + context.length >
            ChatPromptBuilder.MAX_TOTAL_PROMPT_CHARACTERS
        ) bounded.removeAt(0)
        return bounded + ChatPromptMessage("user", context) + latest
    }
}

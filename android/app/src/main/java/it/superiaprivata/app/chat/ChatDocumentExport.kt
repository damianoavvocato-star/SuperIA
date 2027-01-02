package it.superiaprivata.app.chat

/** Helpers for exporting an assistant response as a portable Markdown document. */
object ChatDocumentExport {
    fun suggestedFileName(title: String): String {
        val safe = title.trim()
            .replace(Regex("[^\\p{L}\\p{N}._-]+"), "-")
            .trim('.', '-', '_')
            .take(64)
            .ifBlank { "documento-superia" }
        return if (safe.endsWith(".md", ignoreCase = true)) safe.dropLast(3) + ".md" else "$safe.md"
    }

    fun toMarkdown(title: String, assistantMarkdown: String): String {
        val cleanTitle = title.trim().ifBlank { "Documento creato con SuperIA" }
        val body = assistantMarkdown.trim()
        require(body.isNotBlank()) { "Il documento non contiene testo." }
        return "# $cleanTitle\n\n$body\n"
    }
}

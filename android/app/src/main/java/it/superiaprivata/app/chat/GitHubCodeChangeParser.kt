package it.superiaprivata.app.chat

data class GitHubCodeChange(val path: String, val content: String)

/** Parses only explicit file blocks emitted by the project-builder prompt. */
object GitHubCodeChangeParser {
    private val blockPattern = Regex("(?ms)^@@@FILE:\\s*(.+?)@@@\\s*\\r?\\n(.*?)^@@@END_FILE@@@\\s*$")
    private const val MAX_FILES = 20
    private const val MAX_TOTAL_CHARACTERS = 200_000

    fun parse(response: String): List<GitHubCodeChange> {
        val matches = blockPattern.findAll(response).toList()
        require(matches.isNotEmpty()) {
            "La risposta non contiene file nel formato GitHub riconosciuto. Chiedi a SuperIA di ripresentare il codice in blocchi @@@FILE: percorso@@@."
        }
        require(matches.size <= MAX_FILES) { "Una singola operazione può contenere al massimo $MAX_FILES file." }

        val changes = matches.map { match ->
            val path = match.groupValues[1].trim()
            val content = match.groupValues[2].trim('\r', '\n') + "\n"
            GitHubRepositoryClient.validateFilePath(path)
            val normalized = path.lowercase()
            require(
                !normalized.startsWith(".git/") &&
                    !normalized.endsWith(".jks") &&
                    !normalized.endsWith(".keystore") &&
                    !normalized.endsWith(".p12") &&
                    !normalized.endsWith(".pem") &&
                    !normalized.endsWith(".key") &&
                    !normalized.contains("secret") &&
                    !normalized.contains("credential") &&
                    normalized != "local.properties" &&
                    normalized != "gradle.properties" &&
                    normalized != ".env" &&
                    !normalized.startsWith(".env/")
            ) { "Il percorso '$path' può contenere credenziali o materiale riservato e non viene accettato." }
            require(content.toByteArray(Charsets.UTF_8).size <= 800 * 1024) {
                "Il file '$path' supera il limite di 800 KB."
            }
            GitHubCodeChange(path, content)
        }
        require(changes.map { it.path }.distinct().size == changes.size) {
            "La risposta contiene percorsi duplicati. Chiedi a SuperIA di produrre un solo blocco per file."
        }
        require(changes.sumOf { it.content.length } <= MAX_TOTAL_CHARACTERS) {
            "La risposta supera il limite di 200.000 caratteri per una singola operazione."
        }
        return changes
    }
}

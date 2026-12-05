package it.superiaprivata.app.editor

/**
 * A subtitle cue on the project timeline. Times are milliseconds from the
 * beginning of the subtitle track; text may contain multiple lines.
 */
data class EditorSubtitleCue(
    val id: String,
    val startMs: Long,
    val endMs: Long,
    val text: String
) {
    init {
        require(id.isNotBlank()) { "L'identificativo del sottotitolo non può essere vuoto." }
        require(startMs >= 0L) { "L'inizio del sottotitolo non può essere negativo." }
        require(endMs > startMs) { "La fine del sottotitolo deve essere successiva all'inizio." }
        require(text.isNotBlank()) { "Il testo del sottotitolo non può essere vuoto." }
    }
}

enum class EditorSubtitleFormat { SRT, WEBVTT }

/**
 * Strict, dependency-free import/export for SubRip (.srt) and WebVTT (.vtt).
 * This handles subtitle files only: it does not transcribe, translate, or
 * burn captions into a rendered video.
 */
object EditorSubtitleFileCodec {
    private const val MAX_INPUT_CHARS = 5_000_000
    private const val MAX_CUES = 100_000

    private val timestamp = Regex(
        """(?:(\d+):)?([0-5]?\d):([0-5]\d)[,.](\d{3})"""
    )
    private val timingLine = Regex(
        """^\s*(\S+)\s+-->\s+(\S+)(?:\s+.*)?$"""
    )

    fun parse(content: String, format: EditorSubtitleFormat): List<EditorSubtitleCue> {
        require(content.length <= MAX_INPUT_CHARS) { "Il file sottotitoli supera la dimensione massima consentita." }
        val normalized = content.removePrefix("\uFEFF").replace("\r\n", "\n").replace('\r', '\n')
        val lines = normalized.split('\n')
        val cues = mutableListOf<EditorSubtitleCue>()
        var cursor = 0

        if (format == EditorSubtitleFormat.WEBVTT) {
            require(lines.firstOrNull()?.trim()?.startsWith("WEBVTT") == true) {
                "Intestazione WEBVTT mancante o non valida."
            }
            cursor = 1
            // Skip optional WebVTT header metadata up to the first blank line.
            while (cursor < lines.size && lines[cursor].isNotBlank()) cursor++
        }

        while (cursor < lines.size) {
            while (cursor < lines.size && lines[cursor].isBlank()) cursor++
            if (cursor >= lines.size) break

            val line = lines[cursor].trim()
            if (format == EditorSubtitleFormat.WEBVTT &&
                (line.startsWith("NOTE") || line == "STYLE" || line == "REGION")
            ) {
                cursor++
                while (cursor < lines.size && lines[cursor].isNotBlank()) cursor++
                continue
            }

            var cueId: String? = null
            var timing = line
            if (!line.contains("-->")) {
                cueId = line
                cursor++
                require(cursor < lines.size) { "Blocco sottotitolo senza riga temporale." }
                timing = lines[cursor].trim()
            }
            val match = timingLine.matchEntire(timing)
                ?: throw IllegalArgumentException("Riga temporale non valida al blocco ${cues.size + 1}.")
            val start = parseTimestamp(match.groupValues[1])
            val end = parseTimestamp(match.groupValues[2])
            require(end > start) { "Il sottotitolo ${cues.size + 1} termina prima o all'inizio." }

            cursor++
            val textLines = mutableListOf<String>()
            while (cursor < lines.size && lines[cursor].isNotBlank()) {
                textLines += lines[cursor]
                cursor++
            }
            val cueText = textLines.joinToString("\n").trim()
            require(cueText.isNotEmpty()) { "Il sottotitolo ${cues.size + 1} non contiene testo." }
            cues += EditorSubtitleCue(
                id = if (format == EditorSubtitleFormat.WEBVTT) cueId?.takeIf { it.isNotBlank() } ?: "cue-${cues.size + 1}" else "cue-${cues.size + 1}",
                startMs = start,
                endMs = end,
                text = cueText
            )
            require(cues.size <= MAX_CUES) { "Il file contiene troppi sottotitoli." }
        }

        require(cues.isNotEmpty()) { "Il file non contiene sottotitoli." }
        require(cues.zipWithNext().all { (a, b) -> b.startMs >= a.startMs }) {
            "I sottotitoli non sono ordinati per tempo di inizio."
        }
        return cues
    }

    fun serialize(cues: List<EditorSubtitleCue>, format: EditorSubtitleFormat): String {
        require(cues.isNotEmpty()) { "Non ci sono sottotitoli da esportare." }
        require(cues.size <= MAX_CUES) { "La traccia contiene troppi sottotitoli." }
        require(cues.zipWithNext().all { (a, b) -> b.startMs >= a.startMs }) {
            "I sottotitoli devono essere ordinati per tempo di inizio."
        }
        val header = if (format == EditorSubtitleFormat.WEBVTT) "WEBVTT\n\n" else ""
        val body = cues.mapIndexed { index, cue ->
            require(cue.endMs > cue.startMs && cue.startMs >= 0L && cue.text.isNotBlank()) {
                "Il sottotitolo ${index + 1} non è valido."
            }
            val start = formatTimestamp(cue.startMs, format)
            val end = formatTimestamp(cue.endMs, format)
            val id = cue.id.trim().takeIf { format == EditorSubtitleFormat.WEBVTT && it.isNotEmpty() }
            buildString {
                if (format == EditorSubtitleFormat.SRT) append(index + 1).append('\n')
                else if (id != null) append(id).append('\n')
                append(start).append(" --> ").append(end).append('\n')
                append(cue.text.trim())
            }
        }
        return header + body.joinToString("\n\n") + "\n"
    }

    private fun parseTimestamp(value: String): Long {
        val parts = value.split(':')
        require(parts.size == 2 || parts.size == 3) {
            "Formato temporale non riconosciuto: $value"
        }
        val secondsMatch = Regex("""^(\\d{1,2})[,.](\\d{3})$""").matchEntire(parts.last())
            ?: throw IllegalArgumentException("Formato temporale non riconosciuto: $value")
        val hours = if (parts.size == 3) parts[0].toLongOrNull()
            ?: throw IllegalArgumentException("Ore non valide: $value") else 0L
        val minutes = (if (parts.size == 3) parts[1] else parts[0]).toLongOrNull()
            ?: throw IllegalArgumentException("Minuti non validi: $value")
        val seconds = secondsMatch.groupValues[1].toLong()
        val millis = secondsMatch.groupValues[2].toLong()
        require(hours >= 0L && minutes in 0L..59L && seconds in 0L..59L) {
            "Valore temporale fuori intervallo: $value"
        }
        return Math.addExact(
            Math.multiplyExact(Math.addExact(Math.multiplyExact(hours, 60L), minutes), 60_000L),
            seconds * 1_000L + millis
        )
    }

    private fun formatTimestamp(valueMs: Long, format: EditorSubtitleFormat): String {
        require(valueMs >= 0L) { "Il tempo non può essere negativo." }
        val hours = valueMs / 3_600_000L
        val minutes = (valueMs / 60_000L) % 60L
        val seconds = (valueMs / 1_000L) % 60L
        val millis = valueMs % 1_000L
        val separator = if (format == EditorSubtitleFormat.SRT) ',' else '.'
        return "%02d:%02d:%02d%c%03d".format(hours, minutes, seconds, separator, millis)
    }
}

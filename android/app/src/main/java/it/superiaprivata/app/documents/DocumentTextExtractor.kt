package it.superiaprivata.app.documents

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Xml
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import com.tom_roush.pdfbox.rendering.PDFRenderer
import com.tom_roush.pdfbox.rendering.ImageType
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import org.xmlpull.v1.XmlPullParser
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.InputStream
import java.util.zip.ZipInputStream

data class ExtractedDocument(val title: String, val extension: String, val text: String)

class DocumentTextExtractor(context: Context) {
    private val appContext = context.applicationContext

    companion object {
        const val MAX_FILE_BYTES = 25L * 1024L * 1024L
        const val MAX_TEXT_CHARACTERS = 200_000
        private const val MAX_PDF_PAGES = 250
        private const val MAX_OCR_PAGES = 20

        val TEXT_EXTENSIONS = setOf(
            "txt", "csv", "tsv", "md", "markdown", "rst",
            "html", "htm", "xhtml", "xml", "json", "jsonl", "ndjson",
            "yaml", "yml", "toml", "ini", "cfg", "conf", "log", "properties",
            "srt", "vtt", "ass", "ssa", "lrc",
            "kt", "kts", "java", "js", "jsx", "ts", "tsx", "py",
            "c", "h", "cpp", "hpp", "cs", "go", "rs", "swift", "dart",
            "php", "rb", "r", "sh", "bash", "ps1", "sql",
            "gradle", "tf", "dockerfile", "diff", "patch", "env"
        )
        val SUPPORTED_EXTENSIONS = TEXT_EXTENSIONS + setOf("pdf", "docx")
    }

    fun extract(uri: Uri): ExtractedDocument {
        val title = queryDisplayName(uri) ?: "documento"
        val extension = title.substringAfterLast('.', "").lowercase()
        require(extension in SUPPORTED_EXTENSIONS) {
            "Formato non ancora supportato per l'estrazione testuale: .$extension. Il file originale non è stato modificato."
        }
        val bytes = appContext.contentResolver.openInputStream(uri)?.use {
            readBounded(it, MAX_FILE_BYTES)
        } ?: throw IllegalArgumentException("Impossibile aprire il documento selezionato.")

        val fingerprint = FileFormatRegistry.fingerprint(
            title,
            appContext.contentResolver.getType(uri),
            bytes.copyOfRange(0, minOf(bytes.size, 64))
        )
        require(fingerprint.confidence != FileFormatFingerprint.Confidence.MISMATCH) {
            fingerprint.warning ?: "Il contenuto del file non corrisponde all'estensione."
        }
        require(fingerprint.confidence != FileFormatFingerprint.Confidence.UNKNOWN) {
            "Il contenuto del file non è riconoscibile come documento testuale supportato."
        }

        val extracted = when (extension) {
            "pdf" -> extractPdf(bytes)
            "docx" -> extractDocx(bytes)
            in TEXT_EXTENSIONS -> decodeText(bytes)
            else -> error("Formato non supportato per l'estrazione testuale.")
        }.trim()

        require(extracted.isNotBlank()) {
            if (extension == "pdf") "Il PDF non contiene testo leggibile, neppure dopo il tentativo di OCR italiano. Verifica il dizionario ita.traineddata e la qualità della scansione."
            else "Non è stato trovato testo leggibile nel documento."
        }
        require(extracted.length <= MAX_TEXT_CHARACTERS) {
            "Il documento supera il limite di $MAX_TEXT_CHARACTERS caratteri estraibili."
        }
        return ExtractedDocument(title, extension, extracted)
    }

    private fun extractPdf(bytes: ByteArray): String {
        PDFBoxResourceLoader.init(appContext)
        PDDocument.load(ByteArrayInputStream(bytes)).use { document ->
            require(document.numberOfPages <= MAX_PDF_PAGES) {
                "Il PDF supera il limite di $MAX_PDF_PAGES pagine."
            }
            val embeddedText = PDFTextStripper().getText(document)
            if (embeddedText.isNotBlank()) return embeddedText.take(MAX_TEXT_CHARACTERS + 1)
            return extractScannedPdf(document)
        }
    }

    private fun extractScannedPdf(document: PDDocument): String {
        val dataDirectory = File(appContext.filesDir, "tesseract")
        val languageData = File(dataDirectory, "tessdata/ita.traineddata")
        require(languageData.isFile && languageData.length() > 0L) {
            "PDF scansito: importa prima il file italiano ita.traineddata nella sezione OCR."
        }
        val api = TessBaseAPI()
        check(api.init(dataDirectory.absolutePath, "ita")) {
            api.recycle()
            "Impossibile inizializzare OCR italiano. Verifica il file ita.traineddata."
        }
        try {
            val renderer = PDFRenderer(document)
            val output = StringBuilder()
            val pagesToRead = minOf(document.numberOfPages, MAX_OCR_PAGES)
            for (page in 0 until pagesToRead) {
                val bitmap = renderer.renderImage(page, 1.5f, ImageType.RGB)
                try {
                    api.setImage(bitmap)
                    val pageText = api.getUTF8Text().orEmpty().trim()
                    if (pageText.isNotBlank()) {
                        output.appendLine("[Pagina ${page + 1}]")
                        output.appendLine(pageText)
                        output.appendLine()
                    }
                } finally {
                    bitmap.recycle()
                }
                if (output.length > MAX_TEXT_CHARACTERS) break
            }
            if (document.numberOfPages > MAX_OCR_PAGES) {
                output.appendLine("Nota: OCR eseguito solo sulle prime $MAX_OCR_PAGES pagine.")
            }
            return output.toString().take(MAX_TEXT_CHARACTERS + 1)
        } finally {
            api.recycle()
        }
    }

    private fun extractDocx(bytes: ByteArray): String {
        var documentXml: ByteArray? = null
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == "word/document.xml") {
                    documentXml = readBounded(zip, MAX_FILE_BYTES)
                    break
                }
                zip.closeEntry()
            }
        }
        val xml = documentXml ?: throw IllegalArgumentException("Il DOCX non contiene word/document.xml.")
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
        parser.setInput(ByteArrayInputStream(xml), "UTF-8")
        val output = StringBuilder()
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && output.length <= MAX_TEXT_CHARACTERS) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "tab" -> output.append('\t')
                    "br" -> output.append('\n')
                }
                XmlPullParser.TEXT -> if (parser.text.isNotBlank()) output.append(parser.text)
                XmlPullParser.END_TAG -> if (parser.name == "p") output.append('\n')
            }
            event = parser.next()
        }
        return output.toString().take(MAX_TEXT_CHARACTERS + 1)
    }

    private fun decodeText(bytes: ByteArray): String {
        return bytes.toString(Charsets.UTF_8).removePrefix("\uFEFF")
            .replace("\r\n", "\n").replace('\r', '\n')
            .take(MAX_TEXT_CHARACTERS + 1)
    }

    private fun queryDisplayName(uri: Uri): String? =
        appContext.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (index >= 0) cursor.getString(index) else null
                } else null
            }

    private fun readBounded(input: InputStream, limit: Long): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var total = 0L
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            total += count
            require(total <= limit) { "Il documento supera il limite di ${limit / (1024 * 1024)} MB." }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }
}

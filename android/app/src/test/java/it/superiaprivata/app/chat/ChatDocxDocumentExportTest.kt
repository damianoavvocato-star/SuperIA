package it.superiaprivata.app.chat

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.util.zip.ZipInputStream

class ChatDocxDocumentExportTest {
    @Test fun createsValidOpenXmlPackageWithTitleHeadingsAndParagraphs() {
        val bytes = ChatDocxDocumentExport.createBytes("Relazione", "# Introduzione\nTesto & dettagli")
        val entries = mutableMapOf<String, String>()
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries[entry.name] = zip.readBytes().toString(Charsets.UTF_8)
            }
        }
        assertTrue(entries.containsKey("[Content_Types].xml"))
        assertTrue(entries.containsKey("_rels/.rels"))
        assertTrue(entries.containsKey("word/document.xml"))
        assertTrue(entries.containsKey("word/styles.xml"))
        assertTrue(entries.containsKey("word/_rels/document.xml.rels"))
        assertTrue(entries.getValue("word/_rels/document.xml.rels").contains("styles.xml"))
        val document = entries.getValue("word/document.xml")
        assertTrue(document.contains("Relazione"))
        assertTrue(document.contains("Heading1"))
        assertTrue(document.contains("Testo &amp; dettagli"))
    }

    @Test fun exportsMarkdownTablesAsNativeWordTablesAndKeepsQuotes() {
        val bytes = ChatDocxDocumentExport.createBytes(
            "Confronto",
            "| Servizio | Costo |\n| --- | --- |\n| Base | Gratuito |\n\n> Nota importante"
        )
        var document = ""
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                if (entry.name == "word/document.xml") {
                    document = zip.readBytes().toString(Charsets.UTF_8)
                }
            }
        }
        assertTrue(document.contains("<w:tbl>"))
        assertTrue(document.contains("Servizio"))
        assertTrue(document.contains("Gratuito"))
        assertTrue(document.contains("Quote"))
    }

    @Test fun rejectsUnsupportedImageMimeTypeBeforeWritingPackage() {
        val error = runCatching {
            ChatDocxDocumentExport.createBytes(
                "Documento",
                "Testo",
                listOf(ChatDocumentImage("foto.gif", "image/gif", byteArrayOf(1, 2, 3)))
            )
        }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
    }

    @Test fun rejectsEmptyContent() {
        assertTrue(runCatching { ChatDocxDocumentExport.createBytes("Titolo", " ") }.exceptionOrNull() is IllegalArgumentException)
    }
}

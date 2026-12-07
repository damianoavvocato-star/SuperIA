package it.superiaprivata.app.chat

import android.content.ContentResolver
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Minimal Office Open XML .docx writer; creates real Word paragraphs and heading styles. */
object ChatDocxDocumentExport {
    fun createBytes(title: String, markdown: String): ByteArray {
        require(markdown.isNotBlank()) { "Il documento non contiene testo." }
        val safeTitle = xml(title.trim().ifBlank { "Documento creato con SuperIA" })
        val paragraphs = buildString {
            append(paragraph(safeTitle, "Title"))
            markdown.lines().forEach { raw ->
                val line = raw.trim()
                if (line.isBlank()) return@forEach
                val (style, text) = when {
                    line.startsWith("### ") -> "Heading3" to line.drop(4)
                    line.startsWith("## ") -> "Heading2" to line.drop(3)
                    line.startsWith("# ") -> "Heading1" to line.drop(2)
                    line.startsWith("- ") || line.startsWith("* ") -> "ListParagraph" to "• " + line.drop(2)
                    else -> "Normal" to line
                }
                append(paragraph(xml(text.replace(Regex("\\*\\*(.*?)\\*\\*"), "$1").replace(Regex("[*_\\x60]"), "")), style))
            }
        }
        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body>$paragraphs<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/></w:sectPr></w:body></w:document>"""
        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/><Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/></Types>"""
        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>"""
        val styles = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style><w:style w:type="paragraph" w:styleId="Title"><w:name w:val="Title"/><w:rPr><w:b/><w:sz w:val="36"/></w:rPr></w:style><w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:rPr><w:b/><w:sz w:val="30"/></w:rPr></w:style><w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:rPr><w:b/><w:sz w:val="26"/></w:rPr></w:style><w:style w:type="paragraph" w:styleId="Heading3"><w:name w:val="heading 3"/><w:rPr><w:b/><w:sz w:val="22"/></w:rPr></w:style><w:style w:type="paragraph" w:styleId="ListParagraph"><w:name w:val="List Paragraph"/></w:style></w:styles>"""
        val output = ByteArrayOutputStream()
        ZipOutputStream(output).use { zip ->
            fun entry(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }
            entry("[Content_Types].xml", contentTypes)
            entry("_rels/.rels", rels)
            entry("word/document.xml", documentXml)
            entry("word/styles.xml", styles)
        }
        return output.toByteArray()
    }

    suspend fun write(resolver: ContentResolver, uri: Uri, title: String, markdown: String) =
        withContext(Dispatchers.IO) {
            val bytes = createBytes(title, markdown)
            val output = resolver.openOutputStream(uri) ?: error("Impossibile aprire il file DOCX.")
            output.use { it.write(bytes) }
        }

    private fun paragraph(text: String, style: String) =
        "<w:p><w:pPr><w:pStyle w:val=\"$style\"/></w:pPr><w:r><w:t xml:space=\"preserve\">$text</w:t></w:r></w:p>"

    private fun xml(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")
}

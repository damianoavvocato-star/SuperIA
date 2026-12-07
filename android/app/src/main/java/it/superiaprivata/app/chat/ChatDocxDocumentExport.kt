package it.superiaprivata.app.chat

import android.content.ContentResolver
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** A user-selected image copied from the encrypted chat archive for document export. */
data class ChatDocumentImage(val fileName: String, val mimeType: String, val bytes: ByteArray)

/** Minimal Office Open XML .docx writer; creates real Word paragraphs and heading styles. */
object ChatDocxDocumentExport {
    fun createBytes(
        title: String,
        markdown: String,
        images: List<ChatDocumentImage> = emptyList()
    ): ByteArray {
        require(markdown.isNotBlank()) { "Il documento non contiene testo." }
        require(images.size <= MAX_IMAGES) { "È possibile inserire al massimo $MAX_IMAGES immagini." }
        val preparedImages = images.mapIndexed { index, image ->
            require(image.mimeType == "image/jpeg" || image.mimeType == "image/png") {
                "Formato immagine non supportato: ${image.mimeType}"
            }
            require(image.bytes.isNotEmpty() && image.bytes.size <= MAX_IMAGE_BYTES) {
                "Immagine troppo grande o vuota: ${image.fileName}"
            }
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(image.bytes, 0, image.bytes.size, bounds)
            require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Immagine non valida: ${image.fileName}" }
            val extension = if (image.mimeType == "image/png") "png" else "jpg"
            PreparedImage(index + 1, image.fileName, extension, image.bytes, bounds.outWidth, bounds.outHeight)
        }
        val safeTitle = xml(title.trim().ifBlank { "Documento creato con SuperIA" })
        val imageByName = preparedImages.associateBy { it.fileName }
        val insertedImageIndexes = mutableSetOf<Int>()
        val paragraphs = buildString {
            append(paragraph(safeTitle, "Title"))
            val lines = markdown.lines()
            var index = 0
            while (index < lines.size) {
                val line = lines[index].trim()
                if (line.isBlank()) {
                    index++
                    continue
                }
                val imageMarker = Regex("""!\\[([^\\]]*)]\\(attachment:([^)]+)\\)""").matchEntire(line)
                if (imageMarker != null) {
                    val image = imageByName[imageMarker.groupValues[2]]
                    if (image != null) {
                        append(imageParagraph(image))
                        insertedImageIndexes += image.index
                    } else {
                        append(paragraph(xml(imageMarker.groupValues[1]), "Normal"))
                    }
                    index++
                    continue
                }
                if (isMarkdownTableRow(line)) {
                    val tableRows = mutableListOf<List<String>>()
                    while (index < lines.size && isMarkdownTableRow(lines[index].trim())) {
                        val cells = parseTableRow(lines[index].trim())
                        if (!cells.all { cell -> cell.matches(Regex(":?-{3,}:?")) }) {
                            tableRows += cells
                        }
                        index++
                    }
                    if (tableRows.isNotEmpty()) append(table(tableRows))
                    continue
                }
                val (style, text) = when {
                    line.startsWith("### ") -> "Heading3" to line.drop(4)
                    line.startsWith("## ") -> "Heading2" to line.drop(3)
                    line.startsWith("# ") -> "Heading1" to line.drop(2)
                    line.startsWith("- ") || line.startsWith("* ") -> "ListParagraph" to "• " + line.drop(2)
                    line.matches(Regex("\\d+[.)]\\s+.*")) -> "ListParagraph" to line
                    line.startsWith("> ") -> "Quote" to line.drop(2)
                    else -> "Normal" to line
                }
                append(paragraph(xml(text.replace(Regex("\\*\\*(.*?)\\*\\*"), "$1").replace(Regex("[*_\\x60]"), "")), style))
                index++
            }
        }
        val imageParagraphs = preparedImages.filterNot { it.index in insertedImageIndexes }
            .joinToString("") { image -> imageParagraph(image) }
        val documentXml = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><w:body>$paragraphs$imageParagraphs<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1134" w:right="1134" w:bottom="1134" w:left="1134"/></w:sectPr></w:body></w:document>"""
        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Default Extension="jpg" ContentType="image/jpeg"/><Default Extension="png" ContentType="image/png"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/><Override PartName="/word/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/></Types>"""
        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>"""
        val documentRelationships = buildString {
            append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rIdStyles" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>""")
            preparedImages.forEach { image ->
                append("<Relationship Id=\"rIdImage${image.index}\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/relationships/image\" Target=\"media/image${image.index}.${image.extension}\"/>")
            }
            append("</Relationships>")
        }
        val styles = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<w:styles xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:style w:type="paragraph" w:default="1" w:styleId="Normal"><w:name w:val="Normal"/></w:style><w:style w:type="paragraph" w:styleId="Title"><w:name w:val="Title"/><w:rPr><w:b/><w:sz w:val="36"/></w:rPr></w:style><w:style w:type="paragraph" w:styleId="Heading1"><w:name w:val="heading 1"/><w:rPr><w:b/><w:sz w:val="30"/></w:rPr></w:style><w:style w:type="paragraph" w:styleId="Heading2"><w:name w:val="heading 2"/><w:rPr><w:b/><w:sz w:val="26"/></w:rPr></w:style><w:style w:type="paragraph" w:styleId="Heading3"><w:name w:val="heading 3"/><w:rPr><w:b/><w:sz w:val="22"/></w:rPr></w:style><w:style w:type="paragraph" w:styleId="ListParagraph"><w:name w:val="List Paragraph"/></w:style><w:style w:type="paragraph" w:styleId="Quote"><w:name w:val="Quote"/><w:rPr><w:i/></w:rPr></w:style></w:styles>"""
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
            entry("word/_rels/document.xml.rels", documentRelationships)
            entry("word/styles.xml", styles)
            preparedImages.forEach { image ->
                zip.putNextEntry(ZipEntry("word/media/image${image.index}.${image.extension}"))
                zip.write(image.bytes)
                zip.closeEntry()
            }
        }
        return output.toByteArray()
    }

    suspend fun write(
        resolver: ContentResolver,
        uri: Uri,
        title: String,
        markdown: String,
        images: List<ChatDocumentImage> = emptyList()
    ) = withContext(Dispatchers.IO) {
            val bytes = createBytes(title, markdown, images)
            val output = resolver.openOutputStream(uri) ?: error("Impossibile aprire il file DOCX.")
            output.use { it.write(bytes) }
        }

    private data class PreparedImage(
        val index: Int, val fileName: String, val extension: String, val bytes: ByteArray, val width: Int, val height: Int
    )

    private fun imageParagraph(image: PreparedImage): String {
        val maxWidthEmu = 5_800_000L
        val maxHeightEmu = 6_800_000L
        val scale = minOf(
            maxWidthEmu.toDouble() / (image.width * 9525.0),
            maxHeightEmu.toDouble() / (image.height * 9525.0),
            1.0
        )
        val cx = (image.width * 9525.0 * scale).toLong().coerceAtLeast(1L)
        val cy = (image.height * 9525.0 * scale).toLong().coerceAtLeast(1L)
        val name = "Immagine ${image.index}"
        return """<w:p><w:r><w:drawing><wp:inline distT="0" distB="0" distL="0" distR="0"><wp:extent cx="$cx" cy="$cy"/><wp:docPr id="${image.index}" name="$name"/><wp:cNvGraphicFramePr><a:graphicFrameLocks xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main" noChangeAspect="1"/></wp:cNvGraphicFramePr><a:graphic xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"><a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:pic xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture"><pic:nvPicPr><pic:cNvPr id="${image.index}" name="$name"/><pic:cNvPicPr/></pic:nvPicPr><pic:blipFill><a:blip r:embed="rIdImage${image.index}"/><a:stretch><a:fillRect/></a:stretch></pic:blipFill><pic:spPr><a:xfrm><a:off x="0" y="0"/><a:ext cx="$cx" cy="$cy"/></a:xfrm><a:prstGeom prst="rect"><a:avLst/></a:prstGeom></pic:spPr></pic:pic></a:graphicData></a:graphic></wp:inline></w:drawing></w:r></w:p>"""
    }

    private const val MAX_IMAGES = 10
    private const val MAX_IMAGE_BYTES = 12 * 1024 * 1024

    private fun isMarkdownTableRow(line: String): Boolean =
        line.startsWith("|") && line.endsWith("|") && line.count { it == '|' } >= 2

    private fun parseTableRow(line: String): List<String> =
        line.removePrefix("|").removeSuffix("|").split("|").map { it.trim() }

    private fun table(rows: List<List<String>>): String = buildString {
        append("<w:tbl><w:tblPr><w:tblBorders>")
        listOf("top", "left", "bottom", "right", "insideH", "insideV").forEach { edge ->
            append("<w:" + edge + " w:val=\"single\" w:sz=\"4\" w:space=\"0\" w:color=\"B7C9D6\"/>")
        }
        append("</w:tblBorders></w:tblPr>")
        rows.forEachIndexed { rowIndex, row ->
            append("<w:tr>")
            row.forEach { cell ->
                val value = xml(cell.replace(Regex("\\*\\*(.*?)\\*\\*"), "$1"))
                val style = if (rowIndex == 0) "Heading3" else "Normal"
                append("<w:tc><w:tcPr><w:tcW w:w=\"2400\" w:type=\"dxa\"/></w:tcPr>")
                append("<w:p><w:pPr><w:pStyle w:val=\"" + style + "\"/></w:pPr><w:r><w:t xml:space=\"preserve\">" + value + "</w:t></w:r></w:p></w:tc>")
            }
            append("</w:tr>")
        }
        append("</w:tbl>")
    }

    private fun paragraph(text: String, style: String) =
        "<w:p><w:pPr><w:pStyle w:val=\"$style\"/></w:pPr><w:r><w:t xml:space=\"preserve\">$text</w:t></w:r></w:p>"

    private fun xml(value: String): String = value
        .replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
        .replace("\"", "&quot;").replace("'", "&apos;")
}

package it.superiaprivata.app.chat

import android.content.ContentResolver
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Creates a paginated, selectable-text PDF using Android's built-in PDF renderer. */
object ChatPdfDocumentExport {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val LEFT = 48f
    private const val RIGHT = 48f
    private const val TOP = 64f
    private const val BOTTOM = 54f

    suspend fun write(
        resolver: ContentResolver,
        uri: Uri,
        title: String,
        markdown: String
    ) = withContext(Dispatchers.IO) {
        require(markdown.isNotBlank()) { "Il documento non contiene testo." }
        val document = PdfDocument()
        try {
            val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.BLACK
                textSize = 10.5f
                typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
            }
            val headingPaint = Paint(bodyPaint).apply {
                textSize = 17f
                typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            }
            val titlePaint = Paint(headingPaint).apply { textSize = 22f }
            val pagePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.DKGRAY
                textSize = 8f
            }
            val contentWidth = PAGE_WIDTH - LEFT - RIGHT
            val lines = mutableListOf<Pair<String, Paint>>()
            lines += title to titlePaint
            lines += "" to bodyPaint
            markdown.lines().forEach { raw ->
                val trimmed = raw.trim()
                when {
                    trimmed.isBlank() -> lines += "" to bodyPaint
                    trimmed.startsWith("# ") -> lines += trimmed.removePrefix("# ") to headingPaint
                    trimmed.startsWith("## ") -> lines += trimmed.removePrefix("## ") to headingPaint
                    trimmed.startsWith("### ") -> lines += trimmed.removePrefix("### ") to headingPaint
                    else -> {
                        val clean = trimmed
                            .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
                            .replace(Regex("[*_\\x60]"), "")
                        val paragraph = if (clean.startsWith("- ") || clean.startsWith("* ")) "• " + clean.drop(2) else clean
                        var current = ""
                        paragraph.split(Regex("\\s+")).forEach { word ->
                            val candidate = if (current.isEmpty()) word else "$current $word"
                            if (bodyPaint.measureText(candidate) > contentWidth && current.isNotEmpty()) {
                                lines += current to bodyPaint
                                current = word
                            } else current = candidate
                        }
                        if (current.isNotEmpty()) lines += current to bodyPaint
                    }
                }
            }

            var pageNumber = 0
            var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
            var y = TOP
            fun finishPage() {
                page.canvas.drawText("Pagina $pageNumber", PAGE_WIDTH - RIGHT - 48f, PAGE_HEIGHT - 26f, pagePaint)
                document.finishPage(page)
            }
            fun nextPage() {
                finishPage()
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber + 1).create())
                y = TOP
            }
            pageNumber = 1
            lines.forEach { (text, paint) ->
                val lineHeight = if (paint === titlePaint) 30f else if (paint === headingPaint) 24f else 16f
                if (y + lineHeight > PAGE_HEIGHT - BOTTOM) nextPage()
                if (text.isNotEmpty()) page.canvas.drawText(text, LEFT, y, paint)
                y += lineHeight
            }
            finishPage()
            val output = resolver.openOutputStream(uri) ?: error("Impossibile aprire il file PDF.")
            output.use { document.writeTo(it) }
        } finally {
            document.close()
        }
    }
}

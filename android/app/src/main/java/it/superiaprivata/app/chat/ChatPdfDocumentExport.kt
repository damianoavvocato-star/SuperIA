package it.superiaprivata.app.chat

import android.content.ContentResolver
import android.graphics.BitmapFactory
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Creates a paginated, selectable-text PDF using Android's built-in PDF renderer. */
object ChatPdfDocumentExport {
    private const val IMAGE_MARKER_PREFIX = "\u0000SUPERIA_IMAGE:"
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val LEFT = 48f
    private const val RIGHT = 48f
    private const val TOP = 64f
    private const val BOTTOM = 54f

    private fun wrapLine(
        text: String,
        paint: Paint,
        contentWidth: Float,
        output: MutableList<Pair<String, Paint>>
    ) {
        var current = ""
        text.split(Regex("\\s+")).forEach { word ->
            val candidate = if (current.isEmpty()) word else "$current $word"
            if (paint.measureText(candidate) > contentWidth && current.isNotEmpty()) {
                output += current to paint
                current = word
            } else current = candidate
        }
        if (current.isNotEmpty()) output += current to paint
    }

    suspend fun write(
        resolver: ContentResolver,
        uri: Uri,
        title: String,
        markdown: String,
        images: List<ChatDocumentImage> = emptyList()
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
            val markdownLines = markdown.lines()
            var markdownIndex = 0
            while (markdownIndex < markdownLines.size) {
                val trimmed = markdownLines[markdownIndex].trim()
                val imageMarker = Regex("""!\\[([^\\]]*)]\\(attachment:([^)]+)\\)""").matchEntire(trimmed)
                if (imageMarker != null) {
                    lines += "$IMAGE_MARKER_PREFIX${imageMarker.groupValues[2]}" to bodyPaint
                    markdownIndex++
                    continue
                }
                if (trimmed.startsWith("|") && trimmed.endsWith("|") && trimmed.count { it == '|' } >= 2) {
                    var firstRow = true
                    while (markdownIndex < markdownLines.size) {
                        val row = markdownLines[markdownIndex].trim()
                        if (!(row.startsWith("|") && row.endsWith("|") && row.count { it == '|' } >= 2)) break
                        val cells = row.removePrefix("|").removeSuffix("|").split("|").map { it.trim() }
                        if (!cells.all { it.matches(Regex(":?-{3,}:?")) }) {
                            val rowText = cells.joinToString("     |     ")
                            wrapLine(rowText, if (firstRow) headingPaint else bodyPaint, contentWidth, lines)
                            firstRow = false
                        }
                        markdownIndex++
                    }
                    continue
                }
                when {
                    trimmed.isBlank() -> lines += "" to bodyPaint
                    trimmed.startsWith("# ") -> lines += trimmed.removePrefix("# ") to headingPaint
                    trimmed.startsWith("## ") -> lines += trimmed.removePrefix("## ") to headingPaint
                    trimmed.startsWith("### ") -> lines += trimmed.removePrefix("### ") to headingPaint
                    else -> {
                        val clean = trimmed
                            .removePrefix("> ")
                            .replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
                            .replace(Regex("[*_\\x60]"), "")
                        val paragraph = when {
                            trimmed.startsWith("> ") -> "❝ $clean"
                            clean.startsWith("- ") || clean.startsWith("* ") -> "• " + clean.drop(2)
                            else -> clean
                        }
                        wrapLine(paragraph, bodyPaint, contentWidth, lines)
                    }
                }
                markdownIndex++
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
            val imageByName = images.take(10).associateBy { it.fileName }
            val insertedImageNames = mutableSetOf<String>()
            lines.forEach { (text, paint) ->
                if (text.startsWith(IMAGE_MARKER_PREFIX)) {
                    val fileName = text.removePrefix(IMAGE_MARKER_PREFIX)
                    val image = imageByName[fileName]
                    if (image != null) {
                        val bitmap = BitmapFactory.decodeByteArray(image.bytes, 0, image.bytes.size)
                            ?: error("Impossibile decodificare l'immagine: ${image.fileName}")
                        try {
                            val maxImageHeight = PAGE_HEIGHT - TOP - BOTTOM - 30f
                            val scale = minOf(
                                contentWidth / bitmap.width.toFloat(),
                                maxImageHeight / bitmap.height.toFloat(),
                                1f
                            )
                            val drawWidth = bitmap.width * scale
                            val drawHeight = bitmap.height * scale
                            if (y + drawHeight + 20f > PAGE_HEIGHT - BOTTOM) nextPage()
                            page.canvas.drawBitmap(
                                bitmap, null,
                                RectF(LEFT, y, LEFT + drawWidth, y + drawHeight),
                                Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                            )
                            y += drawHeight + 20f
                            insertedImageNames += fileName
                        } finally {
                            bitmap.recycle()
                        }
                    }
                } else {
                    val lineHeight = if (paint === titlePaint) 30f else if (paint === headingPaint) 24f else 16f
                    if (y + lineHeight > PAGE_HEIGHT - BOTTOM) nextPage()
                    if (text.isNotEmpty()) page.canvas.drawText(text, LEFT, y, paint)
                    y += lineHeight
                }
            }
            images.take(10).filterNot { it.fileName in insertedImageNames }.forEachIndexed { index, image ->
                require(image.mimeType == "image/jpeg" || image.mimeType == "image/png") {
                    "Formato immagine non supportato: ${image.mimeType}"
                }
                require(image.bytes.isNotEmpty() && image.bytes.size <= 12 * 1024 * 1024) {
                    "Immagine troppo grande o vuota: ${image.fileName}"
                }
                val bitmap = BitmapFactory.decodeByteArray(image.bytes, 0, image.bytes.size)
                    ?: error("Impossibile decodificare l'immagine: ${image.fileName}")
                try {
                    val maxImageHeight = PAGE_HEIGHT - TOP - BOTTOM - 30f
                    val scale = minOf(
                        contentWidth / bitmap.width.toFloat(),
                        maxImageHeight / bitmap.height.toFloat(),
                        1f
                    )
                    val drawWidth = bitmap.width * scale
                    val drawHeight = bitmap.height * scale
                    if (y + drawHeight + 20f > PAGE_HEIGHT - BOTTOM) nextPage()
                    val imagePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
                    page.canvas.drawBitmap(
                        bitmap,
                        null,
                        RectF(LEFT, y, LEFT + drawWidth, y + drawHeight),
                        imagePaint
                    )
                    y += drawHeight + 20f
                    if (index < images.take(10).lastIndex) y += 8f
                } finally {
                    bitmap.recycle()
                }
            }
            finishPage()
            val output = resolver.openOutputStream(uri) ?: error("Impossibile aprire il file PDF.")
            output.use { document.writeTo(it) }
        } finally {
            document.close()
        }
    }
}

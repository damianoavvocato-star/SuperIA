package it.superiaprivata.app.chat

import android.graphics.Bitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.util.zip.ZipInputStream

@RunWith(AndroidJUnit4::class)
class ChatDocxImageExportInstrumentedTest {
    @Test fun embedsPngBytesAndRelationshipInWordPackage() {
        val bitmap = Bitmap.createBitmap(4, 3, Bitmap.Config.ARGB_8888)
        val png = ByteArrayOutputStream().use { output ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            output.toByteArray()
        }
        bitmap.recycle()

        val bytes = ChatDocxDocumentExport.createBytes(
            "Documento con foto",
            "Descrizione",
            listOf(ChatDocumentImage("foto.png", "image/png", png))
        )
        val entries = mutableSetOf<String>()
        var documentXml = ""
        var relationships = ""
        ZipInputStream(ByteArrayInputStream(bytes)).use { zip ->
            while (true) {
                val entry = zip.nextEntry ?: break
                entries += entry.name
                when (entry.name) {
                    "word/document.xml" -> documentXml = zip.readBytes().toString(Charsets.UTF_8)
                    "word/_rels/document.xml.rels" -> relationships = zip.readBytes().toString(Charsets.UTF_8)
                }
            }
        }
        assertTrue(entries.contains("word/media/image1.png"))
        assertTrue(documentXml.contains("r:embed=\"rIdImage1\""))
        assertTrue(relationships.contains("Target=\"media/image1.png\""))
    }
}

package it.superiaprivata.app.documents

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FileFormatRegistryTest {
    @Test
    fun recognizesBroadExtensionCatalogueWithoutClaimingParserSupport() {
        assertTrue(FileFormatRegistry.isKnownExtension("contratto.PDF"))
        assertTrue(FileFormatRegistry.isKnownExtension("progetto.kt"))
        assertTrue(FileFormatRegistry.isKnownExtension("archivio.7z"))
        assertTrue(FileFormatRegistry.isKnownExtension("video.mkv"))
        assertTrue(FileFormatRegistry.isKnownExtension("Dockerfile"))
        assertFalse(FileFormatRegistry.isKnownExtension("sconosciuto.xyz"))
    }

    @Test
    fun identifiesPdfByContentSignature() {
        val result = FileFormatRegistry.fingerprint(
            "documento.pdf",
            "application/pdf",
            "%PDF-1.7".toByteArray(Charsets.US_ASCII)
        )

        assertEquals("application/pdf", result.detectedMimeType)
        assertEquals(FileFormatFingerprint.Confidence.SIGNATURE, result.confidence)
        assertEquals(null, result.warning)
    }

    @Test
    fun flagsExtensionThatDoesNotMatchBinarySignature() {
        val result = FileFormatRegistry.fingerprint(
            "foto.jpg",
            "image/jpeg",
            "%PDF-1.7".toByteArray(Charsets.US_ASCII)
        )

        assertEquals("application/pdf", result.detectedMimeType)
        assertEquals(FileFormatFingerprint.Confidence.MISMATCH, result.confidence)
        assertTrue(result.warning.orEmpty().isNotBlank())
    }

    @Test
    fun recognizesOfficeOpenXmlAsZipContainerWithoutAssumingItsExactType() {
        val result = FileFormatRegistry.fingerprint(
            "report.docx",
            "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
            byteArrayOf(0x50, 0x4b, 0x03, 0x04)
        )

        assertEquals("application/zip", result.detectedMimeType)
        assertEquals(FileFormatFingerprint.Confidence.SIGNATURE, result.confidence)
    }

    @Test
    fun treatsUnknownBinaryAsUnknownEvenWhenExtensionLooksFamiliar() {
        val result = FileFormatRegistry.fingerprint(
            "appunti.txt",
            "text/plain",
            byteArrayOf(0x00, 0x01, 0x02, 0x03)
        )

        assertEquals(FileFormatFingerprint.Confidence.UNKNOWN, result.confidence)
    }

    @Test
    fun acceptsKnownUtf8TextAsExtensionOnlyEvidence() {
        val result = FileFormatRegistry.fingerprint(
            "note.md",
            "text/markdown",
            "# Titolo\ncontenuto".toByteArray(Charsets.UTF_8)
        )

        assertEquals("text/plain", result.detectedMimeType)
        assertEquals(FileFormatFingerprint.Confidence.EXTENSION_ONLY, result.confidence)
    }
}

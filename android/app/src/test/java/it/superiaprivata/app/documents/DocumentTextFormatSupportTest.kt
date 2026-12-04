package it.superiaprivata.app.documents

import org.junit.Assert.assertTrue
import org.junit.Test

class DocumentTextFormatSupportTest {
    @Test
    fun expandedTextAndSourceFormatsAreRegisteredForExtraction() {
        val expected = setOf(
            "md", "markdown", "html", "xml", "json", "jsonl", "yaml", "toml",
            "ini", "log", "properties", "srt", "vtt", "tsv",
            "kt", "java", "js", "ts", "py", "cpp", "cs", "go", "rs",
            "swift", "dart", "php", "sql", "sh", "gradle", "dockerfile"
        )

        assertTrue(expected.all { it in DocumentTextExtractor.SUPPORTED_EXTENSIONS })
        assertTrue("Dockerfile".let { FileFormatRegistry.extensionOf(it) in DocumentTextExtractor.SUPPORTED_EXTENSIONS })
    }

    @Test
    fun binaryMediaAndArchiveFormatsAreNotMistakenForTextExtraction() {
        val excluded = setOf("png", "jpg", "mp4", "mp3", "zip", "7z", "apk", "dwg")

        assertTrue(excluded.none { it in DocumentTextExtractor.SUPPORTED_EXTENSIONS })
    }
}

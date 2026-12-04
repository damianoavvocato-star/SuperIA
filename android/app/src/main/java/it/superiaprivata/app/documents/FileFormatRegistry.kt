package it.superiaprivata.app.documents

/**
 * Lightweight, dependency-free file fingerprinting.
 *
 * File extensions and provider MIME declarations are hints only. A recognized
 * binary signature takes precedence and can expose a suspicious extension mismatch.
 */
data class FileFormatFingerprint(
    val extension: String,
    val declaredMimeType: String?,
    val detectedMimeType: String?,
    val confidence: Confidence,
    val warning: String? = null
) {
    enum class Confidence { SIGNATURE, EXTENSION_ONLY, UNKNOWN, MISMATCH }
}

object FileFormatRegistry {
    private val knownExtensions = setOf(
        // Images and photography
        "jpg", "jpeg", "png", "webp", "gif", "bmp", "tif", "tiff", "heic", "heif",
        "avif", "ico", "dng", "cr2", "cr3", "nef", "nrw", "arw", "srw", "raf",
        "orf", "rw2", "pef", "psd", "svg", "eps", "ai",
        // Documents and ebooks
        "pdf", "doc", "docx", "odt", "ott", "rtf", "wps", "xps", "oxps",
        "epub", "fb2", "mobi", "azw", "azw3", "cbz", "cbr", "djvu",
        // Text, markup, data and subtitles
        "txt", "md", "markdown", "rst", "html", "htm", "xhtml", "xml", "json",
        "jsonl", "ndjson", "yaml", "yml", "toml", "ini", "cfg", "conf", "log",
        "properties", "srt", "vtt", "ass", "ssa", "lrc", "csv", "tsv",
        // Spreadsheets and presentations
        "xlsx", "xls", "xlsm", "xlsb", "ods", "dif", "sylk", "numbers",
        "pptx", "ppt", "pptm", "pps", "ppsx", "pot", "potx", "odp", "key",
        // Audio and video
        "mp3", "wav", "m4a", "aac", "flac", "alac", "ogg", "opus", "wma",
        "aiff", "aif", "amr", "mid", "midi", "mp4", "m4v", "mov", "mkv",
        "avi", "webm", "3gp", "mpeg", "mpg", "ts", "mts", "m2ts", "vob",
        "wmv", "flv", "m3u", "m3u8", "cue",
        // Archives and packages
        "zip", "7z", "tar", "gz", "tgz", "bz2", "xz", "rar", "cab", "iso",
        "apk", "aab", "jar", "ipa",
        // Email, databases and scientific data
        "eml", "mbox", "msg", "pst", "sql", "db", "sqlite", "sqlite3",
        "mdb", "accdb", "parquet", "avro", "arrow", "h5", "hdf5", "mat",
        "fits", "nc", "netcdf", "dta", "sav", "sas7bdat", "rds", "rdata",
        // GIS, CAD and 3D
        "geojson", "kml", "kmz", "gpx", "shp", "shx", "dbf", "gpkg",
        "dxf", "dwg", "step", "stp", "iges", "igs", "stl", "obj", "ply",
        "3mf", "fbx", "gltf", "glb", "usd", "usdz", "blend",
        // Source code and project files
        "kt", "kts", "java", "js", "jsx", "ts", "tsx", "py", "c", "h",
        "cpp", "hpp", "cs", "go", "rs", "swift", "dart", "php", "rb", "r",
        "sh", "bash", "ps1", "sql", "gradle", "properties", "env", "dockerfile",
        "tf", "patch", "diff"
    )

    fun extensionOf(fileName: String): String {
        val name = fileName.substringAfterLast('/').substringAfterLast('\\\\')
        val dot = name.lastIndexOf('.')
        if (dot >= 0 && dot < name.lastIndex) return name.substring(dot + 1).lowercase()
        return name.lowercase().takeIf { it in setOf("dockerfile", "makefile", "gemfile", "procfile") }.orEmpty()
    }

    fun isKnownExtension(fileName: String): Boolean = extensionOf(fileName) in knownExtensions

    fun fingerprint(
        fileName: String,
        declaredMimeType: String?,
        header: ByteArray
    ): FileFormatFingerprint {
        val extension = extensionOf(fileName)
        val signatureMime = detectSignature(header)
        val normalizedDeclared = declaredMimeType
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase()
            ?.takeIf { it.isNotBlank() }

        if (signatureMime != null) {
            val compatible = compatibleExtensions(signatureMime)
            val mismatch = extension.isNotBlank() && compatible.isNotEmpty() && extension !in compatible
            return FileFormatFingerprint(
                extension = extension,
                declaredMimeType = normalizedDeclared,
                detectedMimeType = signatureMime,
                confidence = if (mismatch) FileFormatFingerprint.Confidence.MISMATCH
                    else FileFormatFingerprint.Confidence.SIGNATURE,
                warning = if (mismatch) "L'estensione del file non corrisponde alla firma del contenuto." else null
            )
        }

        if (extension in knownExtensions && looksLikeText(header)) {
            return FileFormatFingerprint(
                extension, normalizedDeclared, "text/plain",
                FileFormatFingerprint.Confidence.EXTENSION_ONLY
            )
        }

        return FileFormatFingerprint(
            extension, normalizedDeclared, null, FileFormatFingerprint.Confidence.UNKNOWN,
            if (extension.isBlank()) "Estensione assente e formato non riconosciuto."
            else "Formato non riconosciuto dal contenuto del file."
        )
    }

    private fun detectSignature(bytes: ByteArray): String? {
        fun starts(vararg values: Int): Boolean =
            bytes.size >= values.size && values.indices.all { (bytes[it].toInt() and 0xff) == values[it] }
        fun ascii(offset: Int, value: String): Boolean {
            val expected = value.toByteArray(Charsets.US_ASCII)
            return bytes.size >= offset + expected.size &&
                expected.indices.all { bytes[offset + it] == expected[it] }
        }

        return when {
            starts(0x25, 0x50, 0x44, 0x46, 0x2d) -> "application/pdf"
            starts(0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a) -> "image/png"
            starts(0xff, 0xd8, 0xff) -> "image/jpeg"
            starts(0x47, 0x49, 0x46, 0x38) -> "image/gif"
            starts(0x42, 0x4d) -> "image/bmp"
            starts(0x49, 0x49, 0x2a, 0x00) || starts(0x4d, 0x4d, 0x00, 0x2a) -> "image/tiff"
            starts(0x52, 0x49, 0x46, 0x46) && ascii(8, "WEBP") -> "image/webp"
            starts(0x50, 0x4b, 0x03, 0x04) || starts(0x50, 0x4b, 0x05, 0x06) -> "application/zip"
            starts(0x1f, 0x8b) -> "application/gzip"
            starts(0x37, 0x7a, 0xbc, 0xaf, 0x27, 0x1c) -> "application/x-7z-compressed"
            starts(0x52, 0x61, 0x72, 0x21, 0x1a, 0x07) -> "application/vnd.rar"
            starts(0x4f, 0x67, 0x67, 0x53) -> "application/ogg"
            starts(0x66, 0x4c, 0x61, 0x43) -> "audio/flac"
            starts(0x49, 0x44, 0x33) -> "audio/mpeg"
            starts(0x52, 0x49, 0x46, 0x46) && ascii(8, "WAVE") -> "audio/wav"
            ascii(4, "ftyp") -> "video/mp4"
            starts(0x1a, 0x45, 0xdf, 0xa3) -> "video/x-matroska"
            else -> null
        }
    }

    private fun compatibleExtensions(mime: String): Set<String> = when (mime) {
        "application/pdf" -> setOf("pdf")
        "image/png" -> setOf("png")
        "image/jpeg" -> setOf("jpg", "jpeg")
        "image/gif" -> setOf("gif")
        "image/bmp" -> setOf("bmp")
        "image/tiff" -> setOf("tif", "tiff")
        "image/webp" -> setOf("webp")
        "application/zip" -> setOf("zip", "docx", "xlsx", "pptx", "odt", "ods", "odp", "epub", "cbz", "jar", "apk", "aab")
        "application/gzip" -> setOf("gz", "tgz")
        "application/x-7z-compressed" -> setOf("7z")
        "application/vnd.rar" -> setOf("rar")
        "application/ogg" -> setOf("ogg", "opus")
        "audio/flac" -> setOf("flac")
        "audio/mpeg" -> setOf("mp3")
        "audio/wav" -> setOf("wav")
        "video/mp4" -> setOf("mp4", "m4v", "m4a")
        "video/x-matroska" -> setOf("mkv", "webm")
        else -> emptySet()
    }

    private fun looksLikeText(bytes: ByteArray): Boolean =
        bytes.none { it == 0.toByte() } && runCatching {
            Charsets.UTF_8.newDecoder().decode(java.nio.ByteBuffer.wrap(bytes))
        }.isSuccess
}

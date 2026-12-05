package it.superiaprivata.app.editor

import java.util.Locale

/**
 * Normalizes MIME metadata received from Android document providers and media
 * importers. MIME values are case-insensitive and may include parameters.
 */
internal fun normalizeEditorMimeType(value: String): String =
    value.substringBefore(';').trim().lowercase(Locale.ROOT)

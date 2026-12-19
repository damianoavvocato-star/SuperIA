package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorMediaMimeTypeTest {
    @Test
    fun normalizesCaseWhitespaceAndOptionalParameters() {
        assertEquals("video/mp4", normalizeEditorMimeType(" Video/MP4 ; codecs=avc1 "))
        assertEquals("image/jpeg", normalizeEditorMimeType("IMAGE/JPEG"))
        assertEquals("audio/mpeg", normalizeEditorMimeType(" audio/mpeg ; charset=binary"))
    }

    @Test
    fun emptyAndParameterOnlyValuesNormalizeToEmpty() {
        assertEquals("", normalizeEditorMimeType("  "))
        assertEquals("", normalizeEditorMimeType("; codecs=avc1"))
    }
}

package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Test

class EditorMedia3TransformMathTest {
    @Test fun convertsPixelOffsetsToNormalizedDeviceCoordinates() {
        assertEquals(1.0f, editorPositionToNdcX(540.0, 1080), 0.0001f)
        assertEquals(-1.0f, editorPositionToNdcX(-540.0, 1080), 0.0001f)
        assertEquals(-1.0f, editorPositionToNdcY(960.0, 1920), 0.0001f)
        assertEquals(1.0f, editorPositionToNdcY(-960.0, 1920), 0.0001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidFrameDimensions() {
        editorPositionToNdcX(0.0, 0)
    }
}

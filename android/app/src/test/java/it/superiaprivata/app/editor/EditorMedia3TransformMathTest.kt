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


class EditorVideoCompositorSettingsTest {
    @Test fun exportsAtProjectResolutionRatherThanFirstInputResolution() {
        val settings = EditorVideoCompositorSettings(1080, 1920)
        val output = settings.getOutputSize(listOf(
            androidx.media3.common.util.Size(3840, 2160),
            androidx.media3.common.util.Size(720, 1280)
        ))

        assertEquals(1080, output.width)
        assertEquals(1920, output.height)
    }

    @Test fun keepsDefaultFullFrameOverlaySettingsForEveryVisualSequence() {
        val settings = EditorVideoCompositorSettings(1920, 1080)
        val first = settings.getOverlaySettings(0, 0L)
        val second = settings.getOverlaySettings(1, 1_000_000L)

        assertEquals(1.0f, first.alphaScale, 0.0001f)
        assertEquals(1.0f, second.alphaScale, 0.0001f)
        assertEquals(1.0f, first.scale.first, 0.0001f)
        assertEquals(1.0f, second.scale.second, 0.0001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidProjectFrameSize() {
        EditorVideoCompositorSettings(0, 1080)
    }
}

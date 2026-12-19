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

    @Test fun computesDefaultAndAnimatedOpacityWithoutAndroidRuntime() {
        val defaultSettings = EditorVideoCompositorSettings(1920, 1080)
        assertEquals(1.0f, defaultSettings.alphaAt(0, 0L), 0.0001f)
        assertEquals(1.0f, defaultSettings.alphaAt(1, 1_000_000L), 0.0001f)

        val opacityClip = EditorClip(
            id = "fade", assetId = "asset-fade", kind = EditorMediaKind.VIDEO,
            startMs = 0, durationMs = 2_000,
            keyframes = listOf(EditorKeyframe(0, EditorKeyframeProperty.OPACITY, 0.35))
        )
        val plan = EditorMultiTrackCompositionPlan.build(
            EditorProject("project", "Opacity", tracks = listOf(
                EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(opacityClip))
            ))
        )
        val animatedSettings = EditorVideoCompositorSettings(1920, 1080, plan)
        assertEquals(0.35f, animatedSettings.alphaAt(0, 0L), 0.0001f)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidProjectFrameSize() {
        EditorVideoCompositorSettings(0, 1080)
    }
}

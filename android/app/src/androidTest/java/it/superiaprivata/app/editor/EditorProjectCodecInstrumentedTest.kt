package it.superiaprivata.app.editor

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.runner.RunWith
import org.junit.Assert.assertEquals
import org.junit.Test

@RunWith(AndroidJUnit4::class)
class EditorProjectCodecTest {
    @Test
    fun roundTripPreservesProjectTracksClipsKeyframesAndGrade() {
        val expected = EditorProject(
            id = "workspace-00000000-0000-0000-0000-000000000001",
            name = "Montaggio vacanze",
            width = 1920,
            height = 1080,
            fps = 25,
            tracks = listOf(
                EditorTrack(
                    id = "video-track",
                    name = "Video",
                    kind = EditorMediaKind.VIDEO,
                    clips = listOf(
                        EditorClip(
                            id = "clip-1",
                            assetId = "asset-1",
                            kind = EditorMediaKind.VIDEO,
                            startMs = 1_500L,
                            durationMs = 8_000L,
                            sourceStartMs = 250L,
                            title = "Ripresa",
                            speed = 1.25,
                            transitionAfterMs = 500L,
                            transitionAfter = "fade",
                            keyframes = listOf(
                                EditorKeyframe(0L, EditorKeyframeProperty.OPACITY, 0.5),
                                EditorKeyframe(8_000L, EditorKeyframeProperty.SCALE, 1.2)
                            ),
                            colorGrade = EditorColorGrade(
                                exposure = 0.2,
                                contrast = 1.1,
                                saturation = 0.9,
                                temperature = 12.0,
                                tint = -3.0,
                                highlights = 0.1,
                                shadows = -0.2
                            )
                        )
                    )
                ),
                EditorTrack(
                    id = "audio-track",
                    name = "Audio",
                    kind = EditorMediaKind.AUDIO,
                    clips = emptyList(),
                    muted = true
                )
            )
        )
        assertEquals(expected, EditorProjectCodec.decode(EditorProjectCodec.encode(expected)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedSchemaVersion() {
        val json = """{"schemaVersion":99,"id":"p","name":"Invalid","tracks":[]}"""
        EditorProjectCodec.decode(json.toByteArray(Charsets.UTF_8))
    }
}

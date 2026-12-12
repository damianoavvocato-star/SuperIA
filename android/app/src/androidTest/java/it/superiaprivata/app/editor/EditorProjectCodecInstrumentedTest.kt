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
            ),
            subtitles = listOf(
                EditorSubtitleCue("subtitle-1", 500L, 2_000L, "Ciao a tutti"),
                EditorSubtitleCue("subtitle-2", 2_250L, 4_000L, "Benvenuti nel video")
            )
        )
        assertEquals(expected, EditorProjectCodec.decode(EditorProjectCodec.encode(expected)))
    }


    @Test
    fun decodesLegacyProjectWithoutSubtitleField() {
        val json = """{"schemaVersion":1,"id":"legacy","name":"Vecchio progetto","tracks":[]}"""
        val project = EditorProjectCodec.decode(json.toByteArray(Charsets.UTF_8))
        assertEquals(emptyList<EditorSubtitleCue>(), project.subtitles)
    }


    @Test
    fun importsMagicIAeditProjectAndMapsLegacySourcesToEncryptedAssets() {
        val json = """
            {
              "schemaVersion": 1,
              "id": "magic-project",
              "name": "Montaggio Magic",
              "width": 1920,
              "height": 1080,
              "fps": 25,
              "tracks": [{
                "id": "video-track",
                "name": "Video",
                "kind": "video",
                "muted": false,
                "locked": true,
                "clips": [{
                  "id": "clip-legacy",
                  "source": "file:///legacy/video.mp4",
                  "kind": "video",
                  "startMs": 1200,
                  "durationMs": 4000,
                  "sourceStartMs": 250,
                  "title": "Ripresa",
                  "speed": 1.5,
                  "transitionAfterMs": 500,
                  "transitionAfter": "dissolve",
                  "keyframes": [
                    {"timeMs": 0, "property": "positionX", "value": 10.0},
                    {"timeMs": 2000, "property": "opacity", "value": 0.75}
                  ],
                  "colorGrade": {
                    "exposure": 0.5,
                    "contrast": 1.2,
                    "saturation": 0.8,
                    "temperature": 15.0,
                    "tint": -4.0,
                    "highlights": 0.2,
                    "shadows": -0.3
                  }
                }]
              }]
            }
        """.trimIndent()

        val imported = EditorProjectCodec.decodeMagicIAedit(
            json.toByteArray(Charsets.UTF_8),
            mapOf("file:///legacy/video.mp4" to "encrypted-asset-001")
        )
        val track = imported.tracks.single()
        val clip = track.clips.single()

        assertEquals("magic-project", imported.id)
        assertEquals(1920, imported.width)
        assertEquals(1080, imported.height)
        assertEquals(true, track.locked)
        assertEquals("encrypted-asset-001", clip.assetId)
        assertEquals(250L, clip.sourceStartMs)
        assertEquals(1.5, clip.speed, 0.0001)
        assertEquals("dissolve", clip.transitionAfter)
        assertEquals(EditorKeyframeProperty.POSITION_X, clip.keyframes.first().property)
        assertEquals(0.75, clip.keyframes.last().value, 0.0001)
        assertEquals(15.0, clip.colorGrade.temperature, 0.0001)
        assertEquals(emptyList<EditorSubtitleCue>(), imported.subtitles)
    }

    @Test(expected = IllegalArgumentException::class)
    fun refusesMagicIAeditProjectUntilEverySourceIsImportedIntoSuperIA() {
        val json = """
            {
              "schemaVersion": 1,
              "id": "magic-project",
              "name": "Montaggio",
              "tracks": [{
                "id": "video-track",
                "name": "Video",
                "kind": "video",
                "clips": [{
                  "id": "clip-1",
                  "source": "/private/legacy/video.mp4",
                  "kind": "video",
                  "startMs": 0,
                  "durationMs": 1000
                }]
              }]
            }
        """.trimIndent()
        EditorProjectCodec.decodeMagicIAedit(json.toByteArray(Charsets.UTF_8), emptyMap())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsDuplicateSubtitleIds() {
        EditorProject(
            id = "p",
            name = "Test",
            subtitles = listOf(
                EditorSubtitleCue("same", 0L, 1_000L, "Uno"),
                EditorSubtitleCue("same", 1_000L, 2_000L, "Due")
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnorderedSubtitleCues() {
        EditorProject(
            id = "p",
            name = "Test",
            subtitles = listOf(
                EditorSubtitleCue("second", 2_000L, 3_000L, "Due"),
                EditorSubtitleCue("first", 0L, 1_000L, "Uno")
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsUnsupportedSchemaVersion() {
        val json = """{"schemaVersion":99,"id":"p","name":"Invalid","tracks":[]}"""
        EditorProjectCodec.decode(json.toByteArray(Charsets.UTF_8))
    }
}

package it.superiaprivata.app.editor

import org.junit.Assert.*
import org.junit.Test

class EditorCompositionPreviewPlanTest {
    private fun clip(
        id: String,
        kind: EditorMediaKind,
        start: Long,
        duration: Long,
        speed: Double = 1.0,
        transition: Long = 0L,
        sourceStart: Long = 0L
    ) = EditorClip(
        id, "asset-$id", kind, start, duration,
        sourceStartMs = sourceStart,
        speed = speed,
        transitionAfterMs = transition
    )

    private fun project(vararg tracks: EditorTrack) =
        EditorProject("project", "Preview", tracks = tracks.toList())

    @Test fun acceptsContiguousVisualAndAudioTracks() {
        val plan = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 2_000),
                clip("photo", EditorMediaKind.IMAGE, 2_000, 3_000)
            )),
            EditorTrack("audio", "Audio", EditorMediaKind.AUDIO, listOf(
                clip("a1", EditorMediaKind.AUDIO, 0, 1_000),
                clip("a2", EditorMediaKind.AUDIO, 1_000, 1_000)
            ))
        ))
        assertTrue(plan.isSupported)
        assertEquals(2, plan.visualClips.size)
        assertEquals(2, plan.audioClips.size)
        assertEquals(5_000L, plan.durationMs)
    }

    @Test fun classifiesTracksByClipMediaKindRatherThanTrackLabel() {
        val plan = EditorCompositionPreviewPlan.build(project(
            EditorTrack("photo-track", "Photos", EditorMediaKind.IMAGE, listOf(
                clip("photo", EditorMediaKind.IMAGE, 0, 2_000)
            )),
            EditorTrack("sound-track", "Imported sound", EditorMediaKind.VIDEO, listOf(
                clip("sound", EditorMediaKind.AUDIO, 0, 1_000)
            ))
        ))

        assertTrue(plan.isSupported)
        assertEquals("photo-track", plan.visualTrackId)
        assertEquals("sound-track", plan.audioTrackId)
        assertEquals(listOf("photo"), plan.visualClips.map { it.id })
        assertEquals(listOf("sound"), plan.audioClips.map { it.id })
    }

    @Test fun rejectsVisualGapsAndOverlaps() {
        val gap = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 1_000),
                clip("v2", EditorMediaKind.VIDEO, 2_000, 1_000)
            ))
        ))
        assertFalse(gap.isSupported)
        assertTrue(gap.unsupportedReasons.any { it.contains("intervalli vuoti") })

        val overlap = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 2_000),
                clip("v2", EditorMediaKind.VIDEO, 1_000, 1_000)
            ))
        ))
        assertFalse(overlap.isSupported)
        assertTrue(overlap.unsupportedReasons.any { it.contains("sovrapposizioni") })
    }

    @Test fun rejectsAudioGapsBecauseCompositionPlayerCannotRenderThem() {
        val plan = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 2_000)
            )),
            EditorTrack("audio", "Audio", EditorMediaKind.AUDIO, listOf(
                clip("a1", EditorMediaKind.AUDIO, 0, 500),
                clip("a2", EditorMediaKind.AUDIO, 1_000, 500)
            ))
        ))
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("non supporta intervalli vuoti") })
    }

    @Test fun rejectsAudioThatExtendsBeyondVisualSequence() {
        val plan = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 2_000)
            )),
            EditorTrack("audio", "Audio", EditorMediaKind.AUDIO, listOf(
                clip("a1", EditorMediaKind.AUDIO, 0, 3_000)
            ))
        ))
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("supera la durata complessiva delle tracce visive") })
    }

    @Test fun acceptsMultipleOverlappingVisualTracksAndRejectsTransitions() {
        val plan = EditorCompositionPreviewPlan.build(project(
            EditorTrack("background", "Video base", EditorMediaKind.VIDEO, listOf(
                clip("base", EditorMediaKind.VIDEO, 0, 3_000)
            )),
            EditorTrack("overlay", "Foto sovrapposta", EditorMediaKind.IMAGE, listOf(
                clip("photo", EditorMediaKind.IMAGE, 0, 1_500)
            ))
        ))
        assertTrue(plan.unsupportedReasons.joinToString(), plan.isSupported)
        assertEquals(2, plan.visualTracks.size)
        assertEquals(listOf("background", "overlay"), plan.visualTracks.map { it.trackId })
        assertEquals(listOf("base", "photo"), plan.visualClips.map { it.id })
        assertEquals(3_000L, plan.durationMs)

        val transition = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("a", EditorMediaKind.VIDEO, 0, 1_000, transition = 300)
            )),
            EditorTrack("overlay", "Overlay", EditorMediaKind.VIDEO, listOf(
                clip("b", EditorMediaKind.VIDEO, 0, 1_000)
            ))
        ))
        assertFalse(transition.isSupported)
        assertTrue(transition.unsupportedReasons.any { it.contains("transizioni") })
    }

    @Test fun rejectsGapsAndOverlapsWithinEachVisualLayer() {
        val plan = EditorCompositionPreviewPlan.build(project(
            EditorTrack("base", "Base", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 1_000),
                clip("v2", EditorMediaKind.VIDEO, 2_000, 1_000)
            )),
            EditorTrack("overlay", "Overlay", EditorMediaKind.IMAGE, listOf(
                clip("photo", EditorMediaKind.IMAGE, 0, 3_000)
            ))
        ))
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("intervalli vuoti") })
    }

    @Test fun rejectsMoreThanOneAudioTrackForPreview() {
        val plan = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v", EditorMediaKind.VIDEO, 0, 3_000)
            )),
            EditorTrack("music", "Musica", EditorMediaKind.AUDIO, listOf(
                clip("m", EditorMediaKind.AUDIO, 0, 2_000)
            )),
            EditorTrack("voice", "Voce", EditorMediaKind.AUDIO, listOf(
                clip("a", EditorMediaKind.AUDIO, 0, 2_000)
            ))
        ))
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("una sola traccia audio") })
    }

    @Test fun rejectsAudioTransitionsAndKeyframes() {
        val plan = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 2_000)
            )),
            EditorTrack("audio", "Audio", EditorMediaKind.AUDIO, listOf(
                clip("a1", EditorMediaKind.AUDIO, 0, 2_000, transition = 250)
            ))
        ))
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("Effetti, transizioni e keyframe audio") })
    }

    @Test fun ignoresMutedTracksForRenderedDurationAndRejectsSpeedChanges() {
        val plan = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 1_000, speed = 2.0)
            )),
            EditorTrack("muted", "Muted", EditorMediaKind.VIDEO, listOf(
                clip("v2", EditorMediaKind.VIDEO, 0, 9_000)
            ), muted = true)
        ))
        assertFalse(plan.isSupported)
        assertEquals("video", plan.visualTrackId)
        assertEquals(1_000L, plan.durationMs)
        assertTrue(plan.unsupportedReasons.any { it.contains("velocità") })
    }

    @Test fun acceptsSubtitlesOnSingleVisualTrack() {
        val base = project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 3_000)
            ))
        )
        val withSubtitles = base.copy(subtitles = listOf(
            EditorSubtitleCue("cue-1", 500, 1_500, "Ciao")
        ))

        val plan = EditorCompositionPreviewPlan.build(withSubtitles)
        assertTrue(plan.unsupportedReasons.joinToString(), plan.isSupported)
    }

    @Test fun rejectsSubtitlesAcrossMultipleVisualTracks() {
        val base = project(
            EditorTrack("base", "Base", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 3_000)
            )),
            EditorTrack("overlay", "Overlay", EditorMediaKind.IMAGE, listOf(
                clip("photo", EditorMediaKind.IMAGE, 0, 3_000)
            ))
        )
        val withSubtitles = base.copy(subtitles = listOf(
            EditorSubtitleCue("cue-1", 500, 1_500, "Ciao")
        ))

        val plan = EditorCompositionPreviewPlan.build(withSubtitles)
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("solo con una traccia visiva") })
    }

    @Test fun rejectsImageSourceOffsetsAndOverflowingSourceRanges() {
        val imageOffset = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("photo", EditorMediaKind.IMAGE, 0, 1_000, sourceStart = 100)
            ))
        ))
        assertFalse(imageOffset.isSupported)
        assertTrue(imageOffset.unsupportedReasons.any { it.contains("foto") })

        val overflow = EditorCompositionPreviewPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 1_000, sourceStart = Long.MAX_VALUE)
            ))
        ))
        assertFalse(overflow.isSupported)
        assertTrue(overflow.unsupportedReasons.any { it.contains("Intervallo sorgente non valido") })
    }
}

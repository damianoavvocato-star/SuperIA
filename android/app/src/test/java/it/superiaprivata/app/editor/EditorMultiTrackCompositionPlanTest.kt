package it.superiaprivata.app.editor

import org.junit.Assert.*
import org.junit.Test

class EditorMultiTrackCompositionPlanTest {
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

    private fun project(
        vararg tracks: EditorTrack,
        subtitles: List<EditorSubtitleCue> = emptyList()
    ) = EditorProject(
        "project", "Multi-track", tracks = tracks.toList(), subtitles = subtitles
    )

    @Test fun acceptsTwoOverlappingVisualTracksAndTwoAudioTracks() {
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("base", "Video base", EditorMediaKind.VIDEO, listOf(
                clip("base-1", EditorMediaKind.VIDEO, 0, 4_000)
            )),
            EditorTrack("overlay", "Video overlay", EditorMediaKind.VIDEO, listOf(
                clip("overlay-1", EditorMediaKind.IMAGE, 0, 2_000),
                clip("overlay-2", EditorMediaKind.VIDEO, 2_000, 2_000)
            )),
            EditorTrack("music", "Musica", EditorMediaKind.AUDIO, listOf(
                clip("music-1", EditorMediaKind.AUDIO, 0, 4_000)
            )),
            EditorTrack("voice", "Voce", EditorMediaKind.AUDIO, listOf(
                clip("voice-1", EditorMediaKind.AUDIO, 0, 3_000)
            ))
        ))

        assertTrue(plan.unsupportedReasons.joinToString(), plan.isSupported)
        assertEquals(4_000L, plan.visualDurationMs)
        assertEquals(4, plan.tracks.size)
        assertEquals(2, plan.tracks.count { it.isVisual })
        assertEquals(2, plan.tracks.count { !it.isVisual })
        assertEquals(5, plan.clips.size)
    }

    @Test fun rejectsSubtitlesOnMultipleVisualTracksUntilDedicatedOverlayRenderingExists() {
        val cue = EditorSubtitleCue("cue", 500, 1_500, "Testo")
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("base", "Video base", EditorMediaKind.VIDEO, listOf(
                clip("base-clip", EditorMediaKind.VIDEO, 0, 2_000)
            )),
            EditorTrack("overlay", "Video overlay", EditorMediaKind.VIDEO, listOf(
                clip("overlay-clip", EditorMediaKind.VIDEO, 0, 2_000)
            )),
            subtitles = listOf(cue)
        ))

        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("più tracce video") })
    }

    @Test fun rejectsSubtitlesOnVariableSpeedClipsUntilTimestampMappingIsVerified() {
        val cue = EditorSubtitleCue("cue", 500, 1_500, "Testo")
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("slow", EditorMediaKind.VIDEO, 0, 2_000, speed = 0.5)
            )),
            subtitles = listOf(cue)
        ))

        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("velocità variabile") })
    }

    @Test fun ignoresMutedTracks() {
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v", EditorMediaKind.VIDEO, 0, 2_000)
            )),
            EditorTrack("muted", "Muted overlay", EditorMediaKind.VIDEO, listOf(
                clip("m", EditorMediaKind.VIDEO, 0, 9_000)
            ), muted = true)
        ))

        assertTrue(plan.isSupported)
        assertEquals(listOf("v"), plan.clips.map { it.id })
        assertEquals(2_000L, plan.visualDurationMs)
    }

    @Test fun rejectsGapsAndOverlapsWithinOneTrack() {
        val gap = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 1_000),
                clip("v2", EditorMediaKind.VIDEO, 2_000, 1_000)
            ))
        ))
        assertFalse(gap.isSupported)
        assertTrue(gap.unsupportedReasons.any { it.contains("intervalli vuoti") })

        val overlap = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v1", EditorMediaKind.VIDEO, 0, 2_000),
                clip("v2", EditorMediaKind.VIDEO, 1_000, 1_000)
            ))
        ))
        assertFalse(overlap.isSupported)
        assertTrue(overlap.unsupportedReasons.any { it.contains("sovrapposte") })
    }

    @Test fun rejectsAudioLongerThanVisualComposition() {
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v", EditorMediaKind.VIDEO, 0, 2_000)
            )),
            EditorTrack("audio", "Audio", EditorMediaKind.AUDIO, listOf(
                clip("a", EditorMediaKind.AUDIO, 0, 3_000)
            ))
        ))
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("supera la durata") })
    }

    @Test fun rejectsTextTracksAndMixedMediaKindsOnOneTrack() {
        val text = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v", EditorMediaKind.VIDEO, 0, 2_000)
            )),
            EditorTrack("text", "Titoli", EditorMediaKind.TEXT, listOf(
                clip("t", EditorMediaKind.TEXT, 0, 1_000)
            ))
        ))
        assertFalse(text.isSupported)

        val mixed = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("mixed", "Mista", EditorMediaKind.VIDEO, listOf(
                clip("v", EditorMediaKind.VIDEO, 0, 1_000),
                clip("a", EditorMediaKind.AUDIO, 1_000, 1_000)
            ))
        ))
        assertFalse(mixed.isSupported)
    }


    @Test fun rejectsTransitionsButAcceptsMedia3ColorControls() {
        val transition = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("transition", EditorMediaKind.VIDEO, 0, 2_000, transition = 500)
            ))
        ))
        assertFalse(transition.isSupported)
        assertTrue(transition.unsupportedReasons.any { it.contains("transizioni") })

        val gradedClip = EditorClip(
            id = "graded", assetId = "asset-graded", kind = EditorMediaKind.VIDEO,
            startMs = 0, durationMs = 2_000,
            colorGrade = EditorColorGrade(
                exposure = 0.5, contrast = 1.2, saturation = 1.2,
                temperature = 18.0, tint = -8.0
            )
        )
        val grading = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(gradedClip))
        ))
        assertTrue(grading.unsupportedReasons.joinToString(), grading.isSupported)

        val toneCurveClip = gradedClip.copy(
            id = "tone-curve",
            colorGrade = EditorColorGrade(highlights = 0.2, shadows = -0.1)
        )
        val toneCurve = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(toneCurveClip))
        ))
        assertFalse(toneCurve.isSupported)
        assertTrue(toneCurve.unsupportedReasons.any { it.contains("alte luci e ombre") })
    }




    @Test fun ordersVisualSequencesBeforeAudioOnlySequencesWithoutReorderingEitherGroup() {
        val visualBase = EditorMedia3TrackPlan("base", true, emptyList(), 2_000)
        val audio = EditorMedia3TrackPlan("music", false, emptyList(), 2_000)
        val visualOverlay = EditorMedia3TrackPlan("overlay", true, emptyList(), 2_000)

        val ordered = orderMedia3CompositionTracks(listOf(visualBase, audio, visualOverlay))

        assertEquals(listOf("base", "overlay", "music"), ordered.map { it.trackId })
        assertTrue(ordered.take(2).all { it.isVisual })
        assertFalse(ordered.last().isVisual)
    }

    @Test fun productionCompositorMapsOpacityToVisualTrackInputsOnly() {
        val base = EditorClip(
            id = "base-opacity", assetId = "asset-base-opacity",
            kind = EditorMediaKind.VIDEO, startMs = 0, durationMs = 2_000,
            keyframes = listOf(EditorKeyframe(0, EditorKeyframeProperty.OPACITY, 0.25))
        )
        val overlay = EditorClip(
            id = "overlay-opacity", assetId = "asset-overlay-opacity",
            kind = EditorMediaKind.VIDEO, startMs = 0, durationMs = 2_000,
            keyframes = listOf(EditorKeyframe(0, EditorKeyframeProperty.OPACITY, 0.75))
        )
        val audio = clip("audio-opacity", EditorMediaKind.AUDIO, 0, 2_000)
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("base", "Base", EditorMediaKind.VIDEO, listOf(base)),
            EditorTrack("music", "Musica", EditorMediaKind.AUDIO, listOf(audio)),
            EditorTrack("overlay", "Overlay", EditorMediaKind.VIDEO, listOf(overlay))
        ))
        assertTrue(plan.unsupportedReasons.joinToString(), plan.isSupported)

        val settings = EditorVideoCompositorSettings(1_080, 1_920, plan)
        assertEquals(0.25f, settings.alphaAt(0, 500_000), 0.0001f)
        assertEquals(0.75f, settings.alphaAt(1, 500_000), 0.0001f)
        assertEquals(1.0f, settings.alphaAt(2, 500_000), 0.0001f)
    }

    @Test fun acceptsOpacityKeyframesWithinUnitRange() {
        val opacityClip = EditorClip(
            id = "opacity", assetId = "asset-opacity", kind = EditorMediaKind.VIDEO,
            startMs = 0, durationMs = 2_000,
            keyframes = listOf(
                EditorKeyframe(0, EditorKeyframeProperty.OPACITY, 0.0),
                EditorKeyframe(1_000, EditorKeyframeProperty.OPACITY, 0.5),
                EditorKeyframe(2_000, EditorKeyframeProperty.OPACITY, 1.0)
            )
        )
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(opacityClip))
        ))
        assertTrue(plan.unsupportedReasons.joinToString(), plan.isSupported)
    }

    @Test fun rejectsOpacityKeyframesOutsideUnitRange() {
        val opacityClip = EditorClip(
            id = "opacity-invalid", assetId = "asset-opacity-invalid",
            kind = EditorMediaKind.VIDEO, startMs = 0, durationMs = 2_000,
            keyframes = listOf(EditorKeyframe(0, EditorKeyframeProperty.OPACITY, 1.5))
        )
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(opacityClip))
        ))
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("limiti sicuri") })
    }

    @Test fun acceptsScaleAndRotationKeyframesForMedia3Export() {
        val clip = EditorClip(
            id = "animated-transform", assetId = "asset-animated-transform",
            kind = EditorMediaKind.VIDEO, startMs = 0, durationMs = 2_000,
            keyframes = listOf(
                EditorKeyframe(0, EditorKeyframeProperty.SCALE, 1.0),
                EditorKeyframe(1_000, EditorKeyframeProperty.SCALE, 1.5),
                EditorKeyframe(0, EditorKeyframeProperty.ROTATION, 0.0),
                EditorKeyframe(1_000, EditorKeyframeProperty.ROTATION, 15.0)
            )
        )
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(clip))
        ))
        assertTrue(plan.unsupportedReasons.joinToString(), plan.isSupported)
        assertEquals(2_000L, plan.visualDurationMs)
    }

    @Test fun acceptsPixelPositionKeyframesWithinProjectBounds() {
        val clip = EditorClip(
            id = "animated-position", assetId = "asset-position",
            kind = EditorMediaKind.VIDEO, startMs = 0, durationMs = 2_000,
            keyframes = listOf(
                EditorKeyframe(0, EditorKeyframeProperty.POSITION_X, -500.0),
                EditorKeyframe(1_000, EditorKeyframeProperty.POSITION_X, 500.0),
                EditorKeyframe(0, EditorKeyframeProperty.POSITION_Y, -900.0),
                EditorKeyframe(1_000, EditorKeyframeProperty.POSITION_Y, 900.0)
            )
        )
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(clip))
        ))
        assertTrue(plan.unsupportedReasons.joinToString(), plan.isSupported)
    }

    @Test fun rejectsPositionKeyframesOutsideProjectBounds() {
        val clip = EditorClip(
            id = "unsafe-position", assetId = "asset-position",
            kind = EditorMediaKind.VIDEO, startMs = 0, durationMs = 2_000,
            keyframes = listOf(EditorKeyframe(0, EditorKeyframeProperty.POSITION_X, 1_081.0))
        )
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(clip))
        ))
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("posizione") || it.contains("limiti sicuri") })
    }

    @Test fun rejectsScaleAndRotationKeyframesOutsideSafeRenderBounds() {
        val clip = EditorClip(
            id = "unsafe-transform", assetId = "asset-unsafe-transform",
            kind = EditorMediaKind.VIDEO, startMs = 0, durationMs = 2_000,
            keyframes = listOf(
                EditorKeyframe(0, EditorKeyframeProperty.SCALE, 25.0)
            )
        )
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(clip))
        ))
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("limiti sicuri") })
    }

    @Test fun acceptsSlowMotionAndFastMotionOnVideoAndAudioTracks() {
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("slow-motion", EditorMediaKind.VIDEO, 0, 2_000, speed = 0.5)
            )),
            EditorTrack("audio", "Audio", EditorMediaKind.AUDIO, listOf(
                clip("fast-audio", EditorMediaKind.AUDIO, 0, 2_000, speed = 2.0)
            ))
        ))
        assertTrue(plan.unsupportedReasons.joinToString(), plan.isSupported)
        assertEquals(2_000L, plan.visualDurationMs)
    }

    @Test fun rejectsSpeedChangesOnStillImages() {
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("photos", "Foto", EditorMediaKind.IMAGE, listOf(
                clip("fast-photo", EditorMediaKind.IMAGE, 0, 2_000, speed = 2.0)
            ))
        ))
        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("solo a video e audio") })
    }

    @Test fun rejectsTextOverlaysUntilTheExportRendererCanCompositeThem() {
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("background", EditorMediaKind.VIDEO, 0, 2_000)
            )),
            EditorTrack("titles", "Titoli", EditorMediaKind.TEXT, listOf(
                clip("title", EditorMediaKind.TEXT, 0, 1_000)
            ))
        ))

        assertFalse(plan.isSupported)
        assertTrue(plan.unsupportedReasons.any { it.contains("non combinabili") })
    }

    @Test fun acceptsSpeedAndRejectsUnsupportedSourceRanges() {
        val speed = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(
                clip("v", EditorMediaKind.VIDEO, 0, 1_000, speed = 2.0)
            ))
        ))
        assertTrue(speed.unsupportedReasons.joinToString(), speed.isSupported)

        val imageOffset = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("photos", "Foto", EditorMediaKind.IMAGE, listOf(
                clip("p", EditorMediaKind.IMAGE, 0, 1_000, sourceStart = 100)
            ))
        ))
        assertFalse(imageOffset.isSupported)
    }

    @Test fun visualInputOpacityIndicesStayAlignedWhenAudioTrackIsInterleaved() {
        val base = EditorClip(
            id = "base-interleaved", assetId = "asset-base-interleaved",
            kind = EditorMediaKind.VIDEO, startMs = 0, durationMs = 2_000,
            keyframes = listOf(EditorKeyframe(0, EditorKeyframeProperty.OPACITY, 0.2))
        )
        val overlay = EditorClip(
            id = "overlay-interleaved", assetId = "asset-overlay-interleaved",
            kind = EditorMediaKind.VIDEO, startMs = 0, durationMs = 2_000,
            keyframes = listOf(EditorKeyframe(0, EditorKeyframeProperty.OPACITY, 0.8))
        )
        val audio = clip("audio-interleaved", EditorMediaKind.AUDIO, 0, 2_000)
        val plan = EditorMultiTrackCompositionPlan.build(project(
            EditorTrack("base", "Base", EditorMediaKind.VIDEO, listOf(base)),
            EditorTrack("music", "Musica", EditorMediaKind.AUDIO, listOf(audio)),
            EditorTrack("overlay", "Overlay", EditorMediaKind.VIDEO, listOf(overlay))
        ))
        assertTrue(plan.unsupportedReasons.joinToString(), plan.isSupported)

        val ordered = orderMedia3CompositionTracks(plan.tracks)
        assertEquals(listOf("base", "overlay", "music"), ordered.map { it.trackId })
        assertEquals(
            ordered.filter { it.isVisual }.map { it.trackId },
            plan.tracks.filter { it.isVisual }.map { it.trackId }
        )

        val settings = EditorVideoCompositorSettings(1_080, 1_920, plan)
        assertEquals(0.2f, settings.alphaAt(0, 500_000), 0.0001f)
        assertEquals(0.8f, settings.alphaAt(1, 500_000), 0.0001f)
        assertEquals(1.0f, settings.alphaAt(2, 500_000), 0.0001f)
    }
}


class EditorPositionNdcConversionTest {
    @Test fun convertsPixelOffsetsToNormalizedDeviceCoordinates() {
        assertEquals(1.0f, editorPositionToNdcX(540.0, 1080), 0.0001f)
        assertEquals(-1.0f, editorPositionToNdcX(-540.0, 1080), 0.0001f)
        assertEquals(-1.0f, editorPositionToNdcY(960.0, 1920), 0.0001f)
        assertEquals(1.0f, editorPositionToNdcY(-960.0, 1920), 0.0001f)
    }

    @Test fun keepsCenterAtZeroAndScalesForPortraitAndLandscapeFrames() {
        assertEquals(0.0f, editorPositionToNdcX(0.0, 1080), 0.0001f)
        assertEquals(0.0f, editorPositionToNdcY(0.0, 1920), 0.0001f)
        assertEquals(1.0f, editorPositionToNdcX(960.0, 1920), 0.0001f)
        assertEquals(-1.0f, editorPositionToNdcY(540.0, 1080), 0.0001f)
    }

    @Test fun rejectsInvalidFrameDimensionsAndNonFinitePositions() {
        assertThrows(IllegalArgumentException::class.java) {
            editorPositionToNdcX(1.0, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            editorPositionToNdcY(1.0, -1)
        }
        assertThrows(IllegalArgumentException::class.java) {
            editorPositionToNdcX(Double.NaN, 1080)
        }
    }


}\n
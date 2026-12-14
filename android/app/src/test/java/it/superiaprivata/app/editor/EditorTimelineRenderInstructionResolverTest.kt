package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorTimelineRenderInstructionResolverTest {
    @Test
    fun separatesVisualAndAudioLayersAndPreservesTrackOrder() {
        val video = EditorClip(
            id = "video", assetId = "video-asset", kind = EditorMediaKind.VIDEO,
            startMs = 0L, durationMs = 4_000L, sourceStartMs = 500L, speed = 1.5
        )
        val image = EditorClip(
            id = "image", assetId = "image-asset", kind = EditorMediaKind.IMAGE,
            startMs = 1_000L, durationMs = 2_000L
        )
        val audio = EditorClip(
            id = "audio", assetId = "audio-asset", kind = EditorMediaKind.AUDIO,
            startMs = 500L, durationMs = 3_000L, sourceStartMs = 200L
        )
        val project = EditorProject(
            id = "render-plan", name = "Render plan",
            tracks = listOf(
                EditorTrack("video-track", "Video", EditorMediaKind.VIDEO, listOf(video, image)),
                EditorTrack("audio-track", "Audio", EditorMediaKind.AUDIO, listOf(audio))
            )
        )

        val instructions = EditorTimelineRenderInstructionResolver.resolveAt(project, 1_500L)

        assertEquals(listOf("video", "image"), instructions.visualLayers.map { it.clipId })
        assertEquals(listOf(0, 0), instructions.visualLayers.map { it.trackOrder })
        assertEquals(listOf("audio"), instructions.audioLayers.map { it.clipId })
        assertEquals(1, instructions.audioLayers.single().trackOrder)
        assertEquals(2_750L, instructions.visualLayers.first().sourcePositionMs)
        assertEquals(0L, instructions.visualLayers.last().sourcePositionMs)
        assertEquals(1_200L, instructions.audioLayers.single().sourcePositionMs)
        assertNull(instructions.visualLayers.last().outgoingTransition)
    }

    @Test
    fun evaluatesTransformKeyframesAndOutgoingTransitionProgress() {
        val clip = EditorClip(
            id = "animated", assetId = "asset", kind = EditorMediaKind.VIDEO,
            startMs = 0L, durationMs = 2_000L,
            transitionAfterMs = 1_000L,
            transitionAfter = "fade",
            keyframes = listOf(
                EditorKeyframe(0L, EditorKeyframeProperty.SCALE, 1.0),
                EditorKeyframe(2_000L, EditorKeyframeProperty.SCALE, 2.0),
                EditorKeyframe(0L, EditorKeyframeProperty.OPACITY, 1.0),
                EditorKeyframe(2_000L, EditorKeyframeProperty.OPACITY, 0.0)
            )
        )
        val project = EditorProject(
            "animated-project", "Animated",
            tracks = listOf(EditorTrack("v", "Video", EditorMediaKind.VIDEO, listOf(clip)))
        )

        val layer = EditorTimelineRenderInstructionResolver.resolveAt(project, 1_500L).visualLayers.single()

        assertEquals(1.75, layer.scale, 0.0001)
        assertEquals(0.25, layer.opacity, 0.0001)
        assertEquals("fade", layer.outgoingTransition)
        assertEquals(0.5, layer.outgoingTransitionProgress, 0.0001)
    }

    @Test
    fun mutedTracksAreExcludedAndTextClipsAreReportedAsUnsupported() {
        val text = EditorClip("text", "text-asset", EditorMediaKind.TEXT, 0L, 2_000L)
        val mutedVideo = EditorClip("muted-video", "video-asset", EditorMediaKind.VIDEO, 0L, 2_000L)
        val project = EditorProject(
            "mixed", "Mixed",
            tracks = listOf(
                EditorTrack("v", "Video", EditorMediaKind.VIDEO, listOf(text)),
                EditorTrack("muted", "Muted", EditorMediaKind.VIDEO, listOf(mutedVideo), muted = true)
            )
        )

        val instructions = EditorTimelineRenderInstructionResolver.resolveAt(project, 500L)

        assertTrue(instructions.visualLayers.isEmpty())
        assertTrue(instructions.audioLayers.isEmpty())
        assertEquals(listOf("text"), instructions.unsupportedClipIds)
        assertFalse(instructions.isVisualGap)
    }

    @Test
    fun imageSourcePositionDoesNotAdvanceAndVisualGapIsExplicit() {
        val image = EditorClip(
            "still", "image-asset", EditorMediaKind.IMAGE,
            startMs = 1_000L, durationMs = 3_000L, sourceStartMs = 250L, speed = 2.0
        )
        val project = EditorProject(
            "image-project", "Image",
            tracks = listOf(EditorTrack("v", "Visual", EditorMediaKind.VIDEO, listOf(image)))
        )

        val before = EditorTimelineRenderInstructionResolver.resolveAt(project, 500L)
        val during = EditorTimelineRenderInstructionResolver.resolveAt(project, 2_000L)

        assertTrue(before.isVisualGap)
        assertEquals(250L, during.visualLayers.single().sourcePositionMs)
        assertEquals(2.0, during.visualLayers.single().speed, 0.0)
    }

    @Test
    fun pairsIncomingAndOutgoingTransitionAcrossAnExactTimelineOverlap() {
        val outgoing = EditorClip(
            id = "outgoing", assetId = "asset-a", kind = EditorMediaKind.VIDEO,
            startMs = 0L, durationMs = 2_000L,
            transitionAfterMs = 1_000L, transitionAfter = "fade"
        )
        val incoming = EditorClip(
            id = "incoming", assetId = "asset-b", kind = EditorMediaKind.VIDEO,
            startMs = 1_000L, durationMs = 2_000L
        )
        val project = EditorProject(
            "crossfade-plan", "Crossfade plan",
            tracks = listOf(
                EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(outgoing, incoming))
            )
        )

        val instructions = EditorTimelineRenderInstructionResolver.resolveAt(project, 1_500L)
        val outgoingLayer = instructions.visualLayers.single { it.clipId == "outgoing" }
        val incomingLayer = instructions.visualLayers.single { it.clipId == "incoming" }

        assertEquals("fade", outgoingLayer.outgoingTransition)
        assertEquals(0.5, outgoingLayer.outgoingTransitionProgress, 0.0001)
        assertNull(outgoingLayer.incomingTransition)
        assertEquals("fade", incomingLayer.incomingTransition)
        assertEquals(0.5, incomingLayer.incomingTransitionProgress, 0.0001)
        assertNull(incomingLayer.outgoingTransition)
    }

    @Test
    fun doesNotPairIncomingTransitionWhenTheOverlapDoesNotMatchItsDeclaredDuration() {
        val outgoing = EditorClip(
            id = "outgoing", assetId = "asset-a", kind = EditorMediaKind.VIDEO,
            startMs = 0L, durationMs = 2_000L,
            transitionAfterMs = 1_000L, transitionAfter = "fade"
        )
        val incoming = EditorClip(
            id = "incoming", assetId = "asset-b", kind = EditorMediaKind.VIDEO,
            startMs = 900L, durationMs = 2_000L
        )
        val project = EditorProject(
            "unpaired-plan", "Unpaired plan",
            tracks = listOf(
                EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(outgoing, incoming))
            )
        )

        val layer = EditorTimelineRenderInstructionResolver.resolveAt(project, 1_500L)
            .visualLayers.single { it.clipId == "incoming" }

        assertNull(layer.incomingTransition)
        assertEquals(0.0, layer.incomingTransitionProgress, 0.0)
    }

}

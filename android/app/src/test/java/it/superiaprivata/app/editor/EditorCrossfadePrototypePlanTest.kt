package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EditorCrossfadePrototypePlanTest {
    private fun clip(
        id: String,
        startMs: Long,
        durationMs: Long,
        transitionAfterMs: Long = 0L
    ) = EditorClip(
        id = id,
        assetId = "asset-$id",
        kind = EditorMediaKind.VIDEO,
        startMs = startMs,
        durationMs = durationMs,
        transitionAfterMs = transitionAfterMs
    )

    @Test
    fun incomingClipAlphaRampsOverOpaqueOutgoingClip() {
        val plan = EditorCrossfadePrototypePlan.build(
            listOf(
                clip("outgoing", startMs = 0L, durationMs = 2_000L, transitionAfterMs = 1_000L),
                clip("incoming", startMs = 1_000L, durationMs = 2_000L)
            )
        )

        // Newest sequence is input 0 and is composited above input 1.
        assertEquals(listOf("incoming", "outgoing"),
            plan.sequencesInCompositorOrder.map { it.clipId })
        assertEquals(0f, plan.alphaAt(0, 1_000_000L), 0.0001f)
        assertEquals(0.5f, plan.alphaAt(0, 1_500_000L), 0.0001f)
        assertEquals(0.999f, plan.alphaAt(0, 1_999_000L), 0.001f)
        assertEquals(1f, plan.alphaAt(1, 1_500_000L), 0.0001f)
    }

    @Test
    fun sequenceGapAndEndAreTransparentToTheCompositor() {
        val plan = EditorCrossfadePrototypePlan.build(
            listOf(
                clip("a", startMs = 0L, durationMs = 2_000L, transitionAfterMs = 500L),
                clip("b", startMs = 1_500L, durationMs = 1_000L)
            )
        )

        assertEquals(0f, plan.alphaAt(0, 1_499_000L), 0.0001f)
        assertEquals(0f, plan.alphaAt(0, 2_500_000L), 0.0001f)
        assertEquals(1f, plan.alphaAt(1, 1_750_000L), 0.0001f)
    }

    @Test
    fun rejectsUnmatchedTransitionOverlap() {
        assertThrows(IllegalArgumentException::class.java) {
            EditorCrossfadePrototypePlan.build(
                listOf(
                    clip("a", 0L, 2_000L, transitionAfterMs = 1_000L),
                    clip("b", 900L, 2_000L)
                )
            )
        }
    }

    @Test
    fun rejectsTimelineGapsAndUnexpectedOverlaps() {
        assertThrows(IllegalArgumentException::class.java) {
            EditorCrossfadePrototypePlan.build(
                listOf(clip("a", 0L, 1_000L), clip("b", 1_200L, 1_000L))
            )
        }
        assertThrows(IllegalArgumentException::class.java) {
            EditorCrossfadePrototypePlan.build(
                listOf(clip("a", 0L, 2_000L), clip("b", 1_000L, 1_000L))
            )
        }
    }

    @Test
    fun rejectsOverlappingIncomingAndOutgoingTransitionsOnMiddleClip() {
        assertThrows(IllegalArgumentException::class.java) {
            EditorCrossfadePrototypePlan.build(
                listOf(
                    clip("a", 0L, 2_000L, transitionAfterMs = 1_000L),
                    clip("b", 1_000L, 1_500L, transitionAfterMs = 1_000L),
                    clip("c", 1_500L, 1_000L)
                )
            )
        }
    }

    @Test
    fun rejectsTransitionWithoutNextClip() {
        assertThrows(IllegalArgumentException::class.java) {
            EditorCrossfadePrototypePlan.build(
                listOf(clip("a", 0L, 2_000L, transitionAfterMs = 500L))
            )
        }
    }

    @Test
    fun incomingAlphaHasExactTransitionBoundaryValues() {
        val plan = EditorCrossfadePrototypePlan.build(
            listOf(
                clip("outgoing", startMs = 0L, durationMs = 2_000L, transitionAfterMs = 1_000L),
                clip("incoming", startMs = 1_000L, durationMs = 2_000L)
            )
        )

        // The incoming clip is transparent at its first instant, reaches full
        // opacity at the exact end of the fade, and remains opaque afterwards.
        assertEquals(0f, plan.alphaAt(0, 999_999L), 0.0001f)
        assertEquals(0f, plan.alphaAt(0, 1_000_000L), 0.0001f)
        assertEquals(1f, plan.alphaAt(0, 2_000_000L), 0.0001f)
        assertEquals(1f, plan.alphaAt(0, 2_500_000L), 0.0001f)
        assertEquals(0f, plan.alphaAt(-1, 1_500_000L), 0.0001f)
        assertEquals(0f, plan.alphaAt(2, 1_500_000L), 0.0001f)
    }
}

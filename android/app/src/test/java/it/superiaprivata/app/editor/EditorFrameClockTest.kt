package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorFrameClockTest {
    @Test
    fun thirtyFpsUsesFrameIndexWithoutCumulativeRoundingDrift() {
        val clock = EditorFrameClock(durationMs = 1_000L, fps = 30)

        assertEquals(30L, clock.frameCount)
        assertEquals(listOf(0L, 33L, 66L, 100L, 133L), clock.positions().take(5).toList())
        assertEquals(966L, clock.positionMs(29L))
    }

    @Test
    fun partialFinalFrameIsIncludedWhenDurationIsNotAnExactFrameMultiple() {
        val clock = EditorFrameClock(durationMs = 1_001L, fps = 30)

        assertEquals(31L, clock.frameCount)
        assertEquals(1_000L, clock.positionMs(30L))
    }

    @Test
    fun zeroDurationProducesNoFrames() {
        val clock = EditorFrameClock(durationMs = 0L, fps = 60)

        assertEquals(0L, clock.frameCount)
        assertTrue(clock.positions().none())
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsInvalidFrameRate() {
        EditorFrameClock(durationMs = 1_000L, fps = 0)
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsFrameIndexOutsideSequence() {
        EditorFrameClock(durationMs = 1_000L, fps = 30).positionMs(30L)
    }

    @Test(expected = ArithmeticException::class)
    fun rejectsDurationThatWouldOverflowFrameCountMath() {
        EditorFrameClock(durationMs = Long.MAX_VALUE, fps = 120)
    }
}

package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorSubtitleTimelineTest {
    private val cues = listOf(
        EditorSubtitleCue("one", 1_000, 2_500, "Prima battuta"),
        EditorSubtitleCue("two", 2_000, 3_000, "Seconda battuta"),
        EditorSubtitleCue("three", 4_000, 5_000, "Terza battuta")
    )

    @Test fun resolvesProjectTimeFromClipLocalTimestamp() {
        assertEquals("Prima battuta", EditorSubtitleTimeline.textAt(cues, 1_000, 0))
        assertEquals(
            "Prima battuta\nSeconda battuta",
            EditorSubtitleTimeline.textAt(cues, 1_000, 1_200_000)
        )
        assertEquals("Seconda battuta", EditorSubtitleTimeline.textAt(cues, 1_000, 1_500_000))
    }

    @Test fun cueEndIsExclusiveAndEmptyFramesReturnNoText() {
        assertEquals("", EditorSubtitleTimeline.textAt(cues, 1_000, 2_000_000))
        assertEquals("", EditorSubtitleTimeline.textAt(cues, 0, 0))
        assertEquals("", EditorSubtitleTimeline.textAt(cues, 0, -1))
    }

    @Test fun detectsOnlyCuesThatOverlapClipInterval() {
        assertTrue(EditorSubtitleTimeline.overlapsClip(cues, 2_500, 1_000))
        assertFalse(EditorSubtitleTimeline.overlapsClip(cues, 3_000, 500))
    }

    @Test(expected = ArithmeticException::class)
    fun rejectsTimelineOverflow() {
        EditorSubtitleTimeline.textAt(cues, Long.MAX_VALUE, 1_000)
    }
}

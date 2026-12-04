package it.superiaprivata.app.editor

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorProjectEditorTest {
    private fun project(locked: Boolean = false): EditorProject {
        val clip = EditorClip(
            id = "clip-1",
            assetId = "media-1",
            kind = EditorMediaKind.VIDEO,
            startMs = 1_000L,
            durationMs = 4_000L,
            sourceStartMs = 500L,
            speed = 2.0,
            keyframes = listOf(
                EditorKeyframe(0L, EditorKeyframeProperty.OPACITY, 0.0),
                EditorKeyframe(2_000L, EditorKeyframeProperty.OPACITY, 0.5),
                EditorKeyframe(4_000L, EditorKeyframeProperty.OPACITY, 1.0)
            )
        )
        return EditorProject(
            id = "project-1",
            name = "Test",
            tracks = listOf(
                EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(clip), locked)
            )
        )
    }

    private fun onlyClip(project: EditorProject) = project.tracks.single().clips.first()

    @Test
    fun moveClipChangesOnlyTimelinePosition() {
        val moved = EditorProjectEditor.moveClip(project(), "clip-1", 3_000L)
        assertEquals(3_000L, onlyClip(moved).startMs)
        assertEquals(4_000L, onlyClip(moved).durationMs)
        assertEquals(500L, onlyClip(moved).sourceStartMs)
    }

    @Test
    fun trimStartAdvancesSourceAndRebasesKeyframes() {
        val trimmed = EditorProjectEditor.trimClipStart(project(), "clip-1", 2_000L)
        val clip = onlyClip(trimmed)
        assertEquals(2_000L, clip.startMs)
        assertEquals(3_000L, clip.durationMs)
        assertEquals(2_500L, clip.sourceStartMs)
        assertEquals(listOf(1_000L, 3_000L), clip.keyframes.map { it.timeMs })
    }

    @Test
    fun trimEndRemovesKeyframesOutsideNewDuration() {
        val trimmed = EditorProjectEditor.trimClipEnd(project(), "clip-1", 3_000L)
        val clip = onlyClip(trimmed)
        assertEquals(2_000L, clip.durationMs)
        assertEquals(listOf(0L, 2_000L), clip.keyframes.map { it.timeMs })
    }

    @Test
    fun splitCreatesTwoAdjacentClipsAndPreservesSourceContinuity() {
        val split = EditorProjectEditor.splitClip(project(), "clip-1", 3_000L, "clip-2")
        val clips = split.tracks.single().clips
        assertEquals(2, clips.size)
        assertEquals(1_000L, clips[0].startMs)
        assertEquals(2_000L, clips[0].durationMs)
        assertEquals(3_000L, clips[1].startMs)
        assertEquals(2_000L, clips[1].durationMs)
        assertEquals(4_500L, clips[1].sourceStartMs)
        assertEquals(listOf(0L), clips[0].keyframes.map { it.timeMs })
        assertEquals(listOf(1_000L, 3_000L), clips[1].keyframes.map { it.timeMs })
    }

    @Test
    fun removeClipLeavesTrackAndProjectValid() {
        val removed = EditorProjectEditor.removeClip(project(), "clip-1")
        assertTrue(removed.tracks.single().clips.isEmpty())
        assertEquals(0L, removed.durationMs)
    }

    @Test(expected = IllegalArgumentException::class)
    fun lockedTrackRejectsMove() {
        EditorProjectEditor.moveClip(project(locked = true), "clip-1", 0L)
    }

    @Test(expected = IllegalArgumentException::class)
    fun splitRejectsDuplicateClipId() {
        EditorProjectEditor.splitClip(project(), "clip-1", 2_000L, "clip-1")
    }

    @Test(expected = IllegalArgumentException::class)
    fun trimCannotRemoveEntireClip() {
        EditorProjectEditor.trimClipStart(project(), "clip-1", 5_000L)
    }

    @Test
    fun historySupportsUndoRedoAndClearsRedoAfterNewEdit() {
        val history = EditorHistory(project())
        assertFalse(history.canUndo)
        history.apply { EditorProjectEditor.moveClip(it, "clip-1", 2_000L) }
        assertTrue(history.canUndo)
        assertEquals(2_000L, onlyClip(history.undo()).startMs)
            .also { /* state assertion follows */ }
        assertEquals(1_000L, onlyClip(history.current).startMs)
        assertTrue(history.canRedo)
        assertEquals(2_000L, onlyClip(history.redo()).startMs)
        history.undo()
        history.apply { EditorProjectEditor.trimClipEnd(it, "clip-1", 4_000L) }
        assertFalse(history.canRedo)
    }
}

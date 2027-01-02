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
                EditorTrack("video", "Video", EditorMediaKind.VIDEO, listOf(clip), locked = locked)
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
        assertEquals(listOf(0L, 2_000L), clips[1].keyframes.map { it.timeMs })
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
        assertEquals(1_000L, onlyClip(history.undo()).startMs)
        assertEquals(1_000L, onlyClip(history.current).startMs)
        assertTrue(history.canRedo)
        assertEquals(2_000L, onlyClip(history.redo()).startMs)
        history.undo()
        history.apply { EditorProjectEditor.trimClipEnd(it, "clip-1", 4_000L) }
        assertFalse(history.canRedo)
    }
    @Test
    fun transitionIsValidatedAndClampedToClipDuration() {
        val changed = EditorProjectEditor.setTransitionAfter(
            project(), "clip-1", 20_000L, "unsupported"
        )
        val clip = onlyClip(changed)
        assertEquals(4_000L, clip.transitionAfterMs)
        assertEquals("fade", clip.transitionAfter)
    }

    @Test
    fun duplicatePreservesEditMetadataAndAppliesOffset() {
        val duplicated = EditorProjectEditor.duplicateClip(
            project(), "clip-1", "clip-copy", 1_500L
        )
        val copy = duplicated.tracks.single().clips.last()
        assertEquals("clip-copy", copy.id)
        assertEquals(2_500L, copy.startMs)
        assertEquals(4_000L, copy.durationMs)
        assertEquals(500L, copy.sourceStartMs)
        assertEquals(2.0, copy.speed, 0.0001)
        assertEquals(3, copy.keyframes.size)
    }

    @Test
    fun rippleDeleteMovesOnlyLaterClipsOnSameTrack() {
        val original = project()
        val later = EditorClip(
            id = "clip-later",
            assetId = "media-2",
            kind = EditorMediaKind.VIDEO,
            startMs = 6_000L,
            durationMs = 1_000L
        )
        val withLater = original.copy(
            tracks = listOf(original.tracks.single().copy(
                clips = original.tracks.single().clips + later
            ))
        )
        val deleted = EditorProjectEditor.deleteClip(withLater, "clip-1", ripple = true)
        assertEquals(1, deleted.tracks.single().clips.size)
        assertEquals(2_000L, deleted.tracks.single().clips.single().startMs)
    }

    @Test
    fun addClipInsertsByTimelinePosition() {
        val added = EditorProjectEditor.addClip(
            project(), "video",
            EditorClip(
                id = "clip-new",
                assetId = "media-2",
                kind = EditorMediaKind.IMAGE,
                startMs = 500L,
                durationMs = 2_000L
            )
        )
        assertEquals(listOf("clip-new", "clip-1"), added.tracks.single().clips.map { it.id })
    }

    @Test
    fun colorGradeAndKeyframesCanBeUpdatedAndRemoved() {
        val graded = EditorProjectEditor.setClipColorGrade(
            project(), "clip-1", EditorColorGrade(exposure = 1.5, saturation = 1.4)
        )
        assertEquals(1.5, onlyClip(graded).colorGrade.exposure, 0.0001)
        val keyed = EditorProjectEditor.setClipKeyframe(
            graded, "clip-1",
            EditorKeyframe(2_000L, EditorKeyframeProperty.OPACITY, 0.8)
        )
        assertEquals(0.8, onlyClip(keyed).keyframes.single { it.timeMs == 2_000L }.value, 0.0001)
        val removed = EditorProjectEditor.removeClipKeyframe(
            keyed, "clip-1", 2_000L, EditorKeyframeProperty.OPACITY
        )
        assertFalse(onlyClip(removed).keyframes.any { it.timeMs == 2_000L })
    }

    @Test
    fun trackMuteAndLockAndClipSpeedAreEditable() {
        val muted = EditorProjectEditor.setTrackMuted(project(), "video", true)
        assertTrue(muted.tracks.single().muted)
        val locked = EditorProjectEditor.setTrackLocked(muted, "video", true)
        assertTrue(locked.tracks.single().locked)
        val unmuted = EditorProjectEditor.setTrackMuted(locked, "video", false)
        assertFalse(unmuted.tracks.single().muted)
        val faster = EditorProjectEditor.setClipSpeed(project(), "clip-1", 9.0)
        assertEquals(4.0, onlyClip(faster).speed, 0.0001)
        val neutral = EditorProjectEditor.setClipSpeed(project(), "clip-1", Double.NaN)
        assertEquals(1.0, onlyClip(neutral).speed, 0.0001)
    }

    @Test(expected = IllegalArgumentException::class)
    fun addingDuplicateClipIdIsRejected() {
        EditorProjectEditor.addClip(
            project(), "video",
            EditorClip(
                id = "clip-1",
                assetId = "media-2",
                kind = EditorMediaKind.IMAGE,
                startMs = 0L,
                durationMs = 1_000L
            )
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun keyframeOutsideClipDurationIsRejected() {
        EditorProjectEditor.setClipKeyframe(
            project(), "clip-1",
            EditorKeyframe(4_001L, EditorKeyframeProperty.OPACITY, 1.0)
        )
    }

}

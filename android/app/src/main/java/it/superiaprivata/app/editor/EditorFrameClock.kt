package it.superiaprivata.app.editor

/**
 * Deterministic CFR frame clock for timeline rendering.
 *
 * Timestamps are calculated from the frame index rather than repeatedly adding
 * a rounded frame duration, preventing cumulative drift at rates such as 30 fps.
 * The clock is lazy: it never allocates one object per frame.
 */
data class EditorFrameClock(
    val durationMs: Long,
    val fps: Int
) {
    val frameCount: Long

    init {
        require(durationMs >= 0L) { "La durata non può essere negativa." }
        require(fps in 1..120) { "Il frame rate deve essere compreso tra 1 e 120 fps." }
        val scaledDuration = Math.multiplyExact(durationMs, fps.toLong())
        frameCount = if (scaledDuration == 0L) 0L else
            Math.addExact(scaledDuration, 999L) / 1_000L
    }

    /** Timestamp in milliseconds for a zero-based frame index. */
    fun positionMs(frameIndex: Long): Long {
        require(frameIndex in 0 until frameCount) { "Indice frame fuori intervallo." }
        return Math.multiplyExact(frameIndex, 1_000L) / fps.toLong()
    }

    /** Lazy sequence of presentation timestamps in timeline order. */
    fun positions(): Sequence<Long> = sequence {
        var index = 0L
        while (index < frameCount) {
            yield(positionMs(index))
            index++
        }
    }
}

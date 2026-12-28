package com.cinematiclife.core.engine

/** Monotonic frame clock that clamps large gaps after Android lifecycle pauses. */
class FrameClock(private val maxDeltaSeconds: Float = 0.05f) {
    private var previousFrameNanos: Long? = null

    init { require(maxDeltaSeconds > 0f && maxDeltaSeconds <= 0.25f) }

    fun deltaSeconds(frameTimeNanos: Long): Float {
        val previous = previousFrameNanos
        previousFrameNanos = frameTimeNanos
        if (previous == null || frameTimeNanos <= previous) return 0f
        return ((frameTimeNanos - previous) / 1_000_000_000f).coerceIn(0f, maxDeltaSeconds)
    }

    fun reset() { previousFrameNanos = null }
}

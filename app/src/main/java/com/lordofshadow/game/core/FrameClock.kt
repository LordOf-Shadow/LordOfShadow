package com.lordofshadow.game.core

/** Clamps frame delta to prevent large simulation jumps after app suspension. */
class FrameClock {
    private var previousFrameNanos: Long = 0L

    fun deltaSeconds(frameTimeNanos: Long): Float {
        if (previousFrameNanos == 0L) {
            previousFrameNanos = frameTimeNanos
            return 0f
        }
        val delta = (frameTimeNanos - previousFrameNanos) / 1_000_000_000f
        previousFrameNanos = frameTimeNanos
        return delta.coerceIn(0f, 0.05f)
    }

    fun reset() { previousFrameNanos = 0L }
}

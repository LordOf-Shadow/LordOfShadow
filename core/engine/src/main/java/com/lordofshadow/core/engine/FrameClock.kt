package com.lordofshadow.core.engine

class FrameClock(private val maxDeltaSeconds: Float = 0.05f) {
    private var lastNanos: Long = -1L

    fun tick(nowNanos: Long): Float {
        if (lastNanos < 0L) {
            lastNanos = nowNanos
            return 1f / 60f
        }
        val rawDelta = (nowNanos - lastNanos) / 1_000_000_000f
        lastNanos = nowNanos
        return rawDelta.coerceIn(0f, maxDeltaSeconds)
    }

    fun reset() {
        lastNanos = -1L
    }
}

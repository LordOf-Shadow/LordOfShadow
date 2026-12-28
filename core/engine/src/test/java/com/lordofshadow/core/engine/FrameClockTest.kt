package com.lordofshadow.core.engine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrameClockTest {
    @Test
    fun clampsLargeFrameDelta() {
        val clock = FrameClock(maxDeltaSeconds = 0.05f)
        val first = clock.tick(1_000_000_000L)
        assertTrue(first > 0f && first <= 0.05f)
        val spiked = clock.tick(3_000_000_000L)
        assertEquals(0.05f, spiked, 0.0001f)
    }
}

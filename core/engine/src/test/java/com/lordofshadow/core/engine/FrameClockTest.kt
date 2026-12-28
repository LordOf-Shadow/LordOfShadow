package com.cinematiclife.core.engine

import org.junit.Assert.assertEquals
import org.junit.Test

class FrameClockTest {
    @Test fun firstFrameHasNoDeltaAndLargePauseIsClamped() {
        val clock = FrameClock(0.05f)
        assertEquals(0f, clock.deltaSeconds(1_000_000_000L), 0f)
        assertEquals(0.05f, clock.deltaSeconds(2_000_000_000L), 0.0001f)
    }

    @Test fun resetStartsNewTimeline() {
        val clock = FrameClock()
        clock.deltaSeconds(100L)
        clock.reset()
        assertEquals(0f, clock.deltaSeconds(50_000_000_000L), 0f)
    }
}

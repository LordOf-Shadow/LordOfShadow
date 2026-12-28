package com.cinematiclife.core.animation

import org.junit.Assert.*
import org.junit.Test

class AnimationGraphTest {
    @Test fun blendsToNewStateAndCompletes() {
        val graph = AnimationGraph()
        assertTrue(graph.request(AnimationState.RUN))
        assertEquals(AnimationState.IDLE, graph.update(0f).previous)
        assertNull(graph.update(1f).previous)
    }
    @Test fun deadStateCannotTransitionBack() {
        val graph = AnimationGraph(AnimationState.DEAD)
        assertFalse(graph.request(AnimationState.RUN))
    }
}

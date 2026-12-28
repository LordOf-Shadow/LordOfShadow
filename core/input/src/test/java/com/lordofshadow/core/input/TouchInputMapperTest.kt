package com.lordofshadow.core.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TouchInputMapperTest {
    @Test
    fun deadZoneReturnsZero() {
        val out = TouchInputMapper.normalizeStick(2f, 2f, 60f)
        assertEquals(0f, out.magnitude(), 0.0001f)
    }

    @Test
    fun clampsOuterStickMagnitudeToOne() {
        val out = TouchInputMapper.normalizeStick(120f, 0f, 60f)
        assertTrue(out.magnitude() <= 1.001f)
        assertTrue(out.x > 0.99f)
    }
}

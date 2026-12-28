package com.cinematiclife.core.input

import org.junit.Assert.assertEquals
import org.junit.Test

class TouchInputMapperTest {
    @Test fun diagonalInputIsNormalized() {
        val axes = TouchInputMapper.normalize(1f, 1f)
        assertEquals(0.7071f, axes.x, 0.0001f)
        assertEquals(0.7071f, axes.z, 0.0001f)
    }

    @Test fun yawRotationPreservesMagnitude() {
        val rotated = TouchInputMapper.rotateByCamera(MovementAxes(0f, 1f), 90f)
        assertEquals(1f, kotlin.math.hypot(rotated.x, rotated.z), 0.0001f)
    }
}

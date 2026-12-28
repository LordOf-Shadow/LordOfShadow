package com.cinematiclife.core.input

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Normalized two-axis touch input, independent of Compose or Android pointer APIs. */
data class MovementAxes(val x: Float, val z: Float) {
    init { require(x.isFinite() && z.isFinite()) }
}

/** Maps screen-space joystick axes into world-space movement using camera yaw. */
object TouchInputMapper {
    fun normalize(x: Float, z: Float): MovementAxes {
        require(x.isFinite() && z.isFinite())
        val length = hypot(x, z)
        if (length <= 1f || length == 0f) return MovementAxes(x.coerceIn(-1f, 1f), z.coerceIn(-1f, 1f))
        return MovementAxes(x / length, z / length)
    }

    fun rotateByCamera(axes: MovementAxes, yawDegrees: Float): MovementAxes {
        require(yawDegrees.isFinite())
        val yaw = Math.toRadians(yawDegrees.toDouble())
        return MovementAxes(
            (axes.x * cos(yaw) + axes.z * sin(yaw)).toFloat(),
            (-axes.x * sin(yaw) + axes.z * cos(yaw)).toFloat()
        )
    }
}

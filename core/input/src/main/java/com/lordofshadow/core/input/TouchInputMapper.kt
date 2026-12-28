package com.lordofshadow.core.input

import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class MoveInput(val x: Float, val y: Float) {
    fun magnitude(): Float = sqrt(x * x + y * y)
    companion object {
        val Zero = MoveInput(0f, 0f)
    }
}

object TouchInputMapper {
    fun normalizeStick(rawX: Float, rawY: Float, radius: Float, deadZone: Float = 0.12f): MoveInput {
        if (radius <= 0f) return MoveInput.Zero
        val nx = rawX / radius
        val ny = rawY / radius
        val len = sqrt(nx * nx + ny * ny)
        if (len < deadZone) return MoveInput.Zero
        val clamped = min(len, 1f)
        val factor = ((clamped - deadZone) / (1f - deadZone)) / len
        return MoveInput(nx * factor, ny * factor)
    }

    fun toWorldSpace(input: MoveInput, cameraYawRadians: Float): MoveInput {
        val cosYaw = cos(cameraYawRadians)
        val sinYaw = sin(cameraYawRadians)
        return MoveInput(
            x = input.x * cosYaw - input.y * sinYaw,
            y = input.x * sinYaw + input.y * cosYaw
        )
    }
}

package com.lordofshadow.core.graphics.gl

import com.lordofshadow.game.world.RectBounds
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float, val y: Float, val z: Float)

data class CameraSnapshot(
    val eye: Vec3,
    val target: Vec3,
    val fovDegrees: Float,
    val yawRadians: Float,
    val pitchRadians: Float,
    val effectiveDistance: Float
)

/**
 * Pure Kotlin third-person follow camera with smooth exponential damping,
 * configurable pitch/FOV/distance, combat shake, and wall-collision pullback.
 *
 * World mapping: 1 meter = 40.0 simulation units.
 * Simulation (x, y) maps to 3D (x * WORLD_SCALE, yHeight, y * WORLD_SCALE).
 */
class ThirdPersonCamera(
    var followDistance: Float = 4.5f,
    var followHeight: Float = 2.48f,
    var targetHeight: Float = 1.56f,
    var fovDegrees: Float = 64f,
    var minPitch: Float = -0.14f,
    var maxPitch: Float = 0.64f,
    var smoothingSpeed: Float = 10.5f
) {
    private var currentEye = Vec3(0f, 3f, 0f)
    private var currentTarget = Vec3(0f, 1.4f, 0f)
    private var initialized = false

    fun reset() {
        initialized = false
    }

    fun update(
        playerWorldX: Float,
        playerWorldY: Float,
        playerElevation: Float,
        cameraYawRadians: Float,
        cameraPitchRadians: Float,
        shakeAmount: Float,
        elapsedTime: Float,
        walls: List<RectBounds>,
        dt: Float,
        worldScale: Float = WORLD_SCALE
    ): CameraSnapshot {
        val clampedPitch = cameraPitchRadians.coerceIn(minPitch, maxPitch)
        val px = playerWorldX * worldScale
        val pz = playerWorldY * worldScale
        val py = playerElevation

        val lookX = cos(cameraYawRadians)
        val lookZ = sin(cameraYawRadians)

        // Lead target slightly ahead of Adam for cinematic framing of castle portal & guards
        val desiredTarget = Vec3(
            x = px + lookX * 1.15f,
            y = py + targetHeight,
            z = pz + lookZ * 1.15f
        )

        val horizDist = followDistance * cos(clampedPitch)
        val vertOffset = followHeight + followDistance * sin(clampedPitch)

        val idealEyeX = px - lookX * horizDist
        val idealEyeZ = pz - lookZ * horizDist
        val idealEyeY = (py + vertOffset).coerceAtLeast(py + 1.05f)

        // Ray-march pullback against prison/crypt stone walls so camera never clips outside
        val safeEye = resolveWallCollision(
            originX = px,
            originZ = pz,
            targetX = idealEyeX,
            targetZ = idealEyeZ,
            eyeY = idealEyeY,
            walls = walls,
            worldScale = worldScale
        )

        val t = if (!initialized) 1f else (1f - kotlin.math.exp(-smoothingSpeed * dt.coerceAtLeast(0.001f))).coerceIn(0f, 1f)
        initialized = true

        currentTarget = lerp(currentTarget, desiredTarget, t)
        currentEye = lerp(currentEye, safeEye, t)

        val shakeX = if (shakeAmount > 0f) sin(elapsedTime * 58f) * 0.14f * shakeAmount else 0f
        val shakeY = if (shakeAmount > 0f) cos(elapsedTime * 64f) * 0.10f * shakeAmount else 0f

        val finalEye = Vec3(currentEye.x + shakeX, currentEye.y + shakeY, currentEye.z)
        val dx = finalEye.x - px
        val dy = finalEye.y - py
        val dz = finalEye.z - pz
        val effDist = sqrt(dx * dx + dy * dy + dz * dz)

        return CameraSnapshot(
            eye = finalEye,
            target = currentTarget,
            fovDegrees = fovDegrees,
            yawRadians = cameraYawRadians,
            pitchRadians = clampedPitch,
            effectiveDistance = effDist
        )
    }

    private fun resolveWallCollision(
        originX: Float,
        originZ: Float,
        targetX: Float,
        targetZ: Float,
        eyeY: Float,
        walls: List<RectBounds>,
        worldScale: Float
    ): Vec3 {
        val marginMeters = 0.42f
        val steps = 16
        var lastSafeX = targetX
        var lastSafeZ = targetZ
        for (i in 1..steps) {
            val f = i.toFloat() / steps
            val sx = originX + (targetX - originX) * f
            val sz = originZ + (targetZ - originZ) * f
            val wx = sx / worldScale
            val wz = sz / worldScale
            val marginWorld = marginMeters / worldScale
            val hit = walls.any { it.contains(wx, wz, marginWorld) }
            if (hit) {
                // Pull cleanly forward from the wall surface without forcing eye back inside the wall
                val safeF = ((i - 1).toFloat() / steps).coerceAtLeast(0.08f)
                lastSafeX = originX + (targetX - originX) * safeF
                lastSafeZ = originZ + (targetZ - originZ) * safeF
                break
            }
        }
        return Vec3(lastSafeX, eyeY, lastSafeZ)
    }

    private fun lerp(a: Vec3, b: Vec3, t: Float) = Vec3(
        a.x + (b.x - a.x) * t,
        a.y + (b.y - a.y) * t,
        a.z + (b.z - a.z) * t
    )

    companion object {
        const val WORLD_SCALE = 1f / 40f // 1 meter = 40 simulation units
    }
}

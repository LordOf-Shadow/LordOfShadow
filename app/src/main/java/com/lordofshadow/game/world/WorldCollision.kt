package com.lordofshadow.game.world

import kotlin.math.max
import kotlin.math.min

/** Mobile character-controller collision primitives. Static environment collision remains data-driven. */
data class Aabb2D(val minX: Float, val minZ: Float, val maxX: Float, val maxZ: Float) {
    init { require(minX <= maxX && minZ <= maxZ) }

    fun intersectsCircle(x: Float, z: Float, radius: Float): Boolean {
        val closestX = x.coerceIn(minX, maxX)
        val closestZ = z.coerceIn(minZ, maxZ)
        val dx = x - closestX
        val dz = z - closestZ
        return dx * dx + dz * dz < radius * radius
    }
}

class WorldCollision(private val obstacles: List<Aabb2D>) {
    fun isCapsulePositionFree(x: Float, z: Float, radius: Float = 0.28f): Boolean =
        obstacles.none { it.intersectsCircle(x, z, radius) }

    fun slideMove(x: Float, z: Float, dx: Float, dz: Float, radius: Float = 0.28f): Pair<Float, Float> {
        var nextX = x
        var nextZ = z
        if (isCapsulePositionFree(x + dx, z, radius)) nextX += dx
        if (isCapsulePositionFree(nextX, z + dz, radius)) nextZ += dz
        return nextX to nextZ
    }
}

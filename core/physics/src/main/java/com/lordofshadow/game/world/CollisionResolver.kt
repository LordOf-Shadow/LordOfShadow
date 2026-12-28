package com.lordofshadow.game.world

data class RectBounds(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    fun contains(x: Float, y: Float, margin: Float = 0f): Boolean =
        x >= left - margin && x <= right + margin && y >= top - margin && y <= bottom + margin
}

object CollisionResolver {
    fun resolveCircleAgainstWalls(
        x: Float,
        y: Float,
        radius: Float,
        worldWidth: Float,
        worldHeight: Float,
        obstacles: List<RectBounds>
    ): Pair<Float, Float> {
        var rx = x.coerceIn(radius, worldWidth - radius)
        var ry = y.coerceIn(radius, worldHeight - radius)
        for (rect in obstacles) {
            val closestX = rx.coerceIn(rect.left, rect.right)
            val closestY = ry.coerceIn(rect.top, rect.bottom)
            val dx = rx - closestX
            val dy = ry - closestY
            val distSq = dx * dx + dy * dy
            if (distSq < radius * radius) {
                val dist = kotlin.math.sqrt(distSq)
                if (dist > 1e-4f) {
                    val push = radius - dist
                    rx += (dx / dist) * push
                    ry += (dy / dist) * push
                } else {
                    val toLeft = rx - rect.left
                    val toRight = rect.right - rx
                    val toTop = ry - rect.top
                    val toBottom = rect.bottom - ry
                    val minPen = minOf(toLeft, toRight, toTop, toBottom)
                    when (minPen) {
                        toLeft -> rx = rect.left - radius
                        toRight -> rx = rect.right + radius
                        toTop -> ry = rect.top - radius
                        else -> ry = rect.bottom + radius
                    }
                }
            }
        }
        return rx.coerceIn(radius, worldWidth - radius) to ry.coerceIn(radius, worldHeight - radius)
    }

    fun hasLineOfSight(
        x1: Float,
        y1: Float,
        x2: Float,
        y2: Float,
        obstacles: List<RectBounds>,
        steps: Int = 14
    ): Boolean {
        for (i in 1 until steps) {
            val t = i.toFloat() / steps
            val sx = x1 + (x2 - x1) * t
            val sy = y1 + (y2 - y1) * t
            if (obstacles.any { it.contains(sx, sy) }) return false
        }
        return true
    }
}

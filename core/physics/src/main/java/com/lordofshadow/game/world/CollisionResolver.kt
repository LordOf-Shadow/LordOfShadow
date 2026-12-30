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
        val safePad = radius + 2f
        var rx = x.coerceIn(safePad, worldWidth - safePad)
        var ry = y.coerceIn(safePad, worldHeight - safePad)
        // Multiple relaxation passes prevent corner pushing into adjacent walls or locked gates.
        repeat(4) {
            var moved = false
            for (rect in obstacles) {
                val closestX = rx.coerceIn(rect.left, rect.right)
                val closestY = ry.coerceIn(rect.top, rect.bottom)
                val dx = rx - closestX
                val dy = ry - closestY
                val distSq = dx * dx + dy * dy
                if (distSq < radius * radius) {
                    moved = true
                    val dist = kotlin.math.sqrt(distSq)
                    if (dist > 1e-4f) {
                        val push = radius - dist + 0.25f
                        rx += (dx / dist) * push
                        ry += (dy / dist) * push
                    } else {
                        val toLeft = rx - rect.left
                        val toRight = rect.right - rx
                        val toTop = ry - rect.top
                        val toBottom = rect.bottom - ry
                        val minPen = minOf(toLeft, toRight, toTop, toBottom)
                        when (minPen) {
                            toLeft -> rx = rect.left - radius - 0.5f
                            toRight -> rx = rect.right + radius + 0.5f
                            toTop -> ry = rect.top - radius - 0.5f
                            else -> ry = rect.bottom + radius + 0.5f
                        }
                    }
                }
            }
            rx = rx.coerceIn(safePad, worldWidth - safePad)
            ry = ry.coerceIn(safePad, worldHeight - safePad)
            if (!moved) return rx to ry
        }
        return rx to ry
    }

    /**
     * Sub-stepped swept circle movement against solid walls and locked doors.
     * Prevents high-speed dashes, dodges, or frame spikes from tunneling through dividers.
     */
    fun resolveCircleSweptAgainstWalls(
        startX: Float,
        startY: Float,
        targetX: Float,
        targetY: Float,
        radius: Float,
        worldWidth: Float,
        worldHeight: Float,
        obstacles: List<RectBounds>,
        maxStepDistance: Float = 4f
    ): Pair<Float, Float> {
        val totalDx = targetX - startX
        val totalDy = targetY - startY
        val dist = kotlin.math.sqrt(totalDx * totalDx + totalDy * totalDy)
        val steps = (dist / maxStepDistance.coerceAtLeast(1f)).toInt().coerceAtLeast(1).coerceAtMost(32)
        var cx = startX
        var cy = startY
        val stepDx = totalDx / steps
        val stepDy = totalDy / steps
        for (i in 0 until steps) {
            val next = resolveCircleAgainstWalls(
                x = cx + stepDx,
                y = cy + stepDy,
                radius = radius,
                worldWidth = worldWidth,
                worldHeight = worldHeight,
                obstacles = obstacles
            )
            cx = next.first
            cy = next.second
        }
        return cx to cy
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

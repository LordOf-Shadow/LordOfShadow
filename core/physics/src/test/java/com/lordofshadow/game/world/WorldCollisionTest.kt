package com.lordofshadow.game.world

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WorldCollisionTest {
    @Test fun circleDetectsObstacleOverlap() {
        val wall = Aabb2D(1f, 1f, 2f, 2f)
        assertTrue(wall.intersectsCircle(1.5f, 1.5f, 0.2f))
        assertFalse(wall.intersectsCircle(0f, 0f, 0.2f))
    }

    @Test fun controllerSlidesAlongBlockedAxis() {
        val collision = WorldCollision(listOf(Aabb2D(1f, -1f, 2f, 1f)))
        val moved = collision.slideMove(0f, 0f, 2f, 0.5f)
        assertTrue(moved.first < 1f)
        assertTrue(moved.second > 0f)
    }
}

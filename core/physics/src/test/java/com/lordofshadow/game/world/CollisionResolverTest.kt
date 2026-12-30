package com.lordofshadow.game.world

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CollisionResolverTest {
    @Test
    fun pushesCircleOutOfWall() {
        val wall = RectBounds(100f, 100f, 200f, 200f)
        val (rx, _) = CollisionResolver.resolveCircleAgainstWalls(95f, 150f, 18f, 500f, 500f, listOf(wall))
        assertTrue(rx <= 82.1f)
    }

    @Test
    fun blocksLineOfSightThroughWall() {
        val wall = RectBounds(100f, 0f, 140f, 200f)
        assertFalse(CollisionResolver.hasLineOfSight(50f, 100f, 220f, 100f, listOf(wall)))
        assertTrue(CollisionResolver.hasLineOfSight(50f, 250f, 220f, 250f, listOf(wall)))
    }

    @Test
    fun resolvesFastMovementWithoutTunnelingThroughThinWall() {
        val thinWall = RectBounds(120f, 0f, 134f, 400f)
        val (rx, _) = CollisionResolver.resolveCircleSweptAgainstWalls(
            startX = 90f,
            startY = 200f,
            targetX = 190f,
            targetY = 200f,
            radius = 18f,
            worldWidth = 500f,
            worldHeight = 400f,
            obstacles = listOf(thinWall)
        )
        assertTrue("Expected player to stop before thin wall, got x=$rx", rx <= 102.5f)
    }
}

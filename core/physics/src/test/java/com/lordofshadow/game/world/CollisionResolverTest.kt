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
}

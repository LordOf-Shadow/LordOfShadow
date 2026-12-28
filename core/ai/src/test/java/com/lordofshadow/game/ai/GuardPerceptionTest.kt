package com.lordofshadow.game.ai

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardPerceptionTest {
    @Test
    fun detectsVisibleStandingTarget() {
        val res = GuardPerception.evaluate(
            GuardPerceptionInput(
                guardX = 100f, guardY = 100f, facingAngle = 0f,
                targetX = 200f, targetY = 100f,
                targetCrouching = false, targetCloaked = false,
                hasLineOfSight = true, noiseX = null, noiseY = null
            )
        )
        assertTrue(res.canSeeTarget)
        assertTrue(res.suspicionDelta > 0f)
    }

    @Test
    fun ignoresTargetBehindWallAndHearsNoise() {
        val res = GuardPerception.evaluate(
            GuardPerceptionInput(
                guardX = 100f, guardY = 100f, facingAngle = 0f,
                targetX = 200f, targetY = 100f,
                targetCrouching = true, targetCloaked = false,
                hasLineOfSight = false, noiseX = 180f, noiseY = 120f
            )
        )
        assertFalse(res.canSeeTarget)
        assertTrue(res.hearsNoise)
    }
}

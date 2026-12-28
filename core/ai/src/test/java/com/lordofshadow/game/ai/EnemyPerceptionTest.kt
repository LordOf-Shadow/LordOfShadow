package com.lordofshadow.game.ai

import org.junit.Assert.assertTrue
import org.junit.Test

class EnemyPerceptionTest {
    @Test fun visibleUnsneakingPlayerRaisesSuspicion() {
        val result = EnemyPerception().evaluate(
            PerceptionInput(distanceMeters = 2f, playerInForwardArc = true, playerIsSneaking = false, noiseLevel = 0f),
            currentSuspicion = 0f,
            deltaSeconds = 0.05f
        )
        assertTrue(result.suspicion > 0f)
        assertTrue(result.canIdentifyPlayer)
    }

    @Test fun distantNoiseDoesNotTriggerHearing() {
        val result = EnemyPerception().evaluate(
            PerceptionInput(distanceMeters = 12f, playerInForwardArc = false, playerIsSneaking = true, noiseLevel = 0.5f),
            currentSuspicion = 0f,
            deltaSeconds = 0.05f
        )
        assertTrue(!result.heardNoise)
    }
}

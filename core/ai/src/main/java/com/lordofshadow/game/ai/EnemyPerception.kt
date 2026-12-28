package com.lordofshadow.game.ai

import kotlin.math.hypot

/** Small deterministic perception model shared by prison guards and later faction AI. */
data class PerceptionInput(
    val distanceMeters: Float,
    val playerInForwardArc: Boolean,
    val playerIsSneaking: Boolean,
    val noiseLevel: Float,
    val visibilityFactor: Float = 1f
)

data class PerceptionOutput(val suspicion: Float, val canIdentifyPlayer: Boolean, val heardNoise: Boolean)

class EnemyPerception(private val sightRange: Float = 5.0f, private val hearingRange: Float = 7.0f) {
    fun evaluate(input: PerceptionInput, currentSuspicion: Float, deltaSeconds: Float): PerceptionOutput {
        val dt = deltaSeconds.coerceIn(0f, 0.05f)
        val visible = input.distanceMeters <= sightRange && input.playerInForwardArc &&
            !input.playerIsSneaking && input.visibilityFactor > 0.2f
        val heard = input.noiseLevel > 0.15f && input.distanceMeters <= hearingRange * input.noiseLevel.coerceAtLeast(0.25f)
        val gain = when {
            visible -> (16f + (sightRange - input.distanceMeters).coerceAtLeast(0f) * 5f) * dt
            heard -> 22f * input.noiseLevel * dt
            else -> 0f
        }
        val decay = if (visible || heard) 0f else 8f * dt
        val suspicion = (currentSuspicion + gain - decay).coerceIn(0f, 100f)
        return PerceptionOutput(suspicion, suspicion >= 92f, heard)
    }
}

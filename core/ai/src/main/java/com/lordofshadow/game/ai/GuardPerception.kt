package com.lordofshadow.game.ai

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

enum class AlertState {
    IDLE,
    PATROL,
    SUSPICIOUS,
    INVESTIGATING,
    SEARCH,
    CHASING,
    ATTACK,
    RETURN_TO_PATROL,
    STUNNED
}

data class GuardPerceptionInput(
    val guardX: Float,
    val guardY: Float,
    val facingAngle: Float,
    val targetX: Float,
    val targetY: Float,
    val targetCrouching: Boolean,
    val targetCloaked: Boolean,
    val hasLineOfSight: Boolean,
    val noiseX: Float?,
    val noiseY: Float?,
    val visionRange: Float = 260f,
    val hearingRange: Float = 320f,
    val halfFovRadians: Float = 0.56f
)

data class GuardPerceptionResult(
    val canSeeTarget: Boolean,
    val hearsNoise: Boolean,
    val distanceToTarget: Float,
    val suspicionDelta: Float
)

object GuardPerception {
    fun evaluate(input: GuardPerceptionInput): GuardPerceptionResult {
        val dx = input.targetX - input.guardX
        val dy = input.targetY - input.guardY
        val dist = sqrt(dx * dx + dy * dy)
        val effectiveRange = when {
            input.targetCloaked -> input.visionRange * 0.28f
            input.targetCrouching -> input.visionRange * 0.62f
            else -> input.visionRange
        }
        var sees = false
        if (input.hasLineOfSight && dist <= effectiveRange) {
            val angleToTarget = atan2(dy, dx)
            val diff = normalizeAngle(angleToTarget - input.facingAngle)
            if (kotlin.math.abs(diff) <= input.halfFovRadians || (dist < 42f && !input.targetCloaked)) {
                sees = true
            }
        }
        val hears = if (input.noiseX != null && input.noiseY != null) {
            val ndx = input.noiseX - input.guardX
            val ndy = input.noiseY - input.guardY
            sqrt(ndx * ndx + ndy * ndy) <= input.hearingRange
        } else {
            false
        }
        val delta = when {
            sees && dist < effectiveRange * 0.45f -> 1.85f
            sees -> 0.95f
            else -> -0.35f
        }
        return GuardPerceptionResult(sees, hears, dist, delta)
    }

    fun facingVector(angle: Float): Pair<Float, Float> = cos(angle) to sin(angle)

    fun normalizeAngle(angle: Float): Float {
        var a = angle
        val twoPi = (Math.PI * 2.0).toFloat()
        while (a > Math.PI) a -= twoPi
        while (a < -Math.PI) a += twoPi
        return a
    }
}

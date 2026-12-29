package com.lordofshadow.core.animation

enum class CharacterAnimState(val blendDurationSeconds: Float) {
    IDLE(0.22f),
    WALK(0.18f),
    RUN(0.16f),
    SPRINT(0.14f),
    CROUCH_IDLE(0.20f),
    CROUCH_WALK(0.18f),
    ATTACK(0.08f),
    ATTACK_LIGHT(0.08f),
    ATTACK_COMBO(0.07f),
    ATTACK_HEAVY(0.09f),
    BLOCK(0.08f),
    PARRY(0.06f),
    DODGE(0.08f),
    DASH(0.06f),
    SHADOW_DASH(0.06f),
    SHADOW_STRIKE(0.07f),
    HIT(0.05f),
    INTERACT(0.16f),
    STUNNED(0.10f),
    DEATH(0.18f)
}

data class AnimationTransition(
    val from: CharacterAnimState,
    val to: CharacterAnimState,
    val blendWeight: Float,
    val duration: Float
)

object AnimationStateMachine {
    fun resolvePlayerState(
        speed: Float,
        crouching: Boolean,
        attackTimer: Float,
        dashTimer: Float,
        dodgeTimer: Float = 0f,
        parryTimer: Float = 0f,
        comboStep: Int = 0,
        isSprinting: Boolean = false,
        shadowStrikeTimer: Float = 0f,
        hitFlashTimer: Float = 0f,
        interactTimer: Float = 0f,
        isDead: Boolean = false
    ): CharacterAnimState = when {
        isDead -> CharacterAnimState.DEATH
        hitFlashTimer > 0.14f -> CharacterAnimState.HIT
        shadowStrikeTimer > 0f -> CharacterAnimState.SHADOW_STRIKE
        dashTimer > 0f -> CharacterAnimState.SHADOW_DASH
        dodgeTimer > 0f -> CharacterAnimState.DODGE
        parryTimer > 0f -> CharacterAnimState.BLOCK
        attackTimer > 0f && comboStep >= 2 -> CharacterAnimState.ATTACK_HEAVY
        attackTimer > 0f && comboStep == 1 -> CharacterAnimState.ATTACK_COMBO
        attackTimer > 0f -> CharacterAnimState.ATTACK_LIGHT
        interactTimer > 0f -> CharacterAnimState.INTERACT
        crouching && speed > 10f -> CharacterAnimState.CROUCH_WALK
        crouching -> CharacterAnimState.CROUCH_IDLE
        isSprinting && speed > 165f -> CharacterAnimState.SPRINT
        speed > 135f -> CharacterAnimState.RUN
        speed > 10f -> CharacterAnimState.WALK
        else -> CharacterAnimState.IDLE
    }

    fun canInterrupt(current: CharacterAnimState, next: CharacterAnimState): Boolean {
        if (current == CharacterAnimState.DEATH) return false
        if (next == CharacterAnimState.DEATH || next == CharacterAnimState.HIT) return true
        return when (current) {
            CharacterAnimState.SHADOW_DASH, CharacterAnimState.DODGE -> next == CharacterAnimState.SHADOW_STRIKE
            CharacterAnimState.SHADOW_STRIKE -> false
            else -> true
        }
    }

    fun blend(
        previous: CharacterAnimState,
        current: CharacterAnimState,
        timeInState: Float
    ): AnimationTransition {
        val dur = current.blendDurationSeconds.coerceAtLeast(0.01f)
        val weight = if (previous == current) 1f else (timeInState / dur).coerceIn(0f, 1f)
        return AnimationTransition(previous, current, weight, dur)
    }
}

package com.lordofshadow.core.animation

enum class CharacterAnimState {
    IDLE,
    WALK,
    RUN,
    CROUCH_IDLE,
    CROUCH_WALK,
    ATTACK,
    ATTACK_HEAVY,
    PARRY,
    DODGE,
    DASH,
    INTERACT,
    STUNNED
}

object AnimationStateMachine {
    fun resolvePlayerState(
        speed: Float,
        crouching: Boolean,
        attackTimer: Float,
        dashTimer: Float,
        dodgeTimer: Float = 0f,
        parryTimer: Float = 0f,
        comboStep: Int = 0
    ): CharacterAnimState = when {
        dashTimer > 0f -> CharacterAnimState.DASH
        dodgeTimer > 0f -> CharacterAnimState.DODGE
        parryTimer > 0f -> CharacterAnimState.PARRY
        attackTimer > 0f && comboStep >= 2 -> CharacterAnimState.ATTACK_HEAVY
        attackTimer > 0f -> CharacterAnimState.ATTACK
        crouching && speed > 10f -> CharacterAnimState.CROUCH_WALK
        crouching -> CharacterAnimState.CROUCH_IDLE
        speed > 135f -> CharacterAnimState.RUN
        speed > 10f -> CharacterAnimState.WALK
        else -> CharacterAnimState.IDLE
    }
}

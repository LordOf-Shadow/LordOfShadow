package com.cinematiclife.core.animation

/** Runtime animation intent. A GLB rig adapter maps these states to authored clips. */
enum class AnimationState { IDLE, WALK, RUN, SNEAK, JUMP, FALL, LAND, ATTACK, DODGE, INTERACT, HIT, DEAD }

data class AnimationTransition(val from: AnimationState, val to: AnimationState, val blendSeconds: Float)

data class AnimationFrame(val state: AnimationState, val previous: AnimationState?, val blendAlpha: Float)

/** Deterministic state/blend controller; it does not pretend to contain the character's animation clips. */
class AnimationGraph(initial: AnimationState = AnimationState.IDLE) {
    private var current = initial
    private var previous: AnimationState? = null
    private var blendElapsed = 0f
    private var blendDuration = 0f

    fun request(next: AnimationState): Boolean {
        if (next == current || current == AnimationState.DEAD) return false
        if (!isAllowed(current, next)) return false
        previous = current
        current = next
        blendElapsed = 0f
        blendDuration = transitionDuration(previous!!, next)
        return true
    }

    fun update(deltaSeconds: Float): AnimationFrame {
        val dt = deltaSeconds.coerceIn(0f, 0.1f)
        blendElapsed = (blendElapsed + dt).coerceAtMost(blendDuration)
        if (blendDuration <= 0f || blendElapsed >= blendDuration) previous = null
        val alpha = if (blendDuration <= 0f) 1f else (blendElapsed / blendDuration).coerceIn(0f, 1f)
        return AnimationFrame(current, previous, alpha)
    }

    private fun transitionDuration(from: AnimationState, to: AnimationState): Float = when {
        to == AnimationState.HIT || to == AnimationState.DODGE -> 0.08f
        to == AnimationState.ATTACK -> 0.10f
        from == AnimationState.FALL && to == AnimationState.LAND -> 0.05f
        else -> 0.18f
    }

    private fun isAllowed(from: AnimationState, to: AnimationState): Boolean = when (to) {
        AnimationState.DEAD -> true
        AnimationState.HIT -> from != AnimationState.DEAD
        AnimationState.LAND -> from == AnimationState.FALL || from == AnimationState.JUMP
        AnimationState.FALL -> from != AnimationState.DEAD && from != AnimationState.LAND
        AnimationState.ATTACK, AnimationState.DODGE -> from !in setOf(AnimationState.DEAD, AnimationState.HIT)
        else -> from != AnimationState.DEAD
    }
}

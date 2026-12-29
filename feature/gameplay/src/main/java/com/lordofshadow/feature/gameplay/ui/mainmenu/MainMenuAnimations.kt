package com.lordofshadow.feature.gameplay.ui.mainmenu

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import kotlin.math.PI

/**
 * Centralized animation timings & curves for the Main Menu and Settings overlay.
 * Ordinary UI transitions stay in the 220–380ms cinematic range; atmospheric
 * background loops run smoothly at longer durations and stop cleanly under Reduced Motion.
 */
object MenuMotion {
    const val DIALOG_ENTER_MS = 280
    const val DIALOG_EXIT_MS = 220
    const val BUTTON_PRESS_MS = 140
    val EaseCinematic = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)
    val EaseGentle = FastOutSlowInEasing
}

data class MenuPulseState(
    val glowPulse: Float,
    val hintPulse: Float,
    val energySweep: Float
)

@Composable
fun rememberMenuPulseState(reducedMotion: Boolean = false): MenuPulseState {
    if (reducedMotion) {
        return MenuPulseState(glowPulse = 0.65f, hintPulse = 0.88f, energySweep = 0.5f)
    }
    val transition = rememberInfiniteTransition(label = "main_menu_pulse")
    val glow by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "gold_glow_pulse"
    )
    val hint by transition.animateFloat(
        initialValue = 0.28f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hint_pulse"
    )
    val sweep by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "frame_energy_sweep"
    )
    return MenuPulseState(
        glowPulse = glow,
        hintPulse = hint,
        energySweep = sweep
    )
}

@Composable
fun rememberAtmosphereClock(enabled: Boolean): Float {
    if (!enabled) return 0f
    val infinite = rememberInfiniteTransition(label = "atmosphere_clock")
    val phase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "atmosphere_phase"
    )
    return phase
}

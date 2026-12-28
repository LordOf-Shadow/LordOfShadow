package com.lordofshadow.game

import io.github.sceneview.math.Position

enum class ShotType { ESTABLISHING, OVER_SHOULDER, CLOSE_UP, BOSS_REVEAL, DIALOGUE }

data class CinematicShot(
    val type: ShotType,
    val camera: Position,
    val target: Position,
    val durationMs: Long
)

object CinematicDirector {
    fun shotFor(chapterId: Int): CinematicShot = when (chapterId) {
        1 -> CinematicShot(ShotType.ESTABLISHING, Position(0f, 4.5f, 7f), Position(0f, 1f, 0f), 4200)
        2 -> CinematicShot(ShotType.OVER_SHOULDER, Position(2.8f, 2.5f, 4f), Position(0f, 1f, -1f), 3200)
        4, 7 -> CinematicShot(ShotType.BOSS_REVEAL, Position(0f, 3.5f, 8f), Position(0f, 1.3f, -2f), 5000)
        10 -> CinematicShot(ShotType.CLOSE_UP, Position(0.8f, 1.9f, 2.3f), Position(0f, 1.4f, 0f), 5200)
        else -> CinematicShot(ShotType.DIALOGUE, Position(2f, 2.2f, 4.5f), Position(0f, 1f, 0f), 3000)
    }
}

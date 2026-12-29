package com.lordofshadow.game.gameplay

import com.lordofshadow.core.animation.CharacterAnimState
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.GraphicsQuality
import com.lordofshadow.core.common.Vec2
import com.lordofshadow.game.ai.AlertState
import com.lordofshadow.game.world.RectBounds

enum class GameRegion(val id: String, val worldWidth: Float, val worldHeight: Float) {
    PRISON("prison", 1420f, 860f),
    CRYPT("shadow_sanctum", 1320f, 860f)
}

enum class AudioCue {
    // 8 Music themes
    MENU_MUSIC,
    PRISON_MUSIC,
    STEALTH_MUSIC,
    ESCAPE_MUSIC,
    COMBAT_MUSIC,
    BOSS_MUSIC,
    CRYPT_MUSIC,
    CLOAK_REVEAL_MUSIC,

    // 6 Ambient & weather beds
    AMBIENT_PRISON_DRONE,
    AMBIENT_RAIN_STORM,
    AMBIENT_DARK_CRYPT,
    AMBIENT_DROWNED_MINES,
    AMBIENT_FOREST_NIGHT,
    AMBIENT_FROZEN_WIND,

    // 6 Combat, movement, and UI SFX
    SFX_UI_SELECT,
    SFX_FOOTSTEP,
    SFX_FOOTSTEP_STONE,
    SFX_SWORD_SWING,
    SFX_SWORD_HIT,
    SFX_SHADOW_MAGIC
}

enum class GameScreenMode {
    MENU,
    PLAYING,
    PAUSED,
    CAUGHT,
    VICTORY
}

enum class BossAttackPhase {
    IDLE,
    TELEGRAPH_CLEAVE,
    STRIKE_CLEAVE,
    TELEGRAPH_SLAM,
    STRIKE_SLAM,
    RECOVER
}

data class DialogueCue(
    val speaker: String,
    val text: String,
    val remainingSeconds: Float
)

data class FloatingText(
    val id: Long,
    val text: String,
    val x: Float,
    val y: Float,
    val remainingSeconds: Float,
    val isCritical: Boolean = false,
    val isParry: Boolean = false,
    val isHeal: Boolean = false
)

data class PlayerState(
    val x: Float = 165f,
    val y: Float = 680f,
    val yHeight: Float = 0f,
    val verticalVelocity: Float = 0f,
    val facingAngle: Float = -0.35f,
    val speed: Float = 0f,
    val level: Int = 1,
    val xp: Int = 0,
    val gold: Int = 120,
    val shadowShards: Int = 25,
    val potions: Int = 5,
    val maxPotions: Int = 5,
    val potionCooldown: Float = 0f,
    val health: Float = 100f,
    val maxHealth: Float = 100f,
    val energy: Float = 100f,
    val maxEnergy: Float = 100f,
    val isCrouching: Boolean = false,
    val isSprinting: Boolean = false,
    val metalFragmentCollected: Boolean = false,
    val hasKey: Boolean = false,
    val hasCloak: Boolean = false,
    val dashUnlocked: Boolean = true,
    val attackTimer: Float = 0f,
    val attackCooldown: Float = 0f,
    val comboStep: Int = 0,
    val comboWindowTimer: Float = 0f,
    val parryTimer: Float = 0f,
    val parryCooldown: Float = 0f,
    val parrySuccessFlash: Float = 0f,
    val dodgeTimer: Float = 0f,
    val dashTimer: Float = 0f,
    val dashCooldown: Float = 0f,
    val shadowStrikeTimer: Float = 0f,
    val shadowStrikeCooldown: Float = 0f,
    val shadowCloakActiveTimer: Float = 0f,
    val shadowCloakCooldown: Float = 0f,
    val shadowSenseTimer: Float = 0f,
    val shadowSenseCooldown: Float = 0f,
    val hitFlashTimer: Float = 0f,
    val interactTimer: Float = 0f,
    val invulnTimer: Float = 0f,
    val stepTimer: Float = 0f,
    val animState: CharacterAnimState = CharacterAnimState.IDLE
)

data class EnemyState(
    val id: String,
    val name: String = "Guard",
    val x: Float,
    val y: Float,
    val facingAngle: Float,
    val health: Float = 60f,
    val maxHealth: Float = 60f,
    val alertState: AlertState = AlertState.PATROL,
    val suspicion: Float = 0f,
    val stunnedTimer: Float = 0f,
    val attackCooldown: Float = 0f,
    val telegraphTimer: Float = 0f,
    val waypoints: List<Vec2>,
    val waypointIndex: Int = 0,
    val investigateTarget: Vec2? = null,
    val investigateTimer: Float = 0f,
    val searchTimer: Float = 0f,
    val alive: Boolean = true,
    val isBoss: Boolean = false,
    val bossPhase: BossAttackPhase = BossAttackPhase.IDLE,
    val bossPhaseTimer: Float = 0f,
    val bossPhaseTwo: Boolean = false
)

data class TorchProp(
    val x: Float,
    val y: Float,
    val radius: Float = 190f,
    val phase: Float = 0f,
    val isViolet: Boolean = false
)

data class SealProp(
    val id: String,
    val name: String,
    val x: Float,
    val y: Float,
    val activated: Boolean = false
)

data class DashAfterimage(
    val x: Float,
    val y: Float,
    val alpha: Float,
    val isShadow: Boolean = true
)

data class NoiseRipple(
    val x: Float,
    val y: Float,
    val radius: Float,
    val alpha: Float,
    val isShadow: Boolean = false,
    val isDanger: Boolean = false
)

data class SlashArc(
    val x: Float,
    val y: Float,
    val angle: Float,
    val alpha: Float,
    val isHeavy: Boolean = false,
    val isParry: Boolean = false
)

data class CheckpointData(
    val region: GameRegion = GameRegion.PRISON,
    val playerX: Float = 165f,
    val playerY: Float = 680f,
    val playerHealth: Float = 100f,
    val metalFragmentCollected: Boolean = false,
    val hasKey: Boolean = false,
    val gateOpened: Boolean = false,
    val evidenceRead: Boolean = false,
    val bossDefeated: Boolean = false,
    val activatedSealIds: Set<String> = emptySet(),
    val hasCloak: Boolean = false,
    val dashUnlocked: Boolean = true,
    val level: Int = 1,
    val gold: Int = 120,
    val shadowShards: Int = 25,
    val potions: Int = 5,
    val hasSavedProgress: Boolean = false
)

data class GameSettings(
    // General
    val autoSaveEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val combatAssistEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val subtitlesEnabled: Boolean = true,
    val autoCameraFollow: Boolean = true,
    val uiScale: Float = 1.0f,
    // Audio (9 independent channels + global mute)
    val muteAll: Boolean = false,
    val masterVolume: Float = 1.0f,
    val musicEnabled: Boolean = true,
    val adaptiveMusicEnabled: Boolean = true,
    val combatSfxEnabled: Boolean = true,
    val swordSfxEnabled: Boolean = true,
    val enemySfxEnabled: Boolean = true,
    val ambienceEnabled: Boolean = true,
    val sfxEnabled: Boolean = true,
    val uiSfxEnabled: Boolean = true,
    val dialogueEnabled: Boolean = true,
    val musicVolume: Float = 0.72f,
    val adaptiveMusicVolume: Float = 0.78f,
    val combatSfxVolume: Float = 0.88f,
    val swordSfxVolume: Float = 0.90f,
    val enemySfxVolume: Float = 0.80f,
    val ambienceVolume: Float = 0.50f,
    val sfxVolume: Float = 0.85f,
    val uiSfxVolume: Float = 0.70f,
    val dialogueVolume: Float = 0.90f,
    // Graphics
    val quality: GraphicsQuality = GraphicsQuality.HIGH,
    val renderScale: Float = 1.0f,
    val shadowQuality: Int = 2, // 0=Off, 1=Low, 2=High, 3=Ultra
    val textureQuality: Int = 2, // 0=Low, 1=Medium, 2=High
    val antiAliasingEnabled: Boolean = false,
    val effectsEnabled: Boolean = true,
    val viewDistance: Float = 1.0f,
    val frameRateLimit: Int = 60, // 30, 45, 60, 90
    // Controls
    val hudButtonScale: Float = 1.0f,
    val hudButtonOpacity: Float = 0.92f,
    val joystickSize: Float = 1.0f,
    val joystickSensitivity: Float = 1.0f,
    val touchSensitivity: Float = 1.0f,
    val cameraSensitivity: Float = 1.0f,
    val showAttackBtn: Boolean = true,
    val showHeavyAttackBtn: Boolean = true,
    val showDodgeBtn: Boolean = true,
    val showBlockBtn: Boolean = true,
    val showJumpBtn: Boolean = true,
    val showSprintBtn: Boolean = true,
    val showShadowBtn: Boolean = true,
    val showInteractBtn: Boolean = true,
    val hudLayoutOffsets: String = "",
    // Gameplay
    val targetLockEnabled: Boolean = true,
    val damageIndicatorsEnabled: Boolean = true,
    val tutorialHintsEnabled: Boolean = true,
    val autoInteractEnabled: Boolean = false,
    // Accessibility & misc
    val reducedMotion: Boolean = false,
    val notificationsRead: Boolean = false,
    val dailyRewardClaimedEpochDay: Long = 0L,
    val language: GameLanguage = GameLanguage.AR
) {
    companion object {
        fun defaults(keepLanguage: GameLanguage = GameLanguage.AR): GameSettings =
            GameSettings(language = keepLanguage)
    }
}

data class InteractPrompt(
    val label: String,
    val targetX: Float,
    val targetY: Float
)

data class WorldState(
    val screenMode: GameScreenMode = GameScreenMode.MENU,
    val region: GameRegion = GameRegion.PRISON,
    val player: PlayerState = PlayerState(),
    val guards: List<EnemyState> = emptyList(),
    val walls: List<RectBounds> = emptyList(),
    val lockedGateBounds: RectBounds? = null,
    val torches: List<TorchProp> = emptyList(),
    val metalFragmentPosition: Vec2? = null,
    val keyPosition: Vec2? = null,
    val gatePosition: Vec2? = null,
    val exitPosition: Vec2? = null,
    val evidencePosition: Vec2? = null,
    val evidenceRead: Boolean = false,
    val gateOpened: Boolean = false,
    val bossEncounterActive: Boolean = false,
    val bossDefeated: Boolean = false,
    val seals: List<SealProp> = emptyList(),
    val cloakPedestalPosition: Vec2? = null,
    val distractStonePosition: Vec2? = null,
    val afterimages: List<DashAfterimage> = emptyList(),
    val ripples: List<NoiseRipple> = emptyList(),
    val slashArcs: List<SlashArc> = emptyList(),
    val floatingTexts: List<FloatingText> = emptyList(),
    val nextFloatingId: Long = 1L,
    val dialogue: DialogueCue? = null,
    val interactPrompt: InteractPrompt? = null,
    val objectiveText: String = "",
    val elapsedTime: Float = 0f,
    val cameraShake: Float = 0f,
    val checkpointFlashTimer: Float = 0f,
    val cloakRevealTimer: Float = 0f,
    val distractCooldown: Float = 0f,
    val distractCharges: Int = 4,
    val activeMusicCue: AudioCue = AudioCue.MENU_MUSIC,
    val activeAmbientCue: AudioCue = AudioCue.AMBIENT_PRISON_DRONE
)

data class SimulationResult(
    val state: WorldState,
    val events: List<AudioCue> = emptyList(),
    val checkpointToSave: CheckpointData? = null
)

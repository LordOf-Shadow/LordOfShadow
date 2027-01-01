package com.lordofshadow.game.gameplay

import com.lordofshadow.core.animation.CharacterAnimState
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.GraphicsQuality
import com.lordofshadow.core.common.Vec2
import com.lordofshadow.game.ai.AlertState
import com.lordofshadow.game.world.RectBounds

enum class GameRegion(
    val id: String,
    val worldWidth: Float,
    val worldHeight: Float,
    val stageOrder: Int,
    val defaultMusic: AudioCue,
    val defaultAmbient: AudioCue,
    val isForest: Boolean = false,
    val isEscapeStage: Boolean = false
) {
    PRISON("prison", 1420f, 860f, 1, AudioCue.GAMEPLAY_MUSIC, AudioCue.AMBIENT_PRISON_DRONE, isEscapeStage = true),
    SHROUDED_FOREST("shrouded_forest", 1620f, 980f, 2, AudioCue.GAMEPLAY_MUSIC, AudioCue.AMBIENT_FOREST_NIGHT, isForest = true),
    FROST_BRIDGE("frost_bridge", 1520f, 820f, 3, AudioCue.KAEL_MUSIC, AudioCue.AMBIENT_FROZEN_WIND),
    ROAD_OF_BANNERS("road_of_banners", 1640f, 900f, 4, AudioCue.ROYAL_ARMY_MUSIC, AudioCue.AMBIENT_RAIN_STORM, isEscapeStage = true),
    ROYAL_SIEGE("royal_siege", 1640f, 940f, 5, AudioCue.SERAPHINA_MUSIC, AudioCue.AMBIENT_FROZEN_WIND),
    CRYPT("shadow_sanctum", 1320f, 860f, 6, AudioCue.GAMEPLAY_MUSIC, AudioCue.AMBIENT_DARK_CRYPT),
    BLOOD_GATE("blood_gate", 1580f, 880f, 7, AudioCue.ROYAL_GENERAL_MUSIC, AudioCue.AMBIENT_RAIN_STORM),
    ROYAL_THRONE("royal_throne", 1560f, 920f, 8, AudioCue.DARIUS_MUSIC, AudioCue.AMBIENT_DARK_CRYPT),
    OATH_OF_FLAME("shadow_core_sanctuary", 1580f, 920f, 9, AudioCue.ADAM_MUSIC, AudioCue.AMBIENT_DARK_CRYPT),
    // Open-World Side Zones
    CITY_OF_ASH("city_of_ash", 1560f, 920f, 10, AudioCue.ROYAL_ARMY_MUSIC, AudioCue.AMBIENT_RAIN_STORM, isEscapeStage = true),
    DROWNED_MINES("drowned_mines", 1540f, 900f, 11, AudioCue.GAMEPLAY_MUSIC, AudioCue.AMBIENT_DROWNED_MINES);

    fun nextRegion(): GameRegion? = when (this) {
        PRISON -> SHROUDED_FOREST
        SHROUDED_FOREST -> FROST_BRIDGE
        FROST_BRIDGE -> ROAD_OF_BANNERS
        ROAD_OF_BANNERS -> ROYAL_SIEGE
        ROYAL_SIEGE -> CRYPT
        CRYPT -> BLOOD_GATE
        BLOOD_GATE -> ROYAL_THRONE
        ROYAL_THRONE -> OATH_OF_FLAME
        OATH_OF_FLAME -> null
        CITY_OF_ASH -> BLOOD_GATE
        DROWNED_MINES -> CRYPT
    }

    fun title(language: GameLanguage): String = when (this) {
        PRISON -> if (language == GameLanguage.AR) "الفصل 1: السجين" else "Ch 1: The Prisoner"
        SHROUDED_FOREST -> if (language == GameLanguage.AR) "الفصل 2: العالم المنسي" else "Ch 2: The Forgotten World"
        FROST_BRIDGE -> if (language == GameLanguage.AR) "الفصل 3: الخائن (كايل)" else "Ch 3: The Betrayer"
        ROAD_OF_BANNERS -> if (language == GameLanguage.AR) "الفصل 4: الأخت المظلمة (ليليث)" else "Ch 4: The Dark Sister"
        ROYAL_SIEGE -> if (language == GameLanguage.AR) "الفصل 5: الأخت المفقودة (سيرافينا)" else "Ch 5: The Lost Sister"
        CRYPT -> if (language == GameLanguage.AR) "الفصل 6: سر الدم" else "Ch 6: The Blood Secret"
        BLOOD_GATE -> if (language == GameLanguage.AR) "الفصل 7: جيش الملك" else "Ch 7: The King's Army"
        ROYAL_THRONE -> if (language == GameLanguage.AR) "الفصل 8: ملك الظلال (داريوس)" else "Ch 8: The Shadow King"
        OATH_OF_FLAME -> if (language == GameLanguage.AR) "الفصل 9: سيد الظلال" else "Ch 9: Lord of Shadow"
        CITY_OF_ASH -> if (language == GameLanguage.AR) "مهمة جانبية: القرية المنسية" else "Side: Forgotten Village"
        DROWNED_MINES -> if (language == GameLanguage.AR) "مهمة جانبية: الكهوف السفلية" else "Side: Underground Caves"
    }

    fun subtitle(language: GameLanguage): String = when (this) {
        PRISON -> if (language == GameLanguage.AR) "سجن آدم ومواجهة قائد السجن" else "Adam's Prison & The Prison Commander"
        SHROUDED_FOREST -> if (language == GameLanguage.AR) "غابة الظل، القرية المنسية، وحارس الغابة" else "Shadow Forest & The Forest Guardian"
        FROST_BRIDGE -> if (language == GameLanguage.AR) "القلعة المدمرة — مبارزة كايل وفتح اندفاع الظل" else "Ruined Royal Fortress — Kael (Shadow Dash)"
        ROAD_OF_BANNERS -> if (language == GameLanguage.AR) "برج السحر المظلم — ليليث وفتح نسخة الظل" else "Tower of Dark Magic — Lilith (Shadow Clone)"
        ROYAL_SIEGE -> if (language == GameLanguage.AR) "قصر الطيف — سيرافينا وفتح سرعة الطيف" else "The Phantom Palace — Seraphina (Phantom Speed)"
        CRYPT -> if (language == GameLanguage.AR) "معبد الظل القديم وحارس الظل القديم" else "Ancient Shadow Temple & Shadow Guardian"
        BLOOD_GATE -> if (language == GameLanguage.AR) "العاصمة الملكية ومواجهة القائد العام" else "Royal Capital & The Royal General"
        ROYAL_THRONE -> if (language == GameLanguage.AR) "قلعة داريوس ومواجهة ملك الظلال" else "Darius Castle & The Shadow King"
        OATH_OF_FLAME -> if (language == GameLanguage.AR) "حرم نواة الظل والتحول إلى سيد الظلال" else "Shadow Core Sanctuary & Transformation"
        CITY_OF_ASH -> if (language == GameLanguage.AR) "دوريات ملكية وأسرار القرية المنسية" else "Abandoned village patrols & royal records"
        DROWNED_MINES -> if (language == GameLanguage.AR) "أنفاق غارقة وكنوز السلالة القديمة" else "Flooded tunnels & royal bloodline relics"
    }

    fun defaultSpawn(): Vec2 = when (this) {
        PRISON -> Vec2(280f, 435f)
        CRYPT -> Vec2(160f, 430f)
        CITY_OF_ASH -> Vec2(150f, 460f)
        BLOOD_GATE -> Vec2(140f, 440f)
        SHROUDED_FOREST -> Vec2(150f, 490f)
        DROWNED_MINES -> Vec2(150f, 450f)
        FROST_BRIDGE -> Vec2(150f, 410f)
        OATH_OF_FLAME -> Vec2(150f, 460f)
        ROAD_OF_BANNERS -> Vec2(150f, 450f)
        ROYAL_SIEGE -> Vec2(150f, 470f)
        ROYAL_THRONE -> Vec2(150f, 460f)
    }
}

enum class EnemyArchetype(
    val speedMultiplier: Float,
    val baseDamage: Float,
    val attackRange: Float,
    val visualScale: Float,
    val isHeavy: Boolean = false,
    val isRanged: Boolean = false
) {
    PRISON_GUARD(1.0f, 22f, 52f, 1.0f),
    ELITE_GUARD(1.08f, 28f, 58f, 1.12f, isHeavy = true),
    ARCHER(0.92f, 18f, 185f, 0.94f, isRanged = true),
    SHADOW_BEAST(1.32f, 20f, 50f, 0.92f),
    UNDEAD_SENTINEL(0.90f, 24f, 54f, 1.04f),
    STONE_GOLEM(0.76f, 34f, 66f, 1.32f, isHeavy = true),
    FROST_KNIGHT(1.12f, 27f, 60f, 1.14f, isHeavy = true),
    THREE_HEADED_HOUND(1.42f, 26f, 56f, 1.08f),
    LICH_SORCERER(0.88f, 28f, 210f, 1.10f, isRanged = true),
    ROYAL_CAPTAIN(1.05f, 28f, 96f, 1.36f, isHeavy = true),
    BOSS_WARDEN(1.0f, 24f, 104f, 1.48f, isHeavy = true),
    BOSS_FOREST_ALPHA(1.22f, 26f, 102f, 1.45f, isHeavy = true),
    BOSS_KAEL(1.18f, 30f, 108f, 1.46f, isHeavy = true),
    BOSS_AZRAN(1.16f, 33f, 112f, 1.50f, isHeavy = true),
    BOSS_LILITH(1.32f, 29f, 106f, 1.38f, isHeavy = true),
    BOSS_SERAPHINA(1.22f, 31f, 110f, 1.42f, isHeavy = true),
    BOSS_DARIUS(1.24f, 34f, 114f, 1.56f, isHeavy = true),
    BOSS_SHADOW_DRAGON(1.10f, 36f, 145f, 1.85f, isHeavy = true, isRanged = true)
}

enum class BiomePropKind {
    TREE,
    CRYSTAL,
    ICE_SPIRE,
    BANNER,
    WATER_POOL,
    RUIN_PILLAR,
    BRAZIER_STATUE,
    LAVA_POOL,
    ASH_TREE,
    FOUNTAIN
}

data class BiomeProp(
    val kind: BiomePropKind,
    val x: Float,
    val y: Float,
    val scale: Float = 1.0f
)

enum class AudioCue {
    // Music themes (master MP3 soundtrack + legacy aliases)
    MENU_MUSIC,
    ADAM_MUSIC,
    ROYAL_ARMY_MUSIC,
    KAEL_MUSIC,
    ENDING_MUSIC,
    DARIUS_MUSIC,
    GAMEPLAY_MUSIC,
    ROYAL_GENERAL_MUSIC,
    SERAPHINA_MUSIC,
    PRISON_MUSIC,
    STEALTH_MUSIC,
    ESCAPE_MUSIC,
    COMBAT_MUSIC,
    BOSS_MUSIC,
    CRYPT_MUSIC,
    CLOAK_REVEAL_MUSIC,
    RESTORE_EXPLORATION_MUSIC,
    STOP_MUSIC,

    // 6 Ambient & weather beds
    AMBIENT_PRISON_DRONE,
    AMBIENT_RAIN_STORM,
    AMBIENT_DARK_CRYPT,
    AMBIENT_DROWNED_MINES,
    AMBIENT_FOREST_NIGHT,
    AMBIENT_FROZEN_WIND,
    AMBIENT_FOUNTAIN_WATER,

    // Combat, movement, environment, and UI SFX
    SFX_UI_SELECT,
    SFX_FOOTSTEP,
    SFX_FOOTSTEP_STONE,
    SFX_FOOTSTEP_GRASS,
    SFX_SWORD_SWING,
    SFX_SWORD_HIT,
    SFX_HEAVY_SWORD_HIT,
    SFX_ARMOR_HIT,
    SFX_PARRY_CLANG,
    SFX_SHADOW_MAGIC,
    SFX_SHADOW_EXPLOSION,
    SFX_KEY_PICKUP,
    SFX_LOCK_UNLOCK,
    SFX_DOOR_IRON_OPEN,
    SFX_DRAGON_ROAR,
    // New dedicated user-uploaded audio cues
    ADAM_DEATH_MUSIC,
    SFX_FOOTSTEP_WATER,
    SFX_SWORD_CLASH_IMPACT,
    SFX_OWL_HOOT,
    SFX_WOLF_HOWL
}

enum class GameScreenMode {
    MENU,
    OPENING_CINEMATIC,
    AUTO_ESCAPE,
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
    val energyPotions: Int = 2,
    val maxEnergyPotions: Int = 5,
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
    val shadowCloneUnlocked: Boolean = false,
    val phantomSpeedUnlocked: Boolean = false,
    val shadowCoreAbsorbed: Boolean = false,
    val equippedWeaponId: String = WeaponCatalog.STARTER_WEAPON_ID,
    val purchasedWeaponIds: Set<String> = setOf(WeaponCatalog.STARTER_WEAPON_ID),
    val weaponUpgrades: Map<String, Int> = emptyMap(),
    val equippedShieldId: String = EquipmentCatalog.STARTER_SHIELD_ID,
    val equippedArmorId: String = EquipmentCatalog.STARTER_ARMOR_ID,
    val purchasedEquipmentIds: Set<String> = setOf(EquipmentCatalog.STARTER_SHIELD_ID, EquipmentCatalog.STARTER_ARMOR_ID),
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
    val swordDrawProgress: Float = 0f, // 0 = sheathed on back, 1 = drawn in hand
    val swordDrawnTimer: Float = 0f,
    val swordDrawFlashTimer: Float = 0f,
    val jumpCooldown: Float = 0f,
    val landingSquash: Float = 0f,
    val deathSequenceTimer: Float = 0f,
    val deathCinematicTriggered: Boolean = false,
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
    val bossPhaseTwo: Boolean = false,
    val deathTimer: Float = 0f,
    val deathDuration: Float = 0f,
    val archetype: EnemyArchetype = if (isBoss) EnemyArchetype.BOSS_WARDEN else EnemyArchetype.PRISON_GUARD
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

data class CollectibleCoin(
    val id: String,
    val x: Float,
    val y: Float,
    val value: Int = 25,
    val collected: Boolean = false
)

data class FloorPuzzlePlate(
    val id: String,
    val x: Float,
    val y: Float,
    val activated: Boolean = false
)

data class CheckpointData(
    val saveSchemaVersion: Int = SAVE_SCHEMA_VERSION,
    val region: GameRegion = GameRegion.PRISON,
    val currentMissionId: String = "",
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
    val shadowCloneUnlocked: Boolean = false,
    val phantomSpeedUnlocked: Boolean = false,
    val shadowCoreAbsorbed: Boolean = false,
    val gameCompleted: Boolean = false,
    val level: Int = 1,
    val gold: Int = 160,
    val shadowShards: Int = 25,
    val potions: Int = 5,
    val energyPotions: Int = 2,
    val equippedWeaponId: String = WeaponCatalog.STARTER_WEAPON_ID,
    val purchasedWeaponIds: Set<String> = setOf(WeaponCatalog.STARTER_WEAPON_ID),
    val weaponUpgrades: Map<String, Int> = emptyMap(),
    val equippedShieldId: String = EquipmentCatalog.STARTER_SHIELD_ID,
    val equippedArmorId: String = EquipmentCatalog.STARTER_ARMOR_ID,
    val purchasedEquipmentIds: Set<String> = setOf(EquipmentCatalog.STARTER_SHIELD_ID, EquipmentCatalog.STARTER_ARMOR_ID),
    val defeatedBossIds: Set<String> = emptySet(),
    val completedMissionIds: Set<String> = emptySet(),
    val collectedItemIds: Set<String> = emptySet(),
    val collectedCoinIds: Set<String> = emptySet(),
    val claimedRewardIds: Set<String> = emptySet(),
    val openingCinematicWatched: Boolean = false,
    val hasSavedProgress: Boolean = false,
    val unlockedStages: Set<String> = setOf(GameRegion.PRISON.name)
) {
    companion object {
        const val SAVE_SCHEMA_VERSION = 2
    }
}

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
    val hudControlOverrides: String = "",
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
    val biomeProps: List<BiomeProp> = emptyList(),
    val metalFragmentPosition: Vec2? = null,
    val keyPosition: Vec2? = null,
    val gatePosition: Vec2? = null,
    val exitPosition: Vec2? = null,
    val evidencePosition: Vec2? = null,
    val evidenceRead: Boolean = false,
    val gateOpened: Boolean = false,
    val gateOpenProgress: Float = 0f,
    val bossEncounterActive: Boolean = false,
    val bossDefeated: Boolean = false,
    val bossTriggerX: Float = 815f,
    val seals: List<SealProp> = emptyList(),
    val collectibleCoins: List<CollectibleCoin> = emptyList(),
    val puzzlePlates: List<FloorPuzzlePlate> = emptyList(),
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
    val currentMissionId: String = "",
    val elapsedTime: Float = 0f,
    val cameraShake: Float = 0f,
    val checkpointFlashTimer: Float = 0f,
    val cloakRevealTimer: Float = 0f,
    val distractCooldown: Float = 0f,
    val distractCharges: Int = 4,
    val activeMusicCue: AudioCue = AudioCue.MENU_MUSIC,
    val activeAmbientCue: AudioCue = AudioCue.AMBIENT_PRISON_DRONE,
    val unlockedStages: Set<String> = setOf(GameRegion.PRISON.name),
    val defeatedBossIds: Set<String> = emptySet(),
    val completedMissionIds: Set<String> = emptySet(),
    val collectedItemIds: Set<String> = emptySet(),
    val collectedCoinIds: Set<String> = emptySet(),
    val claimedRewardIds: Set<String> = emptySet(),
    val gameCompleted: Boolean = false,
    val openingCinematicWatched: Boolean = false,
    val autoEscapeBeatIndex: Int = 0,
    val autoEscapeBeatTimer: Float = 0f,
    val pendingKeyCloseUp: Boolean = false
)

data class SimulationResult(
    val state: WorldState,
    val events: List<AudioCue> = emptyList(),
    val checkpointToSave: CheckpointData? = null
)

package com.lordofshadow.game.save

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.lordofshadow.core.common.GameLanguage
import com.lordofshadow.core.common.GraphicsQuality
import com.lordofshadow.game.gameplay.CheckpointData
import com.lordofshadow.game.gameplay.GameRegion
import com.lordofshadow.game.gameplay.GameSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.shadowDataStore by preferencesDataStore(name = "lord_of_shadow_store")

class CheckpointRepository(private val context: Context) {
    private object Keys {
        val HAS_SAVE = booleanPreferencesKey("has_save")
        val REGION = stringPreferencesKey("region")
        val PLAYER_X = floatPreferencesKey("player_x")
        val PLAYER_Y = floatPreferencesKey("player_y")
        val PLAYER_HEALTH = floatPreferencesKey("player_health")
        val METAL_FRAGMENT = booleanPreferencesKey("metal_fragment")
        val HAS_KEY = booleanPreferencesKey("has_key")
        val GATE_OPENED = booleanPreferencesKey("gate_opened")
        val EVIDENCE_READ = booleanPreferencesKey("evidence_read")
        val BOSS_DEFEATED = booleanPreferencesKey("boss_defeated")
        val SEALS = stringSetPreferencesKey("activated_seals")
        val HAS_CLOAK = booleanPreferencesKey("has_cloak")
        val DASH_UNLOCKED = booleanPreferencesKey("dash_unlocked")
        val LEVEL = intPreferencesKey("player_level")
        val GOLD = intPreferencesKey("player_gold")
        val SHARDS = intPreferencesKey("shadow_shards")
        val POTIONS = intPreferencesKey("player_potions")
        val ENERGY_POTIONS = intPreferencesKey("player_energy_potions")
        val SHADOW_CLONE = booleanPreferencesKey("shadow_clone_unlocked")
        val PHANTOM_SPEED = booleanPreferencesKey("phantom_speed_unlocked")
        val SHADOW_CORE = booleanPreferencesKey("shadow_core_absorbed")
        val EQUIPPED_WEAPON = stringPreferencesKey("equipped_weapon_id")
        val PURCHASED_WEAPONS = stringSetPreferencesKey("purchased_weapon_ids")
        val WEAPON_UPGRADES = stringPreferencesKey("weapon_upgrades_map")
        val EQUIPPED_SHIELD = stringPreferencesKey("equipped_shield_id")
        val EQUIPPED_ARMOR = stringPreferencesKey("equipped_armor_id")
        val PURCHASED_EQUIPMENT = stringSetPreferencesKey("purchased_equipment_ids")
        val DEFEATED_BOSSES = stringSetPreferencesKey("defeated_boss_ids")
        val COMPLETED_MISSIONS = stringSetPreferencesKey("completed_mission_ids")
        val COLLECTED_ITEMS = stringSetPreferencesKey("collected_item_ids")
        val SAVE_SCHEMA_VERSION = intPreferencesKey("save_schema_version")
        val CURRENT_MISSION_ID = stringPreferencesKey("current_mission_id")
        val COLLECTED_COIN_IDS = stringSetPreferencesKey("collected_coin_ids")
        val CLAIMED_REWARD_IDS = stringSetPreferencesKey("claimed_reward_ids")
        val GAME_COMPLETED = booleanPreferencesKey("game_completed")
        val OPENING_WATCHED = booleanPreferencesKey("opening_cinematic_watched")
        val UNLOCKED_STAGES = stringSetPreferencesKey("unlocked_stages")

        val AUTO_SAVE = booleanPreferencesKey("auto_save_enabled")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val COMBAT_ASSIST = booleanPreferencesKey("combat_assist_enabled")
        val SUBTITLES_ENABLED = booleanPreferencesKey("subtitles_enabled")
        val AUTO_CAMERA_FOLLOW = booleanPreferencesKey("auto_camera_follow")
        val UI_SCALE = floatPreferencesKey("ui_scale")

        val MUTE_ALL = booleanPreferencesKey("mute_all")
        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val ADAPTIVE_MUSIC_ENABLED = booleanPreferencesKey("adaptive_music_enabled")
        val COMBAT_SFX_ENABLED = booleanPreferencesKey("combat_sfx_enabled")
        val SWORD_SFX_ENABLED = booleanPreferencesKey("sword_sfx_enabled")
        val ENEMY_SFX_ENABLED = booleanPreferencesKey("enemy_sfx_enabled")
        val AMBIENCE_ENABLED = booleanPreferencesKey("ambience_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val UI_SFX_ENABLED = booleanPreferencesKey("ui_sfx_enabled")
        val DIALOGUE_ENABLED = booleanPreferencesKey("dialogue_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val ADAPTIVE_MUSIC_VOLUME = floatPreferencesKey("adaptive_music_volume")
        val COMBAT_SFX_VOLUME = floatPreferencesKey("combat_sfx_volume")
        val SWORD_SFX_VOLUME = floatPreferencesKey("sword_sfx_volume")
        val ENEMY_SFX_VOLUME = floatPreferencesKey("enemy_sfx_volume")
        val AMBIENCE_VOLUME = floatPreferencesKey("ambience_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val UI_SFX_VOLUME = floatPreferencesKey("ui_sfx_volume")
        val DIALOGUE_VOLUME = floatPreferencesKey("dialogue_volume")

        val QUALITY = stringPreferencesKey("quality")
        val RENDER_SCALE = floatPreferencesKey("render_scale")
        val SHADOW_QUALITY = intPreferencesKey("shadow_quality")
        val TEXTURE_QUALITY = intPreferencesKey("texture_quality")
        val ANTI_ALIASING = booleanPreferencesKey("anti_aliasing_enabled")
        val EFFECTS_ENABLED = booleanPreferencesKey("effects_enabled")
        val VIEW_DISTANCE = floatPreferencesKey("view_distance")
        val FPS_LIMIT = intPreferencesKey("fps_limit")

        val HUD_BUTTON_SCALE = floatPreferencesKey("hud_button_scale")
        val HUD_BUTTON_OPACITY = floatPreferencesKey("hud_button_opacity")
        val JOYSTICK_SIZE = floatPreferencesKey("joystick_size")
        val JOYSTICK_SENSITIVITY = floatPreferencesKey("joystick_sensitivity")
        val TOUCH_SENSITIVITY = floatPreferencesKey("touch_sensitivity")
        val CAMERA_SENSITIVITY = floatPreferencesKey("camera_sensitivity")
        val SHOW_ATTACK_BTN = booleanPreferencesKey("show_attack_btn")
        val SHOW_HEAVY_BTN = booleanPreferencesKey("show_heavy_btn")
        val SHOW_DODGE_BTN = booleanPreferencesKey("show_dodge_btn")
        val SHOW_BLOCK_BTN = booleanPreferencesKey("show_block_btn")
        val SHOW_JUMP_BTN = booleanPreferencesKey("show_jump_btn")
        val SHOW_SPRINT_BTN = booleanPreferencesKey("show_sprint_btn")
        val SHOW_SHADOW_BTN = booleanPreferencesKey("show_shadow_btn")
        val SHOW_INTERACT_BTN = booleanPreferencesKey("show_interact_btn")
        val HUD_LAYOUT_OFFSETS = stringPreferencesKey("hud_layout_offsets")
        val HUD_CONTROL_OVERRIDES = stringPreferencesKey("hud_control_overrides")

        val TARGET_LOCK = booleanPreferencesKey("target_lock_enabled")
        val DAMAGE_INDICATORS = booleanPreferencesKey("damage_indicators_enabled")
        val TUTORIAL_HINTS = booleanPreferencesKey("tutorial_hints_enabled")
        val AUTO_INTERACT = booleanPreferencesKey("auto_interact_enabled")

        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val NOTIFICATIONS_READ = booleanPreferencesKey("notifications_read")
        val DAILY_REWARD_DAY = longPreferencesKey("daily_reward_day")
        val LANGUAGE = stringPreferencesKey("language")
    }

    val checkpointFlow: Flow<CheckpointData> = context.shadowDataStore.data.map { prefs ->
        val regionName = prefs[Keys.REGION]
        val region = GameRegion.entries.firstOrNull { it.name == regionName } ?: GameRegion.PRISON
        val spawn = region.defaultSpawn()
        val storedUnlocked = prefs[Keys.UNLOCKED_STAGES] ?: setOf(GameRegion.PRISON.name)
        val storedVersion = (prefs[Keys.SAVE_SCHEMA_VERSION] ?: 1).coerceAtLeast(1)
        val rawX = prefs[Keys.PLAYER_X] ?: spawn.x
        val rawY = prefs[Keys.PLAYER_Y] ?: spawn.y
        val safeX = if (rawX.isFinite()) rawX.coerceIn(48f, region.worldWidth - 48f) else spawn.x
        val safeY = if (rawY.isFinite()) rawY.coerceIn(48f, region.worldHeight - 48f) else spawn.y
        val coreDone = prefs[Keys.SHADOW_CORE] ?: false
        CheckpointData(
            saveSchemaVersion = maxOf(storedVersion, CheckpointData.SAVE_SCHEMA_VERSION),
            region = region,
            currentMissionId = prefs[Keys.CURRENT_MISSION_ID] ?: "",
            playerX = safeX,
            playerY = safeY,
            playerHealth = (prefs[Keys.PLAYER_HEALTH] ?: 100f).coerceIn(1f, 100f),
            metalFragmentCollected = prefs[Keys.METAL_FRAGMENT] ?: false,
            hasKey = prefs[Keys.HAS_KEY] ?: false,
            gateOpened = prefs[Keys.GATE_OPENED] ?: false,
            evidenceRead = prefs[Keys.EVIDENCE_READ] ?: false,
            bossDefeated = prefs[Keys.BOSS_DEFEATED] ?: false,
            activatedSealIds = prefs[Keys.SEALS] ?: emptySet(),
            hasCloak = prefs[Keys.HAS_CLOAK] ?: false,
            dashUnlocked = prefs[Keys.DASH_UNLOCKED] ?: true,
            shadowCloneUnlocked = prefs[Keys.SHADOW_CLONE] ?: false,
            phantomSpeedUnlocked = prefs[Keys.PHANTOM_SPEED] ?: false,
            shadowCoreAbsorbed = coreDone,
            gameCompleted = (prefs[Keys.GAME_COMPLETED] ?: false) || coreDone,
            level = (prefs[Keys.LEVEL] ?: 1).coerceAtLeast(1),
            gold = (prefs[Keys.GOLD] ?: 160).coerceAtLeast(0),
            shadowShards = (prefs[Keys.SHARDS] ?: 25).coerceAtLeast(0),
            potions = (prefs[Keys.POTIONS] ?: 5).coerceIn(0, 5),
            energyPotions = (prefs[Keys.ENERGY_POTIONS] ?: 2).coerceIn(0, 5),
            equippedWeaponId = prefs[Keys.EQUIPPED_WEAPON] ?: "prisoner_blade",
            purchasedWeaponIds = (prefs[Keys.PURCHASED_WEAPONS] ?: setOf("prisoner_blade")) + "prisoner_blade",
            weaponUpgrades = decodeUpgrades(prefs[Keys.WEAPON_UPGRADES]),
            equippedShieldId = prefs[Keys.EQUIPPED_SHIELD] ?: "wood_buckler",
            equippedArmorId = prefs[Keys.EQUIPPED_ARMOR] ?: "prisoner_garb",
            purchasedEquipmentIds = (prefs[Keys.PURCHASED_EQUIPMENT] ?: setOf("wood_buckler", "prisoner_garb")) + setOf("wood_buckler", "prisoner_garb"),
            defeatedBossIds = prefs[Keys.DEFEATED_BOSSES] ?: emptySet(),
            completedMissionIds = prefs[Keys.COMPLETED_MISSIONS] ?: emptySet(),
            collectedItemIds = prefs[Keys.COLLECTED_ITEMS] ?: emptySet(),
            collectedCoinIds = prefs[Keys.COLLECTED_COIN_IDS] ?: emptySet(),
            claimedRewardIds = prefs[Keys.CLAIMED_REWARD_IDS] ?: emptySet(),
            openingCinematicWatched = prefs[Keys.OPENING_WATCHED] ?: false,
            hasSavedProgress = prefs[Keys.HAS_SAVE] ?: false,
            unlockedStages = storedUnlocked + GameRegion.PRISON.name + region.name
        )
    }

    val settingsFlow: Flow<GameSettings> = context.shadowDataStore.data.map { prefs ->
        val storedFps = prefs[Keys.FPS_LIMIT] ?: 60
        val clampedFps = if (storedFps in setOf(30, 45, 60, 90)) storedFps else 60
        GameSettings(
            autoSaveEnabled = prefs[Keys.AUTO_SAVE] ?: true,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            combatAssistEnabled = prefs[Keys.COMBAT_ASSIST] ?: true,
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            subtitlesEnabled = prefs[Keys.SUBTITLES_ENABLED] ?: true,
            autoCameraFollow = prefs[Keys.AUTO_CAMERA_FOLLOW] ?: true,
            uiScale = (prefs[Keys.UI_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            muteAll = prefs[Keys.MUTE_ALL] ?: false,
            masterVolume = (prefs[Keys.MASTER_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            adaptiveMusicEnabled = prefs[Keys.ADAPTIVE_MUSIC_ENABLED] ?: true,
            combatSfxEnabled = prefs[Keys.COMBAT_SFX_ENABLED] ?: true,
            swordSfxEnabled = prefs[Keys.SWORD_SFX_ENABLED] ?: true,
            enemySfxEnabled = prefs[Keys.ENEMY_SFX_ENABLED] ?: true,
            ambienceEnabled = prefs[Keys.AMBIENCE_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            uiSfxEnabled = prefs[Keys.UI_SFX_ENABLED] ?: true,
            dialogueEnabled = prefs[Keys.DIALOGUE_ENABLED] ?: true,
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.72f).coerceIn(0f, 1f),
            adaptiveMusicVolume = (prefs[Keys.ADAPTIVE_MUSIC_VOLUME] ?: 0.78f).coerceIn(0f, 1f),
            combatSfxVolume = (prefs[Keys.COMBAT_SFX_VOLUME] ?: 0.88f).coerceIn(0f, 1f),
            swordSfxVolume = (prefs[Keys.SWORD_SFX_VOLUME] ?: 0.90f).coerceIn(0f, 1f),
            enemySfxVolume = (prefs[Keys.ENEMY_SFX_VOLUME] ?: 0.80f).coerceIn(0f, 1f),
            ambienceVolume = (prefs[Keys.AMBIENCE_VOLUME] ?: 0.50f).coerceIn(0f, 1f),
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            uiSfxVolume = (prefs[Keys.UI_SFX_VOLUME] ?: 0.70f).coerceIn(0f, 1f),
            dialogueVolume = (prefs[Keys.DIALOGUE_VOLUME] ?: 0.90f).coerceIn(0f, 1f),
            quality = GraphicsQuality.entries.firstOrNull { it.name == prefs[Keys.QUALITY] } ?: GraphicsQuality.HIGH,
            renderScale = (prefs[Keys.RENDER_SCALE] ?: 1.0f).coerceIn(0.60f, 1.0f),
            shadowQuality = (prefs[Keys.SHADOW_QUALITY] ?: 2).coerceIn(0, 3),
            textureQuality = (prefs[Keys.TEXTURE_QUALITY] ?: 2).coerceIn(0, 2),
            antiAliasingEnabled = prefs[Keys.ANTI_ALIASING] ?: false,
            effectsEnabled = prefs[Keys.EFFECTS_ENABLED] ?: true,
            viewDistance = (prefs[Keys.VIEW_DISTANCE] ?: 1.0f).coerceIn(0.65f, 1.35f),
            frameRateLimit = clampedFps,
            hudButtonScale = (prefs[Keys.HUD_BUTTON_SCALE] ?: 1.0f).coerceIn(0.75f, 1.30f),
            hudButtonOpacity = (prefs[Keys.HUD_BUTTON_OPACITY] ?: 0.92f).coerceIn(0.35f, 1.0f),
            joystickSize = (prefs[Keys.JOYSTICK_SIZE] ?: 1.0f).coerceIn(0.75f, 1.35f),
            joystickSensitivity = (prefs[Keys.JOYSTICK_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 1.8f),
            touchSensitivity = (prefs[Keys.TOUCH_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 1.8f),
            cameraSensitivity = (prefs[Keys.CAMERA_SENSITIVITY] ?: 1.0f).coerceIn(0.4f, 2.0f),
            showAttackBtn = prefs[Keys.SHOW_ATTACK_BTN] ?: true,
            showHeavyAttackBtn = prefs[Keys.SHOW_HEAVY_BTN] ?: true,
            showDodgeBtn = prefs[Keys.SHOW_DODGE_BTN] ?: true,
            showBlockBtn = prefs[Keys.SHOW_BLOCK_BTN] ?: true,
            showJumpBtn = prefs[Keys.SHOW_JUMP_BTN] ?: true,
            showSprintBtn = prefs[Keys.SHOW_SPRINT_BTN] ?: true,
            showShadowBtn = prefs[Keys.SHOW_SHADOW_BTN] ?: true,
            showInteractBtn = prefs[Keys.SHOW_INTERACT_BTN] ?: true,
            hudLayoutOffsets = prefs[Keys.HUD_LAYOUT_OFFSETS] ?: "",
            hudControlOverrides = prefs[Keys.HUD_CONTROL_OVERRIDES] ?: "",
            targetLockEnabled = prefs[Keys.TARGET_LOCK] ?: true,
            damageIndicatorsEnabled = prefs[Keys.DAMAGE_INDICATORS] ?: true,
            tutorialHintsEnabled = prefs[Keys.TUTORIAL_HINTS] ?: true,
            autoInteractEnabled = prefs[Keys.AUTO_INTERACT] ?: false,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            notificationsRead = prefs[Keys.NOTIFICATIONS_READ] ?: false,
            dailyRewardClaimedEpochDay = prefs[Keys.DAILY_REWARD_DAY] ?: 0L,
            language = GameLanguage.entries.firstOrNull { it.name == prefs[Keys.LANGUAGE] } ?: GameLanguage.AR
        )
    }

    suspend fun loadCheckpoint(): CheckpointData = checkpointFlow.first()

    suspend fun saveCheckpoint(data: CheckpointData) {
        context.shadowDataStore.edit { prefs ->
            prefs[Keys.SAVE_SCHEMA_VERSION] = CheckpointData.SAVE_SCHEMA_VERSION
            prefs[Keys.HAS_SAVE] = true
            prefs[Keys.REGION] = data.region.name
            prefs[Keys.CURRENT_MISSION_ID] = data.currentMissionId
            prefs[Keys.PLAYER_X] = if (data.playerX.isFinite()) data.playerX.coerceIn(48f, data.region.worldWidth - 48f) else data.region.defaultSpawn().x
            prefs[Keys.PLAYER_Y] = if (data.playerY.isFinite()) data.playerY.coerceIn(48f, data.region.worldHeight - 48f) else data.region.defaultSpawn().y
            prefs[Keys.PLAYER_HEALTH] = data.playerHealth.coerceIn(1f, 100f)
            prefs[Keys.METAL_FRAGMENT] = data.metalFragmentCollected
            prefs[Keys.HAS_KEY] = data.hasKey
            prefs[Keys.GATE_OPENED] = data.gateOpened
            prefs[Keys.EVIDENCE_READ] = data.evidenceRead
            prefs[Keys.BOSS_DEFEATED] = data.bossDefeated
            prefs[Keys.SEALS] = data.activatedSealIds
            prefs[Keys.HAS_CLOAK] = data.hasCloak
            prefs[Keys.DASH_UNLOCKED] = data.dashUnlocked
            prefs[Keys.SHADOW_CLONE] = data.shadowCloneUnlocked
            prefs[Keys.PHANTOM_SPEED] = data.phantomSpeedUnlocked
            prefs[Keys.SHADOW_CORE] = data.shadowCoreAbsorbed
            prefs[Keys.GAME_COMPLETED] = data.gameCompleted || data.shadowCoreAbsorbed
            prefs[Keys.LEVEL] = data.level.coerceAtLeast(1)
            prefs[Keys.GOLD] = data.gold.coerceAtLeast(0)
            prefs[Keys.SHARDS] = data.shadowShards.coerceAtLeast(0)
            prefs[Keys.POTIONS] = data.potions.coerceIn(0, 5)
            prefs[Keys.ENERGY_POTIONS] = data.energyPotions.coerceIn(0, 5)
            prefs[Keys.EQUIPPED_WEAPON] = data.equippedWeaponId
            prefs[Keys.PURCHASED_WEAPONS] = data.purchasedWeaponIds + "prisoner_blade"
            prefs[Keys.WEAPON_UPGRADES] = encodeUpgrades(data.weaponUpgrades)
            prefs[Keys.EQUIPPED_SHIELD] = data.equippedShieldId
            prefs[Keys.EQUIPPED_ARMOR] = data.equippedArmorId
            prefs[Keys.PURCHASED_EQUIPMENT] = data.purchasedEquipmentIds + setOf("wood_buckler", "prisoner_garb")
            prefs[Keys.DEFEATED_BOSSES] = data.defeatedBossIds
            prefs[Keys.COMPLETED_MISSIONS] = data.completedMissionIds
            prefs[Keys.COLLECTED_ITEMS] = data.collectedItemIds
            prefs[Keys.COLLECTED_COIN_IDS] = data.collectedCoinIds
            prefs[Keys.CLAIMED_REWARD_IDS] = data.claimedRewardIds
            prefs[Keys.OPENING_WATCHED] = data.openingCinematicWatched
            prefs[Keys.UNLOCKED_STAGES] = data.unlockedStages + GameRegion.PRISON.name + data.region.name
        }
    }

    suspend fun clearCheckpoint() {
        context.shadowDataStore.edit { prefs ->
            prefs[Keys.HAS_SAVE] = false
            prefs.remove(Keys.REGION)
            prefs.remove(Keys.PLAYER_X)
            prefs.remove(Keys.PLAYER_Y)
            prefs.remove(Keys.PLAYER_HEALTH)
            prefs.remove(Keys.METAL_FRAGMENT)
            prefs.remove(Keys.HAS_KEY)
            prefs.remove(Keys.GATE_OPENED)
            prefs.remove(Keys.EVIDENCE_READ)
            prefs.remove(Keys.BOSS_DEFEATED)
            prefs.remove(Keys.SEALS)
            prefs.remove(Keys.HAS_CLOAK)
            prefs.remove(Keys.DASH_UNLOCKED)
            prefs.remove(Keys.SHADOW_CLONE)
            prefs.remove(Keys.PHANTOM_SPEED)
            prefs.remove(Keys.SHADOW_CORE)
            prefs.remove(Keys.LEVEL)
            prefs.remove(Keys.GOLD)
            prefs.remove(Keys.SHARDS)
            prefs.remove(Keys.POTIONS)
            prefs.remove(Keys.ENERGY_POTIONS)
            prefs.remove(Keys.EQUIPPED_WEAPON)
            prefs.remove(Keys.PURCHASED_WEAPONS)
            prefs.remove(Keys.WEAPON_UPGRADES)
            prefs.remove(Keys.DEFEATED_BOSSES)
            prefs.remove(Keys.COMPLETED_MISSIONS)
            prefs.remove(Keys.COLLECTED_ITEMS)
            prefs.remove(Keys.COLLECTED_COIN_IDS)
            prefs.remove(Keys.CLAIMED_REWARD_IDS)
            prefs.remove(Keys.CURRENT_MISSION_ID)
            prefs.remove(Keys.GAME_COMPLETED)
            prefs.remove(Keys.UNLOCKED_STAGES)
        }
    }

    private fun encodeUpgrades(map: Map<String, Int>): String =
        map.entries.joinToString(",") { "${it.key}:${it.value}" }

    private fun decodeUpgrades(raw: String?): Map<String, Int> {
        if (raw.isNullOrBlank()) return emptyMap()
        return raw.split(",").mapNotNull { part ->
            val idx = part.indexOf(':')
            if (idx <= 0) return@mapNotNull null
            val k = part.substring(0, idx)
            val v = part.substring(idx + 1).toIntOrNull() ?: return@mapNotNull null
            k to v.coerceIn(0, 5)
        }.toMap()
    }

    suspend fun saveSettings(settings: GameSettings) {
        val safeFps = if (settings.frameRateLimit in setOf(30, 45, 60, 90)) settings.frameRateLimit else 60
        context.shadowDataStore.edit { prefs ->
            prefs[Keys.AUTO_SAVE] = settings.autoSaveEnabled
            prefs[Keys.NOTIFICATIONS_ENABLED] = settings.notificationsEnabled
            prefs[Keys.COMBAT_ASSIST] = settings.combatAssistEnabled
            prefs[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
            prefs[Keys.SUBTITLES_ENABLED] = settings.subtitlesEnabled
            prefs[Keys.AUTO_CAMERA_FOLLOW] = settings.autoCameraFollow
            prefs[Keys.UI_SCALE] = settings.uiScale.coerceIn(0.85f, 1.25f)
            prefs[Keys.MUTE_ALL] = settings.muteAll
            prefs[Keys.MASTER_VOLUME] = settings.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.MUSIC_ENABLED] = settings.musicEnabled
            prefs[Keys.ADAPTIVE_MUSIC_ENABLED] = settings.adaptiveMusicEnabled
            prefs[Keys.COMBAT_SFX_ENABLED] = settings.combatSfxEnabled
            prefs[Keys.SWORD_SFX_ENABLED] = settings.swordSfxEnabled
            prefs[Keys.ENEMY_SFX_ENABLED] = settings.enemySfxEnabled
            prefs[Keys.AMBIENCE_ENABLED] = settings.ambienceEnabled
            prefs[Keys.SFX_ENABLED] = settings.sfxEnabled
            prefs[Keys.UI_SFX_ENABLED] = settings.uiSfxEnabled
            prefs[Keys.DIALOGUE_ENABLED] = settings.dialogueEnabled
            prefs[Keys.MUSIC_VOLUME] = settings.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.ADAPTIVE_MUSIC_VOLUME] = settings.adaptiveMusicVolume.coerceIn(0f, 1f)
            prefs[Keys.COMBAT_SFX_VOLUME] = settings.combatSfxVolume.coerceIn(0f, 1f)
            prefs[Keys.SWORD_SFX_VOLUME] = settings.swordSfxVolume.coerceIn(0f, 1f)
            prefs[Keys.ENEMY_SFX_VOLUME] = settings.enemySfxVolume.coerceIn(0f, 1f)
            prefs[Keys.AMBIENCE_VOLUME] = settings.ambienceVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOLUME] = settings.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.UI_SFX_VOLUME] = settings.uiSfxVolume.coerceIn(0f, 1f)
            prefs[Keys.DIALOGUE_VOLUME] = settings.dialogueVolume.coerceIn(0f, 1f)
            prefs[Keys.QUALITY] = settings.quality.name
            prefs[Keys.RENDER_SCALE] = settings.renderScale.coerceIn(0.60f, 1.0f)
            prefs[Keys.SHADOW_QUALITY] = settings.shadowQuality.coerceIn(0, 3)
            prefs[Keys.TEXTURE_QUALITY] = settings.textureQuality.coerceIn(0, 2)
            prefs[Keys.ANTI_ALIASING] = settings.antiAliasingEnabled
            prefs[Keys.EFFECTS_ENABLED] = settings.effectsEnabled
            prefs[Keys.VIEW_DISTANCE] = settings.viewDistance.coerceIn(0.65f, 1.35f)
            prefs[Keys.FPS_LIMIT] = safeFps
            prefs[Keys.HUD_BUTTON_SCALE] = settings.hudButtonScale.coerceIn(0.75f, 1.30f)
            prefs[Keys.HUD_BUTTON_OPACITY] = settings.hudButtonOpacity.coerceIn(0.35f, 1.0f)
            prefs[Keys.JOYSTICK_SIZE] = settings.joystickSize.coerceIn(0.75f, 1.35f)
            prefs[Keys.JOYSTICK_SENSITIVITY] = settings.joystickSensitivity.coerceIn(0.5f, 1.8f)
            prefs[Keys.TOUCH_SENSITIVITY] = settings.touchSensitivity.coerceIn(0.5f, 1.8f)
            prefs[Keys.CAMERA_SENSITIVITY] = settings.cameraSensitivity.coerceIn(0.4f, 2.0f)
            prefs[Keys.SHOW_ATTACK_BTN] = settings.showAttackBtn
            prefs[Keys.SHOW_HEAVY_BTN] = settings.showHeavyAttackBtn
            prefs[Keys.SHOW_DODGE_BTN] = settings.showDodgeBtn
            prefs[Keys.SHOW_BLOCK_BTN] = settings.showBlockBtn
            prefs[Keys.SHOW_JUMP_BTN] = settings.showJumpBtn
            prefs[Keys.SHOW_SPRINT_BTN] = settings.showSprintBtn
            prefs[Keys.SHOW_SHADOW_BTN] = settings.showShadowBtn
            prefs[Keys.SHOW_INTERACT_BTN] = settings.showInteractBtn
            prefs[Keys.HUD_LAYOUT_OFFSETS] = settings.hudLayoutOffsets
            prefs[Keys.HUD_CONTROL_OVERRIDES] = settings.hudControlOverrides
            prefs[Keys.TARGET_LOCK] = settings.targetLockEnabled
            prefs[Keys.DAMAGE_INDICATORS] = settings.damageIndicatorsEnabled
            prefs[Keys.TUTORIAL_HINTS] = settings.tutorialHintsEnabled
            prefs[Keys.AUTO_INTERACT] = settings.autoInteractEnabled
            prefs[Keys.REDUCED_MOTION] = settings.reducedMotion
            prefs[Keys.NOTIFICATIONS_READ] = settings.notificationsRead
            prefs[Keys.DAILY_REWARD_DAY] = settings.dailyRewardClaimedEpochDay
            prefs[Keys.LANGUAGE] = settings.language.name
        }
    }
}

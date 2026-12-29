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

        val MASTER_VOLUME = floatPreferencesKey("master_volume")
        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val AMBIENCE_ENABLED = booleanPreferencesKey("ambience_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
        val DIALOGUE_ENABLED = booleanPreferencesKey("dialogue_enabled")
        val MUSIC_VOLUME = floatPreferencesKey("music_volume")
        val AMBIENCE_VOLUME = floatPreferencesKey("ambience_volume")
        val SFX_VOLUME = floatPreferencesKey("sfx_volume")
        val DIALOGUE_VOLUME = floatPreferencesKey("dialogue_volume")
        val RENDER_SCALE = floatPreferencesKey("render_scale")
        val EFFECTS_ENABLED = booleanPreferencesKey("effects_enabled")
        val FPS_LIMIT = intPreferencesKey("fps_limit")
        val HUD_BUTTON_SCALE = floatPreferencesKey("hud_button_scale")
        val HUD_BUTTON_OPACITY = floatPreferencesKey("hud_button_opacity")
        val TOUCH_SENSITIVITY = floatPreferencesKey("touch_sensitivity")
        val CAMERA_SENSITIVITY = floatPreferencesKey("camera_sensitivity")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val NOTIFICATIONS_READ = booleanPreferencesKey("notifications_read")
        val DAILY_REWARD_DAY = longPreferencesKey("daily_reward_day")
        val QUALITY = stringPreferencesKey("quality")
        val LANGUAGE = stringPreferencesKey("language")
    }

    val checkpointFlow: Flow<CheckpointData> = context.shadowDataStore.data.map { prefs ->
        val regionName = prefs[Keys.REGION]
        val region = GameRegion.entries.firstOrNull { it.name == regionName } ?: GameRegion.PRISON
        CheckpointData(
            region = region,
            playerX = prefs[Keys.PLAYER_X] ?: if (region == GameRegion.PRISON) 165f else 160f,
            playerY = prefs[Keys.PLAYER_Y] ?: if (region == GameRegion.PRISON) 690f else 430f,
            playerHealth = (prefs[Keys.PLAYER_HEALTH] ?: 100f).coerceIn(1f, 100f),
            metalFragmentCollected = prefs[Keys.METAL_FRAGMENT] ?: false,
            hasKey = prefs[Keys.HAS_KEY] ?: false,
            gateOpened = prefs[Keys.GATE_OPENED] ?: false,
            evidenceRead = prefs[Keys.EVIDENCE_READ] ?: false,
            bossDefeated = prefs[Keys.BOSS_DEFEATED] ?: false,
            activatedSealIds = prefs[Keys.SEALS] ?: emptySet(),
            hasCloak = prefs[Keys.HAS_CLOAK] ?: false,
            dashUnlocked = prefs[Keys.DASH_UNLOCKED] ?: true,
            level = (prefs[Keys.LEVEL] ?: 1).coerceAtLeast(1),
            gold = (prefs[Keys.GOLD] ?: 120).coerceAtLeast(0),
            shadowShards = (prefs[Keys.SHARDS] ?: 25).coerceAtLeast(0),
            potions = (prefs[Keys.POTIONS] ?: 5).coerceIn(0, 5),
            hasSavedProgress = prefs[Keys.HAS_SAVE] ?: false
        )
    }

    val settingsFlow: Flow<GameSettings> = context.shadowDataStore.data.map { prefs ->
        GameSettings(
            masterVolume = (prefs[Keys.MASTER_VOLUME] ?: 1.0f).coerceIn(0f, 1f),
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            ambienceEnabled = prefs[Keys.AMBIENCE_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
            dialogueEnabled = prefs[Keys.DIALOGUE_ENABLED] ?: true,
            musicVolume = (prefs[Keys.MUSIC_VOLUME] ?: 0.72f).coerceIn(0f, 1f),
            ambienceVolume = (prefs[Keys.AMBIENCE_VOLUME] ?: 0.50f).coerceIn(0f, 1f),
            sfxVolume = (prefs[Keys.SFX_VOLUME] ?: 0.85f).coerceIn(0f, 1f),
            dialogueVolume = (prefs[Keys.DIALOGUE_VOLUME] ?: 0.90f).coerceIn(0f, 1f),
            renderScale = (prefs[Keys.RENDER_SCALE] ?: 1.0f).coerceIn(0.65f, 1.0f),
            effectsEnabled = prefs[Keys.EFFECTS_ENABLED] ?: true,
            frameRateLimit = if ((prefs[Keys.FPS_LIMIT] ?: 60) == 30) 30 else 60,
            hudButtonScale = (prefs[Keys.HUD_BUTTON_SCALE] ?: 1.0f).coerceIn(0.85f, 1.25f),
            hudButtonOpacity = (prefs[Keys.HUD_BUTTON_OPACITY] ?: 0.92f).coerceIn(0.45f, 1.0f),
            touchSensitivity = (prefs[Keys.TOUCH_SENSITIVITY] ?: 1.0f).coerceIn(0.5f, 1.8f),
            cameraSensitivity = (prefs[Keys.CAMERA_SENSITIVITY] ?: 1.0f).coerceIn(0.4f, 2.0f),
            vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            notificationsRead = prefs[Keys.NOTIFICATIONS_READ] ?: false,
            dailyRewardClaimedEpochDay = prefs[Keys.DAILY_REWARD_DAY] ?: 0L,
            quality = GraphicsQuality.entries.firstOrNull { it.name == prefs[Keys.QUALITY] } ?: GraphicsQuality.HIGH,
            language = GameLanguage.entries.firstOrNull { it.name == prefs[Keys.LANGUAGE] } ?: GameLanguage.AR
        )
    }

    suspend fun loadCheckpoint(): CheckpointData = checkpointFlow.first()

    suspend fun saveCheckpoint(data: CheckpointData) {
        context.shadowDataStore.edit { prefs ->
            prefs[Keys.HAS_SAVE] = true
            prefs[Keys.REGION] = data.region.name
            prefs[Keys.PLAYER_X] = data.playerX
            prefs[Keys.PLAYER_Y] = data.playerY
            prefs[Keys.PLAYER_HEALTH] = data.playerHealth.coerceIn(1f, 100f)
            prefs[Keys.METAL_FRAGMENT] = data.metalFragmentCollected
            prefs[Keys.HAS_KEY] = data.hasKey
            prefs[Keys.GATE_OPENED] = data.gateOpened
            prefs[Keys.EVIDENCE_READ] = data.evidenceRead
            prefs[Keys.BOSS_DEFEATED] = data.bossDefeated
            prefs[Keys.SEALS] = data.activatedSealIds
            prefs[Keys.HAS_CLOAK] = data.hasCloak
            prefs[Keys.DASH_UNLOCKED] = data.dashUnlocked
            prefs[Keys.LEVEL] = data.level
            prefs[Keys.GOLD] = data.gold
            prefs[Keys.SHARDS] = data.shadowShards
            prefs[Keys.POTIONS] = data.potions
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
            prefs.remove(Keys.LEVEL)
            prefs.remove(Keys.GOLD)
            prefs.remove(Keys.SHARDS)
            prefs.remove(Keys.POTIONS)
        }
    }

    suspend fun saveSettings(settings: GameSettings) {
        context.shadowDataStore.edit { prefs ->
            prefs[Keys.MASTER_VOLUME] = settings.masterVolume.coerceIn(0f, 1f)
            prefs[Keys.MUSIC_ENABLED] = settings.musicEnabled
            prefs[Keys.AMBIENCE_ENABLED] = settings.ambienceEnabled
            prefs[Keys.SFX_ENABLED] = settings.sfxEnabled
            prefs[Keys.DIALOGUE_ENABLED] = settings.dialogueEnabled
            prefs[Keys.MUSIC_VOLUME] = settings.musicVolume.coerceIn(0f, 1f)
            prefs[Keys.AMBIENCE_VOLUME] = settings.ambienceVolume.coerceIn(0f, 1f)
            prefs[Keys.SFX_VOLUME] = settings.sfxVolume.coerceIn(0f, 1f)
            prefs[Keys.DIALOGUE_VOLUME] = settings.dialogueVolume.coerceIn(0f, 1f)
            prefs[Keys.RENDER_SCALE] = settings.renderScale.coerceIn(0.65f, 1.0f)
            prefs[Keys.EFFECTS_ENABLED] = settings.effectsEnabled
            prefs[Keys.FPS_LIMIT] = if (settings.frameRateLimit == 30) 30 else 60
            prefs[Keys.HUD_BUTTON_SCALE] = settings.hudButtonScale.coerceIn(0.85f, 1.25f)
            prefs[Keys.HUD_BUTTON_OPACITY] = settings.hudButtonOpacity.coerceIn(0.45f, 1.0f)
            prefs[Keys.TOUCH_SENSITIVITY] = settings.touchSensitivity.coerceIn(0.5f, 1.8f)
            prefs[Keys.CAMERA_SENSITIVITY] = settings.cameraSensitivity.coerceIn(0.4f, 2.0f)
            prefs[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
            prefs[Keys.REDUCED_MOTION] = settings.reducedMotion
            prefs[Keys.NOTIFICATIONS_READ] = settings.notificationsRead
            prefs[Keys.DAILY_REWARD_DAY] = settings.dailyRewardClaimedEpochDay
            prefs[Keys.QUALITY] = settings.quality.name
            prefs[Keys.LANGUAGE] = settings.language.name
        }
    }
}

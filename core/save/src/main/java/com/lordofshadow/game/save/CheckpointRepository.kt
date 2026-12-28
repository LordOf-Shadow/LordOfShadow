package com.lordofshadow.game.save

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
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
        val HAS_KEY = booleanPreferencesKey("has_key")
        val GATE_OPENED = booleanPreferencesKey("gate_opened")
        val EVIDENCE_READ = booleanPreferencesKey("evidence_read")
        val BOSS_DEFEATED = booleanPreferencesKey("boss_defeated")
        val SEALS = stringSetPreferencesKey("activated_seals")
        val HAS_CLOAK = booleanPreferencesKey("has_cloak")
        val DASH_UNLOCKED = booleanPreferencesKey("dash_unlocked")

        val MUSIC_ENABLED = booleanPreferencesKey("music_enabled")
        val AMBIENCE_ENABLED = booleanPreferencesKey("ambience_enabled")
        val SFX_ENABLED = booleanPreferencesKey("sfx_enabled")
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
            hasKey = prefs[Keys.HAS_KEY] ?: false,
            gateOpened = prefs[Keys.GATE_OPENED] ?: false,
            evidenceRead = prefs[Keys.EVIDENCE_READ] ?: false,
            bossDefeated = prefs[Keys.BOSS_DEFEATED] ?: false,
            activatedSealIds = prefs[Keys.SEALS] ?: emptySet(),
            hasCloak = prefs[Keys.HAS_CLOAK] ?: false,
            dashUnlocked = prefs[Keys.DASH_UNLOCKED] ?: false,
            hasSavedProgress = prefs[Keys.HAS_SAVE] ?: false
        )
    }

    val settingsFlow: Flow<GameSettings> = context.shadowDataStore.data.map { prefs ->
        GameSettings(
            musicEnabled = prefs[Keys.MUSIC_ENABLED] ?: true,
            ambienceEnabled = prefs[Keys.AMBIENCE_ENABLED] ?: true,
            sfxEnabled = prefs[Keys.SFX_ENABLED] ?: true,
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
            prefs[Keys.HAS_KEY] = data.hasKey
            prefs[Keys.GATE_OPENED] = data.gateOpened
            prefs[Keys.EVIDENCE_READ] = data.evidenceRead
            prefs[Keys.BOSS_DEFEATED] = data.bossDefeated
            prefs[Keys.SEALS] = data.activatedSealIds
            prefs[Keys.HAS_CLOAK] = data.hasCloak
            prefs[Keys.DASH_UNLOCKED] = data.dashUnlocked
        }
    }

    suspend fun clearCheckpoint() {
        context.shadowDataStore.edit { prefs ->
            prefs[Keys.HAS_SAVE] = false
            prefs.remove(Keys.REGION)
            prefs.remove(Keys.PLAYER_X)
            prefs.remove(Keys.PLAYER_Y)
            prefs.remove(Keys.HAS_KEY)
            prefs.remove(Keys.GATE_OPENED)
            prefs.remove(Keys.EVIDENCE_READ)
            prefs.remove(Keys.BOSS_DEFEATED)
            prefs.remove(Keys.SEALS)
            prefs.remove(Keys.HAS_CLOAK)
            prefs.remove(Keys.DASH_UNLOCKED)
        }
    }

    suspend fun saveSettings(settings: GameSettings) {
        context.shadowDataStore.edit { prefs ->
            prefs[Keys.MUSIC_ENABLED] = settings.musicEnabled
            prefs[Keys.AMBIENCE_ENABLED] = settings.ambienceEnabled
            prefs[Keys.SFX_ENABLED] = settings.sfxEnabled
            prefs[Keys.QUALITY] = settings.quality.name
            prefs[Keys.LANGUAGE] = settings.language.name
        }
    }
}

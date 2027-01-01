package com.lordofshadow.game

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.lordofshadow.feature.gameplay.LordOfShadowGameRoot
import com.lordofshadow.game.audio.AmbientTrack
import com.lordofshadow.game.audio.MusicPriority
import com.lordofshadow.game.audio.MusicTrack
import com.lordofshadow.game.audio.SfxEffect
import com.lordofshadow.game.audio.ShadowAudioController
import com.lordofshadow.game.audio.SoundCatalog
import com.lordofshadow.game.gameplay.AudioCue
import com.lordofshadow.game.gameplay.CheckpointData
import com.lordofshadow.game.gameplay.GameSettings
import com.lordofshadow.game.save.CheckpointRepository
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var audioController: ShadowAudioController
    private lateinit var checkpointRepository: CheckpointRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        hideSystemBars()

        checkpointRepository = CheckpointRepository(applicationContext)

        // All 30 bundled WAV assets mapped across music (8), ambient weather (7), and SFX (15)
        audioController = ShadowAudioController(
            context = applicationContext,
            catalog = SoundCatalog(
                musicRes = mapOf(
                    MusicTrack.MENU to R.raw.crown_of_fallen_kings,
                    MusicTrack.ADAM to R.raw.adim,
                    MusicTrack.ROYAL_ARMY to R.raw.beneath_the_black_standard,
                    MusicTrack.KAEL to R.raw.brothers_music,
                    MusicTrack.ENDING to R.raw.end_play,
                    MusicTrack.DARIUS to R.raw.fathers_music,
                    MusicTrack.GAMEPLAY to R.raw.play_in_game,
                    MusicTrack.ROYAL_GENERAL to R.raw.royal_general,
                    MusicTrack.SERAPHINA to R.raw.seraphina_sister,
                    MusicTrack.ADAM_DEATH to R.raw.music_fall_adam,
                    // Legacy cues seamlessly routed to the new master MP3 tracks
                    MusicTrack.PRISON to R.raw.beneath_the_black_standard,
                    MusicTrack.STEALTH to R.raw.play_in_game,
                    MusicTrack.ESCAPE to R.raw.beneath_the_black_standard,
                    MusicTrack.COMBAT to R.raw.play_in_game,
                    MusicTrack.BOSS to R.raw.fathers_music,
                    MusicTrack.CRYPT to R.raw.play_in_game,
                    MusicTrack.CLOAK_REVEAL to R.raw.adim
                ),
                ambientRes = mapOf(
                    AmbientTrack.PRISON_DRONE to R.raw.prison_drone,
                    AmbientTrack.RAIN_STORM to R.raw.rain_storm,
                    AmbientTrack.DARK_CRYPT to R.raw.dark_ambient,
                    AmbientTrack.DROWNED_MINES to R.raw.drowned_mines,
                    AmbientTrack.FOREST_NIGHT to R.raw.forest_night,
                    AmbientTrack.FROZEN_WIND to R.raw.frozen_wind,
                    AmbientTrack.FOUNTAIN_WATER to R.raw.fountain_water
                ),
                sfxRes = mapOf(
                    SfxEffect.UI_SELECT to R.raw.ui_select,
                    SfxEffect.FOOTSTEP to R.raw.footstep,
                    SfxEffect.FOOTSTEP_STONE to R.raw.footstep_stone,
                    SfxEffect.FOOTSTEP_GRASS to R.raw.footstep_grass,
                    SfxEffect.FOOTSTEP_WATER to R.raw.footstep_water,
                    SfxEffect.SWORD_SWING to R.raw.sword_swing,
                    SfxEffect.SWORD_HIT to R.raw.sword_hit,
                    SfxEffect.HEAVY_SWORD_HIT to R.raw.heavy_sword_hit,
                    SfxEffect.SWORD_CLASH_IMPACT to R.raw.saifs_voice,
                    SfxEffect.ARMOR_HIT to R.raw.armor_hit,
                    SfxEffect.PARRY_CLANG to R.raw.parry_clang,
                    SfxEffect.SHADOW_MAGIC to R.raw.shadow_magic,
                    SfxEffect.SHADOW_EXPLOSION to R.raw.shadow_explosion,
                    SfxEffect.KEY_PICKUP to R.raw.key_pickup,
                    SfxEffect.LOCK_UNLOCK to R.raw.lock_unlock,
                    SfxEffect.DOOR_IRON_OPEN to R.raw.opening_a_prison_door,
                    SfxEffect.DRAGON_ROAR to R.raw.dragon_roar,
                    SfxEffect.OWL_HOOT to R.raw.owl_ambience,
                    SfxEffect.WOLF_HOWL to R.raw.wolf_sound
                ),
                fireLoopResId = R.raw.sound_of_fire,
                fountainLoopResId = R.raw.sound_of_a_fountain,
                enemyFootstepsLoopResId = R.raw.enemy_footsteps,
                windLoopResId = R.raw.sound_of_the_wind,
                nightLoopResId = R.raw.voice_of_the_night,
                voiceRes = mapOf(
                    "vo_adam_01" to R.raw.vo_adam_01,
                    "vo_adam_02" to R.raw.vo_adam_02,
                    "vo_adam_03" to R.raw.vo_adam_03,
                    "vo_adam_04" to R.raw.vo_adam_04,
                    "vo_adam_05" to R.raw.vo_adam_05,
                    "vo_adam_06" to R.raw.vo_adam_06,
                    "vo_adam_07" to R.raw.vo_adam_07,
                    "vo_adam_08" to R.raw.vo_adam_08,
                    "vo_adam_09" to R.raw.vo_adam_09,
                    "vo_adam_10" to R.raw.vo_adam_10,
                    "vo_adam_11" to R.raw.vo_adam_11,
                    "vo_adam_12" to R.raw.vo_adam_12,
                    "vo_adam_13" to R.raw.vo_adam_13,
                    "vo_adam_14" to R.raw.vo_adam_14,
                    "vo_adam_15" to R.raw.vo_adam_15,
                    "vo_adam_16" to R.raw.vo_adam_16,
                    "vo_adam_17" to R.raw.vo_adam_17,
                    "vo_adam_18" to R.raw.vo_adam_18,
                    "vo_adam_19" to R.raw.vo_adam_19,
                    "vo_adam_20" to R.raw.vo_adam_20,
                    "vo_darius_01" to R.raw.vo_darius_01,
                    "vo_darius_02" to R.raw.vo_darius_02,
                    "vo_darius_03" to R.raw.vo_darius_03,
                    "vo_darius_04" to R.raw.vo_darius_04,
                    "vo_darius_05" to R.raw.vo_darius_05,
                    "vo_darius_06" to R.raw.vo_darius_06,
                    "vo_kael_01" to R.raw.vo_kael_01,
                    "vo_kael_02" to R.raw.vo_kael_02,
                    "vo_kael_03" to R.raw.vo_kael_03,
                    "vo_kael_04" to R.raw.vo_kael_04,
                    "vo_lilith_01" to R.raw.vo_lilith_01,
                    "vo_lilith_02" to R.raw.vo_lilith_02,
                    "vo_lilith_03" to R.raw.vo_lilith_03,
                    "vo_lilith_04" to R.raw.vo_lilith_04,
                    "vo_seraphina_01" to R.raw.vo_seraphina_01,
                    "vo_seraphina_02" to R.raw.vo_seraphina_02,
                    "vo_seraphina_03" to R.raw.vo_seraphina_03,
                    "vo_seraphina_04" to R.raw.vo_seraphina_04,
                    "vo_guard_01" to R.raw.vo_guard_01,
                    "vo_guard_02" to R.raw.vo_guard_02,
                    "vo_guard_03" to R.raw.vo_guard_03,
                    "vo_echo_01" to R.raw.vo_echo_01,
                    "vo_echo_02" to R.raw.vo_echo_02,
                    "vo_echo_03" to R.raw.vo_echo_03,
                    "vo_echo_04" to R.raw.vo_echo_04,
                    "vo_echo_05" to R.raw.vo_echo_05,
                    "vo_echo_07" to R.raw.vo_echo_07,
                    "vo_echo_08" to R.raw.vo_echo_08,
                    "vo_echo_09" to R.raw.vo_echo_09,
                    "vo_echo_10" to R.raw.vo_echo_10
                )
            )
        )

        val cairoFont = FontFamily(Font(R.font.cairo))
        val cinzelFont = FontFamily(Font(R.font.cinzel))
        val amiriFont = FontFamily(Font(R.font.amiri))

        setContent {
            val scope = rememberCoroutineScope()
            val checkpoint by checkpointRepository.checkpointFlow.collectAsState(initial = CheckpointData())
            val settings by checkpointRepository.settingsFlow.collectAsState(initial = GameSettings())

            applyAudioSettings(settings)

            LordOfShadowGameRoot(
                hasSavedCheckpoint = checkpoint.hasSavedProgress,
                savedCheckpoint = checkpoint,
                settings = settings,
                bodyFont = cairoFont,
                displayFont = cinzelFont,
                arabicDisplayFont = amiriFont,
                onUpdateSettings = { updated ->
                    val localeChanged = updated.language != settings.language
                    scope.launch { checkpointRepository.saveSettings(updated) }
                    applyAudioSettings(updated)
                    if (localeChanged) {
                        AppCompatDelegate.setApplicationLocales(
                            LocaleListCompat.forLanguageTags(updated.language.code)
                        )
                    }
                },
                onSaveCheckpoint = { cp ->
                    scope.launch { checkpointRepository.saveCheckpoint(cp) }
                },
                onResetCheckpoint = {
                    scope.launch { checkpointRepository.clearCheckpoint() }
                },
                onAudioCue = { cue -> dispatchAudio(cue) },
                onDialogueDuckingChanged = { duck -> audioController.dialogueDucking = duck },
                onPlayVoiceLine = { voiceId, onCompleted -> audioController.playVoiceLine(voiceId, onCompleted) },
                onStopVoiceLine = { audioController.stopVoiceLine() },
                onFireProximityChanged = { intensity -> audioController.updateFireProximity(intensity) },
                onFountainProximityChanged = { intensity -> audioController.updateFountainProximity(intensity) },
                onEnemyFootstepsProximityChanged = { intensity -> audioController.updateEnemyFootstepsProximity(intensity) },
                onWindNightAmbienceChanged = { wind, night -> audioController.updateWindNightAmbience(wind, night) },
                backgroundContent = { bgModifier ->
                    Image(
                        painter = painterResource(id = R.drawable.img_main_menu_bg),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = bgModifier
                    )
                },
                emblemContent = {
                    Image(
                        painter = painterResource(id = R.drawable.ic_lord_shadow),
                        contentDescription = stringResource(id = R.string.cd_emblem),
                        modifier = Modifier.fillMaxSize()
                    )
                },
                logoContent = { logoModifier ->
                    Image(
                        painter = painterResource(id = R.drawable.img_game_logo),
                        contentDescription = stringResource(id = R.string.app_name),
                        contentScale = ContentScale.Fit,
                        modifier = logoModifier
                    )
                },
                portraitContent = {
                    Image(
                        painter = painterResource(id = R.drawable.img_adam_portrait),
                        contentDescription = stringResource(id = R.string.cd_emblem),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                },
                characterPortraitContent = { characterId ->
                    val resId = when (characterId) {
                        "blue_sorceress" -> R.drawable.img_portrait_blue_sorceress
                        "shadow_sorceress" -> R.drawable.img_portrait_shadow_sorceress
                        "crimson_warrior" -> R.drawable.img_portrait_crimson_warrior
                        "shadow_king" -> R.drawable.img_portrait_shadow_king
                        else -> R.drawable.img_adam_portrait
                    }
                    Image(
                        painter = painterResource(id = resId),
                        contentDescription = characterId,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                },
                cutoutPortraitContent = { speakerId, modifier ->
                    val resId = when (speakerId) {
                        "adam" -> R.drawable.img_cutout_adam
                        "darius" -> R.drawable.img_cutout_darius
                        "lilith" -> R.drawable.img_cutout_lilith
                        "seraphina" -> R.drawable.img_cutout_seraphina
                        "kael" -> R.drawable.img_cutout_kael
                        "guard" -> R.drawable.img_cutout_prison_guard
                        "narrator" -> R.drawable.img_cutout_echo_shadow
                        else -> null
                    }
                    if (resId != null) {
                        Image(
                            painter = painterResource(id = resId),
                            contentDescription = speakerId,
                            contentScale = ContentScale.Fit,
                            modifier = modifier
                        )
                    }
                },
                onExitApp = { finish() }
            )
        }
    }

    private fun applyAudioSettings(s: GameSettings) {
        audioController.muteAll = s.muteAll
        audioController.masterVolume = s.masterVolume
        audioController.musicEnabled = s.musicEnabled
        audioController.adaptiveMusicEnabled = s.adaptiveMusicEnabled
        audioController.combatSfxEnabled = s.combatSfxEnabled
        audioController.swordSfxEnabled = s.swordSfxEnabled
        audioController.enemySfxEnabled = s.enemySfxEnabled
        audioController.ambienceEnabled = s.ambienceEnabled
        audioController.sfxEnabled = s.sfxEnabled
        audioController.uiSfxEnabled = s.uiSfxEnabled
        audioController.dialogueEnabled = s.dialogueEnabled
        audioController.musicVolume = s.musicVolume
        audioController.adaptiveMusicVolume = s.adaptiveMusicVolume
        audioController.combatSfxVolume = s.combatSfxVolume
        audioController.swordSfxVolume = s.swordSfxVolume
        audioController.enemySfxVolume = s.enemySfxVolume
        audioController.ambienceVolume = s.ambienceVolume
        audioController.sfxVolume = s.sfxVolume
        audioController.uiSfxVolume = s.uiSfxVolume
        audioController.dialogueVolume = s.dialogueVolume
    }

    private fun dispatchAudio(cue: AudioCue) {
        when (cue) {
            AudioCue.MENU_MUSIC -> audioController.playMusic(MusicTrack.MENU, MusicPriority.MENU)
            AudioCue.ADAM_MUSIC -> audioController.playMusic(MusicTrack.ADAM, MusicPriority.EXPLORATION)
            AudioCue.ROYAL_ARMY_MUSIC -> audioController.playMusic(MusicTrack.ROYAL_ARMY, MusicPriority.EXPLORATION)
            AudioCue.KAEL_MUSIC -> audioController.playMusic(MusicTrack.KAEL, MusicPriority.BOSS)
            AudioCue.ENDING_MUSIC -> audioController.playMusic(MusicTrack.ENDING, MusicPriority.CINEMATIC)
            AudioCue.ADAM_DEATH_MUSIC -> audioController.playMusic(MusicTrack.ADAM_DEATH, MusicPriority.CINEMATIC, crossfadeMs = 220L, forceRestart = true)
            AudioCue.DARIUS_MUSIC -> audioController.playMusic(MusicTrack.DARIUS, MusicPriority.BOSS)
            AudioCue.GAMEPLAY_MUSIC -> audioController.playMusic(MusicTrack.GAMEPLAY, MusicPriority.EXPLORATION)
            AudioCue.ROYAL_GENERAL_MUSIC -> audioController.playMusic(MusicTrack.ROYAL_GENERAL, MusicPriority.BOSS)
            AudioCue.SERAPHINA_MUSIC -> audioController.playMusic(MusicTrack.SERAPHINA, MusicPriority.BOSS)
            AudioCue.PRISON_MUSIC -> audioController.playMusic(MusicTrack.PRISON, MusicPriority.EXPLORATION)
            AudioCue.STEALTH_MUSIC -> audioController.playMusic(MusicTrack.STEALTH, MusicPriority.EXPLORATION)
            AudioCue.ESCAPE_MUSIC -> audioController.playMusic(MusicTrack.ESCAPE, MusicPriority.EXPLORATION)
            AudioCue.COMBAT_MUSIC -> audioController.playMusic(MusicTrack.COMBAT, MusicPriority.COMBAT)
            AudioCue.BOSS_MUSIC -> audioController.playMusic(MusicTrack.BOSS, MusicPriority.BOSS)
            AudioCue.CRYPT_MUSIC -> audioController.playMusic(MusicTrack.CRYPT, MusicPriority.EXPLORATION)
            AudioCue.CLOAK_REVEAL_MUSIC -> audioController.playMusic(MusicTrack.CLOAK_REVEAL, MusicPriority.CINEMATIC)
            AudioCue.RESTORE_EXPLORATION_MUSIC -> audioController.restoreExplorationMusic()
            AudioCue.STOP_MUSIC -> audioController.stopMusic(fadeOutMs = 550L)

            AudioCue.AMBIENT_PRISON_DRONE -> audioController.playAmbient(AmbientTrack.PRISON_DRONE)
            AudioCue.AMBIENT_RAIN_STORM -> audioController.playAmbient(AmbientTrack.RAIN_STORM)
            AudioCue.AMBIENT_DARK_CRYPT -> audioController.playAmbient(AmbientTrack.DARK_CRYPT)
            AudioCue.AMBIENT_DROWNED_MINES -> audioController.playAmbient(AmbientTrack.DROWNED_MINES)
            AudioCue.AMBIENT_FOREST_NIGHT -> audioController.playAmbient(AmbientTrack.FOREST_NIGHT)
            AudioCue.AMBIENT_FROZEN_WIND -> audioController.playAmbient(AmbientTrack.FROZEN_WIND)
            AudioCue.AMBIENT_FOUNTAIN_WATER -> audioController.playAmbient(AmbientTrack.FOUNTAIN_WATER)

            AudioCue.SFX_UI_SELECT -> audioController.playSfx(SfxEffect.UI_SELECT)
            AudioCue.SFX_FOOTSTEP -> audioController.playSfx(SfxEffect.FOOTSTEP)
            AudioCue.SFX_FOOTSTEP_STONE -> audioController.playSfx(SfxEffect.FOOTSTEP_STONE)
            AudioCue.SFX_FOOTSTEP_GRASS -> audioController.playSfx(SfxEffect.FOOTSTEP_GRASS)
            AudioCue.SFX_FOOTSTEP_WATER -> audioController.playSfx(SfxEffect.FOOTSTEP_WATER)
            AudioCue.SFX_SWORD_SWING -> audioController.playSfx(SfxEffect.SWORD_SWING)
            AudioCue.SFX_SWORD_HIT -> audioController.playSfx(SfxEffect.SWORD_HIT)
            AudioCue.SFX_HEAVY_SWORD_HIT -> audioController.playSfx(SfxEffect.HEAVY_SWORD_HIT)
            AudioCue.SFX_SWORD_CLASH_IMPACT -> audioController.playSfx(SfxEffect.SWORD_CLASH_IMPACT)
            AudioCue.SFX_ARMOR_HIT -> audioController.playSfx(SfxEffect.ARMOR_HIT)
            AudioCue.SFX_PARRY_CLANG -> audioController.playSfx(SfxEffect.PARRY_CLANG)
            AudioCue.SFX_SHADOW_MAGIC -> audioController.playSfx(SfxEffect.SHADOW_MAGIC)
            AudioCue.SFX_SHADOW_EXPLOSION -> audioController.playSfx(SfxEffect.SHADOW_EXPLOSION)
            AudioCue.SFX_KEY_PICKUP -> audioController.playSfx(SfxEffect.KEY_PICKUP)
            AudioCue.SFX_LOCK_UNLOCK -> audioController.playSfx(SfxEffect.LOCK_UNLOCK)
            AudioCue.SFX_DOOR_IRON_OPEN -> audioController.playSfx(SfxEffect.DOOR_IRON_OPEN)
            AudioCue.SFX_DRAGON_ROAR -> audioController.playSfx(SfxEffect.DRAGON_ROAR)
            AudioCue.SFX_OWL_HOOT -> audioController.playSfx(SfxEffect.OWL_HOOT)
            AudioCue.SFX_WOLF_HOWL -> audioController.playSfx(SfxEffect.WOLF_HOWL)
        }
    }

    private fun hideSystemBars() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    override fun onPause() {
        super.onPause()
        audioController.onPause()
    }

    override fun onResume() {
        super.onResume()
        hideSystemBars()
        audioController.onResume()
    }

    override fun onDestroy() {
        super.onDestroy()
        audioController.release()
    }
}

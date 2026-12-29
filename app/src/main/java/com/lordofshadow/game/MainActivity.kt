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

        // All 20 bundled WAV assets mapped across music (8), ambient weather (6), and SFX (6)
        audioController = ShadowAudioController(
            context = applicationContext,
            catalog = SoundCatalog(
                musicRes = mapOf(
                    MusicTrack.MENU to R.raw.menu_theme,
                    MusicTrack.PRISON to R.raw.prison_theme,
                    MusicTrack.STEALTH to R.raw.stealth_theme,
                    MusicTrack.ESCAPE to R.raw.escape_theme,
                    MusicTrack.COMBAT to R.raw.combat_theme,
                    MusicTrack.BOSS to R.raw.boss_theme,
                    MusicTrack.CRYPT to R.raw.exploration_theme,
                    MusicTrack.CLOAK_REVEAL to R.raw.cloak_reveal_theme
                ),
                ambientRes = mapOf(
                    AmbientTrack.PRISON_DRONE to R.raw.prison_drone,
                    AmbientTrack.RAIN_STORM to R.raw.rain_storm,
                    AmbientTrack.DARK_CRYPT to R.raw.dark_ambient,
                    AmbientTrack.DROWNED_MINES to R.raw.drowned_mines,
                    AmbientTrack.FOREST_NIGHT to R.raw.forest_night,
                    AmbientTrack.FROZEN_WIND to R.raw.frozen_wind
                ),
                sfxRes = mapOf(
                    SfxEffect.UI_SELECT to R.raw.ui_select,
                    SfxEffect.FOOTSTEP to R.raw.footstep,
                    SfxEffect.FOOTSTEP_STONE to R.raw.footstep_stone,
                    SfxEffect.SWORD_SWING to R.raw.sword_swing,
                    SfxEffect.SWORD_HIT to R.raw.sword_hit,
                    SfxEffect.SHADOW_MAGIC to R.raw.shadow_magic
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
            AudioCue.MENU_MUSIC -> audioController.playMusic(MusicTrack.MENU)
            AudioCue.PRISON_MUSIC -> audioController.playMusic(MusicTrack.PRISON)
            AudioCue.STEALTH_MUSIC -> audioController.playMusic(MusicTrack.STEALTH)
            AudioCue.ESCAPE_MUSIC -> audioController.playMusic(MusicTrack.ESCAPE)
            AudioCue.COMBAT_MUSIC -> audioController.playMusic(MusicTrack.COMBAT)
            AudioCue.BOSS_MUSIC -> audioController.playMusic(MusicTrack.BOSS)
            AudioCue.CRYPT_MUSIC -> audioController.playMusic(MusicTrack.CRYPT)
            AudioCue.CLOAK_REVEAL_MUSIC -> audioController.playMusic(MusicTrack.CLOAK_REVEAL)

            AudioCue.AMBIENT_PRISON_DRONE -> audioController.playAmbient(AmbientTrack.PRISON_DRONE)
            AudioCue.AMBIENT_RAIN_STORM -> audioController.playAmbient(AmbientTrack.RAIN_STORM)
            AudioCue.AMBIENT_DARK_CRYPT -> audioController.playAmbient(AmbientTrack.DARK_CRYPT)
            AudioCue.AMBIENT_DROWNED_MINES -> audioController.playAmbient(AmbientTrack.DROWNED_MINES)
            AudioCue.AMBIENT_FOREST_NIGHT -> audioController.playAmbient(AmbientTrack.FOREST_NIGHT)
            AudioCue.AMBIENT_FROZEN_WIND -> audioController.playAmbient(AmbientTrack.FROZEN_WIND)

            AudioCue.SFX_UI_SELECT -> audioController.playSfx(SfxEffect.UI_SELECT)
            AudioCue.SFX_FOOTSTEP -> audioController.playSfx(SfxEffect.FOOTSTEP)
            AudioCue.SFX_FOOTSTEP_STONE -> audioController.playSfx(SfxEffect.FOOTSTEP_STONE)
            AudioCue.SFX_SWORD_SWING -> audioController.playSfx(SfxEffect.SWORD_SWING)
            AudioCue.SFX_SWORD_HIT -> audioController.playSfx(SfxEffect.SWORD_HIT)
            AudioCue.SFX_SHADOW_MAGIC -> audioController.playSfx(SfxEffect.SHADOW_MAGIC)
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

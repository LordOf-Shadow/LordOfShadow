package com.lordofshadow.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log

enum class MusicTrack {
    MENU,
    PRISON,
    STEALTH,
    ESCAPE,
    COMBAT,
    BOSS,
    CRYPT,
    CLOAK_REVEAL
}

enum class AmbientTrack {
    PRISON_DRONE,
    RAIN_STORM,
    DARK_CRYPT,
    DROWNED_MINES,
    FOREST_NIGHT,
    FROZEN_WIND,
    FOUNTAIN_WATER
}

enum class SfxEffect {
    UI_SELECT,
    FOOTSTEP,
    FOOTSTEP_STONE,
    FOOTSTEP_GRASS,
    SWORD_SWING,
    SWORD_HIT,
    HEAVY_SWORD_HIT,
    ARMOR_HIT,
    PARRY_CLANG,
    SHADOW_MAGIC,
    SHADOW_EXPLOSION,
    KEY_PICKUP,
    LOCK_UNLOCK,
    DOOR_IRON_OPEN,
    DRAGON_ROAR
}

data class SoundCatalog(
    val musicRes: Map<MusicTrack, Int>,
    val ambientRes: Map<AmbientTrack, Int>,
    val sfxRes: Map<SfxEffect, Int>
)

class ShadowAudioController(
    private val context: Context,
    private val catalog: SoundCatalog
) {
    private var musicPlayer: MediaPlayer? = null
    private var ambientPlayer: MediaPlayer? = null
    private var currentMusic: MusicTrack? = null
    private var currentAmbient: AmbientTrack? = null
    private var soundPool: SoundPool? = null
    private val loadedSfx = mutableMapOf<SfxEffect, Int>()

    var muteAll: Boolean = false
        set(value) {
            field = value
            applyMusicGain()
            applyAmbientGain()
        }

    var dialogueDucking: Boolean = false
        set(value) {
            field = value
            applyMusicGain()
            applyAmbientGain()
        }

    var musicEnabled: Boolean = true
        set(value) {
            field = value
            refreshMusicPlayback()
        }

    var adaptiveMusicEnabled: Boolean = true
        set(value) {
            field = value
            refreshMusicPlayback()
        }

    var ambienceEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                runCatching { ambientPlayer?.pause() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            } else if (ambientPlayer != null) {
                runCatching { ambientPlayer?.start() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
                applyAmbientGain()
            } else {
                currentAmbient?.let { playAmbient(it) }
            }
        }

    var sfxEnabled: Boolean = true
    var combatSfxEnabled: Boolean = true
    var swordSfxEnabled: Boolean = true
    var enemySfxEnabled: Boolean = true
    var uiSfxEnabled: Boolean = true
    var dialogueEnabled: Boolean = true

    var masterVolume: Float = 1.0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            applyMusicGain()
            applyAmbientGain()
        }

    var musicVolume: Float = 0.72f
        set(value) {
            field = value.coerceIn(0f, 1f)
            applyMusicGain()
        }

    var adaptiveMusicVolume: Float = 0.78f
        set(value) {
            field = value.coerceIn(0f, 1f)
            applyMusicGain()
        }

    var ambienceVolume: Float = 0.50f
        set(value) {
            field = value.coerceIn(0f, 1f)
            applyAmbientGain()
        }

    var sfxVolume: Float = 0.85f
        set(value) { field = value.coerceIn(0f, 1f) }

    var combatSfxVolume: Float = 0.88f
        set(value) { field = value.coerceIn(0f, 1f) }

    var swordSfxVolume: Float = 0.90f
        set(value) { field = value.coerceIn(0f, 1f) }

    var enemySfxVolume: Float = 0.80f
        set(value) { field = value.coerceIn(0f, 1f) }

    var uiSfxVolume: Float = 0.70f
        set(value) { field = value.coerceIn(0f, 1f) }

    var dialogueVolume: Float = 0.90f
        set(value) { field = value.coerceIn(0f, 1f) }

    private fun isAdaptiveTrack(track: MusicTrack?): Boolean =
        track != null && track != MusicTrack.MENU

    private fun activeMusicChannelEnabled(track: MusicTrack?): Boolean =
        if (isAdaptiveTrack(track)) adaptiveMusicEnabled && musicEnabled else musicEnabled

    private fun refreshMusicPlayback() {
        val enabled = activeMusicChannelEnabled(currentMusic)
        if (!enabled) {
            runCatching { musicPlayer?.pause() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
        } else if (musicPlayer != null) {
            runCatching { musicPlayer?.start() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            applyMusicGain()
        } else {
            currentMusic?.let { playMusic(it) }
        }
    }

    private fun applyMusicGain() {
        val chVol = if (isAdaptiveTrack(currentMusic)) adaptiveMusicVolume else musicVolume
        val duck = if (dialogueDucking) 0.42f else 1.0f
        val gain = if (muteAll || !activeMusicChannelEnabled(currentMusic)) 0f else chVol * masterVolume * 0.70f * duck
        runCatching { musicPlayer?.setVolume(gain, gain) }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    private fun applyAmbientGain() {
        val duck = if (dialogueDucking) 0.55f else 1.0f
        val gain = if (muteAll || !ambienceEnabled) 0f else ambienceVolume * masterVolume * 0.55f * duck
        runCatching { ambientPlayer?.setVolume(gain, gain) }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(attrs)
            .build()
            .also { pool ->
                catalog.sfxRes.forEach { (effect, resId) ->
                    runCatching {
                        loadedSfx[effect] = pool.load(context, resId, 1)
                    }.onFailure {
                        Log.w("ShadowAudio", "Skipping SFX $effect: ${it.message}")
                    }
                }
            }
    }

    fun playMusic(track: MusicTrack) {
        if (currentMusic == track && musicPlayer?.isPlaying == true) {
            applyMusicGain()
            return
        }
        currentMusic = track
        if (!activeMusicChannelEnabled(track)) return
        val resId = catalog.musicRes[track] ?: return
        runCatching {
            musicPlayer?.release()
            musicPlayer = MediaPlayer.create(context, resId)?.apply {
                isLooping = track != MusicTrack.CLOAK_REVEAL
                val chVol = if (isAdaptiveTrack(track)) adaptiveMusicVolume else musicVolume
                val gain = if (muteAll) 0f else chVol * masterVolume * 0.70f
                setVolume(gain, gain)
                start()
            }
        }.onFailure {
            Log.w("ShadowAudio", "Failed to start music $track: ${it.message}")
        }
    }

    fun stopMusic() {
        currentMusic = null
        runCatching {
            musicPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
            musicPlayer = null
        }.onFailure {
            Log.w("ShadowAudio", "Failed to stop music: ${it.message}")
        }
    }

    fun playAmbient(track: AmbientTrack) {
        if (currentAmbient == track && ambientPlayer?.isPlaying == true) {
            applyAmbientGain()
            return
        }
        currentAmbient = track
        if (!ambienceEnabled) return
        val resId = catalog.ambientRes[track] ?: return
        runCatching {
            ambientPlayer?.release()
            ambientPlayer = MediaPlayer.create(context, resId)?.apply {
                isLooping = true
                val gain = if (muteAll) 0f else ambienceVolume * masterVolume * 0.55f
                setVolume(gain, gain)
                start()
            }
        }.onFailure {
            Log.w("ShadowAudio", "Failed to start ambient $track: ${it.message}")
        }
    }

    fun playSfx(effect: SfxEffect) {
        if (muteAll || !sfxEnabled) return
        val channelPair = when (effect) {
            SfxEffect.UI_SELECT, SfxEffect.KEY_PICKUP -> uiSfxEnabled to uiSfxVolume * 0.74f
            SfxEffect.SWORD_SWING, SfxEffect.SWORD_HIT, SfxEffect.HEAVY_SWORD_HIT, SfxEffect.PARRY_CLANG -> swordSfxEnabled to swordSfxVolume * 0.94f
            SfxEffect.SHADOW_MAGIC, SfxEffect.SHADOW_EXPLOSION -> combatSfxEnabled to combatSfxVolume * 0.94f
            SfxEffect.ARMOR_HIT, SfxEffect.DRAGON_ROAR -> enemySfxEnabled to enemySfxVolume * 0.92f
            SfxEffect.LOCK_UNLOCK, SfxEffect.DOOR_IRON_OPEN -> sfxEnabled to sfxVolume * 0.85f
            SfxEffect.FOOTSTEP, SfxEffect.FOOTSTEP_STONE, SfxEffect.FOOTSTEP_GRASS -> enemySfxEnabled to enemySfxVolume * 0.55f
        }
        if (!channelPair.first) return
        val soundId = loadedSfx[effect] ?: return
        val vol = (channelPair.second * sfxVolume * masterVolume).coerceIn(0f, 1f)
        if (vol <= 0.001f) return
        runCatching {
            soundPool?.play(soundId, vol, vol, 1, 0, 1.0f)
        }.onFailure {
            Log.w("ShadowAudio", "Failed to play SFX $effect: ${it.message}")
        }
    }

    fun onPause() {
        runCatching {
            if (musicPlayer?.isPlaying == true) musicPlayer?.pause()
            if (ambientPlayer?.isPlaying == true) ambientPlayer?.pause()
            soundPool?.autoPause()
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    fun onResume() {
        runCatching {
            if (activeMusicChannelEnabled(currentMusic)) {
                musicPlayer?.start()
                applyMusicGain()
            }
            if (ambienceEnabled) {
                ambientPlayer?.start()
                applyAmbientGain()
            }
            soundPool?.autoResume()
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    fun release() {
        runCatching {
            musicPlayer?.release()
            musicPlayer = null
            ambientPlayer?.release()
            ambientPlayer = null
            soundPool?.release()
            soundPool = null
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }
}

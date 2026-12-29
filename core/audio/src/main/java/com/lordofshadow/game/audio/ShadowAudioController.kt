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
    FROZEN_WIND
}

enum class SfxEffect {
    UI_SELECT,
    FOOTSTEP,
    FOOTSTEP_STONE,
    SWORD_SWING,
    SWORD_HIT,
    SHADOW_MAGIC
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

    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                runCatching { musicPlayer?.pause() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            } else if (musicPlayer != null) {
                runCatching { musicPlayer?.start() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            } else {
                currentMusic?.let { playMusic(it) }
            }
        }

    var ambienceEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) {
                runCatching { ambientPlayer?.pause() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            } else if (ambientPlayer != null) {
                runCatching { ambientPlayer?.start() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            } else {
                currentAmbient?.let { playAmbient(it) }
            }
        }

    var sfxEnabled: Boolean = true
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

    var ambienceVolume: Float = 0.50f
        set(value) {
            field = value.coerceIn(0f, 1f)
            applyAmbientGain()
        }

    var sfxVolume: Float = 0.85f
        set(value) {
            field = value.coerceIn(0f, 1f)
        }

    var dialogueVolume: Float = 0.90f
        set(value) {
            field = value.coerceIn(0f, 1f)
        }

    private fun applyMusicGain() {
        val gain = musicVolume * masterVolume * 0.70f
        runCatching { musicPlayer?.setVolume(gain, gain) }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    private fun applyAmbientGain() {
        val gain = ambienceVolume * masterVolume * 0.55f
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
        if (currentMusic == track && musicPlayer?.isPlaying == true) return
        currentMusic = track
        if (!musicEnabled) return
        val resId = catalog.musicRes[track] ?: return
        runCatching {
            musicPlayer?.release()
            musicPlayer = MediaPlayer.create(context, resId)?.apply {
                isLooping = track != MusicTrack.CLOAK_REVEAL
                val gain = musicVolume * 0.70f
                setVolume(gain, gain)
                start()
            }
        }.onFailure {
            Log.w("ShadowAudio", "Failed to start music $track: ${it.message}")
        }
    }

    fun playAmbient(track: AmbientTrack) {
        if (currentAmbient == track && ambientPlayer?.isPlaying == true) return
        currentAmbient = track
        if (!ambienceEnabled) return
        val resId = catalog.ambientRes[track] ?: return
        runCatching {
            ambientPlayer?.release()
            ambientPlayer = MediaPlayer.create(context, resId)?.apply {
                isLooping = true
                val gain = ambienceVolume * 0.55f
                setVolume(gain, gain)
                start()
            }
        }.onFailure {
            Log.w("ShadowAudio", "Failed to start ambient $track: ${it.message}")
        }
    }

    fun playSfx(effect: SfxEffect) {
        if (!sfxEnabled) return
        val soundId = loadedSfx[effect] ?: return
        val baseVol = when (effect) {
            SfxEffect.FOOTSTEP, SfxEffect.FOOTSTEP_STONE -> 0.52f
            SfxEffect.UI_SELECT -> 0.65f
            else -> 0.92f
        }
        val vol = (baseVol * sfxVolume * masterVolume).coerceIn(0f, 1f)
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
            if (musicEnabled) musicPlayer?.start()
            if (ambienceEnabled) ambientPlayer?.start()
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

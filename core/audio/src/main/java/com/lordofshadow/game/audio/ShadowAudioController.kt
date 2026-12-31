package com.lordofshadow.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import android.util.Log

enum class MusicTrack {
    MENU,
    // New master soundtrack MP3 tracks
    ADAM,
    ROYAL_ARMY,
    KAEL,
    ENDING,
    DARIUS,
    GAMEPLAY,
    ROYAL_GENERAL,
    SERAPHINA,
    ADAM_DEATH,
    // Legacy enum aliases preserved for full backward compatibility
    PRISON,
    STEALTH,
    ESCAPE,
    COMBAT,
    BOSS,
    CRYPT,
    CLOAK_REVEAL
}

enum class MusicPriority(val level: Int) {
    MENU(10),
    EXPLORATION(30),
    COMBAT(70),
    DIALOGUE(80),
    BOSS(90),
    CINEMATIC(100)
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
    FOOTSTEP_WATER,
    SWORD_SWING,
    SWORD_HIT,
    HEAVY_SWORD_HIT,
    SWORD_CLASH_IMPACT,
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
    val sfxRes: Map<SfxEffect, Int>,
    val fireLoopResId: Int = 0
)

/**
 * Centralized priority-aware MusicManager + SFX engine.
 * - Strict single active target track (never restarts when the same track is re-requested).
 * - Smooth dual-MediaPlayer crossfades and fade-in / fade-out transitions.
 * - Per-track gain normalization (e.g. Father's Music trimmed by -2.6 dB to match other masters).
 * - Priority stack: CINEMATIC (4) > BOSS (3) > DIALOGUE (2) > EXPLORATION (1).
 * - Restores the underlying exploration music seamlessly when higher-priority scenes end.
 */
class ShadowAudioController(
    private val context: Context,
    private val catalog: SoundCatalog
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var activePlayer: MediaPlayer? = null
    private var outgoingPlayer: MediaPlayer? = null
    private var ambientPlayer: MediaPlayer? = null
    private var fireLoopPlayer: MediaPlayer? = null
    private var fireProximityIntensity: Float = 0f

    private var currentMusic: MusicTrack? = null
    private var currentPriority: MusicPriority = MusicPriority.MENU
    private var baseExplorationMusic: MusicTrack? = null
    private var currentAmbient: AmbientTrack? = null

    private var activeFadeRatio: Float = 1f
    private var outgoingFadeRatio: Float = 0f
    private var fadeRunnable: Runnable? = null

    private var soundPool: SoundPool? = null
    private val loadedSfx = mutableMapOf<SfxEffect, Int>()

    var muteAll: Boolean = false
        set(value) {
            field = value
            applyMusicGain()
            applyAmbientGain()
            applyFireGain()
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
                runCatching { fireLoopPlayer?.pause() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            } else if (ambientPlayer != null) {
                runCatching { ambientPlayer?.start() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
                applyAmbientGain()
                applyFireGain()
            } else {
                currentAmbient?.let { playAmbient(it) }
                applyFireGain()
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
            applyFireGain()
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

    /**
     * Per-track normalization gains measured via ffmpeg volumedetect:
     * - Father's Music: -13.2 dB mean -> 0.74f (2.6 dB louder than average!)
     * - Royal General:  -14.7 dB mean -> 0.85f
     * - Play In Game:   -14.8 dB mean -> 0.86f
     * - Seraphina:      -14.9 dB mean -> 0.86f
     * - Brother's:      -15.0 dB mean -> 0.88f
     * - Adam:           -15.5 dB mean -> 0.92f
     * - EndPlay:        -15.8 dB mean -> 0.94f
     * - Black Standard: -15.8 dB mean -> 0.94f
     * - Menu:           -17.7 dB mean -> 1.00f
     */
    private fun trackNormalizationGain(track: MusicTrack?): Float = when (track) {
        MusicTrack.DARIUS -> 0.74f
        MusicTrack.ROYAL_GENERAL -> 0.85f
        MusicTrack.GAMEPLAY, MusicTrack.CRYPT, MusicTrack.COMBAT -> 0.86f
        MusicTrack.SERAPHINA -> 0.86f
        MusicTrack.KAEL, MusicTrack.BOSS -> 0.88f
        MusicTrack.ADAM, MusicTrack.CLOAK_REVEAL -> 0.92f
        MusicTrack.ADAM_DEATH -> 0.80f // -14.1 dB mean -> matched cleanly to master cues
        MusicTrack.ENDING -> 0.94f
        MusicTrack.ROYAL_ARMY, MusicTrack.ESCAPE, MusicTrack.PRISON, MusicTrack.STEALTH -> 0.94f
        MusicTrack.MENU -> 1.00f
        null -> 1.00f
    }

    private fun isAdaptiveTrack(track: MusicTrack?): Boolean =
        track != null && track != MusicTrack.MENU

    private fun activeMusicChannelEnabled(track: MusicTrack?): Boolean =
        if (isAdaptiveTrack(track)) adaptiveMusicEnabled && musicEnabled else musicEnabled

    private fun targetGainFor(track: MusicTrack?): Float {
        if (muteAll || !activeMusicChannelEnabled(track)) return 0f
        val chVol = if (isAdaptiveTrack(track)) adaptiveMusicVolume else musicVolume
        val duck = if (dialogueDucking && currentPriority.level < MusicPriority.BOSS.level) 0.45f else if (dialogueDucking) 0.68f else 1.0f
        return (chVol * masterVolume * 0.74f * duck * trackNormalizationGain(track)).coerceIn(0f, 1f)
    }

    private fun refreshMusicPlayback() {
        val enabled = activeMusicChannelEnabled(currentMusic)
        if (!enabled) {
            runCatching { activePlayer?.pause() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            releaseOutgoing()
        } else if (activePlayer != null) {
            runCatching { activePlayer?.start() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            applyMusicGain()
        } else {
            currentMusic?.let { playMusic(it, currentPriority, forceRestart = true) }
        }
    }

    private fun applyMusicGain() {
        val activeGain = targetGainFor(currentMusic) * activeFadeRatio
        runCatching { activePlayer?.setVolume(activeGain, activeGain) }.onFailure { Log.w("ShadowAudio", "${it.message}") }
        val outGain = targetGainFor(currentMusic) * outgoingFadeRatio * 0.85f
        runCatching { outgoingPlayer?.setVolume(outGain, outGain) }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    private fun applyAmbientGain() {
        val duck = if (dialogueDucking) 0.55f else 1.0f
        val gain = if (muteAll || !ambienceEnabled) 0f else (ambienceVolume * masterVolume * 0.52f * duck).coerceIn(0f, 1f)
        runCatching { ambientPlayer?.setVolume(gain, gain) }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    /**
     * Updates the persistent crackling fire loop attenuation from nearest torch/brazier distance.
     * Zero allocations per call; automatically pauses when out of earshot or muted.
     */
    fun updateFireProximity(intensity: Float) {
        val clamped = intensity.coerceIn(0f, 1f)
        if (kotlin.math.abs(clamped - fireProximityIntensity) < 0.01f && (fireLoopPlayer?.isPlaying == true) == (clamped > 0.02f && ambienceEnabled && !muteAll)) {
            return
        }
        fireProximityIntensity = clamped
        if (clamped > 0.02f && fireLoopPlayer == null && catalog.fireLoopResId != 0) {
            fireLoopPlayer = runCatching {
                MediaPlayer.create(context, catalog.fireLoopResId)?.apply {
                    isLooping = true
                    setVolume(0f, 0f)
                }
            }.onFailure {
                Log.w("ShadowAudio", "Failed to init fire loop: ${it.message}")
            }.getOrNull()
        }
        applyFireGain()
    }

    private fun applyFireGain() {
        val player = fireLoopPlayer ?: return
        val active = !muteAll && ambienceEnabled && fireProximityIntensity > 0.02f
        if (!active) {
            runCatching { if (player.isPlaying) player.pause() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            return
        }
        // sound_of_fire.wav measures -36.1 dB mean -> boost normalized before proximity curve
        val gain = (fireProximityIntensity * ambienceVolume * masterVolume * 0.95f).coerceIn(0f, 1f)
        runCatching {
            player.setVolume(gain, gain)
            if (!player.isPlaying) player.start()
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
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

    /**
     * Plays [track] with smooth crossfade and priority enforcement.
     * - If the same track is already active and playing, it continues uninterrupted.
     * - Exploration tracks are remembered so clearing a BOSS/CINEMATIC restores them cleanly.
     */
    fun playMusic(
        track: MusicTrack,
        priority: MusicPriority = MusicPriority.EXPLORATION,
        crossfadeMs: Long = 650L,
        forceRestart: Boolean = false
    ) {
        if (priority == MusicPriority.EXPLORATION && track != MusicTrack.MENU) {
            baseExplorationMusic = track
        }
        // Prevent lower-priority updates from interrupting an active higher-priority cinematic/boss cue
        if (!forceRestart && activePlayer?.isPlaying == true && priority.level < currentPriority.level) {
            return
        }
        // Never restart the exact same song on dialogue transitions or repeated triggers
        if (!forceRestart && currentMusic == track && activePlayer?.isPlaying == true) {
            currentPriority = maxOf(currentPriority, priority)
            applyMusicGain()
            return
        }

        val resId = catalog.musicRes[track]
        if (resId == null || resId == 0) {
            Log.w("ShadowAudio", "Missing music resource for $track")
            return
        }

        currentMusic = track
        currentPriority = priority
        if (!activeMusicChannelEnabled(track)) return

        cancelFade()
        releaseOutgoing()
        outgoingPlayer = activePlayer
        outgoingFadeRatio = if (outgoingPlayer != null) 1f else 0f

        val newPlayer = runCatching {
            MediaPlayer.create(context, resId)?.apply {
                isLooping = track != MusicTrack.CLOAK_REVEAL && track != MusicTrack.ADAM_DEATH
                setVolume(0f, 0f)
                start()
            }
        }.onFailure {
            Log.w("ShadowAudio", "Failed to start music $track: ${it.message}")
        }.getOrNull()

        if (newPlayer == null) {
            // Safe fallback: keep outgoing player alive rather than leaving dead silence
            activePlayer = outgoingPlayer
            outgoingPlayer = null
            activeFadeRatio = 1f
            outgoingFadeRatio = 0f
            applyMusicGain()
            return
        }

        activePlayer = newPlayer
        activeFadeRatio = if (crossfadeMs <= 0L) 1f else 0f

        if (crossfadeMs <= 0L) {
            releaseOutgoing()
            applyMusicGain()
            return
        }

        val steps = 16
        val stepDelay = (crossfadeMs / steps).coerceAtLeast(16L)
        var step = 0
        val runnable = object : Runnable {
            override fun run() {
                step += 1
                val t = (step.toFloat() / steps.toFloat()).coerceIn(0f, 1f)
                // Equal-power-like curve for seamless transition
                activeFadeRatio = t
                outgoingFadeRatio = 1f - t
                applyMusicGain()
                if (t < 1f) {
                    mainHandler.postDelayed(this, stepDelay)
                } else {
                    releaseOutgoing()
                    fadeRunnable = null
                }
            }
        }
        fadeRunnable = runnable
        mainHandler.post(runnable)
    }

    /** Clears high-priority music override (boss/cinematic) and smoothly restores base exploration music. */
    fun restoreExplorationMusic(crossfadeMs: Long = 750L) {
        currentPriority = MusicPriority.EXPLORATION
        val target = baseExplorationMusic ?: MusicTrack.GAMEPLAY
        playMusic(target, MusicPriority.EXPLORATION, crossfadeMs = crossfadeMs)
    }

    fun stopMusic(fadeOutMs: Long = 300L) {
        currentMusic = null
        currentPriority = MusicPriority.EXPLORATION
        cancelFade()
        if (fadeOutMs <= 0L || activePlayer == null) {
            releaseOutgoing()
            releaseActive()
            return
        }
        releaseOutgoing()
        outgoingPlayer = activePlayer
        activePlayer = null
        val startVol = targetGainFor(baseExplorationMusic)
        val steps = 8
        val delay = (fadeOutMs / steps).coerceAtLeast(16L)
        var step = 0
        val runnable = object : Runnable {
            override fun run() {
                step += 1
                val remain = (1f - step.toFloat() / steps).coerceAtLeast(0f)
                runCatching { outgoingPlayer?.setVolume(startVol * remain, startVol * remain) }
                if (remain > 0f) {
                    mainHandler.postDelayed(this, delay)
                } else {
                    releaseOutgoing()
                    fadeRunnable = null
                }
            }
        }
        fadeRunnable = runnable
        mainHandler.post(runnable)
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
                val gain = if (muteAll) 0f else ambienceVolume * masterVolume * 0.52f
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
            SfxEffect.SWORD_CLASH_IMPACT -> swordSfxEnabled to (swordSfxVolume * 1.0f).coerceAtMost(1f)
            SfxEffect.SHADOW_MAGIC, SfxEffect.SHADOW_EXPLOSION -> combatSfxEnabled to combatSfxVolume * 0.94f
            SfxEffect.ARMOR_HIT, SfxEffect.DRAGON_ROAR -> enemySfxEnabled to enemySfxVolume * 0.92f
            SfxEffect.LOCK_UNLOCK, SfxEffect.DOOR_IRON_OPEN -> sfxEnabled to sfxVolume * 0.85f
            SfxEffect.FOOTSTEP, SfxEffect.FOOTSTEP_STONE, SfxEffect.FOOTSTEP_GRASS, SfxEffect.FOOTSTEP_WATER -> enemySfxEnabled to enemySfxVolume * 0.62f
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

    private fun cancelFade() {
        fadeRunnable?.let { mainHandler.removeCallbacks(it) }
        fadeRunnable = null
    }

    private fun releaseOutgoing() {
        runCatching {
            outgoingPlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
        outgoingPlayer = null
        outgoingFadeRatio = 0f
    }

    private fun releaseActive() {
        runCatching {
            activePlayer?.let { mp ->
                if (mp.isPlaying) mp.stop()
                mp.release()
            }
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
        activePlayer = null
        activeFadeRatio = 0f
    }

    fun onPause() {
        runCatching {
            if (activePlayer?.isPlaying == true) activePlayer?.pause()
            if (outgoingPlayer?.isPlaying == true) outgoingPlayer?.pause()
            if (ambientPlayer?.isPlaying == true) ambientPlayer?.pause()
            if (fireLoopPlayer?.isPlaying == true) fireLoopPlayer?.pause()
            soundPool?.autoPause()
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    fun onResume() {
        runCatching {
            if (activeMusicChannelEnabled(currentMusic)) {
                activePlayer?.start()
                applyMusicGain()
            }
            if (ambienceEnabled) {
                ambientPlayer?.start()
                applyAmbientGain()
                applyFireGain()
            }
            soundPool?.autoResume()
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    fun release() {
        cancelFade()
        releaseOutgoing()
        releaseActive()
        runCatching {
            ambientPlayer?.release()
            ambientPlayer = null
            fireLoopPlayer?.release()
            fireLoopPlayer = null
            soundPool?.release()
            soundPool = null
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }
}

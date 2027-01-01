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
    DRAGON_ROAR,
    OWL_HOOT,
    WOLF_HOWL
}

data class SoundCatalog(
    val musicRes: Map<MusicTrack, Int>,
    val ambientRes: Map<AmbientTrack, Int>,
    val sfxRes: Map<SfxEffect, Int>,
    val fireLoopResId: Int = 0,
    val fountainLoopResId: Int = 0,
    val enemyFootstepsLoopResId: Int = 0,
    val windLoopResId: Int = 0,
    val nightLoopResId: Int = 0,
    val voiceRes: Map<String, Int> = emptyMap()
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
    private var fountainLoopPlayer: MediaPlayer? = null
    private var enemyFootstepsPlayer: MediaPlayer? = null
    private var windLoopPlayer: MediaPlayer? = null
    private var nightLoopPlayer: MediaPlayer? = null
    private var voicePlayer: MediaPlayer? = null
    private var activeVoiceId: String? = null
    private var voicePausedByLifecycle: Boolean = false
    private var fireProximityIntensity: Float = 0f
    private var fountainProximityIntensity: Float = 0f
    private var enemyFootstepsIntensity: Float = 0f
    private var windAmbienceIntensity: Float = 0f
    private var nightAmbienceIntensity: Float = 0f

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
            applyAllLoopGains()
            applyVoiceGain()
        }

    var dialogueDucking: Boolean = false
        set(value) {
            field = value
            applyMusicGain()
            applyAmbientGain()
            applyAllLoopGains()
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
                pauseAllEnvLoops()
            } else if (ambientPlayer != null) {
                runCatching { ambientPlayer?.start() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
                applyAmbientGain()
                applyAllLoopGains()
            } else {
                currentAmbient?.let { playAmbient(it) }
                applyAllLoopGains()
            }
        }

    var sfxEnabled: Boolean = true
    var combatSfxEnabled: Boolean = true
    var swordSfxEnabled: Boolean = true
    var enemySfxEnabled: Boolean = true
    var uiSfxEnabled: Boolean = true
    var dialogueEnabled: Boolean = true
        set(value) {
            field = value
            if (!value) stopVoiceLine()
        }

    var masterVolume: Float = 1.0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            applyMusicGain()
            applyAmbientGain()
            applyVoiceGain()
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
            applyAllLoopGains()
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
        set(value) {
            field = value.coerceIn(0f, 1f)
            applyVoiceGain()
        }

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
        // Priority mixing: keep active gameplay music subtle (0.48) so dialogue, ambience, combat & footsteps shine
        val modeMix = when {
            track == MusicTrack.MENU -> 0.72f
            currentPriority.level >= MusicPriority.CINEMATIC.level -> 0.66f
            currentPriority.level >= MusicPriority.BOSS.level -> 0.60f
            currentPriority.level >= MusicPriority.COMBAT.level -> 0.54f
            else -> 0.46f
        }
        val duck = if (dialogueDucking && currentPriority.level < MusicPriority.BOSS.level) 0.22f else if (dialogueDucking) 0.38f else 1.0f
        return (chVol * masterVolume * modeMix * duck * trackNormalizationGain(track)).coerceIn(0f, 1f)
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
        val duck = if (dialogueDucking) 0.50f else 1.0f
        // sound_of_fire.wav measures -36.1 dB mean -> boost normalized before proximity curve
        val gain = (fireProximityIntensity * ambienceVolume * masterVolume * 0.90f * duck).coerceIn(0f, 1f)
        runCatching {
            player.setVolume(gain, gain)
            if (!player.isPlaying) player.start()
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    fun updateFountainProximity(intensity: Float) {
        val clamped = intensity.coerceIn(0f, 1f)
        if (kotlin.math.abs(clamped - fountainProximityIntensity) < 0.01f && (fountainLoopPlayer?.isPlaying == true) == (clamped > 0.02f && ambienceEnabled && !muteAll)) return
        fountainProximityIntensity = clamped
        if (clamped > 0.02f && fountainLoopPlayer == null && catalog.fountainLoopResId != 0) {
            fountainLoopPlayer = createLoopPlayer(catalog.fountainLoopResId, "fountain")
        }
        applyLoopPlayerGain(fountainLoopPlayer, clamped, boost = 1.0f, duckFactor = 0.45f, enabled = ambienceEnabled)
    }

    fun updateEnemyFootstepsProximity(intensity: Float) {
        val clamped = intensity.coerceIn(0f, 1f)
        if (kotlin.math.abs(clamped - enemyFootstepsIntensity) < 0.01f && (enemyFootstepsPlayer?.isPlaying == true) == (clamped > 0.02f && enemySfxEnabled && !muteAll)) return
        enemyFootstepsIntensity = clamped
        if (clamped > 0.02f && enemyFootstepsPlayer == null && catalog.enemyFootstepsLoopResId != 0) {
            enemyFootstepsPlayer = createLoopPlayer(catalog.enemyFootstepsLoopResId, "enemy_footsteps")
        }
        applyEnemyFootstepsGain()
    }

    private fun applyEnemyFootstepsGain() {
        val player = enemyFootstepsPlayer ?: return
        val active = !muteAll && sfxEnabled && enemySfxEnabled && enemyFootstepsIntensity > 0.02f
        if (!active) {
            runCatching { if (player.isPlaying) player.pause() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            return
        }
        val duck = if (dialogueDucking) 0.45f else 1.0f
        // enemy_footsteps.mp3 measures -39.8 dB mean -> boosted cleanly before attenuation
        val gain = (enemyFootstepsIntensity * enemySfxVolume * sfxVolume * masterVolume * 0.95f * duck).coerceIn(0f, 1f)
        runCatching {
            player.setVolume(gain, gain)
            if (!player.isPlaying) player.start()
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    fun updateWindNightAmbience(windIntensity: Float, nightIntensity: Float) {
        val cw = windIntensity.coerceIn(0f, 1f)
        val cn = nightIntensity.coerceIn(0f, 1f)
        if (kotlin.math.abs(cw - windAmbienceIntensity) >= 0.01f || (windLoopPlayer?.isPlaying == true) != (cw > 0.02f && ambienceEnabled && !muteAll)) {
            windAmbienceIntensity = cw
            if (cw > 0.02f && windLoopPlayer == null && catalog.windLoopResId != 0) {
                windLoopPlayer = createLoopPlayer(catalog.windLoopResId, "wind")
            }
            applyLoopPlayerGain(windLoopPlayer, cw, boost = 0.48f, duckFactor = 0.45f, enabled = ambienceEnabled)
        }
        if (kotlin.math.abs(cn - nightAmbienceIntensity) >= 0.01f || (nightLoopPlayer?.isPlaying == true) != (cn > 0.02f && ambienceEnabled && !muteAll)) {
            nightAmbienceIntensity = cn
            if (cn > 0.02f && nightLoopPlayer == null && catalog.nightLoopResId != 0) {
                nightLoopPlayer = createLoopPlayer(catalog.nightLoopResId, "night")
            }
            applyLoopPlayerGain(nightLoopPlayer, cn, boost = 0.92f, duckFactor = 0.42f, enabled = ambienceEnabled)
        }
    }

    private fun createLoopPlayer(resId: Int, label: String): MediaPlayer? = runCatching {
        MediaPlayer.create(context, resId)?.apply {
            isLooping = true
            setVolume(0f, 0f)
        }
    }.onFailure {
        Log.w("ShadowAudio", "Failed to init $label loop: ${it.message}")
    }.getOrNull()

    private fun applyLoopPlayerGain(player: MediaPlayer?, intensity: Float, boost: Float, duckFactor: Float, enabled: Boolean) {
        player ?: return
        val active = !muteAll && enabled && intensity > 0.02f
        if (!active) {
            runCatching { if (player.isPlaying) player.pause() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
            return
        }
        val duck = if (dialogueDucking) duckFactor else 1.0f
        val gain = (intensity * ambienceVolume * masterVolume * boost * duck).coerceIn(0f, 1f)
        runCatching {
            player.setVolume(gain, gain)
            if (!player.isPlaying) player.start()
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    private fun applyAllLoopGains() {
        applyFireGain()
        applyLoopPlayerGain(fountainLoopPlayer, fountainProximityIntensity, boost = 1.0f, duckFactor = 0.45f, enabled = ambienceEnabled)
        applyEnemyFootstepsGain()
        applyLoopPlayerGain(windLoopPlayer, windAmbienceIntensity, boost = 0.48f, duckFactor = 0.45f, enabled = ambienceEnabled)
        applyLoopPlayerGain(nightLoopPlayer, nightAmbienceIntensity, boost = 0.92f, duckFactor = 0.42f, enabled = ambienceEnabled)
    }

    private fun pauseAllEnvLoops() {
        listOf(fireLoopPlayer, fountainLoopPlayer, enemyFootstepsPlayer, windLoopPlayer, nightLoopPlayer).forEach { mp ->
            runCatching { if (mp?.isPlaying == true) mp.pause() }.onFailure { Log.w("ShadowAudio", "${it.message}") }
        }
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
                    .onFailure { Log.w("ShadowAudio", "${it.message}") }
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
            SfxEffect.LOCK_UNLOCK, SfxEffect.DOOR_IRON_OPEN -> sfxEnabled to sfxVolume * 0.90f
            SfxEffect.OWL_HOOT -> ambienceEnabled to (ambienceVolume * 0.95f).coerceAtMost(1f)
            SfxEffect.WOLF_HOWL -> ambienceEnabled to (ambienceVolume * 0.78f).coerceAtMost(1f)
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

    private fun applyVoiceGain() {
        val gain = if (muteAll || !dialogueEnabled) 0f else (dialogueVolume * masterVolume).coerceIn(0f, 1f)
        runCatching { voicePlayer?.setVolume(gain, gain) }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    /**
     * Plays a single dialogue voice clip, immediately stopping any previous clip so lines never overlap.
     * Invokes [onCompleted] on the main thread when playback finishes or cannot start (returns false when skipped/unavailable).
     */
    fun playVoiceLine(voiceId: String?, onCompleted: (() -> Unit)? = null): Boolean {
        stopVoiceLine()
        if (voiceId.isNullOrBlank() || muteAll || !dialogueEnabled) {
            return false
        }
        val resId = catalog.voiceRes[voiceId] ?: return false
        if (resId == 0) return false
        // Boost dialogue clarity slightly relative to bed music
        val gain = (dialogueVolume * masterVolume * 1.08f).coerceIn(0f, 1f)
        activeVoiceId = voiceId
        var started = false
        voicePlayer = runCatching {
            MediaPlayer.create(context, resId)?.apply {
                isLooping = false
                setVolume(gain, gain)
                setOnCompletionListener { mp ->
                    if (voicePlayer === mp) {
                        stopVoiceLine()
                        mainHandler.post { onCompleted?.invoke() }
                    }
                }
                setOnErrorListener { mp, _, _ ->
                    if (voicePlayer === mp) {
                        stopVoiceLine()
                        mainHandler.post { onCompleted?.invoke() }
                    }
                    true
                }
                start()
                started = true
            }
        }.onFailure {
            Log.w("ShadowAudio", "Failed to play voice $voiceId: ${it.message}")
            activeVoiceId = null
        }.getOrNull()
        return started
    }

    fun stopVoiceLine() {
        voicePausedByLifecycle = false
        activeVoiceId = null
        val mp = voicePlayer
        voicePlayer = null
        if (mp != null) {
            runCatching {
                mp.setOnCompletionListener(null)
                mp.setOnErrorListener(null)
                if (mp.isPlaying) mp.stop()
                mp.release()
            }.onFailure { Log.w("ShadowAudio", "${it.message}") }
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
            if (voicePlayer?.isPlaying == true) {
                voicePlayer?.pause()
                voicePausedByLifecycle = true
            }
            pauseAllEnvLoops()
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
                applyAllLoopGains()
            }
            if (voicePausedByLifecycle && dialogueEnabled && !muteAll) {
                voicePausedByLifecycle = false
                voicePlayer?.start()
                applyVoiceGain()
            }
            soundPool?.autoResume()
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }

    fun release() {
        cancelFade()
        releaseOutgoing()
        releaseActive()
        stopVoiceLine()
        runCatching {
            ambientPlayer?.release()
            ambientPlayer = null
            fireLoopPlayer?.release()
            fireLoopPlayer = null
            fountainLoopPlayer?.release()
            fountainLoopPlayer = null
            enemyFootstepsPlayer?.release()
            enemyFootstepsPlayer = null
            windLoopPlayer?.release()
            windLoopPlayer = null
            nightLoopPlayer?.release()
            nightLoopPlayer = null
            soundPool?.release()
            soundPool = null
        }.onFailure { Log.w("ShadowAudio", "${it.message}") }
    }
}

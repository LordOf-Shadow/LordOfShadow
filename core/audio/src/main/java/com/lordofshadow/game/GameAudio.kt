package com.lordofshadow.game

import com.cinematiclife.core.audio.R

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.util.Log
import android.view.animation.DecelerateInterpolator

/** Adaptive soundtrack + pooled one-shot sounds. All bundled sounds are original procedural recordings. */
enum class GameMusicMood {
    MAIN_MENU, PRISON, STEALTH, ESCAPE, COMBAT, BOSS, CLOAK_REVEAL, EXPLORATION
}

class GameAudio(context: Context) {
    private val appContext = context.applicationContext

    private companion object { const val TAG = "CinematicLifeAudio" }
    private val pool: SoundPool
    private val ui: Int
    private val swing: Int
    private val hit: Int
    private val step: Int
    private val magic: Int
    private var music: MediaPlayer? = null
    private var outgoingMusic: MediaPlayer? = null
    private var ambience: MediaPlayer? = null
    private var musicAnimator: ValueAnimator? = null
    private var currentMusicResource: Int = 0
    private var currentMood: GameMusicMood = GameMusicMood.MAIN_MENU
    private var musicEnabled = true
    private var effectsEnabled = true
    private var appPaused = false

    init {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        pool = SoundPool.Builder().setAudioAttributes(attributes).setMaxStreams(10).build()
        ui = loadEffect(R.raw.ui_select, "ui_select")
        swing = loadEffect(R.raw.sword_swing, "sword_swing")
        hit = loadEffect(R.raw.sword_hit, "sword_hit")
        step = loadEffect(R.raw.footstep_stone, "footstep_stone")
        magic = loadEffect(R.raw.shadow_magic, "shadow_magic")
    }


    private fun loadEffect(resourceId: Int, assetName: String): Int {
        val sampleId = pool.load(appContext, resourceId, 1)
        if (sampleId == 0) Log.w(TAG, "Audio asset '$assetName' failed to load; the effect will be skipped safely.")
        return sampleId
    }

    fun playMenuMusic() = setMusicMood(GameMusicMood.MAIN_MENU)

    fun setMusicMood(mood: GameMusicMood) {
        currentMood = mood
        if (!musicEnabled || appPaused) return
        val resource = when (mood) {
            GameMusicMood.MAIN_MENU -> R.raw.menu_theme
            GameMusicMood.PRISON -> R.raw.prison_theme
            GameMusicMood.STEALTH -> R.raw.stealth_theme
            GameMusicMood.ESCAPE -> R.raw.escape_theme
            GameMusicMood.COMBAT -> R.raw.combat_theme
            GameMusicMood.BOSS -> R.raw.boss_theme
            GameMusicMood.CLOAK_REVEAL -> R.raw.cloak_reveal_theme
            GameMusicMood.EXPLORATION -> R.raw.exploration_theme
        }
        if (resource == currentMusicResource && music?.isPlaying == true) return
        crossFadeMusic(resource)
    }

    private fun crossFadeMusic(resource: Int) {
        val next = MediaPlayer.create(appContext, resource) ?: run {
            Log.w(TAG, "Could not create MediaPlayer for resource $resource; keeping the previous track.")
            return
        }
        next.isLooping = true
        next.setVolume(0f, 0f)
        next.start()
        musicAnimator?.cancel()
        outgoingMusic?.let { stale ->
            runCatching { if (stale.isPlaying) stale.stop() }
            runCatching { stale.release() }
        }
        outgoingMusic = null
        val old = music
        outgoingMusic = old
        music = next
        currentMusicResource = resource
        if (old == null) {
            next.setVolume(0.62f, 0.62f)
            return
        }
        musicAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 850L
            interpolator = DecelerateInterpolator()
            addUpdateListener { animator ->
                val amount = animator.animatedValue as Float
                runCatching { next.setVolume(0.62f * amount, 0.62f * amount) }
                runCatching { old.setVolume(0.62f * (1f - amount), 0.62f * (1f - amount)) }
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (outgoingMusic === old) outgoingMusic = null
                    runCatching { old.stop() }
                    old.release()
                }
            })
            start()
        }
    }

    fun setMusicEnabled(enabled: Boolean) {
        musicEnabled = enabled
        if (enabled) {
            if (!appPaused) setMusicMood(currentMood)
        } else {
            pauseMusicPlayers()
            stopAmbience()
        }
    }

    fun setEffectsEnabled(enabled: Boolean) { effectsEnabled = enabled }

    fun playChapterAmbience(chapterId: Int) {
        if (!musicEnabled || appPaused) return
        val resource = when (chapterId) {
            2, 8, 9 -> R.raw.rain_storm
            5 -> R.raw.forest_night
            6 -> R.raw.drowned_mines
            4 -> R.raw.frozen_wind
            7 -> R.raw.prison_drone
            else -> R.raw.prison_drone
        }
        ambience?.release()
        ambience = MediaPlayer.create(appContext, resource)?.apply {
            isLooping = true
            setVolume(0.28f, 0.28f)
            start()
        }
    }

    fun stopAmbience() {
        ambience?.let { runCatching { if (it.isPlaying) it.stop() }; it.release() }
        ambience = null
    }

    fun playUi() { if (effectsEnabled) pool.play(ui, 0.8f, 0.8f, 1, 0, 1f) }
    fun playSwing() { if (effectsEnabled) pool.play(swing, 1f, 1f, 1, 0, 1f) }
    fun playHit() { if (effectsEnabled) pool.play(hit, 1f, 1f, 1, 0, 1f) }
    fun playStep() { if (effectsEnabled) pool.play(step, 0.7f, 0.7f, 1, 0, 1f) }
    fun playMagic() { if (effectsEnabled) pool.play(magic, 1f, 1f, 1, 0, 1f) }

    fun pauseMusic() {
        appPaused = true
        pauseMusicPlayers()
        ambience?.let { runCatching { if (it.isPlaying) it.pause() } }
    }

    fun resumeMusic() {
        appPaused = false
        if (!musicEnabled) return
        if (music?.isPlaying != true) {
            runCatching { music?.start() }
            if (music == null) setMusicMood(currentMood)
        }
        ambience?.let { runCatching { if (!it.isPlaying) it.start() } }
    }

    private fun pauseMusicPlayers() {
        musicAnimator?.cancel()
        runCatching { if (music?.isPlaying == true) music?.pause() }
        runCatching { if (outgoingMusic?.isPlaying == true) outgoingMusic?.pause() }
    }

    private fun releaseMusic() {
        musicAnimator?.cancel()
        listOfNotNull(music, outgoingMusic).distinct().forEach { player ->
            runCatching { if (player.isPlaying) player.stop() }
            player.release()
        }
        music = null
        outgoingMusic = null
        currentMusicResource = 0
    }

    fun release() {
        releaseMusic()
        stopAmbience()
        pool.release()
    }
}

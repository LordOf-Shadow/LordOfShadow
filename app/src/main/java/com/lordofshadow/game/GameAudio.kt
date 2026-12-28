package com.lordofshadow.game

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.media.MediaPlayer

class GameAudio(context: Context) {
    private val appContext = context.applicationContext
    private val pool: SoundPool
    private val uiSound: Int
    private val hitSound: Int
    private val stepSound: Int
    private var ambient: MediaPlayer? = null

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        pool = SoundPool.Builder().setMaxStreams(5).setAudioAttributes(attrs).build()
        uiSound = pool.load(appContext, R.raw.ui_select, 1)
        hitSound = pool.load(appContext, R.raw.sword_hit, 1)
        stepSound = pool.load(appContext, R.raw.footstep, 1)
    }

    fun playUi() { pool.play(uiSound, 0.8f, 0.8f, 1, 0, 1f) }
    fun playHit() { pool.play(hitSound, 1f, 1f, 1, 0, 1f) }
    fun playFootstep() { pool.play(stepSound, 0.65f, 0.65f, 1, 0, 1f) }

    fun playAmbient() {
        if (ambient?.isPlaying == true) return
        ambient = MediaPlayer.create(appContext, R.raw.dark_ambient)?.apply {
            isLooping = true
            setVolume(0.35f, 0.35f)
            start()
        }
    }

    fun stopAmbient() { ambient?.stop(); ambient?.release(); ambient = null }

    fun release() {
        stopAmbient()
        pool.release()
    }
}

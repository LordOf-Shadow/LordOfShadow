package com.lordofshadow.game

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat

class MainActivity : AppCompatActivity() {
    private lateinit var audio: GameAudio

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        if (AppCompatDelegate.getApplicationLocales().toLanguageTags().isBlank()) {
            AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags("ar"))
        }
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).hide(
            WindowInsetsCompat.Type.systemBars()
        )
        audio = GameAudio(this)
        audio.playMenuMusic()
        FrameRateController.request(window, window.decorView.display, 60)
        setContent {
            LordOfShadowApp(
                audio = audio,
                onRefreshRate = { FrameRateController.request(window, window.decorView.display, it) }
            )
        }
    }

    override fun onPause() {
        audio.pauseMusic()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        audio.resumeMusic()
    }

    override fun onDestroy() {
        audio.release()
        super.onDestroy()
    }
}

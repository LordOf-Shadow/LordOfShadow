package com.lordofshadow.game

import android.os.Build
import android.view.Display
import android.view.Window

/**
 * Requests a preferred display refresh rate. Android/device thermal policy may override it.
 * This is not a guarantee that the renderer sustains the same FPS.
 */
object FrameRateController {
    fun request(window: Window, display: Display?, targetFps: Int) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val supported = display?.supportedModes?.map { it.refreshRate } ?: emptyList()
        val chosen = supported
            .filter { it <= targetFps + 0.5f }
            .maxOrNull()
            ?: supported.minByOrNull { kotlin.math.abs(it - targetFps) }
            ?: targetFps.toFloat()

        window.attributes = window.attributes.apply {
            preferredRefreshRate = chosen
        }
    }
}

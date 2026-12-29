package com.lordofshadow.core.graphics.gl

import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.lordofshadow.core.common.GraphicsQuality
import com.lordofshadow.game.gameplay.WorldState

/**
 * Jetpack Compose wrapper hosting the real-time OpenGL ES 3D GLSurfaceView
 * with proper Android lifecycle management and zero black viewport sizing glitches.
 */
@Composable
fun ShadowWorld3DView(
    world: WorldState,
    cameraYawRadians: Float,
    cameraPitchRadians: Float,
    quality: GraphicsQuality,
    modifier: Modifier = Modifier,
    renderScale: Float = 1.0f,
    effectsEnabled: Boolean = true,
    shadowQuality: Int = 2,
    textureQuality: Int = 2,
    viewDistance: Float = 1.0f,
    frameRateLimit: Int = 60,
    onTelemetry: ((RenderTelemetry) -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val renderer = remember {
        ShadowWorld3DRenderer(context.applicationContext, onTelemetry)
    }

    val glSurfaceView = remember {
        GLSurfaceView(context).apply {
            setEGLContextClientVersion(2)
            preserveEGLContextOnPause = true
            setRenderer(renderer)
            renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
        }
    }

    // Update live simulation snapshot directly into volatile renderer fields (zero Compose reallocation overhead)
    renderer.worldState = world
    renderer.cameraYawRadians = cameraYawRadians
    renderer.cameraPitchRadians = cameraPitchRadians
    renderer.graphicsQuality = quality
    renderer.renderScale = renderScale
    renderer.effectsEnabled = effectsEnabled
    renderer.shadowQuality = shadowQuality
    renderer.textureQuality = textureQuality
    renderer.viewDistance = viewDistance
    renderer.frameRateLimit = frameRateLimit

    DisposableEffect(lifecycleOwner, glSurfaceView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> glSurfaceView.onResume()
                Lifecycle.Event.ON_PAUSE -> glSurfaceView.onPause()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            glSurfaceView.queueEvent { renderer.release() }
        }
    }

    AndroidView(
        factory = { glSurfaceView },
        modifier = modifier
    )
}

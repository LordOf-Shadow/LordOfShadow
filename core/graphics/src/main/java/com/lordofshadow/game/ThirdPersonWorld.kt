package com.lordofshadow.game

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.google.android.filament.light.LightManager
import io.github.sceneview.SceneView
import io.github.sceneview.RenderQuality
import io.github.sceneview.FrameRatePolicy
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Position
import io.github.sceneview.rememberCameraNode
import io.github.sceneview.rememberEngine
import io.github.sceneview.rememberMainLightNode
import io.github.sceneview.rememberMaterialLoader
import io.github.sceneview.rememberModelInstance
import io.github.sceneview.rememberModelLoader
import kotlin.math.cos
import kotlin.math.sin

/** Filament-backed third-person scene for the prison/crypt vertical slice. */
@Composable
fun ThirdPersonWorld(
    playerX: Float,
    playerZ: Float,
    guardX: Float,
    guardZ: Float,
    guardVisible: Boolean,
    gateOpen: Boolean,
    hasShadowCloak: Boolean,
    isSanctum: Boolean,
    cameraYawDegrees: Float,
    onSceneReady: () -> Unit,
    cinematicShot: CinematicShot?,
    cinematic: Boolean,
    quality: GraphicsQuality,
    targetFps: Int,
    modifier: Modifier = Modifier
) {
    val engine = rememberEngine()
    val modelLoader = rememberModelLoader(engine)
    val materials = rememberMaterialLoader(engine)
    val camera = rememberCameraNode(engine) {
        position = Position(0f, 2.5f, 5.8f)
        lookAt(Position(0f, 1f, 0f))
    }

    val environmentPath = if (isSanctum) "models/shadow_sanctum.glb" else "models/prison_corridor.glb"
    val environment = rememberModelInstance(modelLoader, environmentPath)
    val hero = rememberModelInstance(modelLoader, "models/adam_blockout.glb")
    val guard = rememberModelInstance(modelLoader, "models/guard_blockout.glb")
    val gate = rememberModelInstance(modelLoader, "models/cell_gate.glb")
    val cloak = rememberModelInstance(modelLoader, "models/shadow_cloak.glb")

    val bodyMaterial = remember(materials) {
        materials.createColorInstance(Color(0xFF292832), metallic = 0.48f, roughness = 0.62f)
    }
    val headMaterial = remember(materials) {
        materials.createColorInstance(Color(0xFF9A765C), metallic = 0.05f, roughness = 0.82f)
    }
    val floorMaterial = remember(materials) {
        materials.createColorInstance(Color(0xFF292932), metallic = 0.08f, roughness = 0.9f)
    }

    LaunchedEffect(playerX, playerZ, cameraYawDegrees, cinematic, cinematicShot) {
        if (cinematic && cinematicShot != null) {
            camera.position = cinematicShot.camera
            camera.lookAt(cinematicShot.target)
        } else {
            val yaw = Math.toRadians(cameraYawDegrees.toDouble())
            val distance = 5.4f
            val cameraX = playerX + sin(yaw).toFloat() * distance
            val cameraZ = playerZ + cos(yaw).toFloat() * distance
            camera.position = Position(cameraX, 2.5f, cameraZ)
            camera.lookAt(Position(playerX, 1.05f, playerZ - 0.25f))
        }
    }

    Box(modifier = modifier.background(Color(0xFF090B10))) {
        SceneView(
            modifier = Modifier.fillMaxSize(),
            surfaceType = SurfaceType.Surface,
            engine = engine,
            modelLoader = modelLoader,
            materialLoader = materials,
            cameraNode = camera,
            cameraManipulator = null,
            frameRatePolicy = FrameRatePolicy.Continuous(maxFps = targetFps.coerceIn(30, 120)),
            renderQuality = when (quality) {
                GraphicsQuality.LOW -> RenderQuality.Performance
                GraphicsQuality.MEDIUM -> RenderQuality.Default
                GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> RenderQuality.Cinematic
            },
            mainLightNode = rememberMainLightNode(engine) {
                intensity = if (isSanctum) 24_000f else 15_000f
            },
            autoCenterContent = false
        ) {
            LightNode(
                type = LightManager.Type.POINT,
                intensity = if (isSanctum) 5_000f else 2_600f,
                position = Position(-3.8f, 3.1f, -4.0f)
            )
            LightNode(
                type = LightManager.Type.POINT,
                intensity = 1_900f,
                position = Position(4.2f, 2.8f, -9.0f)
            )

            environment?.let {
                ModelNode(modelInstance = it, position = Position(0f, 0f, 0f))
            } ?: run {
                PlaneNode(
                    size = io.github.sceneview.math.Size(x = 10f, y = 0f, z = 19f),
                    materialInstance = floorMaterial,
                    position = Position(0f, -0.08f, -7f)
                )
                CubeNode(
                    size = io.github.sceneview.math.Size(0.4f, 4.5f, 19f),
                    materialInstance = bodyMaterial,
                    position = Position(-4.9f, 2.1f, -7f)
                )
                CubeNode(
                    size = io.github.sceneview.math.Size(0.4f, 4.5f, 19f),
                    materialInstance = bodyMaterial,
                    position = Position(4.9f, 2.1f, -7f)
                )
            }

            if (!isSanctum && !gateOpen) {
                gate?.let {
                    ModelNode(modelInstance = it, position = Position(0f, 0f, 0f))
                }
            }

            hero?.let {
                ModelNode(
                    modelInstance = it,
                    scaleToUnits = 1.78f,
                    position = Position(playerX, 0f, playerZ),
                    autoAnimate = true
                )
            } ?: run {
                // Temporary rig placeholder only; replace with a rigged PBR character.
                CylinderNode(radius = 0.28f, height = 0.78f, materialInstance = bodyMaterial, position = Position(playerX, 0.92f, playerZ))
                SphereNode(radius = 0.19f, materialInstance = headMaterial, position = Position(playerX, 1.48f, playerZ))
            }

            if (guardVisible && !isSanctum) {
                guard?.let {
                    ModelNode(
                        modelInstance = it,
                        scaleToUnits = 1.95f,
                        position = Position(guardX, 0f, guardZ),
                        autoAnimate = true
                    )
                }
            }

            if (hasShadowCloak) {
                cloak?.let {
                    ModelNode(
                        modelInstance = it,
                        position = Position(playerX, 0f, playerZ - 0.02f),
                        autoAnimate = true
                    )
                }
            }
        }
    }

    LaunchedEffect(Unit) { onSceneReady() }
}

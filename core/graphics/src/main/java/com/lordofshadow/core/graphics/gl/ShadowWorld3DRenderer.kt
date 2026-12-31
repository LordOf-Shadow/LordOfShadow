package com.lordofshadow.core.graphics.gl

import android.content.Context
import android.graphics.BitmapFactory
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.GLUtils
import android.opengl.Matrix
import android.util.Log
import com.lordofshadow.core.animation.CharacterAnimState
import com.lordofshadow.core.common.GraphicsQuality
import com.lordofshadow.game.ai.AlertState
import com.lordofshadow.game.gameplay.BiomeProp
import com.lordofshadow.game.gameplay.BiomePropKind
import com.lordofshadow.game.gameplay.BossAttackPhase
import com.lordofshadow.game.gameplay.EnemyArchetype
import com.lordofshadow.game.gameplay.EnemyState
import com.lordofshadow.game.gameplay.GameRegion
import com.lordofshadow.game.gameplay.GameScreenMode
import com.lordofshadow.game.gameplay.PlayerState
import com.lordofshadow.game.gameplay.WeaponCatalog
import com.lordofshadow.game.gameplay.WeaponVisualStyle
import com.lordofshadow.game.gameplay.WorldState
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class RenderTelemetry(
    val fps: Float = 0f,
    val frameTimeMs: Float = 0f,
    val drawCalls: Int = 0,
    val loadedGlbCount: Int = 0,
    val totalGlbTriangles: Int = 0
)

/**
 * Hardware-accelerated real-time 3D OpenGL ES 2.0/3.0 renderer for LORD OF SHADOW.
 * Renders the Black Prison courtyard & Quiet Crypt sanctum, articulated Adam with
 * flowing violet-runed cloak & greatsword, guards, Warden of Chains boss, burning
 * braziers, knight statues, gothic towers, full-moon sky dome, and additive VFX.
 */
class ShadowWorld3DRenderer(
    private val context: Context,
    private val onTelemetry: ((RenderTelemetry) -> Unit)? = null
) : GLSurfaceView.Renderer {

    @Volatile
    var worldState: WorldState = WorldState()

    @Volatile
    var cameraYawRadians: Float = 0f

    @Volatile
    var cameraPitchRadians: Float = 0.14f

    @Volatile
    var graphicsQuality: GraphicsQuality = GraphicsQuality.HIGH

    @Volatile
    var renderScale: Float = 1.0f

    @Volatile
    var effectsEnabled: Boolean = true

    @Volatile
    var shadowQuality: Int = 2

    @Volatile
    var viewDistance: Float = 1.0f

    @Volatile
    var frameRateLimit: Int = 60

    @Volatile
    var textureQuality: Int = 2

    private var appliedViewDistance = 1.0f

    private val camera = ThirdPersonCamera()
    private val textures = ShadowProceduralTextures()

    private var worldProgram = 0
    private var skyProgram = 0
    private var particleProgram = 0

    private lateinit var boxMesh: GpuMesh
    private lateinit var cylMesh: GpuMesh
    private lateinit var coneMesh: GpuMesh
    private lateinit var sphereMesh: GpuMesh
    private lateinit var groundMesh: GpuMesh
    private lateinit var quadMesh: GpuMesh

    private val loadedGlbMeshes = mutableMapOf<String, GpuMesh>()
    private val glbTextureIds = mutableListOf<Int>()
    private var loadedGlbCount = 0
    private var totalGlbTriangles = 0
    private var portcullisLiftAnim = 0f
    private var lastFrameDt = 0.016f

    // Shader uniform & attribute handles
    private var uMvp = -1; private var uModel = -1; private var uUvScale = -1
    private var uTex = -1; private var uColor = -1; private var uEmissive = -1
    private var uMetallic = -1; private var uRoughness = -1; private var uUseTex = -1
    private var uRimStr = -1; private var uRimColor = -1
    private var uCamPos = -1; private var uMoonDir = -1; private var uMoonColor = -1
    private var uAmbient = -1; private var uFogColor = -1; private var uFogDensity = -1
    private var uLightCount = -1; private var uLightPos = -1; private var uLightColor = -1; private var uLightInt = -1
    private var aPos = -1; private var aNorm = -1; private var aUv = -1

    private var sVp = -1; private var sMoonDir = -1; private var sTime = -1; private var sIsCrypt = -1; private var sPos = -1
    private var pVp = -1; private var pScale = -1; private var pPos = -1; private var pCol = -1; private var pSize = -1

    // Matrices & scratch buffers
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val skyVpMatrix = FloatArray(16)
    private val skyViewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    private val lightPosBuf = FloatArray(8 * 3)
    private val lightColBuf = FloatArray(8 * 3)
    private val lightIntBuf = FloatArray(8)

    private val maxParticles = 320
    private val particlePosArr = FloatArray(maxParticles * 3)
    private val particleColArr = FloatArray(maxParticles * 4)
    private val particleSizeArr = FloatArray(maxParticles)
    private val particlePosBuf: FloatBuffer = ByteBuffer.allocateDirect(maxParticles * 3 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val particleColBuf: FloatBuffer = ByteBuffer.allocateDirect(maxParticles * 4 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
    private val particleSizeBuf: FloatBuffer = ByteBuffer.allocateDirect(maxParticles * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()

    private var viewWidth = 1280
    private var viewHeight = 720
    private var lastFrameNanos = System.nanoTime()
    private val frameCounter = AtomicInteger(0)
    private val telemetryWindowStart = AtomicLong(System.nanoTime())
    private var drawCallsThisFrame = 0

    // Moon shines from ahead-left above the gothic castle skyline
    private val moonDir = floatArrayOf(0.86f, 0.36f, -0.35f)

    private var prevAnimState = CharacterAnimState.IDLE
    private var animBlendTimer = 0f

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.04f, 0.04f, 0.09f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glDepthFunc(GLES20.GL_LEQUAL)
        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glCullFace(GLES20.GL_BACK)

        worldProgram = Shadow3DShaders.linkProgram(Shadow3DShaders.WORLD_VERTEX_SHADER, Shadow3DShaders.WORLD_FRAGMENT_SHADER)
        skyProgram = Shadow3DShaders.linkProgram(Shadow3DShaders.SKY_VERTEX_SHADER, Shadow3DShaders.SKY_FRAGMENT_SHADER)
        particleProgram = Shadow3DShaders.linkProgram(Shadow3DShaders.PARTICLE_VERTEX_SHADER, Shadow3DShaders.PARTICLE_FRAGMENT_SHADER)
        cacheHandles()

        boxMesh = Shadow3DMeshes.createUnitBox()
        cylMesh = Shadow3DMeshes.createCylinder(12, 0.5f, 0.5f)
        coneMesh = Shadow3DMeshes.createCylinder(10, 0.52f, 0.06f)
        sphereMesh = Shadow3DMeshes.createSphere(8, 12)
        groundMesh = Shadow3DMeshes.createGroundPlane()
        quadMesh = Shadow3DMeshes.createVerticalQuad()

        textures.initialize()
        loadBundledGlbAssets()
        camera.reset()
        lastFrameNanos = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        viewWidth = width.coerceAtLeast(1)
        viewHeight = height.coerceAtLeast(1)
        GLES20.glViewport(0, 0, viewWidth, viewHeight)
        val aspect = viewWidth.toFloat() / viewHeight.toFloat()
        Matrix.perspectiveM(projMatrix, 0, camera.fovDegrees, aspect, 0.25f, 145f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val targetFrameNanos = (1_000_000_000L / frameRateLimit.coerceIn(30, 120))
        val preNow = System.nanoTime()
        val elapsedSinceLast = preNow - lastFrameNanos
        if (elapsedSinceLast in 1 until targetFrameNanos) {
            val sleepMs = (targetFrameNanos - elapsedSinceLast) / 1_000_000L
            if (sleepMs > 0L) {
                try {
                    Thread.sleep(sleepMs)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                }
            }
        }

        val now = System.nanoTime()
        val dt = ((now - lastFrameNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameDt = dt
        lastFrameNanos = now
        drawCallsThisFrame = 0

        val clampedViewDist = viewDistance.coerceIn(0.65f, 1.35f)
        if (kotlin.math.abs(clampedViewDist - appliedViewDistance) > 0.02f) {
            appliedViewDistance = clampedViewDist
            val aspect = viewWidth.toFloat() / viewHeight.toFloat().coerceAtLeast(1f)
            Matrix.perspectiveM(projMatrix, 0, camera.fovDegrees, aspect, 0.25f, 145f * clampedViewDist)
        }

        val world = worldState
        val palette = biomePalette(world.region)
        val isCrypt = world.region == GameRegion.CRYPT

        // Smooth animated iron door/portcullis lift synchronized with simulation gateOpenProgress
        val targetGateLift = (if (world.lockedGateBounds == null) 3.8f else 0f) * world.gateOpenProgress.coerceIn(0f, 1f).let {
            if (world.gateOpened && it <= 0.01f) 1f else it
        }
        portcullisLiftAnim += (targetGateLift - portcullisLiftAnim) * (dt * 4.2f).coerceAtMost(1f)

        // Animation blend tracking
        if (world.player.animState != prevAnimState) {
            prevAnimState = world.player.animState
            animBlendTimer = 0f
        } else {
            animBlendTimer += dt
        }

        val effectiveYaw = if (world.screenMode == GameScreenMode.AUTO_ESCAPE) {
            -0.45f + sin(world.elapsedTime * 0.42f) * 0.42f
        } else {
            cameraYawRadians
        }
        val effectivePitch = if (world.screenMode == GameScreenMode.AUTO_ESCAPE) 0.22f else cameraPitchRadians
        // Prevent camera from clipping inside stone fountains or tall ruin pillars
        val cameraObstacles = buildList {
            addAll(world.walls)
            for (prop in world.biomeProps) {
                if (prop.kind == BiomePropKind.FOUNTAIN) {
                    val r = 78f * prop.scale
                    add(com.lordofshadow.game.world.RectBounds(prop.x - r, prop.y - r, prop.x + r, prop.y + r))
                }
            }
        }
        val cam = camera.update(
            playerWorldX = world.player.x,
            playerWorldY = world.player.y,
            playerElevation = world.player.yHeight,
            cameraYawRadians = effectiveYaw,
            cameraPitchRadians = effectivePitch,
            shakeAmount = world.cameraShake,
            elapsedTime = world.elapsedTime,
            walls = cameraObstacles,
            dt = dt
        )

        Matrix.setLookAtM(
            viewMatrix, 0,
            cam.eye.x, cam.eye.y, cam.eye.z,
            cam.target.x, cam.target.y, cam.target.z,
            0f, 1f, 0f
        )
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)

        // 1. Night Sky Dome with Full Moon, Storm Clouds & Stars
        drawSkyDome(cam, world.elapsedTime, palette.darkSky)

        // 2. Bind World Multi-Light Shader & Upload Dynamic Point Lights
        GLES20.glUseProgram(worldProgram)
        GLES20.glUniform3f(uCamPos, cam.eye.x, cam.eye.y, cam.eye.z)
        GLES20.glUniform3f(uMoonDir, moonDir[0], moonDir[1], moonDir[2])
        val fogScale = 1f / appliedViewDistance.coerceIn(0.65f, 1.35f)
        val shadowContrast = when (shadowQuality.coerceIn(0, 3)) {
            0 -> 1.18f
            1 -> 1.06f
            2 -> 0.96f
            else -> 0.88f
        }
        GLES20.glUniform3f(uMoonColor, palette.moon[0], palette.moon[1], palette.moon[2])
        GLES20.glUniform3f(
            uAmbient,
            palette.ambient[0] * shadowContrast,
            palette.ambient[1] * shadowContrast,
            palette.ambient[2] * shadowContrast
        )
        GLES20.glUniform3f(uFogColor, palette.fog[0], palette.fog[1], palette.fog[2])
        GLES20.glUniform1f(uFogDensity, palette.fogDensity * fogScale)
        uploadDynamicLights(world)

        // 3. Render Level Geometry
        drawFloor(world, palette)
        drawWallsAndArchitecture(world, palette)
        when {
            world.region == GameRegion.PRISON -> drawPrisonCourtyardProps(world)
            isCrypt -> drawCryptSanctumProps(world)
            world.region == GameRegion.ROYAL_THRONE -> {
                drawStageBraziers(world)
                drawRoyalThroneArchitecture(world)
            }
            else -> {
                drawStageBraziers(world)
                if (world.seals.isNotEmpty()) drawCryptSanctumProps(world)
                drawDynamicGateAndPortal(world, palette.rim)
            }
        }
        drawBiomeProps(world, palette.rim)
        drawCollectiblesAndPortals(world)

        // 4. Render Characters (Adam, Archetype Enemies, Bosses — including active death collapse animations!)
        drawAdam(world, world.player, world.elapsedTime, cam)
        for (g in world.guards) {
            if (!g.alive && g.deathTimer <= 0f) continue
            drawEnemy(world, g, world.elapsedTime, world.player.shadowSenseTimer > 0f)
        }

        // 5. Additive Particle VFX (Torches, Embers, Portal Vortex, Dust, Shadow Wisps, Combat Sparks)
        if (effectsEnabled) {
            drawParticles(world)
        }

        // 6. Frame-time & FPS telemetry
        val count = frameCounter.incrementAndGet()
        val elapsedNs = now - telemetryWindowStart.get()
        if (elapsedNs >= 500_000_000L) {
            val fps = count * 1_000_000_000f / elapsedNs.toFloat()
            val ms = 1000f / fps.coerceAtLeast(1f)
            onTelemetry?.invoke(
                RenderTelemetry(
                    fps = fps,
                    frameTimeMs = ms,
                    drawCalls = drawCallsThisFrame,
                    loadedGlbCount = loadedGlbCount,
                    totalGlbTriangles = totalGlbTriangles
                )
            )
            frameCounter.set(0)
            telemetryWindowStart.set(now)
        }
    }

    private fun drawSkyDome(cam: CameraSnapshot, time: Float, isCrypt: Boolean) {
        GLES20.glDepthMask(false)
        GLES20.glDisable(GLES20.GL_CULL_FACE)
        GLES20.glUseProgram(skyProgram)

        // Strip translation from viewMatrix so sky dome stays infinitely distant
        System.arraycopy(viewMatrix, 0, skyViewMatrix, 0, 16)
        skyViewMatrix[12] = 0f; skyViewMatrix[13] = 0f; skyViewMatrix[14] = 0f
        Matrix.multiplyMM(skyVpMatrix, 0, projMatrix, 0, skyViewMatrix, 0)

        GLES20.glUniformMatrix4fv(sVp, 1, false, skyVpMatrix, 0)
        GLES20.glUniform3f(sMoonDir, moonDir[0], moonDir[1], moonDir[2])
        GLES20.glUniform1f(sTime, time)
        GLES20.glUniform1f(sIsCrypt, if (isCrypt) 1f else 0f)
        boxMesh.draw(sPos, -1, -1)

        GLES20.glEnable(GLES20.GL_CULL_FACE)
        GLES20.glDepthMask(true)
        drawCallsThisFrame++
    }

    private fun uploadDynamicLights(world: WorldState) {
        val maxLights = when (graphicsQuality) {
            GraphicsQuality.LOW -> 4
            GraphicsQuality.MEDIUM -> 6
            GraphicsQuality.HIGH, GraphicsQuality.ULTRA -> 8
        }
        val px = world.player.x * S
        val pz = world.player.y * S

        // Sort torches by closeness to player so nearby flames always illuminate Adam & cobblestones
        val nearest = world.torches
            .sortedBy { (it.x * S - px) * (it.x * S - px) + (it.y * S - pz) * (it.y * S - pz) }
            .take(maxLights - 1)

        var idx = 0
        for (t in nearest) {
            val flick = 1f + sin(world.elapsedTime * 7.5f + t.phase) * 0.14f
            lightPosBuf[idx * 3] = t.x * S
            lightPosBuf[idx * 3 + 1] = 2.0f
            lightPosBuf[idx * 3 + 2] = t.y * S
            if (t.isViolet) {
                lightColBuf[idx * 3] = 0.68f
                lightColBuf[idx * 3 + 1] = 0.30f
                lightColBuf[idx * 3 + 2] = 1.00f
                lightIntBuf[idx] = 4.6f * flick
            } else {
                lightColBuf[idx * 3] = 1.00f
                lightColBuf[idx * 3 + 1] = 0.56f
                lightColBuf[idx * 3 + 2] = 0.18f
                lightIntBuf[idx] = 4.25f * flick
            }
            idx++
        }

        // Dedicated arcane violet glow from the eastern portal or player Shadow Cloak
        if (idx < maxLights) {
            val portalPos = world.exitPosition ?: world.cloakPedestalPosition
            if (portalPos != null) {
                lightPosBuf[idx * 3] = portalPos.x * S
                lightPosBuf[idx * 3 + 1] = 2.6f
                lightPosBuf[idx * 3 + 2] = portalPos.y * S
                lightColBuf[idx * 3] = 0.72f
                lightColBuf[idx * 3 + 1] = 0.30f
                lightColBuf[idx * 3 + 2] = 1.00f
                lightIntBuf[idx] = 5.4f + sin(world.elapsedTime * 3.2f) * 0.8f
                idx++
            }
        }

        GLES20.glUniform1i(uLightCount, idx)
        GLES20.glUniform3fv(uLightPos, 8, lightPosBuf, 0)
        GLES20.glUniform3fv(uLightColor, 8, lightColBuf, 0)
        GLES20.glUniform1fv(uLightInt, 8, lightIntBuf, 0)
    }

    private fun drawFloor(world: WorldState, palette: BiomePalette) {
        val w = world.region.worldWidth * S
        val d = world.region.worldHeight * S

        // Wide textured ground plane extending under outer battlements
        drawMesh(
            mesh = groundMesh,
            tx = w * 0.5f, ty = 0f, tz = d * 0.5f,
            sx = w + 18f, sy = 1f, sz = d + 18f,
            texId = textures.cobblestone,
            uvX = (w + 18f) * 0.38f, uvY = (d + 18f) * 0.38f,
            r = palette.floor[0],
            g = palette.floor[1],
            b = palette.floor[2],
            metallic = if (world.region == GameRegion.FROST_BRIDGE || world.region == GameRegion.DROWNED_MINES) 0.58f else 0.42f,
            roughness = if (world.region == GameRegion.FROST_BRIDGE) 0.18f else 0.28f,
            rimStrength = 0.08f,
            rimColor = palette.rim
        )

        if (world.region == GameRegion.PRISON) {
            // Grand stone staircase ascending toward the violet arched portal gate
            val stepCount = 7
            for (i in 0 until stepCount) {
                val frac = i.toFloat() / stepCount
                val stepX = (990f + i * 18f) * S
                val stepH = (frac * 1.85f) + 0.16f
                drawMesh(
                    mesh = boxMesh,
                    tx = stepX, ty = stepH * 0.5f, tz = 435f * S,
                    sx = 0.55f, sy = stepH, sz = 4.6f,
                    texId = textures.stoneWall,
                    uvX = 1.2f, uvY = 2.0f,
                    r = 0.78f, g = 0.76f, b = 0.86f,
                    metallic = 0.25f, roughness = 0.48f
                )
            }
            // Upper portal platform
            drawMesh(
                mesh = boxMesh,
                tx = 1230f * S, ty = 0.9f, tz = 435f * S,
                sx = 7.4f, sy = 1.8f, sz = 9.0f,
                texId = textures.cobblestone,
                uvX = 3f, uvY = 3.5f,
                r = 0.74f, g = 0.70f, b = 0.90f,
                metallic = 0.38f, roughness = 0.32f
            )
        } else if (world.region == GameRegion.ROYAL_THRONE) {
            // Crimson & gold royal runner down the throne hall center
            drawMesh(
                mesh = boxMesh,
                tx = w * 0.5f, ty = 0.04f, tz = d * 0.5f,
                sx = w * 0.80f, sy = 0.06f, sz = 3.8f,
                texId = textures.banner,
                r = 0.72f, g = 0.16f, b = 0.22f,
                metallic = 0.22f, roughness = 0.65f,
                rimStrength = 0.28f, rimColor = GOLD_RIM
            )
            // Twin gold border trims along the royal carpet
            drawMesh(mesh = boxMesh, tx = w * 0.5f, ty = 0.055f, tz = d * 0.5f - 1.92f, sx = w * 0.80f, sy = 0.04f, sz = 0.16f, r = 0.88f, g = 0.70f, b = 0.30f, metallic = 0.85f, roughness = 0.28f)
            drawMesh(mesh = boxMesh, tx = w * 0.5f, ty = 0.055f, tz = d * 0.5f + 1.92f, sx = w * 0.80f, sy = 0.04f, sz = 0.16f, r = 0.88f, g = 0.70f, b = 0.30f, metallic = 0.85f, roughness = 0.28f)

            // Stepped 3-tier Obsidian Throne dais
            val daisBaseX = 1320f * S
            drawMesh(mesh = boxMesh, tx = daisBaseX - 0.8f, ty = 0.20f, tz = d * 0.5f, sx = 7.4f, sy = 0.40f, sz = 9.4f, texId = textures.stoneWall, r = 0.30f, g = 0.24f, b = 0.40f, metallic = 0.42f, roughness = 0.42f, rimStrength = 0.38f, rimColor = GOLD_RIM)
            drawMesh(mesh = boxMesh, tx = daisBaseX, ty = 0.52f, tz = d * 0.5f, sx = 5.8f, sy = 0.64f, sz = 7.6f, texId = textures.stoneWall, r = 0.34f, g = 0.28f, b = 0.46f, metallic = 0.46f, roughness = 0.38f, rimStrength = 0.45f, rimColor = GOLD_RIM)
            drawMesh(mesh = boxMesh, tx = daisBaseX + 0.65f, ty = 0.88f, tz = d * 0.5f, sx = 4.2f, sy = 0.72f, sz = 5.8f, texId = textures.stoneWall, r = 0.38f, g = 0.30f, b = 0.52f, metallic = 0.50f, roughness = 0.36f, rimStrength = 0.52f, rimColor = VIOLET_RIM)
        }
    }

    private fun drawWallsAndArchitecture(world: WorldState, palette: BiomePalette) {
        val isInterior = world.region == GameRegion.CRYPT || world.region == GameRegion.DROWNED_MINES || world.region == GameRegion.ROYAL_THRONE
        val wallHeight = when (world.region) {
            GameRegion.CRYPT, GameRegion.ROYAL_THRONE -> 6.4f
            GameRegion.SHROUDED_FOREST -> 4.2f
            GameRegion.FROST_BRIDGE -> 3.6f
            else -> 5.8f
        }
        for (wall in world.walls) {
            val cx = (wall.left + wall.right) * 0.5f * S
            val cz = (wall.top + wall.bottom) * 0.5f * S
            val sw = ((wall.right - wall.left) * S).coerceAtLeast(0.4f)
            val sd = ((wall.bottom - wall.top) * S).coerceAtLeast(0.4f)

            drawMesh(
                mesh = boxMesh,
                tx = cx, ty = wallHeight * 0.5f, tz = cz,
                sx = sw, sy = wallHeight, sz = sd,
                texId = textures.stoneWall,
                uvX = maxOf(sw, sd) * 0.55f, uvY = wallHeight * 0.44f,
                r = palette.wall[0],
                g = palette.wall[1],
                b = palette.wall[2],
                metallic = if (world.region == GameRegion.FROST_BRIDGE) 0.48f else 0.24f,
                roughness = if (world.region == GameRegion.FROST_BRIDGE) 0.30f else 0.62f,
                rimStrength = 0.28f,
                rimColor = palette.rim
            )

            // Crisp dark base plinth grounding the wall sharply into the floor
            drawMesh(
                mesh = boxMesh,
                tx = cx, ty = 0.26f, tz = cz,
                sx = sw + 0.16f, sy = 0.52f, sz = sd + 0.16f,
                texId = textures.stoneWall,
                uvX = maxOf(sw, sd) * 0.52f, uvY = 0.35f,
                r = palette.wall[0] * 0.62f,
                g = palette.wall[1] * 0.62f,
                b = palette.wall[2] * 0.68f,
                metallic = 0.28f, roughness = 0.58f
            )

            // Razor-sharp ground contact shadow skirt hugging wall base
            drawMesh(
                mesh = groundMesh,
                tx = cx, ty = 0.015f, tz = cz,
                sx = sw + 1.05f, sy = 1f, sz = sd + 1.05f,
                texId = textures.shadowDisc,
                r = 0.0f, g = 0.0f, b = 0.0f, a = 0.62f,
                depthWrite = false
            )

            // Sharp overhanging battlement coping cap + thin edge highlight rib
            drawMesh(
                mesh = boxMesh,
                tx = cx, ty = wallHeight + 0.19f, tz = cz,
                sx = sw + 0.30f, sy = 0.38f, sz = sd + 0.30f,
                texId = textures.stoneWall,
                uvX = maxOf(sw, sd) * 0.45f, uvY = 0.45f,
                r = palette.wall[0] * 0.90f,
                g = palette.wall[1] * 0.90f,
                b = palette.wall[2] * 0.96f,
                metallic = 0.28f, roughness = 0.54f,
                rimStrength = 0.34f, rimColor = palette.rim
            )
            // Corner/end stone pilasters for sharp architectural rhythm on longer walls
            val longLen = maxOf(sw, sd)
            if (longLen > 3.2f) {
                val steps = (longLen / 4.8f).toInt().coerceIn(1, 5)
                val horiz = sw >= sd
                for (i in 0..steps) {
                    val f = -0.46f + (i.toFloat() / steps) * 0.92f
                    val px = if (horiz) cx + sw * f else cx
                    val pz = if (horiz) cz else cz + sd * f
                    drawMesh(
                        mesh = boxMesh,
                        tx = px, ty = wallHeight * 0.5f, tz = pz,
                        sx = if (horiz) 0.52f else sw + 0.22f,
                        sy = wallHeight + 0.08f,
                        sz = if (horiz) sd + 0.22f else 0.52f,
                        texId = textures.stoneWall,
                        uvX = 0.45f, uvY = wallHeight * 0.4f,
                        r = palette.wall[0] * 0.80f,
                        g = palette.wall[1] * 0.80f,
                        b = palette.wall[2] * 0.88f,
                        metallic = 0.26f, roughness = 0.60f,
                        rimStrength = 0.26f, rimColor = palette.rim
                    )
                }
            }
        }

        if (!isInterior && !world.region.isForest && world.region != GameRegion.FROST_BRIDGE) {
            // Distant monumental Gothic Castle skyline towers rising above the eastern wall
            val towers = listOf(
                Triple(36.5f, 4.5f, 15f),
                Triple(36.5f, 10.8f, 22f),
                Triple(38.0f, 17.0f, 16f),
                Triple(35.8f, 0.8f, 12f),
                Triple(35.8f, 20.5f, 13f),
                Triple(28.0f, -2.2f, 12.5f),
                Triple(28.0f, 23.5f, 12.5f)
            )
            for ((tx, tz, th) in towers) {
                drawMesh(
                    mesh = boxMesh,
                    tx = tx, ty = th * 0.5f, tz = tz,
                    sx = 4.2f, sy = th, sz = 4.2f,
                    texId = textures.stoneWall,
                    uvX = 1.6f, uvY = th * 0.25f,
                    r = palette.wall[0] * 0.72f, g = palette.wall[1] * 0.72f, b = palette.wall[2] * 0.82f,
                    metallic = 0.18f, roughness = 0.82f,
                    rimStrength = 0.22f, rimColor = palette.rim
                )
                // Gothic spire roof
                drawMesh(
                    mesh = coneMesh,
                    tx = tx, ty = th + 2.4f, tz = tz,
                    sx = 4.8f, sy = 4.8f, sz = 4.8f,
                    texId = textures.iron,
                    r = 0.26f, g = 0.26f, b = 0.36f,
                    metallic = 0.55f, roughness = 0.55f
                )
            }
        }
    }

    private fun drawPrisonCourtyardProps(world: WorldState) {
        // 1. Twin colossal stone Knight Statues flanking the grand staircase (matching reference screenshot!)
        drawKnightStatue(26.6f, 7.6f, facingYaw = PI.toFloat())
        drawKnightStatue(26.6f, 14.1f, facingYaw = PI.toFloat())

        // 2. Iron-bar Prison Cages on courtyard left/north flank with prisoner silhouettes
        drawIronCage(8.4f, 6.2f, hasPrisoner = true)
        drawIronCage(8.4f, 15.8f, hasPrisoner = true)
        drawIronCage(16.0f, 3.6f, hasPrisoner = false)

        // 3. Wooden cargo crates & chained prison cart
        val crates = listOf(
            Triple(10.6f, 13.8f, 1.0f),
            Triple(10.7f, 14.9f, 0.82f),
            Triple(11.4f, 14.1f, 0.72f),
            Triple(16.5f, 17.5f, 1.05f),
            Triple(17.7f, 17.4f, 0.85f),
            Triple(10.6f, 7.8f, 0.92f)
        )
        val crateGlb = loadedGlbMeshes["wooden_crate"]
        for ((cx, cz, sc) in crates) {
            drawStaticShadow(cx, cz, rx = sc * 0.72f, rz = sc * 0.72f, alpha = 0.62f)
            if (crateGlb != null) {
                drawGlbNormalized(
                    mesh = crateGlb,
                    tx = cx, baseY = 0f, tz = cz,
                    targetHeight = sc,
                    yawDeg = (cx * 37f + cz * 19f) % 360f,
                    r = 0.92f, g = 0.84f, b = 0.74f,
                    metallic = 0.08f, roughness = 0.84f,
                    rimStrength = 0.24f
                )
            } else {
                drawMesh(
                    mesh = boxMesh,
                    tx = cx, ty = sc * 0.5f, tz = cz,
                    sx = sc, sy = sc, sz = sc,
                    texId = textures.wood,
                    r = 0.88f, g = 0.78f, b = 0.68f,
                    metallic = 0.08f, roughness = 0.86f
                )
            }
        }
        // Chained wooden cart
        drawMesh(mesh = boxMesh, tx = 13.0f, ty = 0.72f, tz = 15.6f, sx = 2.4f, sy = 0.78f, sz = 1.35f, texId = textures.wood, r = 0.76f, g = 0.66f, b = 0.58f, roughness = 0.86f)
        drawMesh(mesh = cylMesh, tx = 12.2f, ty = 0.40f, tz = 14.85f, sx = 0.80f, sy = 0.14f, sz = 0.80f, rotX = 90f, texId = textures.wood, r = 0.55f, g = 0.44f, b = 0.36f)
        drawMesh(mesh = cylMesh, tx = 13.8f, ty = 0.40f, tz = 14.85f, sx = 0.80f, sy = 0.14f, sz = 0.80f, rotX = 90f, texId = textures.wood, r = 0.55f, g = 0.44f, b = 0.36f)

        // 4. Red Royal Banners hanging down the castle wall flanking the violet portal
        drawMesh(mesh = quadMesh, tx = 27.6f, ty = 5.4f, tz = 6.9f, sx = 2.1f, sy = 4.2f, sz = 1f, rotY = -90f, texId = textures.banner, r = 1f, g = 0.92f, b = 0.92f, roughness = 0.85f)
        drawMesh(mesh = quadMesh, tx = 27.6f, ty = 5.4f, tz = 14.9f, sx = 2.1f, sy = 4.2f, sz = 1f, rotY = -90f, texId = textures.banner, r = 1f, g = 0.92f, b = 0.92f, roughness = 0.85f)

        // 5. Burning iron Braziers matching world torch positions (with warm floor glow + cast shadow!)
        for (t in world.torches) {
            val bx = t.x * S
            val bz = t.y * S
            val flick = 0.92f + sin(world.elapsedTime * 11f + t.phase) * 0.16f
            drawFireBrazier(bx, bz, t.isViolet, flick, world.elapsedTime, t.phase)
        }

        // 6. Adam's cell block doorway arch & barred door frame (matching sealed partition at x=210..310, y=530..570)
        val cellDoorX = 260f * S
        val cellDoorZ = 550f * S
        drawMesh(mesh = boxMesh, tx = 210f * S, ty = 2.6f, tz = cellDoorZ, sx = 0.55f, sy = 5.2f, sz = 1.25f, texId = textures.stoneWall, r = 0.54f, g = 0.52f, b = 0.62f)
        drawMesh(mesh = boxMesh, tx = 310f * S, ty = 2.6f, tz = cellDoorZ, sx = 0.55f, sy = 5.2f, sz = 1.25f, texId = textures.stoneWall, r = 0.54f, g = 0.52f, b = 0.62f)
        drawMesh(mesh = boxMesh, tx = cellDoorX, ty = 5.0f, tz = cellDoorZ, sx = 3.1f, sy = 0.72f, sz = 1.38f, texId = textures.stoneWall, r = 0.58f, g = 0.54f, b = 0.66f)
        // Open iron cell bar frame hinged to the left pillar
        for (i in 0..2) {
            drawMesh(mesh = cylMesh, tx = 216f * S + i * 0.14f, ty = 2.1f, tz = cellDoorZ - 0.68f - i * 0.22f, sx = 0.06f, sy = 4.1f, sz = 0.06f, texId = textures.iron, r = 0.44f, g = 0.42f, b = 0.50f, metallic = 0.88f)
        }

        // 7. Overhead dark timber courtyard beams & hanging iron chains
        for (bx in listOf(10.5f, 16.5f, 22.5f)) {
            drawMesh(mesh = boxMesh, tx = bx, ty = 6.2f, tz = 10.8f, sx = 0.48f, sy = 0.46f, sz = 18.8f, texId = textures.wood, r = 0.30f, g = 0.22f, b = 0.16f, roughness = 0.90f)
            // Hanging chains
            drawMesh(mesh = cylMesh, tx = bx, ty = 4.8f, tz = 6.6f, sx = 0.06f, sy = 2.6f, sz = 0.06f, texId = textures.iron, r = 0.46f, g = 0.44f, b = 0.52f, metallic = 0.9f)
            drawMesh(mesh = cylMesh, tx = bx, ty = 4.9f, tz = 15.0f, sx = 0.06f, sy = 2.4f, sz = 0.06f, texId = textures.iron, r = 0.46f, g = 0.44f, b = 0.52f, metallic = 0.9f)
        }

        // 8. Grand Stone Entrance Archway behind Adam's starting corridor
        drawMesh(mesh = boxMesh, tx = 1.6f, ty = 3.0f, tz = 8.4f, sx = 1.1f, sy = 5.8f, sz = 1.1f, texId = textures.stoneWall, r = 0.54f, g = 0.52f, b = 0.64f)
        drawMesh(mesh = boxMesh, tx = 1.6f, ty = 3.0f, tz = 13.3f, sx = 1.1f, sy = 5.8f, sz = 1.1f, texId = textures.stoneWall, r = 0.54f, g = 0.52f, b = 0.64f)
        drawMesh(mesh = boxMesh, tx = 1.6f, ty = 6.0f, tz = 10.85f, sx = 1.4f, sy = 1.1f, sz = 6.2f, texId = textures.stoneWall, r = 0.58f, g = 0.55f, b = 0.68f)

        // 9. Fortified Gatehouse Doorway + Sliding Iron Portcullis + Gothic Violet Portal
        val gateX = 28.3f
        val gateZ = 10.88f
        // Heavy gatehouse buttresses & crenellated arch
        drawMesh(mesh = boxMesh, tx = gateX, ty = 3.8f, tz = gateZ - 2.3f, sx = 1.85f, sy = 6.6f, sz = 1.35f, texId = textures.stoneWall, r = 0.62f, g = 0.60f, b = 0.75f, rimStrength = 0.30f, rimColor = VIOLET_RIM)
        drawMesh(mesh = boxMesh, tx = gateX, ty = 3.8f, tz = gateZ + 2.3f, sx = 1.85f, sy = 6.6f, sz = 1.35f, texId = textures.stoneWall, r = 0.62f, g = 0.60f, b = 0.75f, rimStrength = 0.30f, rimColor = VIOLET_RIM)
        drawMesh(mesh = boxMesh, tx = gateX, ty = 7.0f, tz = gateZ, sx = 2.1f, sy = 1.45f, sz = 6.4f, texId = textures.stoneWall, r = 0.62f, g = 0.60f, b = 0.75f)
        // Battlement merlons atop gatehouse
        for (m in -2..2) {
            drawMesh(mesh = boxMesh, tx = gateX, ty = 8.05f, tz = gateZ + m * 1.25f, sx = 1.9f, sy = 0.75f, sz = 0.62f, texId = textures.stoneWall, r = 0.56f, g = 0.54f, b = 0.68f)
        }
        // Glowing keystone rune above doorway
        drawMesh(mesh = boxMesh, tx = gateX - 1.05f, ty = 6.75f, tz = gateZ, sx = 0.22f, sy = 0.72f, sz = 0.72f, rotX = 45f, r = 0.72f, g = 0.34f, b = 1.0f, emR = 0.9f, emG = 0.3f, emB = 1.5f)

        // Glowing Violet Portal Energy Curtain
        val pulse = 0.85f + sin(world.elapsedTime * 3.5f) * 0.22f
        val portalAlpha = if (world.gateOpened) 0.94f else 0.72f
        drawMesh(
            mesh = boxMesh,
            tx = gateX + 0.35f, ty = 3.8f, tz = gateZ,
            sx = 0.18f, sy = 4.9f, sz = 3.4f,
            r = 0.56f, g = 0.22f, b = 0.96f, a = portalAlpha,
            emR = 0.75f * pulse, emG = 0.24f * pulse, emB = 1.25f * pulse,
            rimStrength = 0.6f, rimColor = VIOLET_RIM
        )

        // Sliding Iron Portcullis (smoothly animated lift when unlocked!)
        val portcullisLift = portcullisLiftAnim
        val isLocked = world.lockedGateBounds != null
        // Glowing floor threshold rune bar indicating locked (crimson) vs open (emerald/violet)
        drawMesh(
            mesh = boxMesh,
            tx = gateX - 0.18f, ty = 0.06f, tz = gateZ,
            sx = 0.42f, sy = 0.12f, sz = 3.65f,
            r = if (isLocked) 0.95f else 0.36f,
            g = if (isLocked) 0.18f else 0.92f,
            b = if (isLocked) 0.24f else 0.65f,
            emR = if (isLocked) 0.85f * pulse else 0.22f * pulse,
            emG = if (isLocked) 0.12f else 0.82f * pulse,
            emB = if (isLocked) 0.16f else 0.60f * pulse
        )
        val gateSwing = (portcullisLiftAnim / 3.8f).coerceIn(0f, 1f) * 86f
        for (side in listOf(-1f, 1f)) {
            val hingeZ = gateZ + side * 1.72f
            val leafYaw = side * gateSwing
            val leafRad = (leafYaw * PI / 180.0).toFloat()
            val leafOffsetX = sin(leafRad) * 0.85f * side
            val leafOffsetZ = -cos(leafRad) * 0.85f * side
            drawMesh(
                mesh = boxMesh,
                tx = gateX - 0.18f + leafOffsetX, ty = 2.45f, tz = hingeZ + leafOffsetZ,
                sx = 0.16f, sy = 4.6f, sz = 1.66f,
                rotY = leafYaw,
                texId = textures.iron,
                r = 0.34f, g = 0.32f, b = 0.40f,
                metallic = 0.90f, roughness = 0.30f,
                rimStrength = 0.36f, rimColor = if (isLocked) CRIMSON_RIM else GOLD_RIM
            )
        }
        for (i in -3..3) {
            drawMesh(
                mesh = cylMesh,
                tx = gateX - 0.18f, ty = 3.7f + portcullisLift, tz = gateZ + i * 0.48f,
                sx = 0.11f, sy = 4.9f, sz = 0.11f,
                texId = textures.iron,
                r = 0.50f, g = 0.48f, b = 0.58f,
                metallic = 0.90f, roughness = 0.30f
            )
        }
        drawMesh(mesh = boxMesh, tx = gateX - 0.18f, ty = 2.0f + portcullisLift, tz = gateZ, sx = 0.18f, sy = 0.22f, sz = 3.55f, texId = textures.iron, r = 0.48f, g = 0.44f, b = 0.54f, metallic = 0.90f)
        drawMesh(mesh = boxMesh, tx = gateX - 0.18f, ty = 4.2f + portcullisLift, tz = gateZ, sx = 0.18f, sy = 0.22f, sz = 3.55f, texId = textures.iron, r = 0.48f, g = 0.44f, b = 0.54f, metallic = 0.90f)
    }

    private fun drawRoyalThroneArchitecture(world: WorldState) {
        val w = world.region.worldWidth * S
        val d = world.region.worldHeight * S
        val midZ = d * 0.5f
        val pulse = 0.86f + sin(world.elapsedTime * 2.4f) * 0.18f
        val throneX = 1385f * S

        // 1. Monumental Eclipse Rose Window behind King Darius's throne
        val roseX = w - 1.35f
        drawMesh(mesh = cylMesh, tx = roseX, ty = 5.4f, tz = midZ, sx = 8.4f, sy = 0.24f, sz = 8.4f, rotZ = 90f, r = 0.86f, g = 0.68f, b = 0.28f, metallic = 0.88f, roughness = 0.24f, rimStrength = 0.72f, rimColor = GOLD_RIM)
        drawMesh(mesh = cylMesh, tx = roseX - 0.08f, ty = 5.4f, tz = midZ, sx = 7.4f, sy = 0.22f, sz = 7.4f, rotZ = 90f, r = 0.48f, g = 0.16f, b = 0.88f, emR = 0.68f * pulse, emG = 0.22f * pulse, emB = 1.25f * pulse)
        drawMesh(mesh = cylMesh, tx = roseX - 0.16f, ty = 5.4f, tz = midZ, sx = 4.8f, sy = 0.22f, sz = 4.8f, rotZ = 90f, r = 0.05f, g = 0.03f, b = 0.09f, metallic = 0.4f)
        // Radiating gothic window mullions
        for (i in 0 until 6) {
            drawMesh(mesh = boxMesh, tx = roseX - 0.20f, ty = 5.4f, tz = midZ, sx = 0.12f, sy = 0.24f, sz = 7.8f, rotX = i * 30f, r = 0.82f, g = 0.64f, b = 0.28f, metallic = 0.88f)
        }

        // 2. Ornate Jagged Eclipse Throne on top of the obsidian dais
        drawMesh(mesh = boxMesh, tx = throneX, ty = 1.72f, tz = midZ, sx = 1.55f, sy = 0.85f, sz = 2.0f, texId = textures.iron, r = 0.18f, g = 0.14f, b = 0.26f, metallic = 0.86f, rimStrength = 0.55f, rimColor = GOLD_RIM)
        // Tall gothic backrest & jagged crown spires
        drawMesh(mesh = boxMesh, tx = throneX + 0.55f, ty = 3.85f, tz = midZ, sx = 0.48f, sy = 4.4f, sz = 1.95f, texId = textures.iron, r = 0.16f, g = 0.12f, b = 0.24f, metallic = 0.88f, rimStrength = 0.7f, rimColor = VIOLET_RIM)
        drawMesh(mesh = coneMesh, tx = throneX + 0.55f, ty = 6.7f, tz = midZ, sx = 0.56f, sy = 2.2f, sz = 0.56f, texId = textures.iron, r = 0.22f, g = 0.16f, b = 0.32f, metallic = 0.90f, rimStrength = 0.7f, rimColor = GOLD_RIM)
        drawMesh(mesh = coneMesh, tx = throneX + 0.55f, ty = 6.0f, tz = midZ - 0.82f, sx = 0.42f, sy = 1.75f, sz = 0.42f, rotX = -10f, texId = textures.iron, r = 0.20f, g = 0.15f, b = 0.30f, metallic = 0.90f)
        drawMesh(mesh = coneMesh, tx = throneX + 0.55f, ty = 6.0f, tz = midZ + 0.82f, sx = 0.42f, sy = 1.75f, sz = 0.42f, rotX = 10f, texId = textures.iron, r = 0.20f, g = 0.15f, b = 0.30f, metallic = 0.90f)
        // Throne armrests with golden orbs
        drawMesh(mesh = boxMesh, tx = throneX + 0.05f, ty = 2.35f, tz = midZ - 0.98f, sx = 1.35f, sy = 0.28f, sz = 0.28f, texId = textures.iron, r = 0.26f, g = 0.22f, b = 0.34f, metallic = 0.86f)
        drawMesh(mesh = boxMesh, tx = throneX + 0.05f, ty = 2.35f, tz = midZ + 0.98f, sx = 1.35f, sy = 0.28f, sz = 0.28f, texId = textures.iron, r = 0.26f, g = 0.22f, b = 0.34f, metallic = 0.86f)
        // Glowing violet rune core embedded above seat
        drawMesh(mesh = sphereMesh, tx = throneX + 0.28f, ty = 4.25f, tz = midZ, sx = 0.48f, sy = 0.68f, sz = 0.32f, r = 0.78f, g = 0.30f, b = 1.0f, emR = 1.1f * pulse, emG = 0.32f * pulse, emB = 1.7f * pulse)

        // 3. Towering Colonnade Arches spanning the grand hall
        for (px in listOf(400f * S, 720f * S, 1040f * S)) {
            drawMesh(mesh = boxMesh, tx = px, ty = 6.9f, tz = midZ, sx = 1.15f, sy = 0.95f, sz = 14.5f, texId = textures.stoneWall, r = 0.42f, g = 0.36f, b = 0.54f, rimStrength = 0.36f, rimColor = GOLD_RIM)
            drawMesh(mesh = boxMesh, tx = px, ty = 3.2f, tz = 210f * S, sx = 2.15f, sy = 6.4f, sz = 2.15f, texId = textures.stoneWall, r = 0.48f, g = 0.42f, b = 0.60f, rimStrength = 0.28f, rimColor = VIOLET_RIM)
            drawMesh(mesh = boxMesh, tx = px, ty = 3.2f, tz = 710f * S, sx = 2.15f, sy = 6.4f, sz = 2.15f, texId = textures.stoneWall, r = 0.48f, g = 0.42f, b = 0.60f, rimStrength = 0.28f, rimColor = VIOLET_RIM)
        }

        // 4. Grand Western Entrance Doorway Arch behind Adam
        drawMesh(mesh = boxMesh, tx = 1.7f, ty = 3.4f, tz = midZ - 2.6f, sx = 1.35f, sy = 6.8f, sz = 1.25f, texId = textures.stoneWall, r = 0.48f, g = 0.42f, b = 0.60f, rimStrength = 0.35f, rimColor = GOLD_RIM)
        drawMesh(mesh = boxMesh, tx = 1.7f, ty = 3.4f, tz = midZ + 2.6f, sx = 1.35f, sy = 6.8f, sz = 1.25f, texId = textures.stoneWall, r = 0.48f, g = 0.42f, b = 0.60f, rimStrength = 0.35f, rimColor = GOLD_RIM)
        drawMesh(mesh = boxMesh, tx = 1.7f, ty = 7.0f, tz = midZ, sx = 1.65f, sy = 1.25f, sz = 6.8f, texId = textures.stoneWall, r = 0.50f, g = 0.44f, b = 0.62f, rimStrength = 0.4f, rimColor = GOLD_RIM)
    }

    private fun drawKnightStatue(x: Float, z: Float, facingYaw: Float) {
        val deg = (facingYaw * 180f / PI).toFloat()
        drawStaticShadow(x, z, 1.55f, 1.55f, 0.65f)
        val statueGlb = loadedGlbMeshes["knight_statue"]
        if (statueGlb != null) {
            drawGlbNormalized(
                mesh = statueGlb, tx = x, baseY = 0f, tz = z,
                targetHeight = 4.9f, yawDeg = deg,
                r = 0.76f, g = 0.76f, b = 0.86f,
                metallic = 0.45f, roughness = 0.50f,
                rimStrength = 0.38f, rimColor = MOON_RIM
            )
            return
        }
        drawMesh(mesh = boxMesh, tx = x, ty = 1.0f, tz = z, sx = 1.85f, sy = 2.0f, sz = 1.85f, texId = textures.stoneWall, r = 0.66f, g = 0.66f, b = 0.76f)
        drawMesh(mesh = boxMesh, tx = x, ty = 2.65f, tz = z, sx = 0.82f, sy = 1.3f, sz = 0.56f, rotY = deg, texId = textures.stoneWall, r = 0.72f, g = 0.72f, b = 0.82f, rimStrength = 0.26f, rimColor = MOON_RIM)
        drawMesh(mesh = boxMesh, tx = x, ty = 3.85f, tz = z, sx = 1.15f, sy = 1.2f, sz = 0.68f, rotY = deg, texId = textures.stoneWall, r = 0.76f, g = 0.76f, b = 0.86f, rimStrength = 0.32f, rimColor = MOON_RIM)
        drawMesh(mesh = boxMesh, tx = x, ty = 4.28f, tz = z, sx = 1.62f, sy = 0.42f, sz = 0.62f, rotY = deg, texId = textures.iron, r = 0.68f, g = 0.70f, b = 0.82f, metallic = 0.45f, roughness = 0.55f)
        drawMesh(mesh = sphereMesh, tx = x, ty = 4.78f, tz = z, sx = 0.54f, sy = 0.64f, sz = 0.54f, texId = textures.iron, r = 0.72f, g = 0.74f, b = 0.84f, metallic = 0.45f, roughness = 0.55f)
        val sx = x + cos(facingYaw) * 0.48f
        val sz = z + sin(facingYaw) * 0.48f
        drawMesh(mesh = boxMesh, tx = sx, ty = 3.2f, tz = sz, sx = 0.14f, sy = 2.3f, sz = 0.22f, texId = textures.iron, r = 0.78f, g = 0.78f, b = 0.90f, metallic = 0.7f, roughness = 0.35f)
    }

    private fun drawIronCage(x: Float, z: Float, hasPrisoner: Boolean) {
        drawStaticShadow(x, z, 2.2f, 2.2f, 0.58f)
        val cageGlb = loadedGlbMeshes["iron_cage"]
        if (cageGlb != null) {
            drawGlbNormalized(
                mesh = cageGlb, tx = x, baseY = 0f, tz = z,
                targetHeight = 2.85f, yawDeg = 0f,
                r = 0.48f, g = 0.46f, b = 0.54f,
                metallic = 0.82f, roughness = 0.38f,
                rimStrength = 0.32f, rimColor = MOON_RIM
            )
            if (hasPrisoner) {
                drawMesh(mesh = boxMesh, tx = x, ty = 0.90f, tz = z, sx = 0.48f, sy = 0.95f, sz = 0.40f, r = 0.14f, g = 0.11f, b = 0.14f)
                drawMesh(mesh = sphereMesh, tx = x, ty = 1.56f, tz = z, sx = 0.30f, sy = 0.32f, sz = 0.30f, r = 0.22f, g = 0.18f, b = 0.18f)
            }
            return
        }
        drawMesh(mesh = boxMesh, tx = x, ty = 0.14f, tz = z, sx = 2.6f, sy = 0.28f, sz = 2.6f, texId = textures.stoneWall, r = 0.55f, g = 0.52f, b = 0.60f)
        drawMesh(mesh = boxMesh, tx = x, ty = 2.85f, tz = z, sx = 2.6f, sy = 0.22f, sz = 2.6f, texId = textures.iron, r = 0.35f, g = 0.33f, b = 0.38f, metallic = 0.82f)
        for (i in -2..2) {
            val off = i * 0.56f
            drawMesh(mesh = cylMesh, tx = x + off, ty = 1.48f, tz = z + 1.24f, sx = 0.08f, sy = 2.6f, sz = 0.08f, texId = textures.iron, r = 0.40f, g = 0.38f, b = 0.46f, metallic = 0.86f)
            drawMesh(mesh = cylMesh, tx = x + off, ty = 1.48f, tz = z - 1.24f, sx = 0.08f, sy = 2.6f, sz = 0.08f, texId = textures.iron, r = 0.40f, g = 0.38f, b = 0.46f, metallic = 0.86f)
            drawMesh(mesh = cylMesh, tx = x + 1.24f, ty = 1.48f, tz = z + off, sx = 0.08f, sy = 2.6f, sz = 0.08f, texId = textures.iron, r = 0.40f, g = 0.38f, b = 0.46f, metallic = 0.86f)
            drawMesh(mesh = cylMesh, tx = x - 1.24f, ty = 1.48f, tz = z + off, sx = 0.08f, sy = 2.6f, sz = 0.08f, texId = textures.iron, r = 0.40f, g = 0.38f, b = 0.46f, metallic = 0.86f)
        }
        if (hasPrisoner) {
            drawMesh(mesh = boxMesh, tx = x, ty = 0.90f, tz = z, sx = 0.48f, sy = 0.95f, sz = 0.40f, r = 0.14f, g = 0.11f, b = 0.14f)
            drawMesh(mesh = sphereMesh, tx = x, ty = 1.56f, tz = z, sx = 0.30f, sy = 0.32f, sz = 0.30f, r = 0.22f, g = 0.18f, b = 0.18f)
        }
    }

    private fun drawFireBrazier(bx: Float, bz: Float, isViolet: Boolean, flick: Float, time: Float, phase: Float, distSqToPlayer: Float = 0f) {
        // 1. Soft feathered warm firelight pool on the floor around the brazier (true alpha radial falloff!)
        val poolSize = 4.2f + sin(time * 7.8f + phase) * 0.38f + cos(time * 13.4f + phase * 1.7f) * 0.18f
        drawMesh(
            mesh = groundMesh,
            tx = bx, ty = 0.022f, tz = bz,
            sx = poolSize, sy = 1f, sz = poolSize,
            texId = textures.fireGlow,
            r = if (isViolet) 0.72f else 1.0f,
            g = if (isViolet) 0.30f else 0.62f,
            b = if (isViolet) 1.0f else 0.18f,
            a = 0.38f * flick,
            emR = if (isViolet) 0.45f else 0.72f,
            emG = if (isViolet) 0.14f else 0.32f,
            emB = if (isViolet) 0.75f else 0.08f,
            depthWrite = false,
            additive = true
        )
        // 2. Soft feathered pedestal contact shadow directly underneath
        drawStaticShadow(bx, bz, 1.32f, 1.32f, 0.72f)
        // 3. Brazier mesh (user-uploaded GLB when available)
        val brazierGlb = loadedGlbMeshes["brazier"]
        if (brazierGlb != null) {
            drawGlbNormalized(
                mesh = brazierGlb, tx = bx, baseY = 0f, tz = bz,
                targetHeight = 1.28f, yawDeg = 0f,
                r = 0.46f, g = 0.44f, b = 0.50f,
                metallic = 0.78f, roughness = 0.44f,
                rimStrength = 0.34f, rimColor = if (isViolet) VIOLET_RIM else GOLD_RIM
            )
        } else {
            drawMesh(mesh = boxMesh, tx = bx, ty = 0.35f, tz = bz, sx = 0.68f, sy = 0.70f, sz = 0.68f, texId = textures.stoneWall, r = 0.48f, g = 0.46f, b = 0.54f)
            drawMesh(mesh = coneMesh, tx = bx, ty = 0.90f, tz = bz, sx = 0.88f, sy = 0.44f, sz = 0.88f, rotX = 180f, texId = textures.iron, r = 0.36f, g = 0.34f, b = 0.40f, metallic = 0.72f, roughness = 0.46f)
        }
        // 4. Genuine layered animated 3D flames using crossed translucent flame ribbons (NO solid cone/sphere!)
        val swayA = sin(time * 8.4f + phase) * 9.5f
        val swayB = cos(time * 10.6f + phase * 1.4f) * 8.0f
        val heightPulseA = 0.94f + sin(time * 12.2f + phase) * 0.16f + cos(time * 6.5f + phase * 2.1f) * 0.08f
        val heightPulseB = 0.90f + cos(time * 14.0f + phase * 0.8f) * 0.18f
        val isDetailed = distSqToPlayer < 420f // Distance LOD

        val outerCol = if (isViolet) floatArrayOf(0.68f, 0.20f, 1.0f) else floatArrayOf(1.0f, 0.34f, 0.06f)
        val midCol = if (isViolet) floatArrayOf(0.86f, 0.46f, 1.0f) else floatArrayOf(1.0f, 0.68f, 0.16f)
        val coreCol = if (isViolet) floatArrayOf(0.98f, 0.84f, 1.0f) else floatArrayOf(1.0f, 0.96f, 0.72f)

        // Outer crimson/orange crossed flame tongues
        for (i in 0 until (if (isDetailed) 3 else 2)) {
            val angle = i * (if (isDetailed) 60f else 90f) + phase * 18f + sin(time * 2.2f + phase + i) * 14f
            val hScale = (1.16f + (i % 2) * 0.14f) * heightPulseA * flick
            val wScale = (0.74f + (i % 2) * 0.08f) * (0.94f + cos(time * 11f + i) * 0.08f)
            drawMesh(
                mesh = quadMesh,
                tx = bx, ty = 1.48f + (hScale - 1f) * 0.28f, tz = bz,
                sx = wScale, sy = hScale, sz = 1f,
                rotY = angle, rotZ = swayA * (if (i % 2 == 0) 1f else -0.75f),
                texId = textures.flameCore,
                r = outerCol[0], g = outerCol[1], b = outerCol[2], a = 0.82f,
                emR = outerCol[0] * 1.45f * flick, emG = outerCol[1] * 1.15f * flick, emB = outerCol[2] * 1.1f * flick,
                depthWrite = false,
                additive = true
            )
        }
        // Inner bright amber/yellow-white flame core
        val coreAngles = if (isDetailed) floatArrayOf(22f, 112f) else floatArrayOf(45f)
        for ((idx, baseAng) in coreAngles.withIndex()) {
            drawMesh(
                mesh = quadMesh,
                tx = bx, ty = 1.36f + (heightPulseB - 1f) * 0.16f, tz = bz,
                sx = 0.46f * flick, sy = 0.84f * heightPulseB * flick, sz = 1f,
                rotY = baseAng - time * 18f + phase * 24f, rotZ = swayB * (if (idx == 0) -0.8f else 0.8f),
                texId = textures.flameCore,
                r = midCol[0], g = midCol[1], b = midCol[2], a = 0.92f,
                emR = coreCol[0] * 1.55f * flick, emG = coreCol[1] * 1.45f * flick, emB = coreCol[2] * 1.25f * flick,
                depthWrite = false,
                additive = true
            )
        }
        // 5. Rising translucent dark-ash smoke puffs drifting gently upward (detailed LOD only)
        if (isDetailed) {
            val smokeCount = 2
            for (s in 0 until smokeCount) {
                val life = ((time * 0.42f + s * 0.5f + phase * 0.13f) % 1f)
                val driftX = sin(time * 1.4f + phase + s * 2.3f) * (0.12f + life * 0.45f)
                val driftZ = cos(time * 1.1f + phase + s * 1.9f) * (0.10f + life * 0.35f)
                val smokeSize = 0.48f + life * 0.92f
                val smokeAlpha = sin(life * PI.toFloat()) * 0.34f
                drawMesh(
                    mesh = quadMesh,
                    tx = bx + driftX, ty = 1.95f + life * 1.85f, tz = bz + driftZ,
                    sx = smokeSize, sy = smokeSize, sz = 1f,
                    rotY = phase * 40f + s * 80f + time * 12f,
                    texId = textures.smokePuff,
                    r = if (isViolet) 0.24f else 0.22f,
                    g = if (isViolet) 0.18f else 0.20f,
                    b = if (isViolet) 0.30f else 0.24f,
                    a = smokeAlpha,
                    depthWrite = false
                )
            }
        }
    }

    private fun drawStageBraziers(world: WorldState) {
        val px = world.player.x * S
        val pz = world.player.y * S
        for (t in world.torches) {
            val bx = t.x * S
            val bz = t.y * S
            val dx = bx - px
            val dz = bz - pz
            val flick = 0.92f + sin(world.elapsedTime * 11f + t.phase) * 0.14f + cos(world.elapsedTime * 17.5f + t.phase) * 0.06f
            drawFireBrazier(bx, bz, t.isViolet, flick, world.elapsedTime, t.phase, dx * dx + dz * dz)
        }
    }

    private fun drawDynamicGateAndPortal(world: WorldState, rimColor: FloatArray) {
        val pulse = 0.85f + sin(world.elapsedTime * 3.5f) * 0.22f
        world.exitPosition?.let { exit ->
            val ex = exit.x * S
            val ez = exit.y * S
            drawMesh(mesh = boxMesh, tx = ex, ty = 3.2f, tz = ez - 2.1f, sx = 1.2f, sy = 5.6f, sz = 1.0f, texId = textures.stoneWall, r = 0.56f, g = 0.54f, b = 0.70f, rimStrength = 0.35f, rimColor = rimColor)
            drawMesh(mesh = boxMesh, tx = ex, ty = 3.2f, tz = ez + 2.1f, sx = 1.2f, sy = 5.6f, sz = 1.0f, texId = textures.stoneWall, r = 0.56f, g = 0.54f, b = 0.70f, rimStrength = 0.35f, rimColor = rimColor)
            drawMesh(mesh = boxMesh, tx = ex, ty = 6.0f, tz = ez, sx = 1.5f, sy = 1.1f, sz = 5.4f, texId = textures.stoneWall, r = 0.58f, g = 0.56f, b = 0.72f)
            val portalAlpha = if (world.gateOpened) 0.94f else 0.50f
            drawMesh(
                mesh = boxMesh,
                tx = ex, ty = 3.0f, tz = ez,
                sx = 0.22f, sy = 4.8f, sz = 3.2f,
                r = 0.56f, g = 0.24f, b = 0.96f, a = portalAlpha,
                emR = 0.78f * pulse, emG = 0.26f * pulse, emB = 1.28f * pulse,
                rimStrength = 0.65f, rimColor = VIOLET_RIM
            )
        }
        // Carved stone doorway arch around the gate opening (always visible so players see the real door!)
        world.gatePosition?.let { gp ->
            val gx = gp.x * S
            val gz = gp.y * S
            drawMesh(mesh = boxMesh, tx = gx, ty = 3.4f, tz = gz - 2.2f, sx = 1.6f, sy = 6.2f, sz = 1.15f, texId = textures.stoneWall, r = 0.54f, g = 0.52f, b = 0.68f, rimStrength = 0.32f, rimColor = rimColor)
            drawMesh(mesh = boxMesh, tx = gx, ty = 3.4f, tz = gz + 2.2f, sx = 1.6f, sy = 6.2f, sz = 1.15f, texId = textures.stoneWall, r = 0.54f, g = 0.52f, b = 0.68f, rimStrength = 0.32f, rimColor = rimColor)
            drawMesh(mesh = boxMesh, tx = gx, ty = 6.4f, tz = gz, sx = 1.85f, sy = 1.25f, sz = 5.8f, texId = textures.stoneWall, r = 0.58f, g = 0.55f, b = 0.70f)
            val lift = portcullisLiftAnim
            val isLocked = world.lockedGateBounds != null
            // Glowing doorway threshold bar showing locked vs passable state
            drawMesh(
                mesh = boxMesh,
                tx = gx, ty = 0.06f, tz = gz,
                sx = 0.46f, sy = 0.12f, sz = 3.85f,
                r = if (isLocked) 0.95f else 0.36f,
                g = if (isLocked) 0.18f else 0.92f,
                b = if (isLocked) 0.24f else 0.65f,
                emR = if (isLocked) 0.85f * pulse else 0.22f * pulse,
                emG = if (isLocked) 0.12f else 0.82f * pulse,
                emB = if (isLocked) 0.16f else 0.60f * pulse
            )
            for (i in -3..3) {
                drawMesh(
                    mesh = cylMesh,
                    tx = gx, ty = 2.6f + lift, tz = gz + i * 0.52f,
                    sx = 0.12f, sy = 5.1f, sz = 0.12f,
                    texId = textures.iron,
                    r = 0.54f, g = 0.50f, b = 0.60f,
                    metallic = 0.90f, roughness = 0.28f
                )
            }
            drawMesh(mesh = boxMesh, tx = gx, ty = 1.7f + lift, tz = gz, sx = 0.20f, sy = 0.20f, sz = 3.65f, texId = textures.iron, r = 0.50f, g = 0.46f, b = 0.56f, metallic = 0.90f)
            drawMesh(mesh = boxMesh, tx = gx, ty = 3.6f + lift, tz = gz, sx = 0.20f, sy = 0.20f, sz = 3.65f, texId = textures.iron, r = 0.50f, g = 0.46f, b = 0.56f, metallic = 0.90f)
        }
    }

    private fun drawBiomeProps(world: WorldState, rimColor: FloatArray) {
        val t = world.elapsedTime
        for (prop: BiomeProp in world.biomeProps) {
            val px = prop.x * S
            val pz = prop.y * S
            val sc = prop.scale
            when (prop.kind) {
                BiomePropKind.TREE -> {
                    drawMesh(mesh = cylMesh, tx = px, ty = 1.6f * sc, tz = pz, sx = 0.58f * sc, sy = 3.2f * sc, sz = 0.58f * sc, texId = textures.wood, r = 0.34f, g = 0.24f, b = 0.18f, roughness = 0.90f)
                    drawMesh(mesh = coneMesh, tx = px, ty = 3.4f * sc, tz = pz, sx = 2.8f * sc, sy = 2.4f * sc, sz = 2.8f * sc, r = 0.11f, g = 0.28f, b = 0.18f, rimStrength = 0.25f, rimColor = FOREST_RIM)
                    drawMesh(mesh = coneMesh, tx = px, ty = 4.6f * sc, tz = pz, sx = 2.2f * sc, sy = 2.2f * sc, sz = 2.2f * sc, r = 0.13f, g = 0.34f, b = 0.22f, rimStrength = 0.28f, rimColor = FOREST_RIM)
                    drawMesh(mesh = coneMesh, tx = px, ty = 5.6f * sc, tz = pz, sx = 1.5f * sc, sy = 1.8f * sc, sz = 1.5f * sc, r = 0.16f, g = 0.40f, b = 0.26f, rimStrength = 0.32f, rimColor = FOREST_RIM)
                }
                BiomePropKind.CRYSTAL -> {
                    val pulse = 0.85f + sin(t * 2.8f + px) * 0.2f
                    drawMesh(mesh = coneMesh, tx = px, ty = 1.3f * sc, tz = pz, sx = 0.78f * sc, sy = 2.6f * sc, sz = 0.78f * sc, rotY = t * 14f, r = 0.42f, g = 0.72f, b = 1.0f, emR = 0.32f * pulse, emG = 0.58f * pulse, emB = 1.05f * pulse, metallic = 0.65f, roughness = 0.18f)
                }
                BiomePropKind.ICE_SPIRE -> {
                    drawMesh(mesh = coneMesh, tx = px, ty = 2.4f * sc, tz = pz, sx = 1.5f * sc, sy = 4.8f * sc, sz = 1.5f * sc, rotZ = 6f, r = 0.66f, g = 0.86f, b = 1.0f, a = 0.88f, emR = 0.14f, emG = 0.30f, emB = 0.52f, metallic = 0.72f, roughness = 0.14f, rimStrength = 0.65f, rimColor = ICE_RIM)
                }
                BiomePropKind.BANNER -> {
                    drawMesh(mesh = cylMesh, tx = px, ty = 2.8f * sc, tz = pz, sx = 0.12f, sy = 5.6f * sc, sz = 0.12f, texId = textures.iron, r = 0.46f, g = 0.42f, b = 0.36f, metallic = 0.8f)
                    drawMesh(mesh = quadMesh, tx = px, ty = 3.8f * sc, tz = pz + 0.12f, sx = 1.35f * sc, sy = 2.6f * sc, sz = 1f, texId = textures.banner, r = 0.96f, g = 0.86f, b = 0.86f, roughness = 0.82f)
                }
                BiomePropKind.WATER_POOL -> {
                    drawMesh(mesh = cylMesh, tx = px, ty = 0.03f, tz = pz, sx = 4.2f * sc, sy = 0.04f, sz = 3.4f * sc, r = 0.10f, g = 0.36f, b = 0.48f, a = 0.72f, emR = 0.05f, emG = 0.18f, emB = 0.28f, metallic = 0.90f, roughness = 0.08f)
                }
                BiomePropKind.RUIN_PILLAR -> {
                    drawMesh(mesh = cylMesh, tx = px, ty = 1.9f * sc, tz = pz, sx = 1.05f * sc, sy = 3.8f * sc, sz = 1.05f * sc, texId = textures.stoneWall, r = 0.60f, g = 0.58f, b = 0.66f, rimStrength = 0.24f, rimColor = rimColor)
                    drawMesh(mesh = boxMesh, tx = px, ty = 3.85f * sc, tz = pz, sx = 1.45f * sc, sy = 0.38f, sz = 1.45f * sc, texId = textures.stoneWall, r = 0.54f, g = 0.52f, b = 0.62f)
                }
                BiomePropKind.BRAZIER_STATUE -> {
                    val flick = 0.92f + sin(t * 9.5f + px) * 0.16f
                    drawMesh(mesh = boxMesh, tx = px, ty = 1.0f * sc, tz = pz, sx = 1.2f * sc, sy = 2.0f * sc, sz = 1.2f * sc, texId = textures.stoneWall, r = 0.46f, g = 0.44f, b = 0.52f, rimStrength = 0.28f, rimColor = GOLD_RIM)
                    drawMesh(mesh = coneMesh, tx = px, ty = 2.25f * sc, tz = pz, sx = 1.2f * sc, sy = 0.56f, sz = 1.2f * sc, rotX = 180f, texId = textures.iron, r = 0.38f, g = 0.34f, b = 0.40f, metallic = 0.78f)
                    val sway = sin(t * 8.2f + px) * 8f
                    drawMesh(mesh = quadMesh, tx = px, ty = 2.86f * sc, tz = pz, sx = 0.72f * sc, sy = 1.15f * flick * sc, sz = 1f, rotY = t * 18f, rotZ = sway, texId = textures.flameCore, r = 1.0f, g = 0.48f, b = 0.10f, a = 0.88f, emR = 1.45f * flick, emG = 0.75f * flick, emB = 0.18f * flick, depthWrite = false, additive = true)
                    drawMesh(mesh = quadMesh, tx = px, ty = 2.82f * sc, tz = pz, sx = 0.62f * sc, sy = 1.02f * flick * sc, sz = 1f, rotY = t * 18f + 90f, rotZ = -sway, texId = textures.flameCore, r = 1.0f, g = 0.82f, b = 0.36f, a = 0.90f, emR = 1.55f * flick, emG = 1.1f * flick, emB = 0.42f * flick, depthWrite = false, additive = true)
                }
                BiomePropKind.LAVA_POOL -> {
                    val pulse = 0.88f + sin(t * 3.8f + px) * 0.16f
                    drawMesh(mesh = cylMesh, tx = px, ty = 0.04f, tz = pz, sx = 4.4f * sc, sy = 0.05f, sz = 3.6f * sc, r = 0.95f, g = 0.32f, b = 0.05f, emR = 1.15f * pulse, emG = 0.38f * pulse, emB = 0.06f, metallic = 0.25f, roughness = 0.22f)
                    drawMesh(mesh = cylMesh, tx = px, ty = 0.06f, tz = pz, sx = 2.6f * sc, sy = 0.04f, sz = 2.0f * sc, r = 1.0f, g = 0.72f, b = 0.18f, emR = 1.35f * pulse, emG = 0.78f * pulse, emB = 0.14f)
                }
                BiomePropKind.ASH_TREE -> {
                    drawMesh(mesh = cylMesh, tx = px, ty = 1.8f * sc, tz = pz, sx = 0.52f * sc, sy = 3.6f * sc, sz = 0.52f * sc, texId = textures.wood, r = 0.18f, g = 0.14f, b = 0.14f, roughness = 0.92f, rimStrength = 0.38f, rimColor = CRIMSON_RIM)
                    drawMesh(mesh = coneMesh, tx = px, ty = 3.5f * sc, tz = pz, sx = 2.2f * sc, sy = 1.9f * sc, sz = 2.2f * sc, rotZ = 8f, r = 0.22f, g = 0.14f, b = 0.12f, emR = 0.32f, emG = 0.09f, emB = 0.02f)
                    drawMesh(mesh = sphereMesh, tx = px + 0.3f * sc, ty = 3.8f * sc, tz = pz, sx = 0.35f * sc, sy = 0.35f * sc, sz = 0.35f * sc, r = 1.0f, g = 0.45f, b = 0.08f, emR = 1.2f, emG = 0.48f, emB = 0.08f)
                }
                BiomePropKind.FOUNTAIN -> {
                    // Gothic tiered stone basin + animated shimmering water + rising spout
                    val ripplePulse = 0.96f + sin(t * 3.6f + px) * 0.05f
                    val jetBob = 0.85f + sin(t * 7.2f + pz) * 0.18f
                    // Outer carved stone rim
                    drawMesh(mesh = cylMesh, tx = px, ty = 0.26f * sc, tz = pz, sx = 3.5f * sc, sy = 0.52f * sc, sz = 3.5f * sc, texId = textures.stoneWall, r = 0.48f, g = 0.46f, b = 0.54f, rimStrength = 0.32f, rimColor = MOON_RIM)
                    // Lower animated water surface
                    drawMesh(mesh = cylMesh, tx = px, ty = 0.46f * sc, tz = pz, sx = 3.0f * sc * ripplePulse, sy = 0.06f, sz = 3.0f * sc * ripplePulse, r = 0.16f, g = 0.52f, b = 0.72f, a = 0.84f, emR = 0.08f, emG = 0.28f, emB = 0.45f, metallic = 0.92f, roughness = 0.06f)
                    // Center pedestal & upper tier bowl
                    drawMesh(mesh = cylMesh, tx = px, ty = 0.95f * sc, tz = pz, sx = 0.58f * sc, sy = 1.15f * sc, sz = 0.58f * sc, texId = textures.stoneWall, r = 0.52f, g = 0.50f, b = 0.58f)
                    drawMesh(mesh = cylMesh, tx = px, ty = 1.50f * sc, tz = pz, sx = 1.48f * sc, sy = 0.22f * sc, sz = 1.48f * sc, texId = textures.stoneWall, r = 0.54f, g = 0.52f, b = 0.60f, rimStrength = 0.36f, rimColor = ICE_RIM)
                    drawMesh(mesh = cylMesh, tx = px, ty = 1.62f * sc, tz = pz, sx = 1.24f * sc * ripplePulse, sy = 0.05f, sz = 1.24f * sc * ripplePulse, r = 0.28f, g = 0.68f, b = 0.88f, a = 0.86f, emR = 0.14f, emG = 0.38f, emB = 0.60f, metallic = 0.90f, roughness = 0.06f)
                    // Animated translucent water jet column
                    drawMesh(mesh = coneMesh, tx = px, ty = 2.02f * sc, tz = pz, sx = 0.28f * sc, sy = 0.92f * sc * jetBob, sz = 0.28f * sc, r = 0.68f, g = 0.90f, b = 1.0f, a = 0.72f, emR = 0.26f, emG = 0.52f, emB = 0.82f)
                }
            }
        }
    }

    private fun drawCryptSanctumProps(world: WorldState) {
        drawStageBraziers(world)
        for (seal in world.seals) {
            val sx = seal.x * S
            val sz = seal.y * S
            val bob = sin(world.elapsedTime * 2.5f + sx) * 0.10f
            val em = if (seal.activated) 1.35f else 0.55f
            val sLower = seal.name.lowercase()
            val (shrineKey, sRim, glowR, glowG, glowB) = when {
                "root" in sLower || "الجذور" in seal.name -> ShrineVisual("root_shrine", FOREST_RIM, 0.28f, 0.92f, 0.48f)
                "mist" in sLower || "الضباب" in seal.name -> ShrineVisual("mist_shrine", ICE_RIM, 0.38f, 0.72f, 1.0f)
                "moon" in sLower || "القمر" in seal.name -> ShrineVisual("moon_shrine", VIOLET_RIM, 0.76f, 0.42f, 1.0f)
                else -> ShrineVisual("moon_shrine", VIOLET_RIM, 0.72f, 0.34f, 1.0f)
            }
            drawStaticShadow(sx, sz, 1.65f, 1.65f, 0.65f)
            // Soft magical floor aura ring beneath each shrine
            drawMesh(
                mesh = groundMesh,
                tx = sx, ty = 0.03f, tz = sz,
                sx = 3.2f, sy = 1f, sz = 3.2f,
                texId = textures.fireGlow,
                r = glowR, g = glowG, b = glowB, a = if (seal.activated) 0.55f else 0.32f,
                emR = glowR * em * 0.65f, emG = glowG * em * 0.65f, emB = glowB * em * 0.65f,
                depthWrite = false,
                additive = true
            )
            val shrineGlb = loadedGlbMeshes[shrineKey]
            if (shrineGlb != null) {
                drawGlbNormalized(
                    mesh = shrineGlb,
                    tx = sx, baseY = 0f, tz = sz,
                    targetHeight = 3.15f,
                    yawDeg = if (seal.activated) world.elapsedTime * 10f else 0f,
                    r = 0.78f + glowR * 0.18f,
                    g = 0.78f + glowG * 0.18f,
                    b = 0.84f + glowB * 0.16f,
                    emR = glowR * em * 0.25f,
                    emG = glowG * em * 0.25f,
                    emB = glowB * em * 0.25f,
                    metallic = 0.38f, roughness = 0.48f,
                    rimStrength = if (seal.activated) 0.88f else 0.52f,
                    rimColor = sRim
                )
            } else {
                drawMesh(mesh = cylMesh, tx = sx, ty = 0.12f, tz = sz, sx = 1.6f, sy = 0.24f, sz = 1.6f, r = 0.28f, g = 0.18f, b = 0.42f, emR = 0.4f * em, emG = 0.12f * em, emB = 0.9f * em)
                drawMesh(mesh = boxMesh, tx = sx, ty = 1.35f + bob, tz = sz, sx = 0.46f, sy = 0.86f, sz = 0.46f, rotY = world.elapsedTime * 48f, r = 0.65f, g = 0.32f, b = 1.0f, emR = 0.72f * em, emG = 0.20f * em, emB = 1.25f * em)
            }
        }
        world.cloakPedestalPosition?.let { altar ->
            val ax = altar.x * S
            val az = altar.y * S
            val ready = world.seals.all { it.activated }
            drawMesh(mesh = cylMesh, tx = ax, ty = 0.45f, tz = az, sx = 2.4f, sy = 0.9f, sz = 2.4f, texId = textures.stoneWall, r = 0.44f, g = 0.34f, b = 0.62f, rimStrength = 0.45f, rimColor = VIOLET_RIM)
            if (!world.player.hasCloak) {
                val bob = sin(world.elapsedTime * 3.0f) * 0.22f
                val em = if (ready) 1.5f else 0.5f
                drawMesh(mesh = boxMesh, tx = ax, ty = 2.0f + bob, tz = az, sx = 0.85f, sy = 1.35f, sz = 0.28f, rotY = world.elapsedTime * 32f, texId = textures.cloak, emR = 0.68f * em, emG = 0.22f * em, emB = 1.2f * em)
            }
        }
        if (world.region == GameRegion.CRYPT) {
            drawDynamicGateAndPortal(world, VIOLET_RIM)
        }
    }

    private fun drawCollectiblesAndPortals(world: WorldState) {
        val bob = sin(world.elapsedTime * 3.6f) * 0.14f
        val spin = world.elapsedTime * 80f
        world.metalFragmentPosition?.let { f ->
            drawMesh(mesh = boxMesh, tx = f.x * S, ty = 0.72f + bob, tz = f.y * S, sx = 0.38f, sy = 0.16f, sz = 0.14f, rotY = spin, r = 0.82f, g = 0.84f, b = 0.94f, emR = 0.35f, emG = 0.40f, emB = 0.65f, metallic = 0.92f, roughness = 0.2f)
        }
        world.evidencePosition?.takeIf { !world.evidenceRead }?.let { e ->
            drawMesh(mesh = boxMesh, tx = e.x * S, ty = 0.80f + bob, tz = e.y * S, sx = 0.36f, sy = 0.08f, sz = 0.48f, rotY = spin * 0.5f, r = 0.92f, g = 0.80f, b = 0.52f, emR = 0.52f, emG = 0.36f, emB = 0.10f)
        }
        world.keyPosition?.let { k ->
            // Detailed medieval forged iron Prison Key silhouette with gold/eclipse shimmer
            val kx = k.x * S; val kz = k.y * S; val ky = 0.98f + bob
            val rk = spin
            // Key bow (ornate head ring)
            drawMesh(mesh = cylMesh, tx = kx - cos(rk * PI / 180.0).toFloat() * 0.22f, ty = ky, tz = kz + sin(rk * PI / 180.0).toFloat() * 0.22f, sx = 0.30f, sy = 0.09f, sz = 0.30f, rotY = rk, rotZ = 90f, r = 0.96f, g = 0.78f, b = 0.28f, emR = 0.85f, emG = 0.58f, emB = 0.16f, metallic = 0.94f, roughness = 0.20f)
            // Key shaft
            drawMesh(mesh = boxMesh, tx = kx, ty = ky, tz = kz, sx = 0.56f, sy = 0.07f, sz = 0.07f, rotY = rk, r = 0.86f, g = 0.72f, b = 0.34f, emR = 0.72f, emG = 0.48f, emB = 0.12f, metallic = 0.95f, roughness = 0.20f)
            // Key teeth bit
            drawMesh(mesh = boxMesh, tx = kx + cos(rk * PI / 180.0).toFloat() * 0.22f, ty = ky - 0.10f, tz = kz - sin(rk * PI / 180.0).toFloat() * 0.22f, sx = 0.16f, sy = 0.14f, sz = 0.06f, rotY = rk, r = 1.0f, g = 0.84f, b = 0.30f, emR = 0.95f, emG = 0.68f, emB = 0.14f, metallic = 0.95f, roughness = 0.18f)
        }
    }

    private fun glbYawOffset(key: String): Float = when (key) {
        "adam_master", "adam_hero", "darius" -> 180f
        else -> 0f
    }

    /**
     * Renders Adam using the user's uploaded adam_master.glb (20K tris + embedded texture)
     * with corrected forward facing, dynamic stride/hip-roll/breathing/roll kinematics,
     * 3-segment flowing cloak trailing behind his back, and synchronized 3-hit sword slash arcs.
     */
    private fun drawAdam(world: WorldState, p: PlayerState, time: Float, cam: CameraSnapshot) {
        val px = p.x * S
        val pz = p.y * S
        val py = p.yHeight
        val yawRad = p.facingAngle
        val yawDeg = (-yawRad * 180f / PI).toFloat() + 90f

        val moving = p.speed > 10f
        val speedNorm = (p.speed / 280f).coerceIn(0f, 1.15f)
        val strideFreq = if (p.isSprinting) 14.5f else 9.8f
        val phase = time * strideFreq
        val walkSin = if (moving) sin(phase) else 0f
        val walkCos = if (moving) cos(phase) else 0f
        val bob = if (moving) kotlin.math.abs(walkSin) * (0.095f + speedNorm * 0.05f) else sin(time * 2.4f) * 0.022f
        val hipRoll = if (moving) walkSin * (4.5f + speedNorm * 3.5f) else sin(time * 1.4f) * 1.2f
        val shoulderTwist = if (moving) walkCos * (5.5f + speedNorm * 3.5f) else 0f
        val breathe = sin(time * 2.4f) * 0.022f
        val breathScale = if (moving) 1f else 1f + sin(time * 2.4f) * 0.018f
        val crouchDrop = if (p.isCrouching) -0.22f else 0f
        val hitTilt = if (p.hitFlashTimer > 0f) -18f else 0f
        val isDead = p.health <= 0f || p.deathCinematicTriggered
        val deathProgress = if (isDead) ((3.2f - p.deathSequenceTimer) / 1.4f).coerceIn(0f, 1f) else 0f
        val deathDrop = if (isDead) -0.78f * deathProgress else 0f
        val deathPitch = if (isDead) -78f * deathProgress else 0f
        val attackActive = !isDead && (p.attackTimer > 0f || p.shadowStrikeTimer > 0f)
        val atkNorm = if (p.attackTimer > 0f) (1f - (p.attackTimer / 0.24f)).coerceIn(0f, 1f) else 0f
        val attackTwist = when {
            p.attackTimer > 0f && p.comboStep == 1 -> -36f + atkNorm * 72f
            p.attackTimer > 0f && p.comboStep == 2 -> 36f - atkNorm * 72f
            p.attackTimer > 0f -> (atkNorm - 0.3f) * 28f
            else -> 0f
        }
        val attackLean = if (p.attackTimer > 0f) sin(atkNorm * PI.toFloat()) * 16f else 0f
        val dodgeRollPitch = if (p.dodgeTimer > 0f) (1f - p.dodgeTimer / 0.32f) * 360f else 0f
        val dashLean = if (p.dashTimer > 0f) 24f else 0f
        val forwardLean = (if (p.isCrouching) 14f else speedNorm * 13f) + attackLean + dashLean + hitTilt + dodgeRollPitch + deathPitch
        val alpha = if (p.shadowCloakActiveTimer > 0f) 0.45f else 1.0f
        val cloakGlow = if (p.hasCloak || p.shadowCloakActiveTimer > 0f || p.dashTimer > 0f) 1.0f else 0.48f
        val baseY = py + crouchDrop + deathDrop

        val fwdX = cos(yawRad); val fwdZ = sin(yawRad)
        val rightX = -sin(yawRad); val rightZ = cos(yawRad)

        // Fire-driven dynamic cast shadow stretching away from the nearest brazier/flame!
        drawDynamicFireShadow(world, px, pz, py, baseRadius = 1.08f, heightFactor = if (p.isCrouching) 1.35f else 2.15f, time = time)

        val adamKey = if (loadedGlbMeshes.containsKey("adam_master")) "adam_master" else "adam_hero"
        val adamGlb = loadedGlbMeshes[adamKey]
        val charYaw = yawDeg + glbYawOffset(adamKey) + shoulderTwist + attackTwist
        val squash = p.landingSquash.coerceIn(0f, 1f)
        val airborneStretch = if (p.yHeight > 0.12f) (p.verticalVelocity.coerceIn(-10f, 10f) * 0.012f) else 0f
        if (adamGlb != null) {
            val scaleY = (if (p.isCrouching) 0.78f else 1.0f) * (1f + (bob * 0.14f) - squash * 0.14f + airborneStretch)
            val scaleXZ = breathScale * (1f + squash * 0.10f - airborneStretch * 0.4f) * (if (p.parryTimer > 0f) 1.05f else 1f)
            // Forward attack lunge offset for lively kinetic feel
            val lunge = if (p.attackTimer > 0f) sin(atkNorm * PI.toFloat()) * 0.28f else 0f
            drawGlbNormalized(
                mesh = adamGlb,
                tx = px + fwdX * lunge,
                baseY = (baseY + if (isDead) 0f else bob).coerceAtLeast(if (isDead) py - 0.85f else py - 0.10f),
                tz = pz + fwdZ * lunge,
                targetHeight = 1.98f * scaleY,
                yawDeg = charYaw,
                rotX = if (adamKey == "adam_master" || adamKey == "adam_hero") -forwardLean else forwardLean,
                rotZ = hipRoll,
                scaleX = scaleXZ,
                scaleY = 1f,
                scaleZ = scaleXZ,
                r = if (p.hitFlashTimer > 0f) 1.0f else 0.90f,
                g = if (p.hitFlashTimer > 0f) 0.48f else 0.88f,
                b = if (p.hitFlashTimer > 0f) 0.48f else 0.94f,
                a = alpha,
                emR = if (p.shadowCloakActiveTimer > 0f) 0.28f else 0.04f,
                emG = if (p.shadowCloakActiveTimer > 0f) 0.08f else 0.02f,
                emB = if (p.shadowCloakActiveTimer > 0f) 0.56f else 0.08f,
                metallic = 0.48f, roughness = 0.36f,
                rimStrength = if (p.shadowCoreAbsorbed) 0.82f else 0.56f, rimColor = VIOLET_RIM
            )
            // Sleek dark-obsidian multi-ribbon cloth cape (NO rigid flat purple slab!)
            val waveFreq = if (moving) 9.8f else 2.8f
            val ribbonSpread = arrayOf(-0.14f, 0f, 0.14f)
            val trail = 0.20f + speedNorm * 0.30f + (if (p.dashTimer > 0f) 0.26f else 0f)
            val capePitch = 16f + speedNorm * 24f + (if (p.yHeight > 0.1f) 18f else 0f)
            for ((idx, lat) in ribbonSpread.withIndex()) {
                val ph = idx * 0.85f
                val wv = sin(time * waveFreq - ph) * (if (moving) 0.24f else 0.08f)
                val ribLen = if (idx == 1) 1.12f else 0.94f
                val ribWidth = if (idx == 1) 0.34f else 0.22f
                drawMesh(
                    mesh = quadMesh,
                    tx = px - fwdX * (0.28f + trail * (0.45f + idx * 0.06f)) + rightX * (lat + wv * 0.16f),
                    ty = baseY + (if (idx == 1) 0.92f else 0.98f) + bob * 0.6f,
                    tz = pz - fwdZ * (0.28f + trail * (0.45f + idx * 0.06f)) + rightZ * (lat + wv * 0.16f),
                    sx = ribWidth, sy = ribLen, sz = 1f,
                    rotX = capePitch + wv * 28f, rotY = yawDeg + wv * 22f + shoulderTwist * 0.5f,
                    texId = textures.cloak,
                    r = 0.24f, g = 0.18f, b = 0.34f, a = alpha * (if (idx == 1) 0.86f else 0.70f),
                    emR = 0.12f * cloakGlow, emG = 0.04f * cloakGlow, emB = 0.26f * cloakGlow,
                    rimStrength = 0.42f, rimColor = VIOLET_RIM,
                    depthWrite = false
                )
            }
            // Flowing dark-violet Shadow Power aura wisps around Adam when powers/cloak/core are active
            if (p.shadowCloakActiveTimer > 0f || p.dashTimer > 0f || p.shadowStrikeTimer > 0f || p.shadowCoreAbsorbed || p.hasCloak) {
                val wispCount = if (p.shadowCoreAbsorbed || p.shadowCloakActiveTimer > 0f) 4 else 2
                for (w in 0 until wispCount) {
                    val ang = time * 1.6f + w * (2f * PI.toFloat() / wispCount)
                    val wRad = 0.52f + sin(time * 2.5f + w) * 0.08f
                    val life = ((time * 0.7f + w * 0.33f) % 1f)
                    drawMesh(
                        mesh = quadMesh,
                        tx = px + cos(ang) * wRad, ty = baseY + 0.55f + life * 1.05f, tz = pz + sin(ang) * wRad,
                        sx = 0.36f, sy = 0.92f * (1f - life * 0.3f), sz = 1f,
                        rotY = time * 55f + w * 90f,
                        texId = textures.shadowWisp,
                        r = 0.42f, g = 0.16f, b = 0.74f, a = sin(life * PI.toFloat()) * (if (p.shadowCloakActiveTimer > 0f) 0.65f else 0.38f),
                        emR = 0.28f, emG = 0.08f, emB = 0.52f,
                        depthWrite = false,
                        additive = true
                    )
                }
            }
        } else {
            val legSwing = walkSin * 0.22f
            drawMesh(mesh = boxMesh, tx = px + rightX * -0.15f + fwdX * legSwing, ty = baseY + 0.42f, tz = pz + rightZ * -0.15f + fwdZ * legSwing, sx = 0.17f, sy = 0.84f, sz = 0.18f, rotY = yawDeg, texId = textures.iron, r = 0.18f, g = 0.16f, b = 0.24f, a = alpha, metallic = 0.72f, roughness = 0.38f)
            drawMesh(mesh = boxMesh, tx = px + rightX * 0.15f - fwdX * legSwing, ty = baseY + 0.42f, tz = pz + rightZ * 0.15f - fwdZ * legSwing, sx = 0.17f, sy = 0.84f, sz = 0.18f, rotY = yawDeg, texId = textures.iron, r = 0.18f, g = 0.16f, b = 0.24f, a = alpha, metallic = 0.72f, roughness = 0.38f)
            drawMesh(mesh = boxMesh, tx = px, ty = baseY + 1.18f + breathe, tz = pz, sx = 0.48f, sy = 0.72f, sz = 0.30f, rotX = hitTilt, rotY = yawDeg, texId = textures.iron, r = 0.17f, g = 0.14f, b = 0.24f, a = alpha, metallic = 0.80f, roughness = 0.32f, rimStrength = 0.55f, rimColor = VIOLET_RIM)
            drawMesh(mesh = sphereMesh, tx = px, ty = baseY + 1.72f + breathe, tz = pz, sx = 0.28f, sy = 0.32f, sz = 0.28f, r = 0.78f, g = 0.64f, b = 0.56f, a = alpha)
        }

        val drawP = p.swordDrawProgress.coerceIn(0f, 1f)

        // Equipped weapon rendered dynamically in Adam's right hand / back matching WeaponCatalog!
        val weapon = WeaponCatalog.byId(p.equippedWeaponId)
        val br = ((weapon.bladeHex shr 16) and 0xFF) / 255f
        val bg = ((weapon.bladeHex shr 8) and 0xFF) / 255f
        val bb = (weapon.bladeHex and 0xFF) / 255f
        val gr = ((weapon.glowHex shr 16) and 0xFF) / 255f
        val gg = ((weapon.glowHex shr 8) and 0xFF) / 255f
        val gb = (weapon.glowHex and 0xFF) / 255f
        val (bladeWidth, bladeLen, isHammer, isTwin) = when (weapon.visualStyle) {
            WeaponVisualStyle.SHORT_BLADE -> listOf(0.08f, 1.32f, 0f, 0f)
            WeaponVisualStyle.LONG_SWORD -> listOf(0.095f, 1.66f, 0f, 0f)
            WeaponVisualStyle.GREATSWORD -> listOf(0.15f, 2.02f, 0f, 0f)
            WeaponVisualStyle.TWIN_DAGGER -> listOf(0.07f, 0.96f, 0f, 1f)
            WeaponVisualStyle.SHADOW_BLADE -> listOf(0.11f, 1.78f, 0f, 0f)
            WeaponVisualStyle.WARHAMMER -> listOf(0.10f, 1.68f, 1f, 0f)
            WeaponVisualStyle.ECLIPSE_RELIC -> listOf(0.14f, 1.98f, 0f, 0f)
        }
        val flashBoost = (p.swordDrawFlashTimer / 0.45f).coerceIn(0f, 1f)
        val bladeGlow = 0.95f + flashBoost * 1.35f + (if (attackActive) 0.55f else 0f)
        if (attackActive) {
            // Synchronized 3-hit combo blade choreography + luminous slash arc ribbon!
            val swingAngle = when (p.comboStep) {
                1 -> -85f + atkNorm * 170f
                2 -> 85f - atkNorm * 170f
                else -> (atkNorm - 0.5f) * 40f
            }
            val slashTiltX = if (p.comboStep == 0 || p.comboStep >= 3) -42f + atkNorm * 128f else 0f
            val handX = px + fwdX * 0.48f + rightX * (0.28f * (if (p.comboStep == 2) -1f else 1f))
            val handZ = pz + fwdZ * 0.48f + rightZ * (0.28f * (if (p.comboStep == 2) -1f else 1f))
            val bladeCenterX = handX + fwdX * (bladeLen * 0.48f)
            val bladeCenterZ = handZ + fwdZ * (bladeLen * 0.48f)
            val bladeCenterY = baseY + 1.24f + (if (p.comboStep >= 3) 0.48f - atkNorm * 0.65f else 0f)
            drawMesh(
                mesh = boxMesh,
                tx = bladeCenterX, ty = bladeCenterY, tz = bladeCenterZ,
                sx = bladeWidth, sy = 0.045f, sz = bladeLen,
                rotX = slashTiltX, rotY = yawDeg + swingAngle,
                r = br, g = bg, b = bb,
                emR = gr * bladeGlow, emG = gg * bladeGlow, emB = gb * bladeGlow,
                metallic = 0.94f, roughness = 0.14f
            )
            // Luminous crescent slash trail sweeping with the blade
            drawMesh(
                mesh = cylMesh,
                tx = px + fwdX * 0.85f, ty = baseY + 1.22f, tz = pz + fwdZ * 0.85f,
                sx = bladeLen * 1.48f, sy = 0.06f, sz = bladeLen * 1.48f,
                rotY = yawDeg + swingAngle * 0.6f,
                rotZ = if (p.comboStep == 2) -14f else if (p.comboStep >= 3) 68f else 14f,
                r = gr, g = gg, b = gb, a = (1f - atkNorm) * 0.52f,
                emR = gr * 1.75f, emG = gg * 1.55f, emB = gb * 1.95f,
                depthWrite = false
            )
            if (isHammer > 0.5f) {
                drawMesh(
                    mesh = boxMesh,
                    tx = handX + fwdX * (bladeLen * 0.92f), ty = bladeCenterY, tz = handZ + fwdZ * (bladeLen * 0.92f),
                    sx = 0.56f, sy = 0.36f, sz = 0.32f,
                    rotX = slashTiltX, rotY = yawDeg + swingAngle,
                    r = br, g = bg, b = bb, emR = gr * 0.72f, emG = gg * 0.72f, emB = gb * 0.72f,
                    metallic = 0.88f, roughness = 0.26f
                )
            }
            if (isTwin > 0.5f) {
                drawMesh(
                    mesh = boxMesh,
                    tx = px + fwdX * 0.64f - rightX * 0.44f, ty = baseY + 1.18f, tz = pz + fwdZ * 0.64f - rightZ * 0.44f,
                    sx = bladeWidth, sy = 0.045f, sz = bladeLen * 0.95f,
                    rotY = yawDeg - swingAngle * 0.85f,
                    r = br, g = bg, b = bb, emR = gr * bladeGlow, emG = gg * bladeGlow, emB = gb * bladeGlow,
                    metallic = 0.94f, roughness = 0.14f
                )
            }
            // Ornate gold crossguard
            drawMesh(
                mesh = boxMesh,
                tx = handX, ty = bladeCenterY, tz = handZ,
                sx = 0.38f, sy = 0.08f, sz = 0.09f,
                rotX = slashTiltX, rotY = yawDeg + swingAngle,
                r = 0.92f, g = 0.74f, b = 0.32f,
                metallic = 0.92f, roughness = 0.22f
            )
        } else {
            // Snugly anchored weapon: back scabbard (0) -> shoulder arc (0.5) -> firmly gripped in right hand (1)
            val eased = drawP * drawP * (3f - 2f * drawP)
            val arcLift = sin(drawP * PI.toFloat()) * 0.36f
            val fwdOff = -0.20f + eased * 0.46f
            val rightOff = 0.02f + eased * 0.31f + (if (moving) walkSin * 0.03f * eased else 0f)
            val yOff = 1.16f + bob * 0.72f + arcLift - eased * 0.16f
            val bladeRotX = eased * 58f + sin(drawP * PI.toFloat()) * -34f + (if (moving) walkCos * 7f * eased else 0f)
            val bladeRotZ = -32f * (1f - eased) + (if (moving) hipRoll * 0.65f else 0f)
            val darkR = (br * 0.58f).coerceIn(0.18f, 0.85f)
            val darkG = (bg * 0.58f).coerceIn(0.18f, 0.85f)
            val darkB = (bb * 0.64f).coerceIn(0.22f, 0.90f)
            // Primary forged metallic blade anchored cleanly through the hand
            val gripX = px + fwdX * fwdOff + rightX * rightOff
            val gripZ = pz + fwdZ * fwdOff + rightZ * rightOff
            val gripY = baseY + yOff
            drawMesh(
                mesh = boxMesh,
                tx = gripX + fwdX * (eased * 0.34f), ty = gripY + (if (eased < 0.5f) 0.10f else 0.06f), tz = gripZ + fwdZ * (eased * 0.34f),
                sx = bladeWidth * 0.82f, sy = bladeLen * 0.88f, sz = 0.034f,
                rotX = bladeRotX, rotY = yawDeg + shoulderTwist, rotZ = bladeRotZ,
                r = darkR, g = darkG, b = darkB,
                emR = gr * (0.34f + eased * 0.36f) * bladeGlow, emG = gg * (0.34f + eased * 0.36f) * bladeGlow, emB = gb * (0.34f + eased * 0.36f) * bladeGlow,
                metallic = 0.94f, roughness = 0.16f
            )
            // Subtle tapered glowing edge spine
            drawMesh(
                mesh = coneMesh,
                tx = gripX + fwdX * (eased * 0.78f), ty = gripY + (if (eased < 0.5f) 0.66f else 0.28f), tz = gripZ + fwdZ * (eased * 0.78f),
                sx = bladeWidth * 0.72f, sy = 0.26f, sz = 0.032f,
                rotX = bladeRotX, rotY = yawDeg + shoulderTwist, rotZ = bladeRotZ,
                r = darkR, g = darkG, b = darkB,
                emR = gr * 0.62f * bladeGlow, emG = gg * 0.62f * bladeGlow, emB = gb * 0.62f * bladeGlow,
                metallic = 0.96f, roughness = 0.14f
            )
            if (isHammer > 0.5f) {
                drawMesh(
                    mesh = boxMesh,
                    tx = gripX + fwdX * (0.14f * eased), ty = gripY + (0.58f * (1f - eased)), tz = gripZ + fwdZ * (0.14f * eased),
                    sx = 0.48f, sy = 0.28f, sz = 0.26f,
                    rotX = bladeRotX, rotY = yawDeg + shoulderTwist, rotZ = bladeRotZ,
                    r = darkR, g = darkG, b = darkB, emR = gr * 0.48f, emG = gg * 0.48f, emB = gb * 0.48f,
                    metallic = 0.88f, roughness = 0.26f
                )
            }
            if (isTwin > 0.5f) {
                drawMesh(
                    mesh = boxMesh,
                    tx = px + fwdX * fwdOff - rightX * (0.28f + eased * 0.08f), ty = gripY - 0.04f, tz = pz + fwdZ * fwdOff - rightZ * (0.28f + eased * 0.08f),
                    sx = bladeWidth * 0.78f, sy = bladeLen * 0.80f, sz = 0.030f,
                    rotX = bladeRotX, rotY = yawDeg + shoulderTwist, rotZ = -bladeRotZ,
                    r = darkR, g = darkG, b = darkB, emR = gr * 0.60f * bladeGlow, emG = gg * 0.60f * bladeGlow, emB = gb * 0.60f * bladeGlow,
                    metallic = 0.94f, roughness = 0.16f
                )
            }
            // Gold crossguard centered right at the palm grip
            val guardX = px + fwdX * (fwdOff - 0.04f + eased * 0.06f) + rightX * (rightOff + (1f - eased) * (-0.18f))
            val guardZ = pz + fwdZ * (fwdOff - 0.04f + eased * 0.06f) + rightZ * (rightOff + (1f - eased) * (-0.18f))
            val guardY = baseY + (1.52f + bob * 0.65f + arcLift * 0.55f - eased * 0.52f)
            drawMesh(
                mesh = boxMesh,
                tx = guardX, ty = guardY, tz = guardZ,
                sx = 0.34f, sy = 0.06f, sz = 0.07f,
                rotX = bladeRotX, rotY = yawDeg + shoulderTwist, rotZ = bladeRotZ,
                r = 0.88f, g = 0.68f, b = 0.28f,
                metallic = 0.92f, roughness = 0.22f
            )
            // Hilt leather handle + glowing pommel gem connecting cleanly into Adam's hand
            drawMesh(
                mesh = cylMesh,
                tx = guardX, ty = guardY - 0.09f, tz = guardZ,
                sx = 0.055f, sy = 0.20f, sz = 0.055f,
                rotX = bladeRotX, rotY = yawDeg + shoulderTwist, rotZ = bladeRotZ,
                r = 0.16f, g = 0.11f, b = 0.10f,
                metallic = 0.35f, roughness = 0.72f
            )
            drawMesh(
                mesh = sphereMesh,
                tx = guardX, ty = guardY - 0.19f, tz = guardZ,
                sx = 0.075f, sy = 0.075f, sz = 0.075f,
                r = gr, g = gg, b = gb, emR = gr * 1.25f, emG = gg * 1.25f, emB = gb * 1.25f
            )
        }

        // Violet rune unsheathe flash ring around Adam's blade/shoulders
        if (flashBoost > 0.02f) {
            val ringScale = 0.95f + (1f - flashBoost) * 1.45f
            drawMesh(
                mesh = cylMesh,
                tx = px + rightX * 0.18f, ty = baseY + 1.38f, tz = pz + rightZ * 0.18f,
                sx = ringScale, sy = 0.06f, sz = ringScale,
                rotZ = 22f,
                r = 0.80f, g = 0.36f, b = 1.0f, a = flashBoost * 0.72f,
                emR = 1.2f * flashBoost, emG = 0.38f * flashBoost, emB = 1.85f * flashBoost,
                depthWrite = false
            )
        }

        // Golden Parry/Block Ward ring
        if (p.parryTimer > 0f) {
            drawMesh(
                mesh = cylMesh,
                tx = px, ty = baseY + 0.18f, tz = pz,
                sx = 1.55f, sy = 0.08f, sz = 1.55f,
                r = 0.98f, g = 0.80f, b = 0.36f, a = 0.65f,
                emR = 0.9f, emG = 0.7f, emB = 0.2f,
                depthWrite = false
            )
        }
    }

    private fun drawEnemy(world: WorldState, g: EnemyState, time: Float, senseActive: Boolean) {
        val gx = g.x * S
        val gz = g.y * S
        val yawDeg = (-g.facingAngle * 180f / PI).toFloat() + 90f
        val sc = g.archetype.visualScale
        val isDying = !g.alive && g.deathTimer > 0f
        val deathProgress = if (isDying && g.deathDuration > 0.01f) {
            (1f - (g.deathTimer / g.deathDuration)).coerceIn(0f, 1f)
        } else 0f
        val deathAlpha = if (isDying) (1f - deathProgress * deathProgress).coerceIn(0.05f, 1f) else 1f

        // Every living/dying enemy & boss casts a soft feathered dynamic shadow away from the nearest fire!
        val shadowRad = if (g.archetype == EnemyArchetype.BOSS_SHADOW_DRAGON) 2.2f else if (g.isBoss) 1.38f else 0.92f * sc.coerceIn(0.85f, 1.25f)
        val shadowLen = if (g.archetype == EnemyArchetype.BOSS_SHADOW_DRAGON) 3.0f else if (g.isBoss) 2.45f else 1.75f * sc.coerceIn(0.85f, 1.25f)
        if (!isDying || deathAlpha > 0.25f) {
            drawDynamicFireShadow(world, gx, gz, 0f, baseRadius = shadowRad * deathAlpha, heightFactor = shadowLen, time = time)
        }

        if (g.isBoss) {
            if (!isDying && (g.bossPhase == BossAttackPhase.TELEGRAPH_SLAM || g.bossPhase == BossAttackPhase.TELEGRAPH_CLEAVE)) {
                val rScale = if (g.archetype == EnemyArchetype.BOSS_SHADOW_DRAGON) 6.6f else if (g.bossPhase == BossAttackPhase.TELEGRAPH_SLAM) 6.0f else 4.5f
                drawMesh(mesh = cylMesh, tx = gx, ty = 0.05f, tz = gz, sx = rScale, sy = 0.04f, sz = rScale, r = 0.95f, g = 0.16f, b = 0.22f, a = 0.44f, emR = 1.0f, emG = 0.12f, emB = 0.16f, depthWrite = false)
            }
            if (g.archetype == EnemyArchetype.BOSS_SHADOW_DRAGON) {
                // Majestic obsidian-black Shadow Dragon with dynamic banking glide & wing-beat pulse!
                val dragonGlb = loadedGlbMeshes["dragon_model"]
                if (dragonGlb != null) {
                    val wingBeat = sin(time * 5.6f)
                    val glideX = sin(time * 1.15f) * (if (isDying) 0.1f else 0.65f)
                    val glideZ = sin(time * 2.3f) * (if (isDying) 0.05f else 0.28f)
                    val divePitch = when {
                        isDying -> 38f * deathProgress
                        g.bossPhase == BossAttackPhase.TELEGRAPH_CLEAVE || g.bossPhase == BossAttackPhase.TELEGRAPH_SLAM -> -18f
                        g.bossPhase == BossAttackPhase.STRIKE_CLEAVE || g.bossPhase == BossAttackPhase.STRIKE_SLAM -> 26f
                        else -> cos(time * 2.3f) * 8f
                    }
                    val bankRoll = if (isDying) deathProgress * 46f else cos(time * 1.15f) * 14f
                    val hover = if (isDying) (2.55f * (1f - deathProgress * 0.92f)).coerceAtLeast(0.15f) else 2.55f + sin(time * 5.6f - 0.55f) * 0.42f
                    // Out-of-phase scale flutter visibly animates the wings beating & gliding
                    val wingScaleX = 1.0f + wingBeat * 0.14f
                    val wingScaleY = 1.0f - wingBeat * 0.10f
                    drawGlbNormalized(
                        mesh = dragonGlb,
                        tx = gx + glideX, baseY = hover, tz = gz + glideZ,
                        targetHeight = 3.45f,
                        yawDeg = yawDeg + sin(time * 1.15f) * 10f,
                        rotX = divePitch,
                        rotZ = bankRoll,
                        scaleX = wingScaleX,
                        scaleY = wingScaleY,
                        scaleZ = 1.0f,
                        r = 0.30f, g = 0.26f, b = 0.38f, a = deathAlpha,
                        emR = if (isDying) 0.42f * (1f - deathProgress) else 0.07f,
                        emG = 0.02f,
                        emB = if (isDying) 0.65f * (1f - deathProgress) else 0.14f,
                        metallic = 0.72f, roughness = 0.34f,
                        rimStrength = 0.68f, rimColor = VIOLET_RIM
                    )
                    return
                }
            }
            val bossGlbKey = when (g.archetype) {
                EnemyArchetype.BOSS_DARIUS -> "darius"
                EnemyArchetype.BOSS_KAEL -> "kael"
                EnemyArchetype.BOSS_LILITH -> "lilith"
                EnemyArchetype.BOSS_SERAPHINA -> "seraphina"
                EnemyArchetype.BOSS_FOREST_ALPHA -> "forest_guardian"
                EnemyArchetype.BOSS_AZRAN -> "lich_sorcerer"
                EnemyArchetype.ROYAL_CAPTAIN -> "ancient_warrior"
                else -> "prison_commander"
            }
            val bossRim = when (g.archetype) {
                EnemyArchetype.BOSS_KAEL -> ICE_RIM
                EnemyArchetype.BOSS_AZRAN -> GOLD_RIM
                EnemyArchetype.BOSS_LILITH -> VIOLET_RIM
                EnemyArchetype.BOSS_SERAPHINA -> GOLD_RIM
                EnemyArchetype.BOSS_FOREST_ALPHA -> FOREST_RIM
                EnemyArchetype.BOSS_DARIUS -> VIOLET_RIM
                else -> CRIMSON_RIM
            }
            // Personality-specific locomotion kinematics
            val bossCycle = time * when (g.archetype) {
                EnemyArchetype.BOSS_DARIUS -> 3.6f // slow heavy regal stride
                EnemyArchetype.BOSS_KAEL -> 6.8f   // agile aggressive duelist
                EnemyArchetype.BOSS_LILITH -> 2.8f // floating arcane sway
                EnemyArchetype.BOSS_SERAPHINA -> 5.4f // swift phantom glide
                else -> 4.8f
            } + gx
            val bob = when {
                isDying && g.archetype == EnemyArchetype.BOSS_LILITH -> deathProgress * 0.45f
                isDying -> -deathProgress * 0.55f
                g.archetype == EnemyArchetype.BOSS_LILITH -> 0.16f + sin(bossCycle) * 0.11f
                g.archetype == EnemyArchetype.BOSS_SERAPHINA -> 0.08f + sin(bossCycle) * 0.07f
                else -> kotlin.math.abs(sin(bossCycle)) * 0.075f
            }
            val swayZ = when {
                isDying && g.archetype == EnemyArchetype.BOSS_DARIUS -> sin(deathProgress * PI.toFloat()) * 14f
                isDying && g.archetype == EnemyArchetype.BOSS_SERAPHINA -> deathProgress * 18f
                isDying -> deathProgress * 32f
                else -> sin(bossCycle) * (if (g.archetype == EnemyArchetype.BOSS_LILITH) 5.5f else 3.4f)
            }
            val leanX = when {
                isDying && g.archetype == EnemyArchetype.BOSS_DARIUS -> 26f * deathProgress // regal kneel forward
                isDying && g.archetype == EnemyArchetype.BOSS_KAEL -> 32f * deathProgress   // drops to one knee
                isDying && g.archetype == EnemyArchetype.BOSS_LILITH -> -18f * deathProgress // floats back into ash
                isDying && g.archetype == EnemyArchetype.BOSS_SERAPHINA -> 22f * deathProgress // graceful bow
                isDying -> -72f * deathProgress // heavy armored collapse
                g.stunnedTimer > 0f -> -14f
                g.bossPhase == BossAttackPhase.TELEGRAPH_SLAM || g.bossPhase == BossAttackPhase.TELEGRAPH_CLEAVE -> -16f
                g.bossPhase == BossAttackPhase.STRIKE_CLEAVE || g.bossPhase == BossAttackPhase.STRIKE_SLAM -> 18f
                g.archetype == EnemyArchetype.BOSS_KAEL -> 10f
                else -> 4f
            }
            val bossTargetH = when (g.archetype) {
                EnemyArchetype.BOSS_DARIUS -> 2.66f
                EnemyArchetype.BOSS_WARDEN -> 2.58f
                EnemyArchetype.BOSS_FOREST_ALPHA -> 2.68f
                EnemyArchetype.BOSS_AZRAN -> 2.48f
                EnemyArchetype.BOSS_KAEL -> 2.38f
                EnemyArchetype.ROYAL_CAPTAIN -> 2.36f
                EnemyArchetype.BOSS_LILITH -> 2.26f
                EnemyArchetype.BOSS_SERAPHINA -> 2.28f
                else -> 2.44f
            }
            val bossGlb = loadedGlbMeshes[bossGlbKey] ?: loadedGlbMeshes["warden_boss"]
            if (bossGlb != null) {
                val bossYaw = yawDeg + glbYawOffset(bossGlbKey)
                val deathScaleY = if (isDying && (g.archetype == EnemyArchetype.BOSS_DARIUS || g.archetype == EnemyArchetype.BOSS_KAEL || g.archetype == EnemyArchetype.BOSS_SERAPHINA)) {
                    (1f - deathProgress * 0.24f).coerceAtLeast(0.7f)
                } else 1f
                drawGlbNormalized(
                    mesh = bossGlb,
                    tx = gx, baseY = (if (isDying) bob else bob.coerceAtLeast(0f)), tz = gz,
                    targetHeight = bossTargetH,
                    yawDeg = bossYaw,
                    rotX = if (bossGlbKey == "darius") -leanX else leanX,
                    rotZ = swayZ,
                    scaleX = 1f + sin(time * 2.2f) * 0.018f,
                    scaleY = deathScaleY,
                    scaleZ = 1f + sin(time * 2.2f) * 0.018f,
                    r = 0.90f, g = 0.88f, b = 0.94f, a = deathAlpha,
                    emR = if (isDying) 0.35f * (1f - deathProgress) else 0f,
                    emG = if (isDying) 0.10f * (1f - deathProgress) else 0f,
                    emB = if (isDying) 0.55f * (1f - deathProgress) else 0f,
                    metallic = 0.52f, roughness = 0.34f,
                    rimStrength = if (senseActive) 0.95f else 0.62f,
                    rimColor = if (senseActive) VIOLET_RIM else bossRim
                )
                return
            }
            val bs = (sc / 1.48f).coerceIn(0.88f, 1.15f)
            drawMesh(mesh = boxMesh, tx = gx, ty = 0.70f * bs + bob, tz = gz, sx = 0.86f * bs, sy = 1.40f * bs, sz = 0.58f * bs, rotX = leanX, rotY = yawDeg, texId = textures.iron, r = 0.36f, g = 0.12f, b = 0.16f, a = deathAlpha, metallic = 0.82f)
            drawMesh(mesh = boxMesh, tx = gx, ty = 1.95f * bs + bob, tz = gz, sx = 1.25f * bs, sy = 1.22f * bs, sz = 0.74f * bs, rotX = leanX, rotY = yawDeg, texId = textures.iron, r = 0.42f, g = 0.14f, b = 0.18f, a = deathAlpha, metallic = 0.86f, rimStrength = 0.65f, rimColor = bossRim)
            return
        }

        // Normalized enemy heights relative to Adam (1.98m) — NO giant/tiny mismatches!
        val (enemyGlbKey, archRim, targetH) = when (g.archetype) {
            EnemyArchetype.ELITE_GUARD -> Triple("medieval_knight", GOLD_RIM, 2.16f)
            EnemyArchetype.ARCHER -> Triple("female_sorceress", FOREST_RIM, 1.88f)
            EnemyArchetype.SHADOW_BEAST -> Triple("blind_stalker", CRIMSON_RIM, 1.46f)
            EnemyArchetype.UNDEAD_SENTINEL -> Triple("grim_reaper", ICE_RIM, 2.08f)
            EnemyArchetype.STONE_GOLEM -> Triple("roman_legionary", GOLD_RIM, 2.38f)
            EnemyArchetype.FROST_KNIGHT -> Triple("dark_fantasy_knight", ICE_RIM, 2.14f)
            EnemyArchetype.THREE_HEADED_HOUND -> Triple("three_headed_hound", CRIMSON_RIM, 1.56f)
            EnemyArchetype.LICH_SORCERER -> Triple("lich_sorcerer", VIOLET_RIM, 2.28f)
            EnemyArchetype.ROYAL_CAPTAIN -> Triple("ancient_warrior", GOLD_RIM, 2.32f)
            else -> Triple("prison_guard_hd", MOON_RIM, 2.02f)
        }
        val rim = when {
            senseActive -> VIOLET_RIM
            g.alertState == AlertState.CHASING -> CRIMSON_RIM
            g.alertState == AlertState.SUSPICIOUS || g.alertState == AlertState.INVESTIGATING -> GOLD_RIM
            else -> archRim
        }
        val enemyGlb = loadedGlbMeshes[enemyGlbKey] ?: loadedGlbMeshes["prison_guard"]
        val isMoving = !isDying && (g.alertState == AlertState.CHASING || g.alertState == AlertState.PATROL || g.alertState == AlertState.INVESTIGATING)
        val eFreq = when (g.alertState) {
            AlertState.CHASING -> 10.8f
            AlertState.PATROL, AlertState.INVESTIGATING -> 6.6f
            else -> 2.4f
        }
        val eSin = sin(time * eFreq + gx)
        val bob = if (isDying) -deathProgress * 0.65f else if (isMoving) kotlin.math.abs(eSin) * (if (g.alertState == AlertState.CHASING) 0.088f else 0.052f) else eSin * 0.018f
        val roll = if (isDying) deathProgress * 28f else if (isMoving) eSin * (if (g.alertState == AlertState.CHASING) 5.2f else 3.0f) else 0f
        val pitch = when {
            isDying -> -78f * deathProgress
            g.alertState == AlertState.STUNNED -> -16f
            g.telegraphTimer > 0f -> -12f
            g.alertState == AlertState.CHASING -> 10f
            isMoving -> 4.2f
            else -> 0f
        }
        if (enemyGlb != null) {
            val chasingTint = if (g.alertState == AlertState.CHASING) 0.94f else 0.88f
            drawGlbNormalized(
                mesh = enemyGlb,
                tx = gx, baseY = if (isDying) bob else bob.coerceAtLeast(0f), tz = gz,
                targetHeight = targetH,
                yawDeg = yawDeg + glbYawOffset(enemyGlbKey) + (if (isMoving) cos(time * eFreq + gx) * 4.2f else 0f),
                rotX = pitch,
                rotZ = roll,
                scaleX = 1f + sin(time * 2.5f + gz) * 0.015f,
                scaleZ = 1f + sin(time * 2.5f + gz) * 0.015f,
                r = chasingTint,
                g = if (g.alertState == AlertState.CHASING) 0.72f else chasingTint,
                b = if (g.alertState == AlertState.CHASING) 0.72f else 0.92f,
                a = deathAlpha,
                metallic = 0.50f, roughness = 0.38f,
                rimStrength = if (senseActive) 0.95f else 0.54f,
                rimColor = rim
            )
        } else {
            drawMesh(mesh = boxMesh, tx = gx, ty = 0.42f * sc + bob, tz = gz, sx = 0.44f * sc, sy = 0.84f * sc, sz = 0.28f * sc, rotX = pitch, rotY = yawDeg, texId = textures.iron, r = 0.32f, g = 0.31f, b = 0.38f, a = deathAlpha, metallic = 0.76f)
            drawMesh(mesh = boxMesh, tx = gx, ty = 1.24f * sc + bob, tz = gz, sx = 0.52f * sc, sy = 0.72f * sc, sz = 0.32f * sc, rotX = pitch, rotY = yawDeg, texId = textures.iron, r = 0.36f, g = 0.34f, b = 0.42f, a = deathAlpha, metallic = 0.82f, rimStrength = 0.50f, rimColor = rim)
            drawMesh(mesh = sphereMesh, tx = gx, ty = 1.78f * sc + bob, tz = gz, sx = 0.32f * sc, sy = 0.36f * sc, sz = 0.32f * sc, rotX = pitch, texId = textures.iron, r = 0.40f, g = 0.38f, b = 0.46f, a = deathAlpha, metallic = 0.85f)
        }

        if (!isDying && g.alertState != AlertState.PATROL && g.alertState != AlertState.IDLE) {
            val c = when (g.alertState) {
                AlertState.CHASING -> floatArrayOf(1.0f, 0.22f, 0.22f)
                AlertState.STUNNED -> floatArrayOf(0.75f, 0.35f, 1.0f)
                else -> floatArrayOf(1.0f, 0.78f, 0.24f)
            }
            drawMesh(mesh = boxMesh, tx = gx, ty = targetH + 0.52f + sin(time * 8f) * 0.06f, tz = gz, sx = 0.16f, sy = 0.24f, sz = 0.16f, rotY = time * 120f, r = c[0], g = c[1], b = c[2], emR = c[0], emG = c[1], emB = c[2])
        }
    }

    /**
     * Draws a tight dark contact AO shadow beneath any object/character plus a
     * dynamic directional shadow stretching AWAY from the nearest burning torch/brazier!
     */
    private fun drawDynamicFireShadow(
        world: WorldState,
        x: Float,
        z: Float,
        groundY: Float,
        baseRadius: Float,
        heightFactor: Float,
        time: Float
    ) {
        // 1. Crisp grounded contact shadow right under boots/base
        drawMesh(
            mesh = groundMesh,
            tx = x, ty = groundY + 0.018f, tz = z,
            sx = baseRadius * 1.15f, sy = 1f, sz = baseRadius * 1.15f,
            texId = textures.shadowDisc,
            r = 0f, g = 0f, b = 0f, a = 0.82f,
            depthWrite = false
        )
        // 2. Find nearest fire source (torch/brazier) to cast dynamic firelight shadow away from it
        var bestDistSq = Float.MAX_VALUE
        var lightX = x + moonDir[0] * 10f
        var lightZ = z + moonDir[2] * 10f
        var flickerPhase = 0f
        for (t in world.torches) {
            val tx = t.x * S
            val tz = t.y * S
            val dx = tx - x
            val dz = tz - z
            val dSq = dx * dx + dz * dz
            if (dSq < bestDistSq && dSq > 0.04f) {
                bestDistSq = dSq
                lightX = tx
                lightZ = tz
                flickerPhase = t.phase
            }
        }
        val toObjX = x - lightX
        val toObjZ = z - lightZ
        val len = sqrt(toObjX * toObjX + toObjZ * toObjZ).coerceAtLeast(0.01f)
        val dirX = toObjX / len
        val dirZ = toObjZ / len
        val sway = 1.0f + sin(time * 9.0f + flickerPhase) * 0.09f
        val castLen = (heightFactor * (1.28f - (len / 22f).coerceIn(0f, 0.55f)) * sway).coerceIn(0.9f, 4.2f)
        val angleDeg = (-kotlin.math.atan2(dirZ, dirX) * 180f / PI).toFloat() + 90f
        drawMesh(
            mesh = groundMesh,
            tx = x + dirX * (castLen * 0.42f), ty = groundY + 0.016f, tz = z + dirZ * (castLen * 0.42f),
            sx = baseRadius * 0.88f, sy = 1f, sz = castLen,
            rotY = angleDeg,
            texId = textures.shadowDisc,
            r = 0f, g = 0f, b = 0f, a = 0.64f,
            depthWrite = false
        )
    }

    private fun drawStaticShadow(x: Float, z: Float, rx: Float, rz: Float, alpha: Float) {
        drawMesh(
            mesh = groundMesh,
            tx = x, ty = 0.017f, tz = z,
            sx = rx, sy = 1f, sz = rz,
            texId = textures.shadowDisc,
            r = 0f, g = 0f, b = 0f, a = alpha,
            depthWrite = false
        )
    }

    private fun drawGlbNormalized(
        mesh: GpuMesh,
        tx: Float,
        baseY: Float,
        tz: Float,
        targetHeight: Float,
        yawDeg: Float,
        rotX: Float = 0f,
        rotZ: Float = 0f,
        scaleX: Float = 1f,
        scaleY: Float = 1f,
        scaleZ: Float = 1f,
        r: Float = 1f,
        g: Float = 1f,
        b: Float = 1f,
        a: Float = 1f,
        emR: Float = 0f,
        emG: Float = 0f,
        emB: Float = 0f,
        metallic: Float = 0.45f,
        roughness: Float = 0.42f,
        rimStrength: Float = 0.55f,
        rimColor: FloatArray = MOON_RIM
    ) {
        val sc = targetHeight / mesh.height.coerceAtLeast(0.001f)
        val tex = if (mesh.embeddedTexId != 0) mesh.embeddedTexId else textures.iron
        if (a < 0.99f) {
            GLES20.glEnable(GLES20.GL_BLEND)
            GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        }
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, baseY, tz)
        if (yawDeg != 0f) Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sc * scaleX, sc * scaleY, sc * scaleZ)
        Matrix.translateM(modelMatrix, 0, -mesh.centerX, -mesh.minY, -mesh.centerZ)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform2f(uUvScale, 1f, 1f)
        GLES20.glUniform4f(uColor, r, g, b, a)
        GLES20.glUniform3f(uEmissive, emR, emG, emB)
        GLES20.glUniform1f(uMetallic, metallic)
        GLES20.glUniform1f(uRoughness, roughness)
        GLES20.glUniform1f(uRimStr, rimStrength)
        GLES20.glUniform3f(uRimColor, rimColor[0], rimColor[1], rimColor[2])
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, tex)
        GLES20.glUniform1i(uTex, 0)
        GLES20.glUniform1f(uUseTex, 1f)

        mesh.draw(aPos, aNorm, aUv)
        if (a < 0.99f) GLES20.glDisable(GLES20.GL_BLEND)
        drawCallsThisFrame++
    }

    private fun drawParticles(world: WorldState) {
        var count = 0
        val scale = graphicsQuality.particleScale

        // Torch fire embers & rising sparks
        for (t in world.torches) {
            val bx = t.x * S
            val bz = t.y * S
            val perTorch = (8 * scale).toInt().coerceAtLeast(3)
            for (i in 0 until perTorch) {
                if (count >= maxParticles) break
                val life = ((world.elapsedTime * 1.15f + i * 0.23f + t.phase) % 1f)
                particlePosArr[count * 3] = bx + sin(world.elapsedTime * 4f + i * 2.1f) * 0.22f
                particlePosArr[count * 3 + 1] = 1.25f + life * 1.95f
                particlePosArr[count * 3 + 2] = bz + cos(world.elapsedTime * 3.7f + i * 1.8f) * 0.22f
                if (t.isViolet) {
                    particleColArr[count * 4] = 0.78f; particleColArr[count * 4 + 1] = 0.32f; particleColArr[count * 4 + 2] = 1.0f
                } else {
                    particleColArr[count * 4] = 1.0f; particleColArr[count * 4 + 1] = 0.52f + (1f - life) * 0.35f; particleColArr[count * 4 + 2] = 0.12f
                }
                particleColArr[count * 4 + 3] = (1f - life) * 0.9f
                particleSizeArr[count] = 14f * (1f - life * 0.45f)
                count++
            }
        }

        // Atmospheric floating dust motes / magical courtyard spores
        val dustCount = (48 * scale).toInt().coerceAtLeast(16)
        val px = world.player.x * S
        val pz = world.player.y * S
        for (i in 0 until dustCount) {
            if (count >= maxParticles) break
            val seed = i * 19.37f
            particlePosArr[count * 3] = px + sin(seed + world.elapsedTime * 0.22f) * 14f
            particlePosArr[count * 3 + 1] = 0.4f + ((seed * 0.17f + world.elapsedTime * 0.32f) % 5.5f)
            particlePosArr[count * 3 + 2] = pz + cos(seed * 1.3f + world.elapsedTime * 0.19f) * 14f
            if (world.region == GameRegion.CRYPT || i % 3 == 0) {
                particleColArr[count * 4] = 0.72f; particleColArr[count * 4 + 1] = 0.42f; particleColArr[count * 4 + 2] = 1.0f
                particleColArr[count * 4 + 3] = 0.46f
            } else {
                particleColArr[count * 4] = 0.72f; particleColArr[count * 4 + 1] = 0.78f; particleColArr[count * 4 + 2] = 0.95f
                particleColArr[count * 4 + 3] = 0.34f
            }
            particleSizeArr[count] = 6f + (i % 5) * 1.8f
            count++
        }

        // Animated fountain water splash droplets
        for (prop in world.biomeProps) {
            if (prop.kind != BiomePropKind.FOUNTAIN) continue
            val fx = prop.x * S
            val fz = prop.y * S
            val fsc = prop.scale
            for (i in 0 until 10) {
                if (count >= maxParticles) break
                val life = ((world.elapsedTime * 1.45f + i * 0.17f) % 1f)
                val angle = i * 0.628f + world.elapsedTime * 0.6f
                val radius = life * 1.15f * fsc
                particlePosArr[count * 3] = fx + cos(angle) * radius
                particlePosArr[count * 3 + 1] = 2.45f * fsc - (life * life * 1.95f * fsc) + sin(life * PI.toFloat()) * 0.55f * fsc
                particlePosArr[count * 3 + 2] = fz + sin(angle) * radius
                particleColArr[count * 4] = 0.62f; particleColArr[count * 4 + 1] = 0.88f; particleColArr[count * 4 + 2] = 1.0f
                particleColArr[count * 4 + 3] = (1f - life) * 0.88f
                particleSizeArr[count] = 9f * (1f - life * 0.35f)
                count++
            }
        }

        // Shadow ripple / dash burst particles
        for (r in world.ripples) {
            val ringPts = 12
            for (i in 0 until ringPts) {
                if (count >= maxParticles) break
                val a = (i.toFloat() / ringPts) * 2f * PI.toFloat() + world.elapsedTime
                val rad = r.radius * S
                particlePosArr[count * 3] = r.x * S + cos(a) * rad
                particlePosArr[count * 3 + 1] = 0.28f
                particlePosArr[count * 3 + 2] = r.y * S + sin(a) * rad
                if (r.isDanger) {
                    particleColArr[count * 4] = 1.0f; particleColArr[count * 4 + 1] = 0.18f; particleColArr[count * 4 + 2] = 0.22f
                } else {
                    particleColArr[count * 4] = 0.78f; particleColArr[count * 4 + 1] = 0.30f; particleColArr[count * 4 + 2] = 1.0f
                }
                particleColArr[count * 4 + 3] = r.alpha.coerceIn(0f, 1f)
                particleSizeArr[count] = 15f
                count++
            }
        }

        if (count == 0) return
        particlePosBuf.position(0); particlePosBuf.put(particlePosArr, 0, count * 3); particlePosBuf.position(0)
        particleColBuf.position(0); particleColBuf.put(particleColArr, 0, count * 4); particleColBuf.position(0)
        particleSizeBuf.position(0); particleSizeBuf.put(particleSizeArr, 0, count); particleSizeBuf.position(0)

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(particleProgram)
        GLES20.glUniformMatrix4fv(pVp, 1, false, vpMatrix, 0)
        GLES20.glUniform1f(pScale, viewHeight * 0.18f)

        GLES20.glEnableVertexAttribArray(pPos)
        GLES20.glVertexAttribPointer(pPos, 3, GLES20.GL_FLOAT, false, 0, particlePosBuf)
        GLES20.glEnableVertexAttribArray(pCol)
        GLES20.glVertexAttribPointer(pCol, 4, GLES20.GL_FLOAT, false, 0, particleColBuf)
        GLES20.glEnableVertexAttribArray(pSize)
        GLES20.glVertexAttribPointer(pSize, 1, GLES20.GL_FLOAT, false, 0, particleSizeBuf)

        GLES20.glDrawArrays(GLES20.GL_POINTS, 0, count)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
        drawCallsThisFrame++
    }

    private fun drawMesh(
        mesh: GpuMesh,
        tx: Float, ty: Float, tz: Float,
        sx: Float = 1f, sy: Float = 1f, sz: Float = 1f,
        rotX: Float = 0f, rotY: Float = 0f, rotZ: Float = 0f,
        texId: Int = 0,
        uvX: Float = 1f, uvY: Float = 1f,
        r: Float = 1f, g: Float = 1f, b: Float = 1f, a: Float = 1f,
        emR: Float = 0f, emG: Float = 0f, emB: Float = 0f,
        metallic: Float = 0.25f, roughness: Float = 0.65f,
        rimStrength: Float = 0.2f,
        rimColor: FloatArray = MOON_RIM,
        depthWrite: Boolean = true,
        additive: Boolean = false
    ) {
        val useBlend = a < 0.99f || additive || !depthWrite
        if (useBlend) {
            GLES20.glEnable(GLES20.GL_BLEND)
            if (additive) {
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE)
            } else {
                GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
            }
        }
        if (!depthWrite) {
            GLES20.glDepthMask(false)
            GLES20.glDisable(GLES20.GL_CULL_FACE)
        }
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, tx, ty, tz)
        if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        if (rotZ != 0f) Matrix.rotateM(modelMatrix, 0, rotZ, 0f, 0f, 1f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniform2f(uUvScale, uvX, uvY)
        GLES20.glUniform4f(uColor, r, g, b, a)
        GLES20.glUniform3f(uEmissive, emR, emG, emB)
        GLES20.glUniform1f(uMetallic, metallic)
        GLES20.glUniform1f(uRoughness, roughness)
        GLES20.glUniform1f(uRimStr, rimStrength)
        GLES20.glUniform3f(uRimColor, rimColor[0], rimColor[1], rimColor[2])

        if (texId != 0) {
            GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texId)
            GLES20.glUniform1i(uTex, 0)
            GLES20.glUniform1f(uUseTex, 1f)
        } else {
            GLES20.glUniform1f(uUseTex, 0f)
        }

        mesh.draw(aPos, aNorm, aUv)
        if (!depthWrite) {
            GLES20.glDepthMask(true)
            GLES20.glEnable(GLES20.GL_CULL_FACE)
        }
        if (useBlend) GLES20.glDisable(GLES20.GL_BLEND)
        drawCallsThisFrame++
    }

    private fun uploadEmbeddedTexture(bytes: ByteArray?): Int {
        if (bytes == null || bytes.isEmpty()) return 0
        return try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            var sample = 1
            while (maxDim / sample > 512) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts) ?: return 0
            val ids = IntArray(1)
            GLES20.glGenTextures(1, ids, 0)
            val id = ids[0]
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_REPEAT)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            bmp.recycle()
            glbTextureIds += id
            id
        } catch (_: Exception) {
            0
        }
    }

    private fun loadBundledGlbAssets() {
        loadedGlbMeshes.clear()
        if (glbTextureIds.isNotEmpty()) {
            GLES20.glDeleteTextures(glbTextureIds.size, glbTextureIds.toIntArray(), 0)
            glbTextureIds.clear()
        }
        loadedGlbCount = 0
        totalGlbTriangles = 0

        // Exclusively load the user's organized GLB character, boss, enemy, guard, weapon & prop models
        val organizedPaths = listOf(
            "adam_master" to "models/characters/heroes/adam/model/adam_master.glb",
            "adam_hero" to "models/characters/heroes/adam/model/adam_hero.glb",
            "darius" to "models/characters/bosses/darius/model/darius_shadow_king.glb",
            "kael" to "models/characters/bosses/kael/model/kael_royal_heir.glb",
            "lilith" to "models/characters/bosses/lilith/model/lilith_dark_sorceress.glb",
            "seraphina" to "models/characters/bosses/seraphina/model/seraphina_phantom.glb",
            "prison_commander" to "models/characters/bosses/prison_commander/model/armored_demon_lord.glb",
            "forest_guardian" to "models/characters/bosses/forest_guardian/model/antler_wraith.glb",
            "lich_sorcerer" to "models/characters/bosses/ancient_shadow_guardian/model/lich_sorcerer.glb",
            "dragon_model" to "models/characters/bosses/shadow_dragon/model/dragon_model.glb",
            "warden_boss" to "models/characters/bosses/warden_boss/model/warden_boss.glb",
            "prison_guard_hd" to "models/characters/guards/prison_guard/model/prison_guard_hd.glb",
            "prison_guard" to "models/characters/enemies/prison_guard/model/prison_guard.glb",
            "medieval_knight" to "models/characters/guards/medieval_knight/model/medieval_knight.glb",
            "ancient_warrior" to "models/characters/guards/ancient_warrior/model/ancient_warrior.glb",
            "roman_legionary" to "models/characters/guards/roman_legionary/model/roman_legionary.glb",
            "dark_fantasy_knight" to "models/characters/enemies/shadow_knight/model/dark_fantasy_knight.glb",
            "female_sorceress" to "models/characters/enemies/dark_mage/model/female_sorceress.glb",
            "blind_stalker" to "models/characters/enemies/blind_stalker/model/blind_stalker.glb",
            "grim_reaper" to "models/characters/enemies/grim_reaper/model/grim_reaper.glb",
            "three_headed_hound" to "models/characters/enemies/three_headed_hound/model/three_headed_hound.glb",
            "mist_shrine" to "models/props/shrines/mist_shrine.glb",
            "moon_shrine" to "models/props/shrines/moon_shrine.glb",
            "root_shrine" to "models/props/shrines/root_shrine.glb",
            "brazier" to "models/props/brazier/model/brazier.glb",
            "iron_cage" to "models/props/iron_cage/model/iron_cage.glb",
            "knight_statue" to "models/props/knight_statue/model/knight_statue.glb",
            "wooden_crate" to "models/props/wooden_crate/model/wooden_crate.glb",
            "prison_arch_gate" to "models/props/prison_arch_gate/model/prison_arch_gate.glb",
            "adam_shadow_sword" to "models/weapons/adam_shadow_sword.glb",
            "warhammer" to "models/characters/weapons/warhammer/model/warhammer.glb"
        )
        for ((key, path) in organizedPaths) {
            try {
                val bytes = context.assets.open(path).use { it.readBytes() }
                val info = GlbAssetLoader.parse(bytes, path)
                val texId = uploadEmbeddedTexture(info.baseColorTextureBytes)
                loadedGlbMeshes[key] = GpuMesh.fromGlb(info, texId)
                loadedGlbCount++
                totalGlbTriangles += info.triangleCount
                Log.i(TAG, "Loaded user GLB: $key (${info.triangleCount} tris, tex=$texId)")
            } catch (e: Exception) {
                if (key == "warhammer") {
                    Log.w(TAG, "Skipped $path: KHR_mesh_quantization (int16/uint16 attributes) unsupported by float-only GLB parser (${e.message})")
                } else {
                    Log.w(TAG, "Failed to load user GLB $path: ${e.message}")
                }
            }
        }
    }

    private fun cacheHandles() {
        uMvp = GLES20.glGetUniformLocation(worldProgram, "uMVP")
        uModel = GLES20.glGetUniformLocation(worldProgram, "uModel")
        uUvScale = GLES20.glGetUniformLocation(worldProgram, "uUvScale")
        uTex = GLES20.glGetUniformLocation(worldProgram, "uTexture")
        uColor = GLES20.glGetUniformLocation(worldProgram, "uColor")
        uEmissive = GLES20.glGetUniformLocation(worldProgram, "uEmissive")
        uMetallic = GLES20.glGetUniformLocation(worldProgram, "uMetallic")
        uRoughness = GLES20.glGetUniformLocation(worldProgram, "uRoughness")
        uUseTex = GLES20.glGetUniformLocation(worldProgram, "uUseTexture")
        uRimStr = GLES20.glGetUniformLocation(worldProgram, "uRimStrength")
        uRimColor = GLES20.glGetUniformLocation(worldProgram, "uRimColor")
        uCamPos = GLES20.glGetUniformLocation(worldProgram, "uCameraPos")
        uMoonDir = GLES20.glGetUniformLocation(worldProgram, "uMoonDir")
        uMoonColor = GLES20.glGetUniformLocation(worldProgram, "uMoonColor")
        uAmbient = GLES20.glGetUniformLocation(worldProgram, "uAmbientColor")
        uFogColor = GLES20.glGetUniformLocation(worldProgram, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(worldProgram, "uFogDensity")
        uLightCount = GLES20.glGetUniformLocation(worldProgram, "uLightCount")
        uLightPos = GLES20.glGetUniformLocation(worldProgram, "uLightPos")
        uLightColor = GLES20.glGetUniformLocation(worldProgram, "uLightColor")
        uLightInt = GLES20.glGetUniformLocation(worldProgram, "uLightIntensity")
        aPos = GLES20.glGetAttribLocation(worldProgram, "aPosition")
        aNorm = GLES20.glGetAttribLocation(worldProgram, "aNormal")
        aUv = GLES20.glGetAttribLocation(worldProgram, "aTexCoord")

        sVp = GLES20.glGetUniformLocation(skyProgram, "uVP")
        sMoonDir = GLES20.glGetUniformLocation(skyProgram, "uMoonDir")
        sTime = GLES20.glGetUniformLocation(skyProgram, "uTime")
        sIsCrypt = GLES20.glGetUniformLocation(skyProgram, "uIsCrypt")
        sPos = GLES20.glGetAttribLocation(skyProgram, "aPosition")

        pVp = GLES20.glGetUniformLocation(particleProgram, "uVP")
        pScale = GLES20.glGetUniformLocation(particleProgram, "uPointScale")
        pPos = GLES20.glGetAttribLocation(particleProgram, "aPosition")
        pCol = GLES20.glGetAttribLocation(particleProgram, "aColor")
        pSize = GLES20.glGetAttribLocation(particleProgram, "aSize")
    }

    fun release() {
        if (glbTextureIds.isNotEmpty()) {
            GLES20.glDeleteTextures(glbTextureIds.size, glbTextureIds.toIntArray(), 0)
            glbTextureIds.clear()
        }
        textures.release()
    }

    private data class BiomePalette(
        val darkSky: Boolean,
        val moon: FloatArray,
        val ambient: FloatArray,
        val fog: FloatArray,
        val fogDensity: Float,
        val floor: FloatArray,
        val wall: FloatArray,
        val rim: FloatArray
    )

    private fun biomePalette(region: GameRegion): BiomePalette = when (region) {
        GameRegion.PRISON -> BiomePalette(
            darkSky = false,
            moon = floatArrayOf(0.58f, 0.64f, 0.78f),
            ambient = floatArrayOf(0.26f, 0.26f, 0.32f),
            fog = floatArrayOf(0.08f, 0.09f, 0.13f),
            fogDensity = 0.11f,
            floor = floatArrayOf(0.72f, 0.73f, 0.78f),
            wall = floatArrayOf(0.70f, 0.69f, 0.72f),
            rim = MOON_RIM
        )
        GameRegion.CRYPT -> BiomePalette(
            darkSky = true,
            moon = floatArrayOf(0.44f, 0.34f, 0.72f),
            ambient = floatArrayOf(0.24f, 0.17f, 0.36f),
            fog = floatArrayOf(0.08f, 0.04f, 0.14f),
            fogDensity = 0.16f,
            floor = floatArrayOf(0.62f, 0.54f, 0.88f),
            wall = floatArrayOf(0.56f, 0.50f, 0.78f),
            rim = VIOLET_RIM
        )
        GameRegion.CITY_OF_ASH -> BiomePalette(
            darkSky = false,
            moon = floatArrayOf(0.50f, 0.54f, 0.68f),
            ambient = floatArrayOf(0.28f, 0.24f, 0.26f),
            fog = floatArrayOf(0.11f, 0.09f, 0.12f),
            fogDensity = 0.13f,
            floor = floatArrayOf(0.64f, 0.60f, 0.64f),
            wall = floatArrayOf(0.58f, 0.52f, 0.54f),
            rim = MOON_RIM
        )
        GameRegion.BLOOD_GATE -> BiomePalette(
            darkSky = false,
            moon = floatArrayOf(0.62f, 0.44f, 0.48f),
            ambient = floatArrayOf(0.28f, 0.22f, 0.25f),
            fog = floatArrayOf(0.11f, 0.06f, 0.09f),
            fogDensity = 0.12f,
            floor = floatArrayOf(0.62f, 0.56f, 0.58f),
            wall = floatArrayOf(0.58f, 0.48f, 0.50f),
            rim = CRIMSON_RIM
        )
        GameRegion.SHROUDED_FOREST -> BiomePalette(
            darkSky = true,
            moon = floatArrayOf(0.38f, 0.72f, 0.56f),
            ambient = floatArrayOf(0.18f, 0.30f, 0.26f),
            fog = floatArrayOf(0.05f, 0.12f, 0.10f),
            fogDensity = 0.16f,
            floor = floatArrayOf(0.36f, 0.52f, 0.42f),
            wall = floatArrayOf(0.38f, 0.48f, 0.42f),
            rim = FOREST_RIM
        )
        GameRegion.DROWNED_MINES -> BiomePalette(
            darkSky = true,
            moon = floatArrayOf(0.32f, 0.62f, 0.78f),
            ambient = floatArrayOf(0.18f, 0.26f, 0.34f),
            fog = floatArrayOf(0.04f, 0.10f, 0.14f),
            fogDensity = 0.17f,
            floor = floatArrayOf(0.42f, 0.58f, 0.68f),
            wall = floatArrayOf(0.44f, 0.52f, 0.60f),
            rim = ICE_RIM
        )
        GameRegion.FROST_BRIDGE -> BiomePalette(
            darkSky = false,
            moon = floatArrayOf(0.64f, 0.84f, 1.0f),
            ambient = floatArrayOf(0.32f, 0.40f, 0.52f),
            fog = floatArrayOf(0.12f, 0.18f, 0.26f),
            fogDensity = 0.10f,
            floor = floatArrayOf(0.74f, 0.88f, 1.0f),
            wall = floatArrayOf(0.68f, 0.82f, 0.96f),
            rim = ICE_RIM
        )
        GameRegion.OATH_OF_FLAME -> BiomePalette(
            darkSky = true,
            moon = floatArrayOf(0.95f, 0.48f, 0.24f),
            ambient = floatArrayOf(0.34f, 0.18f, 0.12f),
            fog = floatArrayOf(0.16f, 0.05f, 0.02f),
            fogDensity = 0.13f,
            floor = floatArrayOf(0.46f, 0.30f, 0.26f),
            wall = floatArrayOf(0.38f, 0.24f, 0.20f),
            rim = CRIMSON_RIM
        )
        GameRegion.ROAD_OF_BANNERS -> BiomePalette(
            darkSky = false,
            moon = floatArrayOf(0.66f, 0.68f, 0.82f),
            ambient = floatArrayOf(0.24f, 0.25f, 0.34f),
            fog = floatArrayOf(0.08f, 0.09f, 0.16f),
            fogDensity = 0.12f,
            floor = floatArrayOf(0.56f, 0.58f, 0.68f),
            wall = floatArrayOf(0.50f, 0.52f, 0.62f),
            rim = GOLD_RIM
        )
        GameRegion.ROYAL_SIEGE -> BiomePalette(
            darkSky = false,
            moon = floatArrayOf(0.72f, 0.74f, 0.86f),
            ambient = floatArrayOf(0.28f, 0.27f, 0.32f),
            fog = floatArrayOf(0.08f, 0.08f, 0.12f),
            fogDensity = 0.11f,
            floor = floatArrayOf(0.60f, 0.58f, 0.62f),
            wall = floatArrayOf(0.58f, 0.55f, 0.58f),
            rim = GOLD_RIM
        )
        GameRegion.ROYAL_THRONE -> BiomePalette(
            darkSky = true,
            moon = floatArrayOf(0.70f, 0.66f, 0.74f),
            ambient = floatArrayOf(0.26f, 0.23f, 0.26f),
            fog = floatArrayOf(0.07f, 0.06f, 0.09f),
            fogDensity = 0.13f,
            floor = floatArrayOf(0.48f, 0.46f, 0.50f),
            wall = floatArrayOf(0.50f, 0.47f, 0.50f),
            rim = GOLD_RIM
        )
    }

    private data class ShrineVisual(
        val glbKey: String,
        val rimColor: FloatArray,
        val r: Float,
        val g: Float,
        val b: Float
    )

    companion object {
        private const val TAG = "ShadowWorld3D"
        private const val S = ThirdPersonCamera.WORLD_SCALE
        private val MOON_RIM = floatArrayOf(0.55f, 0.65f, 0.95f)
        private val VIOLET_RIM = floatArrayOf(0.76f, 0.32f, 1.0f)
        private val GOLD_RIM = floatArrayOf(0.96f, 0.78f, 0.38f)
        private val CRIMSON_RIM = floatArrayOf(1.0f, 0.24f, 0.28f)
        private val FOREST_RIM = floatArrayOf(0.32f, 0.92f, 0.56f)
        private val ICE_RIM = floatArrayOf(0.48f, 0.88f, 1.0f)
    }
}

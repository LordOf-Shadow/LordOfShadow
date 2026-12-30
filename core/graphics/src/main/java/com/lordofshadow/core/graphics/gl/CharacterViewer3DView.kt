package com.lordofshadow.core.graphics.gl

import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class CharacterViewerTelemetry(
    val fps: Float = 0f,
    val vertexCount: Int = 0,
    val triangleCount: Int = 0,
    val boneCount: Int = 0,
    val morphTargetCount: Int = 0,
    val animationCount: Int = 0,
    val materialCount: Int = 0,
    val loadedAsset: String = ""
)

/**
 * Real-time OpenGL ES 2.0 Skinned glTF 2.0 Character Viewer.
 * Loads actual .glb files from assets/models/characters/, runs live linear blend skinning
 * from embedded skeleton joints & animation keyframes, and renders with 3-point studio lighting.
 */
class CharacterViewer3DRenderer(
    private val context: Context,
    private val onTelemetry: (CharacterViewerTelemetry) -> Unit
) : GLSurfaceView.Renderer {

    @Volatile var assetPath: String = "models/characters/allies/blue_sorceress/model/blue_sorceress_lod1.glb"
    @Volatile var activeAnimation: String = "Idle"
    @Volatile var orbitYawRadians: Float = 0.25f
    @Volatile var zoomDistance: Float = 3.15f
    @Volatile var autoRotate: Boolean = true
    @Volatile var playing: Boolean = true

    private var loadedPath: String = ""
    private var asset: GlbCharacterAsset? = null
    private var program = 0
    private var whiteTex = 0
    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)

    // Pre-allocated skinning & draw buffers per primitive
    private var skinMats: Array<FloatArray> = emptyArray()
    private var worldMats: Array<FloatArray> = emptyArray()
    private var localMats: Array<FloatArray> = emptyArray()
    private var posBuffers: List<FloatBuffer> = emptyList()
    private var nrmBuffers: List<FloatBuffer> = emptyList()
    private var uvBuffers: List<FloatBuffer> = emptyList()
    private var idxBuffers: List<ShortBuffer> = emptyList()
    private var scratchPos: List<FloatArray> = emptyList()
    private var scratchNrm: List<FloatArray> = emptyList()

    private var lastNs = 0L
    private var animTime = 0f
    private var fpsAccum = 0f
    private var fpsFrames = 0
    private var currentFps = 0f

    // Shader handles (aligned with Shadow3DShaders.WORLD_VERTEX_SHADER / WORLD_FRAGMENT_SHADER)
    private var aPos = 0; private var aNrm = 0; private var aUv = 0
    private var uMvp = 0; private var uModel = 0; private var uUvScale = 0
    private var uColor = 0; private var uEmissive = 0; private var uMetallic = 0; private var uRoughness = 0
    private var uTex = 0; private var uUseTexture = 0; private var uRimStrength = 0; private var uRimColor = 0
    private var uCameraPos = 0; private var uFogColor = 0; private var uFogDensity = 0
    private var uLightCount = 0; private var uLightPos = 0; private var uLightColor = 0; private var uLightIntensity = 0
    private var uMoonDir = 0; private var uMoonColor = 0; private var uAmbientColor = 0

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES20.glClearColor(0.055f, 0.048f, 0.085f, 1.0f)
        GLES20.glEnable(GLES20.GL_DEPTH_TEST)
        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)

        program = Shadow3DShaders.linkProgram(
            Shadow3DShaders.WORLD_VERTEX_SHADER,
            Shadow3DShaders.WORLD_FRAGMENT_SHADER
        )
        aPos = GLES20.glGetAttribLocation(program, "aPosition")
        aNrm = GLES20.glGetAttribLocation(program, "aNormal")
        aUv = GLES20.glGetAttribLocation(program, "aTexCoord")
        uMvp = GLES20.glGetUniformLocation(program, "uMVP")
        uModel = GLES20.glGetUniformLocation(program, "uModel")
        uUvScale = GLES20.glGetUniformLocation(program, "uUvScale")
        uColor = GLES20.glGetUniformLocation(program, "uColor")
        uEmissive = GLES20.glGetUniformLocation(program, "uEmissive")
        uMetallic = GLES20.glGetUniformLocation(program, "uMetallic")
        uRoughness = GLES20.glGetUniformLocation(program, "uRoughness")
        uTex = GLES20.glGetUniformLocation(program, "uTexture")
        uUseTexture = GLES20.glGetUniformLocation(program, "uUseTexture")
        uRimStrength = GLES20.glGetUniformLocation(program, "uRimStrength")
        uRimColor = GLES20.glGetUniformLocation(program, "uRimColor")
        uCameraPos = GLES20.glGetUniformLocation(program, "uCameraPos")
        uFogColor = GLES20.glGetUniformLocation(program, "uFogColor")
        uFogDensity = GLES20.glGetUniformLocation(program, "uFogDensity")
        uLightCount = GLES20.glGetUniformLocation(program, "uLightCount")
        uLightPos = GLES20.glGetUniformLocation(program, "uLightPos")
        uLightColor = GLES20.glGetUniformLocation(program, "uLightColor")
        uLightIntensity = GLES20.glGetUniformLocation(program, "uLightIntensity")
        uMoonDir = GLES20.glGetUniformLocation(program, "uMoonDir")
        uMoonColor = GLES20.glGetUniformLocation(program, "uMoonColor")
        uAmbientColor = GLES20.glGetUniformLocation(program, "uAmbientColor")

        // 1x1 white fallback texture so shader multiplies cleanly with material baseColor
        val texArr = IntArray(1)
        GLES20.glGenTextures(1, texArr, 0)
        whiteTex = texArr[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, whiteTex)
        val px = ByteBuffer.allocateDirect(4).apply { put(byteArrayOf(-1, -1, -1, -1)); flip() }
        GLES20.glTexImage2D(GLES20.GL_TEXTURE_2D, 0, GLES20.GL_RGBA, 1, 1, 0, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, px)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)

        loadedPath = "" // force load on first frame
        lastNs = System.nanoTime()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        GLES20.glViewport(0, 0, width, height)
        val aspect = width.toFloat() / height.coerceAtLeast(1).toFloat()
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.1f, 30f)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.08f)
        lastNs = now
        fpsAccum += dt; fpsFrames++
        if (fpsAccum >= 0.45f) {
            currentFps = fpsFrames / fpsAccum
            fpsAccum = 0f; fpsFrames = 0
            asset?.let {
                onTelemetry(
                    CharacterViewerTelemetry(
                        fps = currentFps,
                        vertexCount = it.vertexCount,
                        triangleCount = it.triangleCount,
                        boneCount = it.joints.size,
                        morphTargetCount = it.morphTargetCount,
                        animationCount = it.animations.size,
                        materialCount = it.materials.size,
                        loadedAsset = loadedPath
                    )
                )
            }
        }

        val desired = assetPath
        if (desired != loadedPath) {
            loadAsset(desired)
        }
        if (playing) animTime += dt
        if (autoRotate) orbitYawRadians += dt * 0.35f

        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT or GLES20.GL_DEPTH_BUFFER_BIT)
        val a = asset ?: return

        val eyeX = sin(orbitYawRadians) * zoomDistance
        val eyeZ = cos(orbitYawRadians) * zoomDistance
        val eyeY = 1.24f
        Matrix.setLookAtM(viewMatrix, 0, eyeX, eyeY, eyeZ, 0f, 0.96f, 0f, 0f, 1f, 0f)
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

        updateSkinning(a, activeAnimation, animTime)

        GLES20.glUseProgram(program)
        GLES20.glUniformMatrix4fv(uMvp, 1, false, mvpMatrix, 0)
        GLES20.glUniformMatrix4fv(uModel, 1, false, modelMatrix, 0)
        GLES20.glUniform2f(uUvScale, 1f, 1f)
        GLES20.glUniform3f(uCameraPos, eyeX, eyeY, eyeZ)
        GLES20.glUniform3f(uFogColor, 0.055f, 0.048f, 0.085f)
        GLES20.glUniform1f(uFogDensity, 0.01f)
        GLES20.glUniform3f(uMoonDir, 0.42f, 0.72f, 0.56f)
        GLES20.glUniform3f(uMoonColor, 0.96f, 0.93f, 0.90f)
        GLES20.glUniform3f(uAmbientColor, 0.42f, 0.40f, 0.46f)
        GLES20.glUniform1f(uUseTexture, 0f)
        GLES20.glUniform1f(uRimStrength, 0.55f)
        GLES20.glUniform3f(uRimColor, 0.62f, 0.48f, 0.96f)

        // Studio 2-point fill/key accents (warm key left, cool rim right)
        GLES20.glUniform1i(uLightCount, 2)
        GLES20.glUniform3fv(
            uLightPos, 2,
            floatArrayOf(-2.2f, 2.2f, 2.4f, 2.4f, 1.9f, -1.6f), 0
        )
        GLES20.glUniform3fv(
            uLightColor, 2,
            floatArrayOf(1.0f, 0.92f, 0.80f, 0.68f, 0.56f, 1.0f), 0
        )
        GLES20.glUniform1fv(uLightIntensity, 2, floatArrayOf(2.4f, 2.1f), 0)

        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, whiteTex)
        GLES20.glUniform1i(uTex, 0)

        a.primitives.forEachIndexed { pi, prim ->
            val mat = a.materials.getOrElse(prim.materialIndex) {
                GlbMaterialData("default", floatArrayOf(0.8f, 0.8f, 0.8f, 1f), floatArrayOf(0f, 0f, 0f), 0.2f, 0.5f, false)
            }
            val sp = scratchPos[pi]
            val sn = scratchNrm[pi]
            val pb = posBuffers[pi]; pb.position(0); pb.put(sp); pb.position(0)
            val nb = nrmBuffers[pi]; nb.position(0); nb.put(sn); nb.position(0)
            val ub = uvBuffers[pi]; ub.position(0)
            val ib = idxBuffers[pi]; ib.position(0)

            GLES20.glUniform4f(uColor, mat.baseColorRgba[0], mat.baseColorRgba[1], mat.baseColorRgba[2], mat.baseColorRgba[3])
            GLES20.glUniform3f(uEmissive, mat.emissiveRgb[0], mat.emissiveRgb[1], mat.emissiveRgb[2])
            GLES20.glUniform1f(uMetallic, mat.metallic)
            GLES20.glUniform1f(uRoughness, mat.roughness)

            GLES20.glEnableVertexAttribArray(aPos)
            GLES20.glVertexAttribPointer(aPos, 3, GLES20.GL_FLOAT, false, 0, pb)
            GLES20.glEnableVertexAttribArray(aNrm)
            GLES20.glVertexAttribPointer(aNrm, 3, GLES20.GL_FLOAT, false, 0, nb)
            GLES20.glEnableVertexAttribArray(aUv)
            GLES20.glVertexAttribPointer(aUv, 2, GLES20.GL_FLOAT, false, 0, ub)
            GLES20.glDrawElements(GLES20.GL_TRIANGLES, prim.indices.size, GLES20.GL_UNSIGNED_SHORT, ib)
        }
    }

    private fun loadAsset(path: String) {
        try {
            val bytes = context.assets.open(path).use { it.readBytes() }
            val parsed = GlbCharacterParser.parse(bytes, path)
            asset = parsed
            loadedPath = path
            val jc = parsed.joints.size
            skinMats = Array(jc) { FloatArray(16) }
            worldMats = Array(jc) { FloatArray(16) }
            localMats = Array(jc) { FloatArray(16) }
            scratchPos = parsed.primitives.map { FloatArray(it.positions.size) }
            scratchNrm = parsed.primitives.map { FloatArray(it.normals.size) }
            posBuffers = parsed.primitives.map { allocateFloatBuf(it.positions.size) }
            nrmBuffers = parsed.primitives.map { allocateFloatBuf(it.normals.size) }
            uvBuffers = parsed.primitives.map { allocateFloatBuf(it.uvs.size).apply { put(it.uvs); position(0) } }
            idxBuffers = parsed.primitives.map { p ->
                ByteBuffer.allocateDirect(p.indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply {
                    for (idx in p.indices) put(idx.toShort())
                    position(0)
                }
            }
            onTelemetry(
                CharacterViewerTelemetry(
                    fps = currentFps,
                    vertexCount = parsed.vertexCount,
                    triangleCount = parsed.triangleCount,
                    boneCount = parsed.joints.size,
                    morphTargetCount = parsed.morphTargetCount,
                    animationCount = parsed.animations.size,
                    materialCount = parsed.materials.size,
                    loadedAsset = path
                )
            )
        } catch (_: Throwable) {
            loadedPath = path
        }
    }

    private fun updateSkinning(a: GlbCharacterAsset, clipName: String, timeSec: Float) {
        val jc = a.joints.size
        if (jc == 0) return

        // Reset local matrices to rest pose translations
        for (j in 0 until jc) {
            val m = localMats[j]
            Matrix.setIdentityM(m, 0)
            val tr = a.joints[j].restTranslation
            Matrix.translateM(m, 0, tr[0], tr[1], tr[2])
        }

        // Apply active clip rotation keyframes (NLERP)
        val clip = a.animations.firstOrNull { it.name == clipName } ?: a.animations.firstOrNull()
        if (clip != null) {
            val t = timeSec % clip.duration
            for (ch in clip.channels) {
                val times = ch.times
                if (times.size < 2) continue
                var k = 0
                while (k < times.size - 2 && times[k + 1] < t) k++
                val f = ((t - times[k]) / (times[k + 1] - times[k]).coerceAtLeast(1e-5f)).coerceIn(0f, 1f)
                val qa = ch.quaternions; val i0 = k * 4; val i1 = (k + 1) * 4
                var bx = qa[i1]; var by = qa[i1 + 1]; var bz = qa[i1 + 2]; var bw = qa[i1 + 3]
                val dot = qa[i0] * bx + qa[i0 + 1] * by + qa[i0 + 2] * bz + qa[i0 + 3] * bw
                if (dot < 0f) { bx = -bx; by = -by; bz = -bz; bw = -bw }
                val qx = qa[i0] + (bx - qa[i0]) * f
                val qy = qa[i0 + 1] + (by - qa[i0 + 1]) * f
                val qz = qa[i0 + 2] + (bz - qa[i0 + 2]) * f
                val qw = qa[i0 + 3] + (bw - qa[i0 + 3]) * f
                val inv = 1f / sqrt(qx * qx + qy * qy + qz * qz + qw * qw).coerceAtLeast(1e-6f)
                val x = qx * inv; val y = qy * inv; val z = qz * inv; val w = qw * inv
                val tr = a.joints[ch.jointIndex].restTranslation
                val lm = localMats[ch.jointIndex]
                val xx = x * x; val yy = y * y; val zz = z * z
                val xy = x * y; val xz = x * z; val yz = y * z
                val wx = w * x; val wy = w * y; val wz = w * z
                lm[0] = 1 - 2 * (yy + zz); lm[1] = 2 * (xy + wz);     lm[2] = 2 * (xz - wy);     lm[3] = 0f
                lm[4] = 2 * (xy - wz);     lm[5] = 1 - 2 * (xx + zz); lm[6] = 2 * (yz + wx);     lm[7] = 0f
                lm[8] = 2 * (xz + wy);     lm[9] = 2 * (yz - wx);     lm[10] = 1 - 2 * (xx + yy); lm[11] = 0f
                lm[12] = tr[0];            lm[13] = tr[1];            lm[14] = tr[2];            lm[15] = 1f
            }
        }

        // Compute world & skin matrices (joints ordered parent-before-child)
        for (j in 0 until jc) {
            val pj = a.joints[j].parentJointIndex
            if (pj < 0) {
                System.arraycopy(localMats[j], 0, worldMats[j], 0, 16)
            } else {
                Matrix.multiplyMM(worldMats[j], 0, worldMats[pj], 0, localMats[j], 0)
            }
            Matrix.multiplyMM(skinMats[j], 0, worldMats[j], 0, a.joints[j].inverseBindMatrix, 0)
        }

        // Apply linear blend skinning to vertices
        a.primitives.forEachIndexed { pi, prim ->
            val srcP = prim.positions
            val srcN = prim.normals
            val dstP = scratchPos[pi]
            val dstN = scratchNrm[pi]
            val jts = prim.joints
            val wts = prim.weights
            val vc = srcP.size / 3
            for (v in 0 until vc) {
                val p3 = v * 3
                val j4 = v * 4
                val sx = srcP[p3]; val sy = srcP[p3 + 1]; val sz = srcP[p3 + 2]
                val nx = srcN[p3]; val ny = srcN[p3 + 1]; val nz = srcN[p3 + 2]
                var ox = 0f; var oy = 0f; var oz = 0f
                var onx = 0f; var ony = 0f; var onz = 0f
                for (c in 0 until 4) {
                    val w = wts[j4 + c]
                    if (w <= 1e-4f) continue
                    val m = skinMats[jts[j4 + c]]
                    ox += (m[0] * sx + m[4] * sy + m[8] * sz + m[12]) * w
                    oy += (m[1] * sx + m[5] * sy + m[9] * sz + m[13]) * w
                    oz += (m[2] * sx + m[6] * sy + m[10] * sz + m[14]) * w
                    onx += (m[0] * nx + m[4] * ny + m[8] * nz) * w
                    ony += (m[1] * nx + m[5] * ny + m[9] * nz) * w
                    onz += (m[2] * nx + m[6] * ny + m[10] * nz) * w
                }
                dstP[p3] = ox; dstP[p3 + 1] = oy; dstP[p3 + 2] = oz
                dstN[p3] = onx; dstN[p3 + 1] = ony; dstN[p3 + 2] = onz
            }
        }
    }

    private fun allocateFloatBuf(count: Int): FloatBuffer =
        ByteBuffer.allocateDirect(count * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
}

@Composable
fun CharacterViewer3DView(
    assetPath: String,
    activeAnimation: String,
    orbitYawRadians: Float,
    zoomDistance: Float,
    autoRotate: Boolean,
    playing: Boolean,
    onTelemetry: (CharacterViewerTelemetry) -> Unit,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    val glViewHolder = remember { arrayOfNulls<GLSurfaceView>(1) }
    val rendererHolder = remember { arrayOfNulls<CharacterViewer3DRenderer>(1) }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            GLSurfaceView(ctx).apply {
                setEGLContextClientVersion(2)
                val r = CharacterViewer3DRenderer(ctx, onTelemetry).also {
                    it.assetPath = assetPath
                    it.activeAnimation = activeAnimation
                    it.orbitYawRadians = orbitYawRadians
                    it.zoomDistance = zoomDistance
                    it.autoRotate = autoRotate
                    it.playing = playing
                }
                rendererHolder[0] = r
                setRenderer(r)
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
                glViewHolder[0] = this
            }
        },
        update = {
            rendererHolder[0]?.let { r ->
                r.assetPath = assetPath
                r.activeAnimation = activeAnimation
                if (!autoRotate) {
                    r.orbitYawRadians = orbitYawRadians
                }
                r.zoomDistance = zoomDistance
                r.autoRotate = autoRotate
                r.playing = playing
            }
        }
    )

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> glViewHolder[0]?.onPause()
                Lifecycle.Event.ON_RESUME -> glViewHolder[0]?.onResume()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
}

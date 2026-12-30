package com.lordofshadow.core.graphics.gl

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import java.nio.ShortBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class GpuMesh(
    val positions: FloatBuffer,
    val normals: FloatBuffer,
    val uvs: FloatBuffer,
    val indices: ShortBuffer,
    val indexCount: Int,
    val boundsMin: FloatArray = floatArrayOf(-0.5f, 0f, -0.5f),
    val boundsMax: FloatArray = floatArrayOf(0.5f, 1f, 0.5f),
    val embeddedTexId: Int = 0
) {
    val height: Float get() = (boundsMax[1] - boundsMin[1]).coerceAtLeast(0.001f)
    val centerX: Float get() = (boundsMin[0] + boundsMax[0]) * 0.5f
    val centerZ: Float get() = (boundsMin[2] + boundsMax[2]) * 0.5f
    val minY: Float get() = boundsMin[1]
    val maxExtentXZ: Float get() = maxOf(boundsMax[0] - boundsMin[0], boundsMax[2] - boundsMin[2]).coerceAtLeast(0.001f)
    val maxExtentAll: Float get() = maxOf(boundsMax[0] - boundsMin[0], boundsMax[1] - boundsMin[1], boundsMax[2] - boundsMin[2]).coerceAtLeast(0.001f)
    fun draw(posAttr: Int, normAttr: Int, uvAttr: Int) {
        positions.position(0)
        normals.position(0)
        uvs.position(0)
        indices.position(0)

        GLES20.glEnableVertexAttribArray(posAttr)
        GLES20.glVertexAttribPointer(posAttr, 3, GLES20.GL_FLOAT, false, 0, positions)

        if (normAttr >= 0) {
            GLES20.glEnableVertexAttribArray(normAttr)
            GLES20.glVertexAttribPointer(normAttr, 3, GLES20.GL_FLOAT, false, 0, normals)
        }
        if (uvAttr >= 0) {
            GLES20.glEnableVertexAttribArray(uvAttr)
            GLES20.glVertexAttribPointer(uvAttr, 2, GLES20.GL_FLOAT, false, 0, uvs)
        }

        GLES20.glDrawElements(GLES20.GL_TRIANGLES, indexCount, GLES20.GL_UNSIGNED_SHORT, indices)
    }

    companion object {
        fun fromArrays(pos: FloatArray, norm: FloatArray, uv: FloatArray, idx: ShortArray): GpuMesh = GpuMesh(
            positions = ByteBuffer.allocateDirect(pos.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(pos); position(0) },
            normals = ByteBuffer.allocateDirect(norm.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(norm); position(0) },
            uvs = ByteBuffer.allocateDirect(uv.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(uv); position(0) },
            indices = ByteBuffer.allocateDirect(idx.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply { put(idx); position(0) },
            indexCount = idx.size
        )

        fun fromGlb(info: GlbModelInfo, embeddedTexId: Int = 0): GpuMesh = GpuMesh(
            positions = ByteBuffer.allocateDirect(info.positions.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(info.positions); position(0) },
            normals = ByteBuffer.allocateDirect(info.normals.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(info.normals); position(0) },
            uvs = ByteBuffer.allocateDirect(info.uvs.size * 4).order(ByteOrder.nativeOrder()).asFloatBuffer().apply { put(info.uvs); position(0) },
            indices = ByteBuffer.allocateDirect(info.indices.size * 2).order(ByteOrder.nativeOrder()).asShortBuffer().apply { put(info.indices); position(0) },
            indexCount = info.indices.size,
            boundsMin = info.boundsMin,
            boundsMax = info.boundsMax,
            embeddedTexId = embeddedTexId
        )
    }
}

object Shadow3DMeshes {

    fun createUnitBox(): GpuMesh {
        val p = floatArrayOf(
            // Front (+Z)
            -0.5f, -0.5f, 0.5f,   0.5f, -0.5f, 0.5f,   0.5f, 0.5f, 0.5f,  -0.5f, 0.5f, 0.5f,
            // Back (-Z)
            0.5f, -0.5f, -0.5f,  -0.5f, -0.5f, -0.5f, -0.5f, 0.5f, -0.5f,  0.5f, 0.5f, -0.5f,
            // Right (+X)
            0.5f, -0.5f, 0.5f,    0.5f, -0.5f, -0.5f,  0.5f, 0.5f, -0.5f,  0.5f, 0.5f, 0.5f,
            // Left (-X)
            -0.5f, -0.5f, -0.5f, -0.5f, -0.5f, 0.5f,  -0.5f, 0.5f, 0.5f,  -0.5f, 0.5f, -0.5f,
            // Top (+Y)
            -0.5f, 0.5f, 0.5f,    0.5f, 0.5f, 0.5f,    0.5f, 0.5f, -0.5f, -0.5f, 0.5f, -0.5f,
            // Bottom (-Y)
            -0.5f, -0.5f, -0.5f,  0.5f, -0.5f, -0.5f,  0.5f, -0.5f, 0.5f, -0.5f, -0.5f, 0.5f
        )
        val n = floatArrayOf(
            0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,  0f, 0f, 1f,
            0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f,
            1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,  1f, 0f, 0f,
            -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f,
            0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,  0f, 1f, 0f,
            0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f, 0f, -1f, 0f
        )
        val uv = floatArrayOf(
            0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f,
            0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f,
            0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f,
            0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f,
            0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f,
            0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f
        )
        val idx = ShortArray(36)
        for (f in 0 until 6) {
            val vb = (f * 4).toShort()
            val ib = f * 6
            idx[ib] = vb
            idx[ib + 1] = (vb + 1).toShort()
            idx[ib + 2] = (vb + 2).toShort()
            idx[ib + 3] = vb
            idx[ib + 4] = (vb + 2).toShort()
            idx[ib + 5] = (vb + 3).toShort()
        }
        return GpuMesh.fromArrays(p, n, uv, idx)
    }

    fun createCylinder(segs: Int = 12, rBottom: Float = 0.5f, rTop: Float = 0.5f): GpuMesh {
        val pos = ArrayList<Float>()
        val norm = ArrayList<Float>()
        val uv = ArrayList<Float>()
        val idx = ArrayList<Short>()

        for (i in 0..segs) {
            val a = (i.toDouble() / segs * 2.0 * PI).toFloat()
            val ca = cos(a)
            val sa = sin(a)
            val slope = rBottom - rTop
            val len = sqrt(ca * ca + sa * sa + slope * slope).coerceAtLeast(1e-4f)
            val nx = ca / len; val ny = slope / len; val nz = sa / len
            val u = i.toFloat() / segs
            pos += listOf(ca * rBottom, -0.5f, sa * rBottom)
            norm += listOf(nx, ny, nz)
            uv += listOf(u, 1f)
            pos += listOf(ca * rTop, 0.5f, sa * rTop)
            norm += listOf(nx, ny, nz)
            uv += listOf(u, 0f)
        }
        for (i in 0 until segs) {
            val i0 = (i * 2).toShort()
            idx += listOf(i0, (i0 + 2).toShort(), (i0 + 3).toShort(), i0, (i0 + 3).toShort(), (i0 + 1).toShort())
        }
        // Top cap center
        val topCenter = (pos.size / 3).toShort()
        pos += listOf(0f, 0.5f, 0f); norm += listOf(0f, 1f, 0f); uv += listOf(0.5f, 0.5f)
        for (i in 0..segs) {
            val a = (i.toDouble() / segs * 2.0 * PI).toFloat()
            pos += listOf(cos(a) * rTop, 0.5f, sin(a) * rTop)
            norm += listOf(0f, 1f, 0f)
            uv += listOf(0.5f + cos(a) * 0.5f, 0.5f + sin(a) * 0.5f)
        }
        for (i in 0 until segs) {
            idx += listOf(topCenter, (topCenter + 1 + i + 1).toShort(), (topCenter + 1 + i).toShort())
        }
        return GpuMesh.fromArrays(pos.toFloatArray(), norm.toFloatArray(), uv.toFloatArray(), idx.toShortArray())
    }

    fun createSphere(rings: Int = 8, segs: Int = 12): GpuMesh {
        val pos = ArrayList<Float>()
        val norm = ArrayList<Float>()
        val uv = ArrayList<Float>()
        val idx = ArrayList<Short>()
        for (r in 0..rings) {
            val v = r.toFloat() / rings
            val phi = (v * PI).toFloat()
            val sp = sin(phi); val cp = cos(phi)
            for (s in 0..segs) {
                val u = s.toFloat() / segs
                val theta = (u * 2.0 * PI).toFloat()
                val nx = sp * cos(theta)
                val ny = cp
                val nz = sp * sin(theta)
                pos += listOf(nx * 0.5f, ny * 0.5f, nz * 0.5f)
                norm += listOf(nx, ny, nz)
                uv += listOf(u, v)
            }
        }
        val stride = segs + 1
        for (r in 0 until rings) {
            for (s in 0 until segs) {
                val a = (r * stride + s).toShort()
                val b = (a + 1).toShort()
                val c = (a + stride).toShort()
                val d = (c + 1).toShort()
                idx += listOf(a, b, d, a, d, c)
            }
        }
        return GpuMesh.fromArrays(pos.toFloatArray(), norm.toFloatArray(), uv.toFloatArray(), idx.toShortArray())
    }

    fun createGroundPlane(): GpuMesh {
        val p = floatArrayOf(
            -0.5f, 0f, 0.5f,
            0.5f, 0f, 0.5f,
            0.5f, 0f, -0.5f,
            -0.5f, 0f, -0.5f
        )
        val n = floatArrayOf(
            0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f
        )
        val uv = floatArrayOf(
            0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f
        )
        val idx = shortArrayOf(0, 1, 2, 0, 2, 3)
        return GpuMesh.fromArrays(p, n, uv, idx)
    }

    fun createVerticalQuad(): GpuMesh {
        val p = floatArrayOf(
            -0.5f, -0.5f, 0f,
            0.5f, -0.5f, 0f,
            0.5f, 0.5f, 0f,
            -0.5f, 0.5f, 0f
        )
        val n = floatArrayOf(0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f, 0f, 0f, 1f)
        val uv = floatArrayOf(0f, 1f, 1f, 1f, 1f, 0f, 0f, 0f)
        val idx = shortArrayOf(0, 1, 2, 0, 2, 3)
        return GpuMesh.fromArrays(p, n, uv, idx)
    }
}

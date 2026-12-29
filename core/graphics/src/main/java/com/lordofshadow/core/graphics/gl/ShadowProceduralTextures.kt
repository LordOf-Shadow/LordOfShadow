package com.lordofshadow.core.graphics.gl

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

/**
 * Generates seamless procedural PBR-style textures at EGL initialization
 * (zero external network fetches, crisp mipmapped OpenGL filtering).
 */
class ShadowProceduralTextures {
    var cobblestone: Int = 0
        private set
    var stoneWall: Int = 0
        private set
    var wood: Int = 0
        private set
    var iron: Int = 0
        private set
    var banner: Int = 0
        private set
    var cloak: Int = 0
        private set

    fun initialize() {
        cobblestone = uploadBitmap(createCobblestoneBitmap())
        stoneWall = uploadBitmap(createStoneWallBitmap())
        wood = uploadBitmap(createWoodBitmap())
        iron = uploadBitmap(createIronBitmap())
        banner = uploadBitmap(createBannerBitmap(), repeat = false)
        cloak = uploadBitmap(createCloakBitmap(), repeat = false)
    }

    fun release() {
        val ids = intArrayOf(cobblestone, stoneWall, wood, iron, banner, cloak).filter { it != 0 }.toIntArray()
        if (ids.isNotEmpty()) GLES20.glDeleteTextures(ids.size, ids, 0)
        cobblestone = 0; stoneWall = 0; wood = 0; iron = 0; banner = 0; cloak = 0
    }

    private fun uploadBitmap(bmp: Bitmap, repeat: Boolean = true): Int {
        val ids = IntArray(1)
        GLES20.glGenTextures(1, ids, 0)
        val id = ids[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, id)
        val wrap = if (repeat) GLES20.GL_REPEAT else GLES20.GL_CLAMP_TO_EDGE
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T, wrap)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR_MIPMAP_LINEAR)
        GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
        GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
        bmp.recycle()
        return id
    }

    private fun createCobblestoneBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        // Wet mortar base
        canvas.drawColor(Color.rgb(20, 20, 32))
        val rng = Random(42)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val rows = 8
        val cols = 6
        val rh = size.toFloat() / rows
        val cw = size.toFloat() / cols
        for (r in 0 until rows) {
            val offset = if (r % 2 == 0) 0f else cw * 0.5f
            for (c in -1..cols) {
                val x0 = c * cw + offset + 3f
                val y0 = r * rh + 3f
                val x1 = x0 + cw - 6f
                val y1 = y0 + rh - 6f
                val v = 54 + rng.nextInt(32)
                val violetHint = rng.nextInt(14)
                p.style = Paint.Style.FILL
                p.color = Color.rgb(v, v + 2, v + 14 + violetHint)
                canvas.drawRoundRect(x0, y0, x1, y1, 6f, 6f, p)
                // Wet specular edge bevel
                p.style = Paint.Style.STROKE
                p.strokeWidth = 1.6f
                p.color = Color.rgb(v + 30, v + 32, v + 46)
                canvas.drawRoundRect(x0 + 1f, y0 + 1f, x1 - 1f, y1 - 1f, 5f, 5f, p)
            }
        }
        return bmp
    }

    private fun createStoneWallBitmap(): Bitmap {
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(18, 17, 25))
        val rng = Random(108)
        val p = Paint()
        val rows = 8
        val rh = size.toFloat() / rows
        for (r in 0 until rows) {
            var x = if (r % 2 == 0) 0f else -28f
            while (x < size) {
                val w = 48f + rng.nextInt(34)
                val shade = 52 + rng.nextInt(28)
                p.style = Paint.Style.FILL
                p.color = Color.rgb(shade, shade + 1, shade + 11)
                canvas.drawRect(x + 2f, r * rh + 2f, x + w - 2f, (r + 1) * rh - 2f, p)
                // Subtle grime highlight
                p.style = Paint.Style.STROKE
                p.strokeWidth = 1.5f
                p.color = Color.rgb(shade + 20, shade + 20, shade + 28)
                canvas.drawLine(x + 3f, r * rh + 3f, x + w - 3f, r * rh + 3f, p)
                x += w
            }
        }
        return bmp
    }

    private fun createWoodBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(58, 38, 24))
        val rng = Random(77)
        val p = Paint()
        for (i in 0 until 8) {
            val y = i * 16f
            val base = 66 + rng.nextInt(24)
            p.color = Color.rgb(base + 18, base, base - 22)
            canvas.drawRect(0f, y + 1f, size.toFloat(), y + 15f, p)
            p.color = Color.rgb(34, 21, 13)
            canvas.drawLine(0f, y, size.toFloat(), y, p)
        }
        // Diagonal timber cross brace hint
        p.strokeWidth = 6f
        p.color = Color.rgb(44, 28, 17)
        canvas.drawLine(0f, 0f, size.toFloat(), size.toFloat(), p)
        canvas.drawRect(4f, 4f, size - 4f, size - 4f, Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = 7f
            color = Color.rgb(42, 26, 16)
        })
        return bmp
    }

    private fun createIronBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(74, 72, 84))
        val rng = Random(13)
        val p = Paint()
        for (i in 0 until 220) {
            val v = 56 + rng.nextInt(54)
            p.color = Color.argb(70, v, v, v + 8)
            val x = rng.nextFloat() * size
            val y = rng.nextFloat() * size
            canvas.drawRect(x, y, x + 6f + rng.nextFloat() * 14f, y + 2f, p)
        }
        return bmp
    }

    private fun createBannerBitmap(): Bitmap {
        val w = 128
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(122, 22, 34))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Antique gold border
        p.style = Paint.Style.STROKE
        p.strokeWidth = 8f
        p.color = Color.rgb(198, 162, 92)
        canvas.drawRect(8f, 8f, w - 8f, h - 18f, p)
        // Central gothic eclipse sigil
        p.style = Paint.Style.FILL
        p.color = Color.rgb(34, 10, 18)
        val path = android.graphics.Path().apply {
            moveTo(w * 0.5f, h * 0.24f)
            lineTo(w * 0.72f, h * 0.44f)
            lineTo(w * 0.5f, h * 0.72f)
            lineTo(w * 0.28f, h * 0.44f)
            close()
        }
        canvas.drawPath(path, p)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 4f
        p.color = Color.rgb(220, 185, 110)
        canvas.drawPath(path, p)
        return bmp
    }

    private fun createCloakBitmap(): Bitmap {
        val size = 128
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        canvas.drawColor(Color.rgb(28, 18, 42))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Vertical cloth folds
        for (i in 0 until 8) {
            val x = i * 16f
            p.color = if (i % 2 == 0) Color.rgb(20, 13, 32) else Color.rgb(40, 26, 58)
            canvas.drawRect(x, 0f, x + 10f, size.toFloat(), p)
        }
        // Glowing violet sigils matching Adam's reference cloak
        p.style = Paint.Style.STROKE
        p.strokeWidth = 3f
        p.color = Color.rgb(176, 86, 255)
        canvas.drawLine(64f, 18f, 64f, 52f, p)
        canvas.drawLine(48f, 32f, 80f, 32f, p)
        canvas.drawLine(64f, 76f, 44f, 108f, p)
        canvas.drawLine(64f, 76f, 84f, 108f, p)
        canvas.drawLine(44f, 108f, 64f, 122f, p)
        canvas.drawLine(84f, 108f, 64f, 122f, p)
        return bmp
    }
}

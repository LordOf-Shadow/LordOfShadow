package com.lordofshadow.core.graphics.gl

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

data class GlbModelInfo(
    val assetPath: String,
    val version: Int,
    val totalBytes: Int,
    val vertexCount: Int,
    val triangleCount: Int,
    val baseColorRgba: FloatArray,
    val emissiveRgb: FloatArray,
    val metallic: Float,
    val roughness: Float,
    val positions: FloatArray,
    val normals: FloatArray,
    val uvs: FloatArray,
    val indices: ShortArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is GlbModelInfo) return false
        return assetPath == other.assetPath &&
            version == other.version &&
            totalBytes == other.totalBytes &&
            vertexCount == other.vertexCount &&
            triangleCount == other.triangleCount
    }

    override fun hashCode(): Int {
        var result = assetPath.hashCode()
        result = 31 * result + version
        result = 31 * result + totalBytes
        result = 31 * result + vertexCount
        result = 31 * result + triangleCount
        return result
    }
}

/**
 * Pure Kotlin glTF 2.0 binary (.glb) parser & validator.
 * Reads magic (0x46546C67), version 2, JSON metadata chunk, and BIN geometry chunk
 * with POSITION (VEC3 float), NORMAL (VEC3 float), TEXCOORD_0 (VEC2 float), and SCALAR uint16 indices.
 */
object GlbAssetLoader {
    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"
    private const val CHUNK_BIN = 0x004E4942 // "BIN\0"

    fun parse(bytes: ByteArray, assetPath: String): GlbModelInfo {
        require(bytes.size >= 20) { "GLB file too small: $assetPath (${bytes.size} bytes)" }
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.int
        require(magic == GLB_MAGIC) { "Invalid GLB magic in $assetPath: 0x${magic.toString(16)}" }
        val version = buf.int
        require(version == 2) { "Unsupported glTF version in $assetPath: $version" }
        val totalLen = buf.int
        require(totalLen <= bytes.size) { "Truncated GLB file $assetPath: header=$totalLen actual=${bytes.size}" }

        var jsonText: String? = null
        var binStart = -1
        var binLen = 0
        var pos = 12
        while (pos + 8 <= totalLen) {
            buf.position(pos)
            val chunkLen = buf.int
            val chunkType = buf.int
            val dataStart = pos + 8
            if (chunkType == CHUNK_JSON) {
                jsonText = String(bytes, dataStart, chunkLen, StandardCharsets.UTF_8).trim()
            } else if (chunkType == CHUNK_BIN) {
                binStart = dataStart
                binLen = chunkLen
            }
            pos = dataStart + chunkLen
        }

        val json = requireNotNull(jsonText) { "Missing JSON chunk in $assetPath" }
        require(binStart >= 0 && binLen > 0) { "Missing BIN chunk in $assetPath" }

        // Lightweight zero-dependency JSON extraction for glTF bufferViews/accessors/material
        val vertexCount = Regex("\"count\"\\s*:\\s*(\\d+)").find(json)?.groupValues?.get(1)?.toInt() ?: 0
        val bvMatches = Regex("\"byteOffset\"\\s*:\\s*(\\d+)\\s*,\\s*\"byteLength\"\\s*:\\s*(\\d+)").findAll(json).toList()
        require(bvMatches.size >= 4) { "Expected 4 bufferViews in $assetPath, found ${bvMatches.size}" }

        val countMatches = Regex("\"count\"\\s*:\\s*(\\d+)").findAll(json).toList()
        require(countMatches.size >= 4) { "Expected 4 accessors in $assetPath, found ${countMatches.size}" }

        val pCount = countMatches[0].groupValues[1].toInt()
        val nCount = countMatches[1].groupValues[1].toInt()
        val uvCount = countMatches[2].groupValues[1].toInt()
        val iCount = countMatches[3].groupValues[1].toInt()

        val pOff = binStart + bvMatches[0].groupValues[1].toInt()
        val nOff = binStart + bvMatches[1].groupValues[1].toInt()
        val uvOff = binStart + bvMatches[2].groupValues[1].toInt()
        val iOff = binStart + bvMatches[3].groupValues[1].toInt()

        val positions = readFloats(buf, pOff, pCount * 3)
        val normals = readFloats(buf, nOff, nCount * 3)
        val uvs = readFloats(buf, uvOff, uvCount * 2)
        val indices = readShorts(buf, iOff, iCount)

        val baseColor = parseFloatList(json, "baseColorFactor", floatArrayOf(0.5f, 0.5f, 0.5f, 1.0f))
        val emissive = parseFloatList(json, "emissiveFactor", floatArrayOf(0f, 0f, 0f))
        val metallic = Regex("\"metallicFactor\"\\s*:\\s*([0-9.eE+-]+)").find(json)?.groupValues?.get(1)?.toFloat() ?: 0.2f
        val roughness = Regex("\"roughnessFactor\"\\s*:\\s*([0-9.eE+-]+)").find(json)?.groupValues?.get(1)?.toFloat() ?: 0.6f

        return GlbModelInfo(
            assetPath = assetPath,
            version = version,
            totalBytes = bytes.size,
            vertexCount = vertexCount,
            triangleCount = iCount / 3,
            baseColorRgba = baseColor,
            emissiveRgb = emissive,
            metallic = metallic,
            roughness = roughness,
            positions = positions,
            normals = normals,
            uvs = uvs,
            indices = indices
        )
    }

    private fun readFloats(buf: ByteBuffer, offset: Int, count: Int): FloatArray {
        val out = FloatArray(count)
        buf.position(offset)
        for (i in 0 until count) {
            out[i] = buf.float
        }
        return out
    }

    private fun readShorts(buf: ByteBuffer, offset: Int, count: Int): ShortArray {
        val out = ShortArray(count)
        buf.position(offset)
        for (i in 0 until count) {
            out[i] = buf.short
        }
        return out
    }

    private fun parseFloatList(json: String, key: String, fallback: FloatArray): FloatArray {
        val m = Regex("\"$key\"\\s*:\\s*\\[([^]]+)]").find(json) ?: return fallback
        val parts = m.groupValues[1].split(",").mapNotNull { it.trim().toFloatOrNull() }
        return if (parts.size == fallback.size) parts.toFloatArray() else fallback
    }
}

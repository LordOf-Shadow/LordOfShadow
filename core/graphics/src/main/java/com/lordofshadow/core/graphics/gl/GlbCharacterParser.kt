package com.lordofshadow.core.graphics.gl

import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.StandardCharsets

data class GlbMaterialData(
    val name: String,
    val baseColorRgba: FloatArray,
    val emissiveRgb: FloatArray,
    val metallic: Float,
    val roughness: Float,
    val alphaBlend: Boolean
)

data class GlbPrimitiveData(
    val materialIndex: Int,
    val positions: FloatArray,
    val normals: FloatArray,
    val uvs: FloatArray,
    val joints: IntArray,      // 4 joint indices per vertex
    val weights: FloatArray,   // 4 normalized weights per vertex
    val indices: IntArray,
    val morphTargetCount: Int
)

data class GlbJointData(
    val nodeIndex: Int,
    val name: String,
    val parentJointIndex: Int, // -1 for root joint
    val restTranslation: FloatArray,
    val inverseBindMatrix: FloatArray // 16 floats column-major
)

data class GlbRotationChannel(
    val jointIndex: Int,
    val times: FloatArray,
    val quaternions: FloatArray // count * 4 (x, y, z, w)
)

data class GlbAnimationData(
    val name: String,
    val duration: Float,
    val channels: List<GlbRotationChannel>
)

data class GlbCharacterAsset(
    val assetPath: String,
    val version: Int,
    val totalBytes: Int,
    val vertexCount: Int,
    val triangleCount: Int,
    val morphTargetCount: Int,
    val morphTargetNames: List<String>,
    val embeddedImageCount: Int,
    val materials: List<GlbMaterialData>,
    val primitives: List<GlbPrimitiveData>,
    val joints: List<GlbJointData>,
    val animations: List<GlbAnimationData>
)

/**
 * Pure-Kotlin glTF 2.0 binary (.glb) parser for full rigged/animated/multi-material characters.
 * Zero external dependencies — works identically on Android and pure JVM unit tests.
 */
object GlbCharacterParser {
    private const val GLB_MAGIC = 0x46546C67 // "glTF"
    private const val CHUNK_JSON = 0x4E4F534A // "JSON"
    private const val CHUNK_BIN = 0x004E4942 // "BIN\0"

    @Suppress("UNCHECKED_CAST")
    fun parse(bytes: ByteArray, assetPath: String): GlbCharacterAsset {
        require(bytes.size >= 20) { "GLB too small: $assetPath" }
        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val magic = buf.int
        require(magic == GLB_MAGIC) { "Bad GLB magic in $assetPath" }
        val version = buf.int
        require(version == 2) { "Unsupported glTF version: $version" }
        val totalLen = buf.int
        require(totalLen <= bytes.size) { "Truncated GLB: $assetPath" }

        var jsonText: String? = null
        var binStart = -1
        var binLen = 0
        var pos = 12
        while (pos + 8 <= totalLen) {
            buf.position(pos)
            val clen = buf.int
            val ctype = buf.int
            val dstart = pos + 8
            if (ctype == CHUNK_JSON) jsonText = String(bytes, dstart, clen, StandardCharsets.UTF_8).trim()
            else if (ctype == CHUNK_BIN) {
                binStart = dstart
                binLen = clen
            }
            pos = dstart + clen
        }
        val root = MiniJson.parse(requireNotNull(jsonText) { "Missing JSON chunk in $assetPath" }) as Map<String, Any?>
        require(binStart >= 0 && binLen > 0) { "Missing BIN chunk in $assetPath" }

        val bufferViews = (root["bufferViews"] as? List<Map<String, Any?>>).orEmpty()
        val accessors = (root["accessors"] as? List<Map<String, Any?>>).orEmpty()
        val nodes = (root["nodes"] as? List<Map<String, Any?>>).orEmpty()
        val images = (root["images"] as? List<Map<String, Any?>>).orEmpty()
        val matsJson = (root["materials"] as? List<Map<String, Any?>>).orEmpty()

        fun readFloats(accIdx: Int): FloatArray {
            val acc = accessors[accIdx]
            val bv = bufferViews[acc["bufferView"].asInt()]
            val comps = when (acc["type"] as String) {
                "SCALAR" -> 1; "VEC2" -> 2; "VEC3" -> 3; "VEC4" -> 4; "MAT4" -> 16
                else -> 1
            }
            val count = acc["count"].asInt() * comps
            val off = binStart + bv.getInt("byteOffset") + acc.getInt("byteOffset")
            val out = FloatArray(count)
            buf.position(off)
            for (i in 0 until count) out[i] = buf.float
            return out
        }

        fun readInts(accIdx: Int, expectedComps: Int): IntArray {
            val acc = accessors[accIdx]
            val bv = bufferViews[acc["bufferView"].asInt()]
            val ctype = acc["componentType"].asInt()
            val count = acc["count"].asInt() * expectedComps
            val off = binStart + bv.getInt("byteOffset") + acc.getInt("byteOffset")
            val out = IntArray(count)
            buf.position(off)
            when (ctype) {
                5121 -> for (i in 0 until count) out[i] = buf.get().toInt() and 0xFF
                5123 -> for (i in 0 until count) out[i] = buf.short.toInt() and 0xFFFF
                5125 -> for (i in 0 until count) out[i] = buf.int
                else -> error("Unsupported index componentType: $ctype")
            }
            return out
        }

        // Parse PBR materials (using material name palette hints if texture-driven white baseColorFactor)
        val materials = matsJson.map { m ->
            val mName = (m["name"] as? String).orEmpty()
            val pbr = m["pbrMetallicRoughness"] as? Map<String, Any?>
            val rawColor = (pbr?.get("baseColorFactor") as? List<Any?>)?.map { it.asFloat() }?.toFloatArray()
                ?: floatArrayOf(0.8f, 0.8f, 0.8f, 1.0f)
            val tintColor = resolveDisplayTint(mName, rawColor)
            val em = (m["emissiveFactor"] as? List<Any?>)?.map { it.asFloat() }?.toFloatArray()
                ?: floatArrayOf(0f, 0f, 0f)
            GlbMaterialData(
                name = mName,
                baseColorRgba = tintColor,
                emissiveRgb = em,
                metallic = pbr?.get("metallicFactor")?.asFloat() ?: 0.2f,
                roughness = pbr?.get("roughnessFactor")?.asFloat() ?: 0.55f,
                alphaBlend = (m["alphaMode"] as? String) == "BLEND"
            )
        }

        // Parse skeleton joints & inverse bind matrices
        val skins = (root["skins"] as? List<Map<String, Any?>>).orEmpty()
        val nodeToJoint = HashMap<Int, Int>()
        val joints = if (skins.isNotEmpty()) {
            val skin = skins[0]
            val jNodes = (skin["joints"] as List<Any?>).map { it.asInt() }
            jNodes.forEachIndexed { jIdx, nIdx -> nodeToJoint[nIdx] = jIdx }
            val parentOfNode = HashMap<Int, Int>()
            nodes.forEachIndexed { ni, nd ->
                (nd["children"] as? List<Any?>)?.forEach { ch -> parentOfNode[ch.asInt()] = ni }
            }
            val ibms = readFloats(skin["inverseBindMatrices"].asInt())
            jNodes.mapIndexed { jIdx, nIdx ->
                val nd = nodes[nIdx]
                val pNode = parentOfNode[nIdx]
                val pJoint = if (pNode != null) nodeToJoint[pNode] ?: -1 else -1
                val tr = (nd["translation"] as? List<Any?>)?.map { it.asFloat() }?.toFloatArray()
                    ?: floatArrayOf(0f, 0f, 0f)
                GlbJointData(
                    nodeIndex = nIdx,
                    name = (nd["name"] as? String) ?: "bone_$jIdx",
                    parentJointIndex = pJoint,
                    restTranslation = tr,
                    inverseBindMatrix = ibms.copyOfRange(jIdx * 16, (jIdx + 1) * 16)
                )
            }
        } else {
            emptyList()
        }

        // Parse mesh primitives & morph target names
        val meshes = (root["meshes"] as? List<Map<String, Any?>>).orEmpty()
        require(meshes.isNotEmpty()) { "No meshes in $assetPath" }
        val mesh0 = meshes[0]
        val targetNames = ((mesh0["extras"] as? Map<String, Any?>)?.get("targetNames") as? List<Any?>)
            ?.map { it.toString() }.orEmpty()

        val primsJson = (mesh0["primitives"] as? List<Map<String, Any?>>).orEmpty()
        var totalVerts = 0
        var totalTris = 0
        var maxMorphs = 0
        val primitives = primsJson.map { pr ->
            val attrs = pr["attributes"] as Map<String, Any?>
            val posArr = readFloats(attrs["POSITION"].asInt())
            val nrmArr = readFloats(attrs["NORMAL"].asInt())
            val uvArr = readFloats(attrs["TEXCOORD_0"].asInt())
            val jArr = attrs["JOINTS_0"]?.let { readInts(it.asInt(), 4) } ?: IntArray((posArr.size / 3) * 4)
            val wArr = attrs["WEIGHTS_0"]?.let { readFloats(it.asInt()) } ?: FloatArray((posArr.size / 3) * 4) { if (it % 4 == 0) 1f else 0f }
            val idxArr = readInts(pr["indices"].asInt(), 1)
            val mCount = (pr["targets"] as? List<Any?>)?.size ?: 0
            totalVerts += posArr.size / 3
            totalTris += idxArr.size / 3
            if (mCount > maxMorphs) maxMorphs = mCount
            GlbPrimitiveData(
                materialIndex = pr.getInt("material"),
                positions = posArr,
                normals = nrmArr,
                uvs = uvArr,
                joints = jArr,
                weights = wArr,
                indices = idxArr,
                morphTargetCount = mCount
            )
        }

        // Parse animation clips
        val animsJson = (root["animations"] as? List<Map<String, Any?>>).orEmpty()
        val animations = animsJson.map { a ->
            val samplers = (a["samplers"] as? List<Map<String, Any?>>).orEmpty()
            val chansJson = (a["channels"] as? List<Map<String, Any?>>).orEmpty()
            var maxDur = 0f
            val channels = chansJson.mapNotNull { ch ->
                val tgt = ch["target"] as Map<String, Any?>
                if ((tgt["path"] as? String) != "rotation") return@mapNotNull null
                val jIdx = nodeToJoint[tgt["node"].asInt()] ?: return@mapNotNull null
                val samp = samplers[ch["sampler"].asInt()]
                val times = readFloats(samp["input"].asInt())
                val quats = readFloats(samp["output"].asInt())
                if (times.isNotEmpty() && times.last() > maxDur) maxDur = times.last()
                GlbRotationChannel(jIdx, times, quats)
            }
            GlbAnimationData(
                name = (a["name"] as? String) ?: "clip",
                duration = maxDur.coerceAtLeast(0.05f),
                channels = channels
            )
        }

        return GlbCharacterAsset(
            assetPath = assetPath,
            version = version,
            totalBytes = bytes.size,
            vertexCount = totalVerts,
            triangleCount = totalTris,
            morphTargetCount = maxMorphs,
            morphTargetNames = targetNames,
            embeddedImageCount = images.size,
            materials = materials,
            primitives = primitives,
            joints = joints,
            animations = animations
        )
    }

    private fun resolveDisplayTint(matName: String, raw: FloatArray): FloatArray {
        val m = matName.lowercase()
        val a = raw.getOrElse(3) { 1f }
        return when {
            m.endsWith("_skin") -> when {
                m.startsWith("blue_sorceress") -> floatArrayOf(0.91f, 0.78f, 0.71f, a)
                m.startsWith("shadow_sorceress") -> floatArrayOf(0.89f, 0.76f, 0.72f, a)
                m.startsWith("crimson_warrior") -> floatArrayOf(0.85f, 0.70f, 0.61f, a)
                else -> floatArrayOf(0.81f, 0.66f, 0.58f, a)
            }
            m.endsWith("_hair") -> when {
                m.startsWith("shadow_king") -> floatArrayOf(0.14f, 0.13f, 0.16f, a)
                m.startsWith("crimson_warrior") -> floatArrayOf(0.26f, 0.17f, 0.13f, a)
                else -> floatArrayOf(0.22f, 0.16f, 0.14f, a)
            }
            m.endsWith("_cloak") -> when {
                m.startsWith("blue_sorceress") -> floatArrayOf(0.15f, 0.30f, 0.76f, a)
                m.startsWith("shadow_sorceress") -> floatArrayOf(0.26f, 0.12f, 0.44f, a)
                m.startsWith("crimson_warrior") -> floatArrayOf(0.56f, 0.09f, 0.14f, a)
                else -> floatArrayOf(0.23f, 0.10f, 0.36f, a)
            }
            m.endsWith("_inner") -> when {
                m.startsWith("blue_sorceress") -> floatArrayOf(0.92f, 0.93f, 0.96f, a)
                else -> floatArrayOf(0.14f, 0.12f, 0.17f, a)
            }
            m.endsWith("_armor") -> when {
                m.startsWith("blue_sorceress") -> floatArrayOf(0.78f, 0.82f, 0.90f, a)
                else -> floatArrayOf(0.16f, 0.15f, 0.19f, a)
            }
            m.endsWith("_metal") -> when {
                m.startsWith("blue_sorceress") || m.startsWith("shadow_king") -> floatArrayOf(0.85f, 0.71f, 0.38f, a)
                else -> floatArrayOf(0.68f, 0.65f, 0.64f, a)
            }
            m.endsWith("_leather") || m.endsWith("_boots") || m.endsWith("_fur") -> floatArrayOf(0.14f, 0.12f, 0.15f, a)
            m.endsWith("_gem") -> when {
                m.startsWith("blue_sorceress") -> floatArrayOf(0.26f, 0.60f, 1.0f, a)
                m.startsWith("crimson_warrior") -> floatArrayOf(0.88f, 0.16f, 0.24f, a)
                else -> floatArrayOf(0.64f, 0.26f, 1.0f, a)
            }
            m.endsWith("_weapon") -> when {
                m.startsWith("blue_sorceress") -> floatArrayOf(0.45f, 0.75f, 1.0f, a)
                m.startsWith("crimson_warrior") -> floatArrayOf(0.72f, 0.24f, 0.26f, a)
                else -> floatArrayOf(0.80f, 0.68f, 0.38f, a)
            }
            else -> raw
        }
    }

    private fun Any?.asInt(): Int = when (this) {
        is Number -> this.toInt()
        is String -> this.toInt()
        else -> 0
    }

    private fun Any?.asFloat(): Float = when (this) {
        is Number -> this.toFloat()
        is String -> this.toFloat()
        else -> 0f
    }

    private fun Map<String, Any?>.getInt(key: String): Int = this[key]?.asInt() ?: 0
}

/** Minimal strict RFC-8259 JSON parser (zero dependencies, works identically on JVM + Android). */
private class MiniJson(private val src: String) {
    private var i = 0

    private fun skipWs() {
        while (i < src.length && src[i] <= ' ') i++
    }

    private fun parseValue(): Any? {
        skipWs()
        return when (src[i]) {
            '{' -> parseObj()
            '[' -> parseArr()
            '"' -> parseStr()
            't' -> { i += 4; true }
            'f' -> { i += 5; false }
            'n' -> { i += 4; null }
            else -> parseNum()
        }
    }

    private fun parseObj(): Map<String, Any?> {
        i++ // '{'
        val map = LinkedHashMap<String, Any?>()
        skipWs()
        if (src[i] == '}') { i++; return map }
        while (true) {
            skipWs()
            val key = parseStr()
            skipWs()
            i++ // ':'
            map[key] = parseValue()
            skipWs()
            if (src[i] == '}') { i++; return map }
            i++ // ','
        }
    }

    private fun parseArr(): List<Any?> {
        i++ // '['
        val list = ArrayList<Any?>()
        skipWs()
        if (src[i] == ']') { i++; return list }
        while (true) {
            list.add(parseValue())
            skipWs()
            if (src[i] == ']') { i++; return list }
            i++ // ','
        }
    }

    private fun parseStr(): String {
        i++ // '"'
        val sb = StringBuilder()
        while (src[i] != '"') {
            val c = src[i++]
            if (c == '\\') {
                val e = src[i++]
                when (e) {
                    '"', '\\', '/' -> sb.append(e)
                    'n' -> sb.append('\n')
                    'r' -> sb.append('\r')
                    't' -> sb.append('\t')
                    'b' -> sb.append('\b')
                    'f' -> sb.append('\u000C')
                    'u' -> {
                        sb.append(src.substring(i, i + 4).toInt(16).toChar())
                        i += 4
                    }
                    else -> sb.append(e)
                }
            } else sb.append(c)
        }
        i++ // '"'
        return sb.toString()
    }

    private fun parseNum(): Number {
        val start = i
        if (src[i] == '-') i++
        while (i < src.length && (src[i] in '0'..'9' || src[i] == '.' || src[i] == 'e' || src[i] == 'E' || src[i] == '+' || src[i] == '-')) i++
        val s = src.substring(start, i)
        return if ('.' in s || 'e' in s || 'E' in s) s.toDouble() else s.toLong()
    }

    companion object {
        fun parse(json: String): Any? = MiniJson(json).parseValue()
    }
}

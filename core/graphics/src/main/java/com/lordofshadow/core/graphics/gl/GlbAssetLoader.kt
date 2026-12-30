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
    val indices: ShortArray,
    val boundsMin: FloatArray = floatArrayOf(-0.5f, 0f, -0.5f),
    val boundsMax: FloatArray = floatArrayOf(0.5f, 1f, 0.5f),
    val baseColorTextureBytes: ByteArray? = null
)

object GlbAssetLoader {

    private const val GLB_MAGIC = 0x46546C67
    private const val CHUNK_JSON = 0x4E4F534A
    private const val CHUNK_BIN = 0x004E4942

    private data class BufferView(
        val offset: Int,
        val length: Int,
        val stride: Int
    )

    private data class Accessor(
        val view: Int,
        val offset: Int,
        val count: Int,
        val componentType: Int,
        val type: String
    )

    fun parse(bytes: ByteArray, assetPath: String): GlbModelInfo {

        require(bytes.size >= 20) {
            "GLB file too small: $assetPath"
        }

        val buffer = ByteBuffer.wrap(bytes)
            .order(ByteOrder.LITTLE_ENDIAN)

        require(buffer.int == GLB_MAGIC) {
            "Invalid GLB magic: $assetPath"
        }

        val version = buffer.int

        require(version == 2) {
            "Unsupported glTF version: $version"
        }

        val totalLength = buffer.int

        require(totalLength <= bytes.size && totalLength >= 20) {
            "Invalid GLB length: $assetPath"
        }

        var json: String? = null
        var binStart = -1
        var binLength = 0

        var position = 12

        while (position + 8 <= totalLength) {

            buffer.position(position)

            val chunkLength = buffer.int
            val chunkType = buffer.int

            val dataStart = position + 8

            require(chunkLength >= 0 &&
                dataStart.toLong() + chunkLength <= totalLength
            ) {
                "Invalid GLB chunk: $assetPath"
            }

            when (chunkType) {

                CHUNK_JSON -> {
                    json = String(
                        bytes,
                        dataStart,
                        chunkLength,
                        StandardCharsets.UTF_8
                    ).trim()
                }

                CHUNK_BIN -> {
                    binStart = dataStart
                    binLength = chunkLength
                }
            }

            position = dataStart + chunkLength
        }

        val jsonText = requireNotNull(json) {
            "Missing JSON chunk: $assetPath"
        }

        require(binStart >= 0 && binLength > 0) {
            "Missing binary chunk: $assetPath"
        }

        val views = readObjects(jsonText, "bufferViews").map {
            BufferView(
                offset = it.number("byteOffset", 0),
                length = it.number("byteLength", 0),
                stride = it.number("byteStride", 0)
            )
        }

        val accessors = readObjects(jsonText, "accessors").map {
            Accessor(
                view = it.number("bufferView", -1),
                offset = it.number("byteOffset", 0),
                count = it.number("count", 0),
                componentType = it.number("componentType", 0),
                type = it.string("type", "")
            )
        }

        val positions = ArrayList<Float>()
        val normals = ArrayList<Float>()
        val uvs = ArrayList<Float>()
        val indices = ArrayList<Short>()

        val meshes = readObjects(jsonText, "meshes")

        for (mesh in meshes) {

            val primitives = readObjects(mesh, "primitives")

            for (primitive in primitives) {

                val attributes = extractObject(
                    primitive,
                    "attributes"
                ) ?: continue

                val positionIndex = attributes.number("POSITION", -1)

                if (positionIndex < 0) continue

                val positionAccessor = accessors.getOrNull(positionIndex)
                    ?: error("Invalid POSITION accessor: $assetPath")

                require(positionAccessor.type == "VEC3") {
                    "POSITION must be VEC3: $assetPath"
                }

                val vertexPositions = readAccessorFloats(
                    buffer,
                    binStart,
                    binLength,
                    views,
                    positionAccessor,
                    3
                )

                val vertexCount = vertexPositions.size / 3

                positions.addAll(vertexPositions.toList())

                val normalIndex = attributes.number("NORMAL", -1)

                if (normalIndex >= 0) {

                    val accessor = accessors.getOrNull(normalIndex)
                        ?: error("Invalid NORMAL accessor: $assetPath")

                    val values = readAccessorFloats(
                        buffer,
                        binStart,
                        binLength,
                        views,
                        accessor,
                        3
                    )

                    require(values.size == vertexCount * 3) {
                        "NORMAL count mismatch: $assetPath"
                    }

                    normals.addAll(values.toList())

                } else {

                    repeat(vertexCount * 3) {
                        normals.add(0f)
                    }
                }

                val uvIndex = attributes.number("TEXCOORD_0", -1)

                if (uvIndex >= 0) {

                    val accessor = accessors.getOrNull(uvIndex)
                        ?: error("Invalid TEXCOORD_0 accessor: $assetPath")

                    val values = readAccessorFloats(
                        buffer,
                        binStart,
                        binLength,
                        views,
                        accessor,
                        2
                    )

                    require(values.size == vertexCount * 2) {
                        "UV count mismatch: $assetPath"
                    }

                    uvs.addAll(values.toList())

                } else {

                    repeat(vertexCount * 2) {
                        uvs.add(0f)
                    }
                }

                val indexAccessorNumber = primitive.number(
                    "indices",
                    -1
                )

                val vertexBase = positions.size / 3 - vertexCount

                if (indexAccessorNumber >= 0) {

                    val accessor = accessors.getOrNull(
                        indexAccessorNumber
                    ) ?: error("Invalid index accessor: $assetPath")

                    val primitiveIndices = readIndices(
                        buffer,
                        binStart,
                        binLength,
                        views,
                        accessor
                    )

                    for (index in primitiveIndices) {

                        val adjusted = vertexBase + index

                        require(adjusted in 0..65535) {
                            "Index exceeds 16-bit range: $assetPath"
                        }

                        indices.add(adjusted.toShort())
                    }

                } else {

                    for (i in 0 until vertexCount) {

                        require(vertexBase + i <= 65535) {
                            "Vertex index exceeds 16-bit range: $assetPath"
                        }

                        indices.add((vertexBase + i).toShort())
                    }
                }
            }
        }

        val positionArray = positions.toFloatArray()
        val normalArray = normals.toFloatArray()
        val uvArray = uvs.toFloatArray()
        val indexArray = indices.toShortArray()

        require(positionArray.size % 3 == 0) {
            "Invalid POSITION data: $assetPath"
        }

        require(normalArray.size == positionArray.size) {
            "Invalid NORMAL data: $assetPath"
        }

        require(uvArray.size == positionArray.size / 3 * 2) {
            "Invalid UV data: $assetPath"
        }

        require(indexArray.size % 3 == 0) {
            "Invalid triangle indices: $assetPath"
        }

        var minX = Float.POSITIVE_INFINITY; var minY = Float.POSITIVE_INFINITY; var minZ = Float.POSITIVE_INFINITY
        var maxX = Float.NEGATIVE_INFINITY; var maxY = Float.NEGATIVE_INFINITY; var maxZ = Float.NEGATIVE_INFINITY
        var pi = 0
        while (pi + 2 < positionArray.size) {
            val vx = positionArray[pi]; val vy = positionArray[pi + 1]; val vz = positionArray[pi + 2]
            if (vx < minX) minX = vx; if (vx > maxX) maxX = vx
            if (vy < minY) minY = vy; if (vy > maxY) maxY = vy
            if (vz < minZ) minZ = vz; if (vz > maxZ) maxZ = vz
            pi += 3
        }
        val bMin = if (minX.isFinite()) floatArrayOf(minX, minY, minZ) else floatArrayOf(-0.5f, 0f, -0.5f)
        val bMax = if (maxX.isFinite()) floatArrayOf(maxX, maxY, maxZ) else floatArrayOf(0.5f, 1f, 0.5f)

        val texBytes = extractBaseColorTextureBytes(jsonText, bytes, binStart, binLength, views)

        return GlbModelInfo(
            assetPath = assetPath,
            version = version,
            totalBytes = bytes.size,
            vertexCount = positionArray.size / 3,
            triangleCount = indexArray.size / 3,
            baseColorRgba = parseFloatList(
                jsonText,
                "baseColorFactor",
                floatArrayOf(0.5f, 0.5f, 0.5f, 1f)
            ),
            emissiveRgb = parseFloatList(
                jsonText,
                "emissiveFactor",
                floatArrayOf(0f, 0f, 0f)
            ),
            metallic = parseFloat(
                jsonText,
                "metallicFactor",
                0.2f
            ),
            roughness = parseFloat(
                jsonText,
                "roughnessFactor",
                0.6f
            ),
            positions = positionArray,
            normals = normalArray,
            uvs = uvArray,
            indices = indexArray,
            boundsMin = bMin,
            boundsMax = bMax,
            baseColorTextureBytes = texBytes
        )
    }

    private fun extractBaseColorTextureBytes(
        jsonText: String,
        glbBytes: ByteArray,
        binStart: Int,
        binLength: Int,
        views: List<BufferView>
    ): ByteArray? {
        return try {
            val images = readObjects(jsonText, "images")
            if (images.isEmpty()) return null
            val textures = readObjects(jsonText, "textures")
            val materials = readObjects(jsonText, "materials")
            var imageIdx = -1
            val firstMat = materials.firstOrNull()
            if (firstMat != null) {
                val pbr = extractObject(firstMat, "pbrMetallicRoughness")
                val bct = pbr?.let { extractObject(it, "baseColorTexture") }
                val texIdx = bct?.number("index", -1) ?: -1
                if (texIdx in textures.indices) {
                    imageIdx = textures[texIdx].number("source", -1)
                }
            }
            if (imageIdx !in images.indices) {
                imageIdx = 0
            }
            val bvIdx = images[imageIdx].number("bufferView", -1)
            val bv = views.getOrNull(bvIdx) ?: return null
            val start = binStart + bv.offset
            if (bv.length <= 0 || start < binStart || start.toLong() + bv.length > binStart.toLong() + binLength) {
                return null
            }
            glbBytes.copyOfRange(start, start + bv.length)
        } catch (_: Exception) {
            null
        }
    }

    private fun readAccessorFloats(
        buffer: ByteBuffer,
        binStart: Int,
        binLength: Int,
        views: List<BufferView>,
        accessor: Accessor,
        components: Int
    ): FloatArray {

        require(accessor.count >= 0)

        val view = views.getOrNull(accessor.view)
            ?: error("Invalid accessor bufferView")

        require(accessor.componentType == 5126) {
            "Unsupported floating-point component type"
        }

        val elementSize = components * 4
        val stride = if (view.stride > 0) view.stride else elementSize

        require(stride >= elementSize)

        val start = binStart + view.offset + accessor.offset

        val result = FloatArray(accessor.count * components)

        for (i in 0 until accessor.count) {

            val elementStart = start + i * stride

            for (c in 0 until components) {

                val offset = elementStart + c * 4

                require(offset >= binStart &&
                    offset + 4 <= binStart + binLength
                ) {
                    "Accessor exceeds binary buffer"
                }

                result[i * components + c] =
                    buffer.getFloat(offset)
            }
        }

        return result
    }

    private fun readIndices(
        buffer: ByteBuffer,
        binStart: Int,
        binLength: Int,
        views: List<BufferView>,
        accessor: Accessor
    ): IntArray {

        require(accessor.type == "SCALAR") {
            "Indices accessor must be SCALAR"
        }

        val view = views.getOrNull(accessor.view)
            ?: error("Invalid index bufferView")

        val componentSize = when (accessor.componentType) {
            5121 -> 1
            5123 -> 2
            5125 -> 4
            else -> error("Unsupported index component type")
        }

        val stride = if (view.stride > 0) {
            view.stride
        } else {
            componentSize
        }

        require(stride >= componentSize)

        val start = binStart + view.offset + accessor.offset

        return IntArray(accessor.count) { i ->

            val offset = start + i * stride

            require(offset >= binStart &&
                offset + componentSize <= binStart + binLength
            ) {
                "Index accessor exceeds binary buffer"
            }

            when (accessor.componentType) {

                5121 -> buffer.get(offset).toInt() and 0xFF

                5123 -> buffer.getShort(offset).toInt() and 0xFFFF

                5125 -> {
                    val value = buffer.getInt(offset)
                    require(value >= 0 && value <= 65535) {
                        "Index exceeds supported 16-bit range"
                    }
                    value
                }

                else -> 0
            }
        }
    }

    private fun readObjects(
        json: String,
        key: String
    ): List<String> {

        val start = findValueStart(json, key) ?: return emptyList()

        if (start >= json.length || json[start] != '[') {
            return emptyList()
        }

        val result = ArrayList<String>()

        var depth = 0
        var objectStart = -1
        var inString = false
        var escaped = false

        for (i in start + 1 until json.length) {

            val ch = json[i]

            if (inString) {

                if (escaped) {
                    escaped = false
                } else if (ch == '\\') {
                    escaped = true
                } else if (ch == '"') {
                    inString = false
                }

                continue
            }

            if (ch == '"') {
                inString = true
                continue
            }

            if (ch == '{') {

                if (depth == 0) objectStart = i

                depth++

            } else if (ch == '}') {

                depth--

                if (depth == 0 && objectStart >= 0) {
                    result.add(json.substring(objectStart, i + 1))
                    objectStart = -1
                }

            } else if (ch == ']' && depth == 0) {
                break
            }
        }

        return result
    }

    private fun extractObject(
        json: String,
        key: String
    ): String? {

        val start = findValueStart(json, key) ?: return null

        if (start >= json.length || json[start] != '{') {
            return null
        }

        var depth = 0
        var inString = false
        var escaped = false

        for (i in start until json.length) {

            val ch = json[i]

            if (inString) {

                if (escaped) escaped = false
                else if (ch == '\\') escaped = true
                else if (ch == '"') inString = false

                continue
            }

            if (ch == '"') {
                inString = true
                continue
            }

            if (ch == '{') depth++

            if (ch == '}') {

                depth--

                if (depth == 0) {
                    return json.substring(start, i + 1)
                }
            }
        }

        return null
    }

    private fun findValueStart(
        json: String,
        key: String
    ): Int? {

        val match = Regex(
            "\"${Regex.escape(key)}\"\\s*:\\s*"
        ).find(json) ?: return null

        return match.range.last + 1
    }

    private fun String.number(
        key: String,
        default: Int
    ): Int {

        val start = findValueStart(this, key) ?: return default

        val match = Regex("^-?\\d+").find(
            substring(start)
        ) ?: return default

        return match.value.toIntOrNull() ?: default
    }

    private fun String.string(
        key: String,
        default: String
    ): String {

        val start = findValueStart(this, key) ?: return default

        val match = Regex("^\"([^\"]*)\"").find(
            substring(start)
        ) ?: return default

        return match.groupValues[1]
    }

    private fun parseFloat(
        json: String,
        key: String,
        fallback: Float
    ): Float {

        val start = findValueStart(json, key) ?: return fallback

        return Regex("^[0-9.eE+-]+")
            .find(json.substring(start))
            ?.value
            ?.toFloatOrNull()
            ?: fallback
    }

    private fun parseFloatList(
        json: String,
        key: String,
        fallback: FloatArray
    ): FloatArray {

        val start = findValueStart(json, key) ?: return fallback

        val text = json.substring(start)

        if (!text.startsWith("[")) return fallback

        val end = text.indexOf(']')

        if (end < 0) return fallback

        val values = text.substring(1, end)
            .split(",")
            .mapNotNull { it.trim().toFloatOrNull() }

        return if (values.size == fallback.size) {
            values.toFloatArray()
        } else {
            fallback
        }
    }
}

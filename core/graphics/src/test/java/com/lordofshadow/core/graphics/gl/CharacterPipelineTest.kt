package com.lordofshadow.core.graphics.gl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class CharacterPipelineTest {

    private val expectedCharacters = listOf(
        "blue_sorceress",
        "shadow_sorceress",
        "crimson_warrior",
        "shadow_king"
    )

    @Test
    fun allFourCharactersAndThreeLodsParseWithValidSkeletonWeightsMorphsAndClips() {
        val dir = listOf(
            File("app/src/main/assets/models/characters"),
            File("../../app/src/main/assets/models/characters")
        ).firstOrNull { it.exists() && it.isDirectory }
        assertTrue("characters model directory must exist", dir != null)

        var checked = 0
        for (cid in expectedCharacters) {
            for (lod in 0..2) {
                val file = File(dir!!, "${cid}_lod${lod}.glb")
                assertTrue("Missing GLB: ${file.name}", file.exists())
                val asset = GlbCharacterParser.parse(file.readBytes(), file.name)

                assertEquals("glTF 2.0 required in ${file.name}", 2, asset.version)
                assertTrue("Vertices missing in ${file.name}", asset.vertexCount > 1000)
                assertTrue("Triangles missing in ${file.name}", asset.triangleCount > 1000)
                assertEquals("Expected 40 bones in ${file.name}", 40, asset.joints.size)
                assertTrue("Expected >=12 morph targets in ${file.name}", asset.morphTargetCount >= 12)
                assertTrue("Expected >=20 animation clips in ${file.name}", asset.animations.size >= 20)
                assertTrue("Expected >=10 PBR materials in ${file.name}", asset.materials.size >= 10)
                assertTrue("Expected embedded PNG images in ${file.name}", asset.embeddedImageCount >= 10)

                // Validate normalized skin weights & bone index bounds on every vertex
                for (prim in asset.primitives) {
                    val vc = prim.positions.size / 3
                    for (v in 0 until vc) {
                        val wSum = prim.weights[v * 4] + prim.weights[v * 4 + 1] + prim.weights[v * 4 + 2] + prim.weights[v * 4 + 3]
                        assertTrue("Unnormalized skin weight in ${file.name}: $wSum", abs(wSum - 1f) < 0.02f)
                        for (c in 0 until 4) {
                            val j = prim.joints[v * 4 + c]
                            assertTrue("Joint index out of bounds in ${file.name}: $j", j in 0 until asset.joints.size)
                        }
                    }
                }
                checked++
            }
        }
        assertEquals(12, checked)
    }

    @Test
    fun lodPolygonCountsStrictlyDecreaseFromLod0ToLod2() {
        val dir = listOf(
            File("app/src/main/assets/models/characters"),
            File("../../app/src/main/assets/models/characters")
        ).firstOrNull { it.exists() && it.isDirectory }
            ?: error("characters model directory not found")
        for (cid in expectedCharacters) {
            val l0 = GlbCharacterParser.parse(File(dir, "${cid}_lod0.glb").readBytes(), "${cid}_lod0.glb")
            val l1 = GlbCharacterParser.parse(File(dir, "${cid}_lod1.glb").readBytes(), "${cid}_lod1.glb")
            val l2 = GlbCharacterParser.parse(File(dir, "${cid}_lod2.glb").readBytes(), "${cid}_lod2.glb")
            assertTrue("LOD0 > LOD1 triangles for $cid", l0.triangleCount > l1.triangleCount)
            assertTrue("LOD1 > LOD2 triangles for $cid", l1.triangleCount > l2.triangleCount)
        }
    }
}

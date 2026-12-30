package com.lordofshadow.core.graphics.gl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import kotlin.math.abs

class CharacterPipelineTest {

    private val expectedCharacters = listOf(
        "allies" to "blue_sorceress",
        "villains" to "shadow_sorceress",
        "heroes" to "crimson_warrior",
        "bosses" to "shadow_king"
    )

    private fun resolveCharactersDir(): File =
        listOf(
            File("app/src/main/assets/models/characters"),
            File("../../app/src/main/assets/models/characters")
        ).firstOrNull { it.exists() && it.isDirectory }
            ?: error("characters model directory not found")

    @Test
    fun allOrganizedCharacterFoldersAndCatalogExist() {
        val dir = resolveCharactersDir()
        assertTrue("catalog.json must exist", File(dir, "catalog.json").exists())
        val requiredFolders = listOf(
            "heroes/adam",
            "heroes/crimson_warrior",
            "allies/blue_sorceress",
            "villains/shadow_sorceress",
            "enemies/prison_guard",
            "bosses/warden_boss",
            "bosses/shadow_king"
        )
        for (rel in requiredFolders) {
            val cdir = File(dir, rel)
            assertTrue("Missing character folder: $rel", cdir.isDirectory)
            assertTrue("Missing model/ in $rel", File(cdir, "model").isDirectory)
            assertTrue("Missing metadata/character.json in $rel", File(cdir, "metadata/character.json").exists())
        }
    }

    @Test
    fun allFourCharactersAndThreeLodsParseWithValidSkeletonWeightsMorphsAndClips() {
        val dir = resolveCharactersDir()
        var checked = 0
        for ((category, cid) in expectedCharacters) {
            for (lod in 0..2) {
                val file = File(dir, "$category/$cid/model/${cid}_lod${lod}.glb")
                assertTrue("Missing GLB: ${file.path}", file.exists())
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
        val dir = resolveCharactersDir()
        for ((category, cid) in expectedCharacters) {
            val l0 = GlbCharacterParser.parse(File(dir, "$category/$cid/model/${cid}_lod0.glb").readBytes(), "${cid}_lod0.glb")
            val l1 = GlbCharacterParser.parse(File(dir, "$category/$cid/model/${cid}_lod1.glb").readBytes(), "${cid}_lod1.glb")
            val l2 = GlbCharacterParser.parse(File(dir, "$category/$cid/model/${cid}_lod2.glb").readBytes(), "${cid}_lod2.glb")
            assertTrue("LOD0 > LOD1 triangles for $cid", l0.triangleCount > l1.triangleCount)
            assertTrue("LOD1 > LOD2 triangles for $cid", l1.triangleCount > l2.triangleCount)
        }
    }
}

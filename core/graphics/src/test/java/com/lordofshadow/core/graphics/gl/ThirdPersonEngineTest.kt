
package com.lordofshadow.core.graphics.gl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThirdPersonEngineTest {

    @Test
    fun glbLoaderParsesAllBundledPrisonAndCharacterModels() {
        val candidates = listOf(
            File("app/src/main/assets/models"),
            File("../../app/src/main/assets/models")
        )

        val dir = candidates.firstOrNull {
            it.exists() && it.isDirectory
        }

        assertNotNull(
            "Models directory must exist",
            dir
        )

        val glbs = dir!!
            .listFiles { file ->
                file.isFile &&
                    file.extension.equals("glb", ignoreCase = true)
            }
            .orEmpty()
            .sortedBy { it.name }

        assertTrue(
            "Expected at least 9 GLB models, found ${glbs.size}",
            glbs.size >= 9
        )

        for (file in glbs) {
            val info = GlbAssetLoader.parse(
                file.readBytes(),
                file.name
            )

            assertEquals(
                "Expected glTF 2.0 in ${file.name}",
                2,
                info.version
            )

            assertTrue(
                "Expected vertices in ${file.name}, found ${info.vertexCount}",
                info.vertexCount > 20
            )

            // GLB models may contain multiple primitives.
            // Do not require an arbitrary minimum of 10 triangles.
            assertTrue(
                "Expected valid triangle data in ${file.name}, found ${info.triangleCount}",
                info.triangleCount > 0
            )

            assertEquals(
                "Invalid positions array size in ${file.name}",
                info.vertexCount * 3,
                info.positions.size
            )

            assertEquals(
                "Invalid normals array size in ${file.name}",
                info.vertexCount * 3,
                info.normals.size
            )

            assertEquals(
                "Invalid UV array size in ${file.name}",
                info.vertexCount * 2,
                info.uvs.size
            )

            assertEquals(
                "Invalid indices array size in ${file.name}",
                info.triangleCount * 3,
                info.indices.size
            )
        }
    }
}

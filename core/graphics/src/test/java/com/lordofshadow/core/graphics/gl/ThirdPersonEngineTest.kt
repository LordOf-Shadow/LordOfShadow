package com.lordofshadow.core.graphics.gl

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThirdPersonEngineTest {

    @Test
    fun glbLoaderParsesAllBundledPrisonAndCharacterModels() {

        // 1. Locate the models directory.
        val candidates = listOf(
            File("app/src/main/assets/models"),
            File("../../app/src/main/assets/models"),
            File("../app/src/main/assets/models")
        )

        val dir = candidates.firstOrNull {
            it.exists() && it.isDirectory
        }

        assertNotNull(
            "Models directory was not found.\n" +
                "Checked paths:\n" +
                candidates.joinToString("\n") {
                    it.absolutePath
                },
            dir
        )

        val modelsDir = dir!!

        // 2. Find all GLB models.
        val glbs = modelsDir
            .listFiles { file ->
                file.isFile &&
                    file.extension.equals("glb", ignoreCase = true)
            }
            .orEmpty()
            .sortedBy { it.name }

        assertTrue(
            "Expected at least 9 GLB models, found ${glbs.size}.\n" +
                "Directory: ${modelsDir.absolutePath}",
            glbs.size >= 9
        )

        // 3. Parse every GLB model.
        for (file in glbs) {

            val bytes = try {
                file.readBytes()
            } catch (e: Exception) {
                throw AssertionError(
                    "FAILED TO READ GLB MODEL\n" +
                        "File: ${file.name}\n" +
                        "Path: ${file.absolutePath}\n" +
                        "Reason: ${e.message}",
                    e
                )
            }

            assertTrue(
                "Empty GLB model: ${file.name}",
                bytes.isNotEmpty()
            )

            val info = try {
                GlbAssetLoader.parse(
                    bytes,
                    file.name
                )
            } catch (e: Exception) {
                throw AssertionError(
                    "\n================================\n" +
                        "GLB PARSING FAILED\n" +
                        "================================\n" +
                        "File: ${file.name}\n" +
                        "Path: ${file.absolutePath}\n" +
                        "Size: ${bytes.size} bytes\n" +
                        "Exception: ${e.javaClass.name}\n" +
                        "Message: ${e.message}\n" +
                        "================================",
                    e
                )
            }

            // 4. Validate glTF version.
            assertEquals(
                "Invalid glTF version in ${file.name}",
                2,
                info.version
            )

            // 5. Validate vertex count.
            assertTrue(
                "No valid vertices in ${file.name}: " +
                    "${info.vertexCount}",
                info.vertexCount > 20
            )

            // 6. Validate triangle count.
            assertTrue(
                "No valid triangles in ${file.name}: " +
                    "${info.triangleCount}",
                info.triangleCount > 0
            )

            // 7. Validate positions.
            assertEquals(
                "Invalid positions size in ${file.name}",
                info.vertexCount * 3,
                info.positions.size
            )

            // 8. Validate normals.
            assertEquals(
                "Invalid normals size in ${file.name}",
                info.vertexCount * 3,
                info.normals.size
            )

            // 9. Validate UV coordinates.
            assertEquals(
                "Invalid UV size in ${file.name}",
                info.vertexCount * 2,
                info.uvs.size
            )

            // 10. Validate indices.
            assertEquals(
                "Invalid indices size in ${file.name}",
                info.triangleCount * 3,
                info.indices.size
            )

            // 11. Validate position values.
            for (value in info.positions) {
                assertTrue(
                    "Invalid position value in ${file.name}: $value",
                    value.isFinite()
                )
            }

            // 12. Validate normal values.
            for (value in info.normals) {
                assertTrue(
                    "Invalid normal value in ${file.name}: $value",
                    value.isFinite()
                )
            }

            // 13. Validate UV values.
            for (value in info.uvs) {
                assertTrue(
                    "Invalid UV value in ${file.name}: $value",
                    value.isFinite()
                )
            }
        }
    }
}

package com.lordofshadow.core.graphics.gl

import com.lordofshadow.game.world.RectBounds
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ThirdPersonEngineTest {

    @Test
    fun thirdPersonCameraFollowsBehindAndAboveWithConfiguredFov() {
        val cam = ThirdPersonCamera(followDistance = 4.5f, followHeight = 2.1f, fovDegrees = 65f)
        val snap = cam.update(
            playerWorldX = 400f,
            playerWorldY = 400f,
            playerElevation = 0f,
            cameraYawRadians = 0f,
            cameraPitchRadians = 0.1f,
            shakeAmount = 0f,
            elapsedTime = 1f,
            walls = emptyList(),
            dt = 0.016f
        )
        assertEquals(65f, snap.fovDegrees, 0.001f)
        assertTrue("Camera must trail behind player along -X when yaw=0", snap.eye.x < 400f * ThirdPersonCamera.WORLD_SCALE)
        assertTrue("Camera must sit above player height", snap.eye.y > 2.0f)
        assertTrue("Target must look ahead of player", snap.target.x > 400f * ThirdPersonCamera.WORLD_SCALE)
    }

    @Test
    fun thirdPersonCameraPullsInBeforeClippingWall() {
        val cam = ThirdPersonCamera(followDistance = 5.0f, followHeight = 2.0f)
        val wallBehind = RectBounds(left = 200f, top = 300f, right = 260f, bottom = 500f)
        val snap = cam.update(
            playerWorldX = 300f,
            playerWorldY = 400f,
            playerElevation = 0f,
            cameraYawRadians = 0f,
            cameraPitchRadians = 0f,
            shakeAmount = 0f,
            elapsedTime = 1f,
            walls = listOf(wallBehind),
            dt = 0.016f
        )
        assertTrue(
            "Camera should collide and pull in front of wall at x=260 (${snap.eye.x / ThirdPersonCamera.WORLD_SCALE})",
            snap.eye.x / ThirdPersonCamera.WORLD_SCALE > 258f
        )
    }

    @Test
    fun thirdPersonCameraClampsExtremePitch() {
        val cam = ThirdPersonCamera(minPitch = -0.18f, maxPitch = 0.62f)
        val high = cam.update(400f, 400f, 0f, 0f, 2.5f, 0f, 0f, emptyList(), 0.016f)
        val low = cam.update(400f, 400f, 0f, 0f, -2.5f, 0f, 0f, emptyList(), 0.016f)
        assertEquals(0.62f, high.pitchRadians, 0.001f)
        assertEquals(-0.18f, low.pitchRadians, 0.001f)
    }

    @Test
    fun glbLoaderParsesAllBundledPrisonAndCharacterModels() {
        val candidates = listOf(
            File("app/src/main/assets/models"),
            File("../../app/src/main/assets/models")
        )
        val dir = candidates.firstOrNull { it.exists() && it.isDirectory }
        assertTrue("models directory must exist", dir != null)
        val glbs = dir!!.listFiles { f -> f.extension == "glb" }.orEmpty().sortedBy { it.name }
        assertTrue("Expected at least 9 GLB models, found ${glbs.size}", glbs.size >= 9)

        for (file in glbs) {
            val info = GlbAssetLoader.parse(file.readBytes(), file.name)
            assertEquals("Expected glTF 2.0 in ${file.name}", 2, info.version)
            assertTrue("Expected vertices in ${file.name}", info.vertexCount > 20)
            assertTrue("Expected triangles in ${file.name}", info.triangleCount > 10)
            assertEquals(info.vertexCount * 3, info.positions.size)
            assertEquals(info.vertexCount * 3, info.normals.size)
            assertEquals(info.vertexCount * 2, info.uvs.size)
            assertEquals(info.triangleCount * 3, info.indices.size)
        }
    }
}

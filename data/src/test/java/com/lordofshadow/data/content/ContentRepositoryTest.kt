package com.lordofshadow.data.content

import com.lordofshadow.game.gameplay.AudioCue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentRepositoryTest {
    @Test
    fun exposesAllTenChaptersAndAllSixAmbientSoundscapes() {
        assertEquals(10, ContentRepository.chapters.size)
        val ambients = ContentRepository.chapters.map { it.ambientCue }.toSet()
        assertTrue(AudioCue.AMBIENT_PRISON_DRONE in ambients)
        assertTrue(AudioCue.AMBIENT_RAIN_STORM in ambients)
        assertTrue(AudioCue.AMBIENT_FROZEN_WIND in ambients)
        assertTrue(AudioCue.AMBIENT_FOREST_NIGHT in ambients)
        assertTrue(AudioCue.AMBIENT_DROWNED_MINES in ambients)
        assertTrue(AudioCue.AMBIENT_DARK_CRYPT in ambients)
    }
}

package com.lordofshadow.data.content

import com.lordofshadow.game.gameplay.AudioCue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentRepositoryTest {
    @Test
    fun exposesAllNineMasterChaptersAndCoreFamilyCharacters() {
        assertEquals(9, ContentRepository.chapters.size)
        assertTrue(ContentRepository.chapters.all { it.playable })
        val titles = ContentRepository.chapters.map { it.titleEn }
        assertTrue(titles.first().contains("The Prisoner"))
        assertTrue(titles.last().contains("Lord of Shadow"))

        val ambients = ContentRepository.chapters.map { it.ambientCue }.toSet()
        assertTrue(AudioCue.AMBIENT_PRISON_DRONE in ambients)
        assertTrue(AudioCue.AMBIENT_RAIN_STORM in ambients)
        assertTrue(AudioCue.AMBIENT_FROZEN_WIND in ambients)
        assertTrue(AudioCue.AMBIENT_FOREST_NIGHT in ambients)
        assertTrue(AudioCue.AMBIENT_DARK_CRYPT in ambients)

        val charNames = ContentRepository.characters.map { it.nameEn.uppercase() }
        assertTrue(charNames.any { "ADAM" in it })
        assertTrue(charNames.any { "DARIUS" in it })
        assertTrue(charNames.any { "KAEL" in it })
        assertTrue(charNames.any { "LILITH" in it })
        assertTrue(charNames.any { "SERAPHINA" in it })

        val abilityNames = ContentRepository.abilities.map { it.nameEn }
        assertTrue(abilityNames.any { "Shadow Dash" in it })
        assertTrue(abilityNames.any { "Shadow Clone" in it })
        assertTrue(abilityNames.any { "Phantom Speed" in it })
        assertTrue(abilityNames.any { "Shadow Absorption" in it })
        assertTrue(abilityNames.any { "Shadow Transformation" in it })
    }
}

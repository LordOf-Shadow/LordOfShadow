package com.cinematiclife.data.content

import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.Rule

class ContentRepositoryTest {
    @get:Rule val temp = TemporaryFolder()

    @Test fun readsRegisteredJsonFromRoot() {
        val file = temp.root.resolve("characters/character-registry.json")
        file.parentFile.mkdirs()
        file.writeText("{\"characters\":[]}")
        val repository = ContentRepository(FileContentDocumentSource(temp.root))
        assertTrue(repository.loadCharacterRegistry().contains("characters"))
    }

    @Test fun readsBundledProductionResourcesFromClasspath() {
        val repository = ContentRepository(ClasspathContentDocumentSource())
        assertTrue(repository.loadCharacterRegistry().contains("protagonist_001"))
        assertTrue(repository.loadAbility("shadow_dash").contains("shadow_dash"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun rejectsTraversalPaths() {
        FileContentDocumentSource(temp.root).readUtf8("../../outside.json")
    }
}

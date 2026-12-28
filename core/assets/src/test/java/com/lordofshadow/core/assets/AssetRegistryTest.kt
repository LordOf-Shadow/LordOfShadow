package com.cinematiclife.core.assets

import org.junit.Assert.*
import org.junit.Test

class AssetRegistryTest {
    @Test fun reportsBlockoutButDoesNotMarkItAsProductionReady() {
        val issues = AssetRegistryValidator.validate(
            listOf(RegisteredAsset("adam_model", "models/adam.glb", AssetReadiness.BLOCKOUT)),
            setOf("models/adam.glb")
        )
        assertTrue(issues.any { !it.blocking && it.message.contains("Blockout") })
    }

    @Test fun rejectsMissingReferencedFilesAndDuplicateIds() {
        val issues = AssetRegistryValidator.validate(
            listOf(
                RegisteredAsset("guard_model", "models/missing.glb", AssetReadiness.BLOCKOUT),
                RegisteredAsset("guard_model", null, AssetReadiness.NOT_CREATED)
            ), emptySet()
        )
        assertTrue(issues.any { it.blocking && it.message.contains("Duplicate") })
        assertTrue(issues.any { it.blocking && it.message.contains("does not exist") })
    }
}

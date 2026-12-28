package com.cinematiclife.core.assets

/** Asset readiness is explicit so blockouts cannot accidentally be treated as production content. */
enum class AssetReadiness { BLOCKOUT, IN_REVIEW, PRODUCTION_READY, NOT_CREATED, NOT_RECORDED }

data class RegisteredAsset(
    val id: String,
    val filePath: String?,
    val readiness: AssetReadiness,
    val licenseId: String? = null,
    val sourceUrl: String? = null
)

data class AssetValidationIssue(val assetId: String, val message: String, val blocking: Boolean)

object AssetRegistryValidator {
    /** Validates stable IDs, duplicate IDs and required paths without inventing absent files. */
    fun validate(assets: List<RegisteredAsset>, existingProjectPaths: Set<String>): List<AssetValidationIssue> {
        val issues = mutableListOf<AssetValidationIssue>()
        assets.groupBy { it.id }.filterValues { it.size > 1 }.keys.forEach {
            issues += AssetValidationIssue(it, "Duplicate asset identifier", true)
        }
        assets.forEach { asset ->
            if (!asset.id.matches(Regex("[a-z][a-z0-9_.-]{2,63}"))) {
                issues += AssetValidationIssue(asset.id, "Asset identifier is not stable or valid", true)
            }
            if (asset.filePath == null && asset.readiness !in setOf(AssetReadiness.NOT_CREATED, AssetReadiness.NOT_RECORDED)) {
                issues += AssetValidationIssue(asset.id, "Asset path is missing for ${asset.readiness}", true)
            }
            if (asset.filePath != null && asset.filePath !in existingProjectPaths) {
                issues += AssetValidationIssue(asset.id, "Referenced asset file does not exist: ${asset.filePath}", true)
            }
            if (asset.readiness == AssetReadiness.BLOCKOUT) {
                issues += AssetValidationIssue(asset.id, "Blockout is not a final production asset", false)
            }
            if (asset.readiness == AssetReadiness.IN_REVIEW && asset.licenseId.isNullOrBlank()) {
                issues += AssetValidationIssue(asset.id, "Asset is missing a recorded license identifier", true)
            }
        }
        return issues
    }
}

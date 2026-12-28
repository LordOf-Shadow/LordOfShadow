package com.lordofshadow.core.assets

import com.lordofshadow.core.common.EntityId

enum class AssetStatus {
    BUNDLED_READY,
    BLOCKOUT_ONLY,
    PENDING_PRODUCTION
}

data class AssetEntry(
    val id: EntityId,
    val path: String,
    val status: AssetStatus,
    val notes: String
)

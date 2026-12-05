package com.aha.wealth.domain.platform

import com.aha.wealth.core.common.Clock

internal const val LIFECYCLE_NOW = 9_000L

internal val fixedLifecycleClock =
    object : Clock {
        override fun nowMillis() = LIFECYCLE_NOW
    }

internal fun storedPlatform(
    id: String,
    name: String,
    status: PlatformStatus = PlatformStatus.ACTIVE,
) = Platform(
    id = id,
    name = name,
    type = PlatformType.E_WALLET,
    note = "ghi chú",
    status = status,
    archivedAt = if (status == PlatformStatus.ARCHIVED) 50L else null,
    createdAt = 10L,
    updatedAt = 20L,
)

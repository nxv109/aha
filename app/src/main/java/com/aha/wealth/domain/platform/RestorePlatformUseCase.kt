package com.aha.wealth.domain.platform

import com.aha.wealth.core.common.Clock
import javax.inject.Inject

class RestorePlatformUseCase @Inject constructor(
    private val repository: PlatformRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(id: String): PlatformActionResult {
        val platform = repository.getById(id) ?: return PlatformActionResult.NotFound
        if (platform.status == PlatformStatus.ACTIVE) return PlatformActionResult.Done
        repository.update(
            platform.copy(status = PlatformStatus.ACTIVE, archivedAt = null, updatedAt = clock.nowMillis()),
        )
        return PlatformActionResult.Done
    }
}

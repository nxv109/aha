package com.aha.wealth.domain.platform

import com.aha.wealth.core.common.Clock
import javax.inject.Inject

class ArchivePlatformUseCase @Inject constructor(
    private val repository: PlatformRepository,
    private val usageReader: PlatformUsageReader,
    private val clock: Clock,
) {
    suspend operator fun invoke(id: String): PlatformActionResult {
        val platform = repository.getById(id) ?: return PlatformActionResult.NotFound
        if (platform.status == PlatformStatus.ARCHIVED) return PlatformActionResult.Done
        val tracked = usageReader.activeAssetCount(id)
        if (tracked > 0) return PlatformActionResult.ActiveAssetsRemain(tracked)
        val now = clock.nowMillis()
        repository.update(platform.copy(status = PlatformStatus.ARCHIVED, archivedAt = now, updatedAt = now))
        return PlatformActionResult.Done
    }
}

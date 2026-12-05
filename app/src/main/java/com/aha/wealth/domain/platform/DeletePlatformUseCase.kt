package com.aha.wealth.domain.platform

import javax.inject.Inject

class DeletePlatformUseCase @Inject constructor(
    private val repository: PlatformRepository,
    private val usageReader: PlatformUsageReader,
) {
    suspend operator fun invoke(id: String): PlatformActionResult {
        repository.getById(id) ?: return PlatformActionResult.NotFound
        if (usageReader.hasAnyAsset(id)) return PlatformActionResult.HasAssetHistory
        repository.delete(id)
        return PlatformActionResult.Done
    }
}

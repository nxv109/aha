package com.aha.wealth.domain.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

data class PlatformDetail(
    val item: PlatformListItem,
    val activeAssetCount: Int,
    val canDelete: Boolean,
)

class ObservePlatformDetailUseCase @Inject constructor(
    private val repository: PlatformRepository,
    private val usageReader: PlatformUsageReader,
) {
    operator fun invoke(id: String): Flow<PlatformDetail?> =
        combine(repository.observeById(id), usageReader.observeHoldings()) { platform, holdings ->
            platform?.let {
                PlatformDetail(
                    item = PlatformListItem(it, holdings[it.id] ?: PlatformHoldings.NONE),
                    activeAssetCount = usageReader.activeAssetCount(it.id),
                    canDelete = !usageReader.hasAnyAsset(it.id),
                )
            }
        }
}

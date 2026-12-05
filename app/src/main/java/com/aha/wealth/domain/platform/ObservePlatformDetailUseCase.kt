package com.aha.wealth.domain.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject

class ObservePlatformDetailUseCase @Inject constructor(
    private val repository: PlatformRepository,
    private val usageReader: PlatformUsageReader,
) {
    operator fun invoke(id: String): Flow<PlatformListItem?> =
        combine(repository.observeById(id), usageReader.observeHoldings()) { platform, holdings ->
            platform?.let { PlatformListItem(it, holdings[it.id] ?: PlatformHoldings.NONE) }
        }
}

package com.aha.wealth.domain.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.text.Collator
import java.util.Locale
import javax.inject.Inject

data class PlatformListItem(
    val platform: Platform,
    val holdings: PlatformHoldings,
)

data class PlatformGroups(
    val active: List<PlatformListItem>,
    val archived: List<PlatformListItem>,
)

class ObservePlatformsUseCase @Inject constructor(
    private val repository: PlatformRepository,
    private val usageReader: PlatformUsageReader,
) {
    private val order =
        compareByDescending<PlatformListItem> { it.holdings.totalValue }
            .thenBy(Collator.getInstance(Locale.forLanguageTag("vi-VN"))) { it.platform.name }

    operator fun invoke(): Flow<PlatformGroups> =
        combine(repository.observeAll(), usageReader.observeHoldings()) { platforms, holdings ->
            val items =
                platforms
                    .map {
                        PlatformListItem(
                            it,
                            holdings[it.id] ?: PlatformHoldings.NONE,
                        )
                    }.sortedWith(order)
            val (active, archived) = items.partition { it.platform.status == PlatformStatus.ACTIVE }
            PlatformGroups(active, archived)
        }
}

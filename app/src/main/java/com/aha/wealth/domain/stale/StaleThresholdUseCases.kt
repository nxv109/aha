package com.aha.wealth.domain.stale

import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetCategoryStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** One row of S-T1: a group with its threshold and the default "Đặt lại mặc định" brings back. */
data class StaleThreshold(
    val category: AssetCategory,
    val days: Int,
    val defaultDays: Int,
)

sealed interface SetStaleThresholdResult {
    data object Done : SetStaleThresholdResult

    data object NotFound : SetStaleThresholdResult

    /** S5: only a value of [DefaultStaleThresholds.ALLOWED]. */
    data object NotAllowed : SetStaleThresholdResult
}

/** S5: every active group, default and custom, by sort order. An archived group keeps its value but is not listed. */
class ObserveStaleThresholdsUseCase @Inject constructor(
    private val repository: AssetCategoryRepository,
) {
    operator fun invoke(): Flow<List<StaleThreshold>> =
        repository.observeAll().map { groups ->
            groups
                .filter { it.status == AssetCategoryStatus.ACTIVE }
                .map { StaleThreshold(it, it.staleAfterDays, DefaultStaleThresholds.of(it.id)) }
        }
}

/** S5: sets a group's threshold; every stale mark and banner follows through its flow. */
class SetStaleThresholdUseCase @Inject constructor(
    private val repository: AssetCategoryRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke(
        categoryId: String,
        days: Int,
    ): SetStaleThresholdResult {
        if (days !in DefaultStaleThresholds.ALLOWED) return SetStaleThresholdResult.NotAllowed
        val category = repository.get(categoryId) ?: return SetStaleThresholdResult.NotFound
        if (category.staleAfterDays != days) {
            repository.update(category.copy(staleAfterDays = days, updatedAt = clock.nowMillis()))
        }
        return SetStaleThresholdResult.Done
    }
}

/** S6: every group, archived ones included, back to its default in one write. */
class ResetStaleThresholdsUseCase @Inject constructor(
    private val repository: AssetCategoryRepository,
    private val clock: Clock,
) {
    suspend operator fun invoke() {
        val now = clock.nowMillis()
        val changed =
            repository
                .observeAll()
                .first()
                .filter { it.staleAfterDays != DefaultStaleThresholds.of(it.id) }
                .map { it.copy(staleAfterDays = DefaultStaleThresholds.of(it.id), updatedAt = now) }
        if (changed.isNotEmpty()) repository.updateAll(changed)
    }
}

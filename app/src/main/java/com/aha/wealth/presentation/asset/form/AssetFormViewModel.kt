package com.aha.wealth.presentation.asset.form

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.core.navigation.AssetRoutes
import com.aha.wealth.domain.asset.AssetCategory
import com.aha.wealth.domain.asset.AssetCategoryRepository
import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetRepository
import com.aha.wealth.domain.asset.AssetResult
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.AssetValidation
import com.aha.wealth.domain.asset.CreateAssetUseCase
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.goal.ObserveGoalsUseCase
import com.aha.wealth.domain.platform.PlatformRepository
import com.aha.wealth.domain.platform.PlatformStatus
import com.aha.wealth.presentation.asset.detail.amountDigits
import com.aha.wealth.presentation.asset.detail.decimal
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

@HiltViewModel
class AssetFormViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val createAsset: CreateAssetUseCase,
    private val assets: AssetRepository,
    private val platforms: PlatformRepository,
    private val categories: AssetCategoryRepository,
    private val observeGoals: ObserveGoalsUseCase,
    private val clock: Clock,
    private val zoneId: ZoneId,
) : AssetDraftViewModel() {
    private val categoryId: String = checkNotNull(savedStateHandle[AssetRoutes.ARG_CATEGORY])
    private var category: AssetCategory? = null

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val category = categories.get(categoryId)
        this.category = category
        if (category == null) {
            state.value = AssetFormUiState(isLoading = false, exitRequested = true)
        } else {
            val today = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
            val draft =
                AssetDraft(
                    valuationMethod = category.defaultMethod,
                    unit = category.units.firstOrNull(),
                    valuationDate = today,
                    categoryId = categoryId,
                )
            state.value =
                AssetFormUiState(
                    category = category,
                    today = today,
                    draft = draft,
                    initialDraft = draft,
                    units = category.units,
                    canChangeMethod = ValuationMethod.entries.all(category::allows),
                )
            followPlatforms()
        }
    }

    private suspend fun followPlatforms() {
        val latestPlatformId =
            assets
                .observeAll()
                .first()
                .map { it.asset }
                .filter { it.categoryId == categoryId }
                .maxByOrNull { it.createdAt }
                ?.platformId
        platforms.observeAll().collect { all ->
            val active = all.filter { it.status == PlatformStatus.ACTIVE }
            state.update { current ->
                if (!current.isLoading) {
                    current.copy(platforms = active)
                } else {
                    val draft =
                        current.draft.copy(
                            platformId =
                                latestPlatformId?.takeIf { id ->
                                    active.any {
                                        it.id ==
                                            id
                                    }
                                },
                        )
                    current.copy(platforms = active, draft = draft, initialDraft = draft, isLoading = false)
                }
            }
        }
    }

    fun onMethodChange(method: ValuationMethod) {
        if (state.value.canChangeMethod) edit { copy(valuationMethod = method) }
    }

    fun onQuantityChange(text: String) = edit { copy(quantity = text.decimal()) }

    fun onUnitPriceChange(text: String) = edit { copy(unitPrice = text.amountDigits()) }

    fun onTotalValueChange(text: String) = edit { copy(totalValue = text.amountDigits()) }

    fun onDateChange(date: LocalDate) = edit { copy(valuationDate = date) }

    fun useValueAsCostBasis() {
        val offer = state.value.costBasisOffer ?: return
        edit { copy(costBasis = offer.toPlainString()) }
    }

    /** "Tiếp tục": S6 → G-S7 (or S6c without an active goal), G-S7 → S6c once every picked goal has a percent. */
    fun next() =
        when (state.value.step) {
            AddAssetStep.DETAILS -> nextFromDetails()
            AddAssetStep.GOALS -> nextFromGoals()
            AddAssetStep.REVIEW -> Unit
        }

    /** The checks of "Lưu", then the active goals and the total of S0 before this asset. */
    private fun nextFromDetails() {
        val current = state.value
        if (current.isLoading) return
        val errors = validate(current, current.draft)
        if (errors.isNotEmpty()) {
            state.update { it.copy(submitted = true, errors = errors) }
            return
        }
        viewModelScope.launch {
            val overview = observeGoals().first()
            val choices = overview.active.map(GoalChoice::of)
            state.update {
                val ids = choices.map(GoalChoice::id).toSet()
                it.copy(
                    submitted = true,
                    errors = emptySet(),
                    totalBefore = overview.total,
                    goals = it.goals.copy(choices = choices, picked = it.goals.picked.filterKeys(ids::contains)),
                    step = if (choices.isEmpty()) AddAssetStep.REVIEW else AddAssetStep.GOALS,
                )
            }
        }
    }

    private fun nextFromGoals() =
        state.update {
            val goals = it.goals.attempt()
            it.copy(goals = goals, step = if (goals.canContinue) AddAssetStep.REVIEW else AddAssetStep.GOALS)
        }

    fun toggleGoal(goalId: String) = state.update { it.copy(goals = it.goals.toggle(goalId)) }

    fun onGoalPercentChange(
        goalId: String,
        text: String,
    ) = state.update { it.copy(goals = it.goals.type(goalId, text)) }

    /** "Bỏ qua" on G-S7: no share at all, straight to the review. */
    fun skipGoals() = state.update { it.copy(goals = it.goals.skip(), step = AddAssetStep.REVIEW) }

    /** Back inside the flow keeps what was typed; back from the details leaves it (asking first). */
    fun back() =
        when (state.value.step) {
            AddAssetStep.DETAILS -> {
                requestExit()
            }

            AddAssetStep.GOALS -> {
                state.update { it.copy(step = AddAssetStep.DETAILS) }
            }

            AddAssetStep.REVIEW -> {
                state.update {
                    it.copy(step = if (it.goals.choices.isEmpty()) AddAssetStep.DETAILS else AddAssetStep.GOALS)
                }
            }
        }

    override fun validate(
        current: AssetFormUiState,
        draft: AssetDraft,
    ): Set<AssetError> = AssetValidation.validate(draft.toInput(categoryId), category, current.today)

    override suspend fun submit(draft: AssetDraft): AssetResult =
        createAsset(draft.toInput(categoryId), state.value.goals.percents)
}

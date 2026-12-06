package com.aha.wealth.presentation.quickupdate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.quickupdate.ObserveQuickUpdateRowsUseCase
import com.aha.wealth.domain.quickupdate.QuickUpdateDraft
import com.aha.wealth.domain.quickupdate.QuickUpdatePlatform
import com.aha.wealth.domain.quickupdate.QuickUpdateRow
import com.aha.wealth.domain.quickupdate.RowEntry
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

sealed interface QuickUpdateUiState {
    data object Loading : QuickUpdateUiState

    /** No tracked asset: S8 offers to add one. */
    data object Empty : QuickUpdateUiState

    data class Editing(
        val date: LocalDate,
        val cards: List<QuickUpdateCardState>,
    ) : QuickUpdateUiState
}

data class QuickUpdateCardState(
    val platformId: String,
    val name: String,
    val rows: List<QuickUpdateRowState>,
)

data class QuickUpdateRowState(
    val row: QuickUpdateRow,
    val entry: RowEntry,
    val locked: Boolean,
)

/** S8: the rows of every tracked asset and what the owner typed in them. */
@HiltViewModel
class QuickUpdateViewModel @Inject constructor(
    observeRows: ObserveQuickUpdateRowsUseCase,
    private val clock: Clock,
    private val zoneId: ZoneId,
) : ViewModel() {
    private val draft = MutableStateFlow(QuickUpdateDraft(today()))

    val uiState: StateFlow<QuickUpdateUiState> =
        combine(observeRows(), draft, ::stateOf)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuickUpdateUiState.Loading)

    private fun stateOf(
        platforms: List<QuickUpdatePlatform>,
        draft: QuickUpdateDraft,
    ): QuickUpdateUiState {
        if (platforms.isEmpty()) return QuickUpdateUiState.Empty
        val cards =
            platforms.map { platform ->
                QuickUpdateCardState(
                    platformId = platform.platformId,
                    name = platform.name,
                    rows = platform.rows.map { QuickUpdateRowState(it, draft.entryOf(it), it.isLocked(draft.date)) },
                )
            }
        return QuickUpdateUiState.Editing(draft.date, cards)
    }

    private fun today(): LocalDate = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
}

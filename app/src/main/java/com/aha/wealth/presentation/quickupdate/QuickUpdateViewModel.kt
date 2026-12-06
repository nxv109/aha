package com.aha.wealth.presentation.quickupdate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.quickupdate.ObserveQuickUpdateRowsUseCase
import com.aha.wealth.domain.quickupdate.QuickUpdateDraft
import com.aha.wealth.domain.quickupdate.QuickUpdatePlatform
import com.aha.wealth.domain.quickupdate.QuickUpdateRow
import com.aha.wealth.domain.quickupdate.QuickUpdateRules
import com.aha.wealth.domain.quickupdate.RowEntry
import com.aha.wealth.presentation.asset.detail.decimal
import com.aha.wealth.presentation.asset.detail.digits
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** S8: the rows of every tracked asset and what the owner typed in them. */
@HiltViewModel
class QuickUpdateViewModel @Inject constructor(
    observeRows: ObserveQuickUpdateRowsUseCase,
    private val clock: Clock,
    private val zoneId: ZoneId,
) : ViewModel() {
    private val draft = MutableStateFlow(QuickUpdateDraft(today()))

    private val platforms: StateFlow<List<QuickUpdatePlatform>?> =
        observeRows().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    val uiState: StateFlow<QuickUpdateUiState> =
        combine(platforms.filterNotNull(), draft, ::stateOf)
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
                    rows = platform.rows.map { rowState(it, draft) },
                    progress = draft.progress(platform.rows),
                )
            }
        val rows = platforms.flatMap { it.rows }
        return QuickUpdateUiState.Editing(
            date = draft.date,
            cards = cards,
            progress = draft.progress(rows),
            canMarkRest = rows.any { !it.isLocked(draft.date) && draft.entryOf(it) == RowEntry.Untouched },
        )
    }

    private fun rowState(
        row: QuickUpdateRow,
        draft: QuickUpdateDraft,
    ): QuickUpdateRowState {
        val entry = draft.entryOf(row)
        val edited = entry is RowEntry.Edited
        return QuickUpdateRowState(
            row = row,
            entry = entry,
            locked = row.isLocked(draft.date),
            change = if (edited) QuickUpdateRules.change(row, entry) else null,
            newValue = if (edited) QuickUpdateRules.newValue(row, entry) else null,
        )
    }

    fun onAmountChange(
        assetId: String,
        text: String,
    ) = editRow(assetId) { _, row -> type(row, text.digits()) }

    fun onQuantityChange(
        assetId: String,
        text: String,
    ) = editRow(assetId) { typed, row -> type(row, text.decimal(), typed.second) }

    fun onPriceChange(
        assetId: String,
        text: String,
    ) = editRow(assetId) { typed, row -> type(row, typed.first, text.digits()) }

    fun onToggleUnchanged(assetId: String) = editRow(assetId) { _, row -> toggleUnchanged(row) }

    fun onMarkRestUnchanged() = draft.update { it.markRestUnchanged(allRows()) }

    /** Applies [change] to the row of [assetId] with what is typed in it now (blank when it is not edited). */
    private fun editRow(
        assetId: String,
        change: QuickUpdateDraft.(typed: RowEntry.Edited, row: QuickUpdateRow) -> QuickUpdateDraft,
    ) {
        val row = allRows().firstOrNull { it.asset.id == assetId } ?: return
        draft.update { current ->
            val typed = current.entryOf(row) as? RowEntry.Edited ?: RowEntry.Edited("")
            current.change(typed, row)
        }
    }

    private fun allRows(): List<QuickUpdateRow> = platforms.value.orEmpty().flatMap { it.rows }

    private fun today(): LocalDate = Instant.ofEpochMilli(clock.nowMillis()).atZone(zoneId).toLocalDate()
}

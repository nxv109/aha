package com.aha.wealth.presentation.quickupdate

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aha.wealth.core.common.Clock
import com.aha.wealth.domain.quickupdate.ObserveQuickUpdateRowsUseCase
import com.aha.wealth.domain.quickupdate.QuickUpdateDraft
import com.aha.wealth.domain.quickupdate.QuickUpdatePlatform
import com.aha.wealth.domain.quickupdate.QuickUpdateResult
import com.aha.wealth.domain.quickupdate.QuickUpdateRow
import com.aha.wealth.domain.quickupdate.QuickUpdateRules
import com.aha.wealth.domain.quickupdate.QuickUpdateSummary
import com.aha.wealth.domain.quickupdate.RowEntry
import com.aha.wealth.domain.quickupdate.SaveQuickUpdateUseCase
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
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import javax.inject.Inject

/** S8: the rows of every tracked asset and what the owner typed in them. */
@HiltViewModel
class QuickUpdateViewModel @Inject constructor(
    observeRows: ObserveQuickUpdateRowsUseCase,
    private val saveQuickUpdate: SaveQuickUpdateUseCase,
    private val clock: Clock,
    private val zoneId: ZoneId,
) : ViewModel() {
    private val draft = MutableStateFlow(QuickUpdateDraft(today()))

    private val platforms: StateFlow<List<QuickUpdatePlatform>?> =
        observeRows().stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** U9: errors show once saving was tried; [errorFocusRequest] goes up on each failed save. */
    private val attempted = MutableStateFlow(false)
    private val errorFocusRequest = MutableStateFlow(0)
    private val saved = MutableStateFlow<QuickUpdateSummary?>(null)
    private var saving = false

    val uiState: StateFlow<QuickUpdateUiState> =
        combine(
            platforms.filterNotNull(),
            draft,
            attempted,
            errorFocusRequest,
            saved,
        ) { platforms, draft, attempted, request, saved ->
            if (saved != null) QuickUpdateUiState.Saved(saved) else stateOf(platforms, draft, attempted, request)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), QuickUpdateUiState.Loading)

    private fun stateOf(
        platforms: List<QuickUpdatePlatform>,
        draft: QuickUpdateDraft,
        attempted: Boolean,
        errorFocusRequest: Int,
    ): QuickUpdateUiState {
        if (platforms.isEmpty()) return QuickUpdateUiState.Empty
        val cards =
            platforms.map { platform ->
                QuickUpdateCardState(
                    platformId = platform.platformId,
                    name = platform.name,
                    rows = platform.rows.map { rowState(it, draft, attempted) },
                    progress = draft.progress(platform.rows),
                )
            }
        val rows = platforms.flatMap { it.rows }
        return QuickUpdateUiState.Editing(
            date = draft.date,
            cards = cards,
            progress = draft.progress(rows),
            canMarkRest = rows.any { !it.isLocked(draft.date) && draft.entryOf(it) == RowEntry.Untouched },
            today = today(),
            errorFocusRequest = errorFocusRequest,
        )
    }

    private fun rowState(
        row: QuickUpdateRow,
        draft: QuickUpdateDraft,
        attempted: Boolean,
    ): QuickUpdateRowState {
        val entry = draft.entryOf(row)
        val edited = entry is RowEntry.Edited
        return QuickUpdateRowState(
            row = row,
            entry = entry,
            locked = row.isLocked(draft.date),
            change = if (edited) QuickUpdateRules.change(row, entry) else null,
            newValue = if (edited) QuickUpdateRules.newValue(row, entry) else null,
            errors =
                if (attempted && entry is RowEntry.Edited) {
                    QuickUpdateRules.errors(row, entry, draft.date, today())
                } else {
                    emptySet()
                },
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

    /** U2, U3: a new update date; rows it locks lose their numbers. */
    fun onDateChange(date: LocalDate) = draft.update { it.withDate(date, allRows()) }

    fun save() {
        if (saving) return
        saving = true
        viewModelScope.launch {
            when (val result = saveQuickUpdate(draft.value)) {
                is QuickUpdateResult.Saved -> {
                    saved.value = result.summary
                }

                is QuickUpdateResult.Invalid -> {
                    attempted.value = true
                    errorFocusRequest.update { it + 1 }
                }

                QuickUpdateResult.NothingToSave -> {
                    Unit
                }
            }
            saving = false
        }
    }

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

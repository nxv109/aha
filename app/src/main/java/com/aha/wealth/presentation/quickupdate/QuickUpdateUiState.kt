package com.aha.wealth.presentation.quickupdate

import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.quickupdate.Progress
import com.aha.wealth.domain.quickupdate.QuickUpdateRow
import com.aha.wealth.domain.quickupdate.QuickUpdateSummary
import com.aha.wealth.domain.quickupdate.RowChange
import com.aha.wealth.domain.quickupdate.RowEntry
import java.math.BigDecimal
import java.time.LocalDate

sealed interface QuickUpdateUiState {
    data object Loading : QuickUpdateUiState

    /** No tracked asset: S8 offers to add one. */
    data object Empty : QuickUpdateUiState

    data class Editing(
        val date: LocalDate,
        val cards: List<QuickUpdateCardState>,
        /** "Đã xong n/N"; n is also the count on "Lưu (n)". */
        val progress: Progress = Progress(0, 0),
        /** U8: some row that is not locked is still untouched. */
        val canMarkRest: Boolean = false,
        /** U2: the last day the picker offers. */
        val today: LocalDate = date,
        /** Goes up each time saving finds wrong numbers, so the screen moves to the first of them (U9). */
        val errorFocusRequest: Int = 0,
        /** "Bỏ thay đổi?" is open. */
        val askDiscard: Boolean = false,
    ) : QuickUpdateUiState {
        /** Leaving asks first once some row is edited or unchanged. */
        val hasChanges: Boolean get() = progress.done > 0
    }

    /** S9: the quick update is saved; there is no way back to the fields. */
    data class Saved(
        val summary: QuickUpdateSummary,
    ) : QuickUpdateUiState
}

data class QuickUpdateCardState(
    val platformId: String,
    val name: String,
    val rows: List<QuickUpdateRowState>,
    val progress: Progress = Progress(0, 0),
)

data class QuickUpdateRowState(
    val row: QuickUpdateRow,
    val entry: RowEntry,
    val locked: Boolean,
    /** U11, shown while the row is edited and its numbers are valid. */
    val change: RowChange? = null,
    val newValue: BigDecimal? = null,
    /** Shown once saving was tried, then kept up to date while the owner types (U9). */
    val errors: Set<AssetError> = emptySet(),
)

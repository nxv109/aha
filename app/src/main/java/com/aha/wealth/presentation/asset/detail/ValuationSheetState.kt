package com.aha.wealth.presentation.asset.detail

import com.aha.wealth.domain.asset.AssetError
import com.aha.wealth.domain.asset.AssetUnit
import com.aha.wealth.domain.asset.Valuation
import com.aha.wealth.domain.asset.ValuationInput
import com.aha.wealth.domain.asset.ValuationMethod
import com.aha.wealth.domain.asset.ValuationRules
import java.math.BigDecimal
import java.time.LocalDate

sealed interface ValuationSheetMode {
    /** S8: a new valuation. */
    data object Add : ValuationSheetMode

    /** S9: an existing valuation. */
    data class Edit(
        val valuationId: String,
    ) : ValuationSheetMode
}

/**
 * The valuation sheet while it is open. [compared] is the current value when adding and the valuation's own old
 * value when editing (V5); [replacedValue] is the value of the valuation a save would replace (V2).
 */
data class ValuationSheetState(
    val mode: ValuationSheetMode,
    val method: ValuationMethod,
    val categoryId: String,
    val unit: AssetUnit?,
    val draft: ValuationInput,
    val initial: ValuationInput,
    val compared: BigDecimal,
    val today: LocalDate,
    val replacedValue: BigDecimal? = null,
    val errors: Set<AssetError> = emptySet(),
    val attempted: Boolean = false,
    val canDelete: Boolean = false,
    val showDiscard: Boolean = false,
    val confirmDelete: Boolean = false,
) {
    val newValue: BigDecimal? get() = ValuationRules.value(method, draft)

    val change: BigDecimal? get() = newValue?.let { ValuationRules.change(it, compared) }

    val bigJump: Int? get() = newValue?.let { ValuationRules.bigJump(it, compared) }

    val isDirty: Boolean get() = draft != initial

    val isEdit: Boolean get() = mode is ValuationSheetMode.Edit

    /**
     * The sheet after typing [draft]; [sameDay] is the stored valuation on the draft's date. Adding notes that a save
     * replaces it; an edit cannot move onto another valuation's day and says so at once (V2). Other errors follow the
     * typing only after the first save.
     */
    fun withDraft(
        draft: ValuationInput,
        sameDay: Valuation?,
    ): ValuationSheetState {
        val rules = if (attempted) ValuationRules.validate(method, draft, today) else emptySet()
        return when (mode) {
            ValuationSheetMode.Add -> {
                copy(draft = draft, replacedValue = sameDay?.value, errors = rules)
            }

            is ValuationSheetMode.Edit -> {
                val taken = sameDay != null && sameDay.id != mode.valuationId
                copy(draft = draft, errors = if (taken) rules + AssetError.DateTaken else rules)
            }
        }
    }
}

/** What the snackbar of S7 says once, after the sheet closes. */
sealed interface ValuationMessage {
    data class Saved(
        val value: BigDecimal,
        val date: LocalDate,
    ) : ValuationMessage

    data class Edited(
        val date: LocalDate,
    ) : ValuationMessage

    data class Deleted(
        val date: LocalDate,
    ) : ValuationMessage
}

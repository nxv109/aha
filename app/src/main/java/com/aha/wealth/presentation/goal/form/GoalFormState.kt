package com.aha.wealth.presentation.goal.form

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.goal.GoalError
import com.aha.wealth.domain.goal.GoalInput
import com.aha.wealth.domain.goal.GoalValidation
import java.time.LocalDate
import java.time.YearMonth

sealed interface GoalFormMode {
    /** "Tạo mục tiêu", with the name suggestions. */
    data object Create : GoalFormMode

    /** "Sửa mục tiêu"; [previousMonth] is the stored deadline, which may stay even once it has passed (M2). */
    data class Edit(
        val goalId: String,
        val previousMonth: YearMonth?,
    ) : GoalFormMode
}

/** G-S3 while it is open. */
data class GoalFormState(
    val mode: GoalFormMode,
    val draft: GoalInput,
    val initial: GoalInput,
    val today: LocalDate,
    val errors: Set<GoalError> = emptySet(),
    val attempted: Boolean = false,
    val showDiscard: Boolean = false,
) {
    val isEdit: Boolean get() = mode is GoalFormMode.Edit

    val isDirty: Boolean get() = draft != initial

    /**
     * The form after typing [draft]. Errors appear on the first save and then follow the typing; a name clash, which
     * only a save can check, stays while the name is the same.
     */
    fun withDraft(draft: GoalInput): GoalFormState {
        if (!attempted) return copy(draft = draft)
        val rules = GoalValidation.validate(draft, today, (mode as? GoalFormMode.Edit)?.previousMonth)
        val sameName = NameNormalizer.key(draft.name) == NameNormalizer.key(this.draft.name)
        val taken = GoalError.NameTaken in errors && sameName
        return copy(draft = draft, errors = if (taken) rules + GoalError.NameTaken else rules)
    }
}

/** What the screen that opened G-S3 does once it closes after a save. */
sealed interface GoalFormSaved {
    /** Open the new goal's G-S2 with "Đã tạo mục tiêu {tên}". */
    data class Created(
        val goalId: String,
        val name: String,
    ) : GoalFormSaved

    /** "Đã lưu mục tiêu". */
    data object Edited : GoalFormSaved
}

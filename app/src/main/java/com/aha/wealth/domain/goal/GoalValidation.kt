package com.aha.wealth.domain.goal

import com.aha.wealth.core.common.NameNormalizer
import com.aha.wealth.domain.asset.DecimalInput
import com.aha.wealth.domain.asset.isWhole
import com.aha.wealth.domain.platform.PlatformValidation
import java.math.BigDecimal
import java.time.LocalDate
import java.time.YearMonth

sealed interface GoalError {
    data object NameEmpty : GoalError

    data object NameTooLong : GoalError

    data object NameTaken : GoalError

    data object TargetInvalid : GoalError

    data object MonthInPast : GoalError

    data object DescriptionTooLong : GoalError
}

/** M1 and M2: the form rules that need no stored data. Name clashes are checked by the use cases. */
object GoalValidation {
    const val NAME_MAX_LENGTH = 50
    const val DESCRIPTION_MAX_LENGTH = 500

    /** [previousMonth] is the stored deadline when editing: keeping it is allowed even once it has passed. */
    fun validate(
        input: GoalInput,
        today: LocalDate,
        previousMonth: YearMonth? = null,
    ): Set<GoalError> =
        buildSet {
            val nameLength = PlatformValidation.charCount(NameNormalizer.displayName(input.name))
            if (nameLength == 0) add(GoalError.NameEmpty)
            if (nameLength > NAME_MAX_LENGTH) add(GoalError.NameTooLong)
            if (targetAmount(input.targetAmount) == null) add(GoalError.TargetInvalid)
            val month = input.targetMonth
            if (month != null && month != previousMonth && month < YearMonth.from(today)) add(GoalError.MonthInPast)
            if (PlatformValidation.charCount(description(input.description).orEmpty()) > DESCRIPTION_MAX_LENGTH) {
                add(GoalError.DescriptionTooLong)
            }
        }

    /** The typed target as a whole amount above zero, or null. */
    fun targetAmount(text: String): BigDecimal? =
        DecimalInput.parse(text)?.takeIf { it.signum() > 0 && it.isWhole() }?.setScale(0)

    /** A blank description is no description. */
    fun description(text: String): String? = text.trim().ifEmpty { null }
}

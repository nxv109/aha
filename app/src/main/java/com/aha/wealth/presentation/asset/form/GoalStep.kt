package com.aha.wealth.presentation.asset.form

import com.aha.wealth.domain.goal.GoalSummary
import com.aha.wealth.domain.goal.allocation.AllocationRules
import java.math.BigDecimal
import java.math.RoundingMode

/** An active goal offered on G-S7, with what it holds now and its target ("Đang có {đã có} / {đích}"). */
data class GoalChoice(
    val id: String,
    val name: String,
    val held: BigDecimal,
    val target: BigDecimal,
) {
    companion object {
        fun of(summary: GoalSummary) =
            GoalChoice(summary.goal.id, summary.goal.name, summary.progress.held, summary.goal.targetAmount)
    }
}

/**
 * G-S7 "Phân bổ vào mục tiêu" (F-011 rev 4): the goals picked for the new asset and the percent typed for each.
 * Nothing is stored here; the shares go with the asset when S6c saves it.
 */
data class GoalStep(
    val choices: List<GoalChoice> = emptyList(),
    /** Goal id to the percent as typed; a goal just picked maps to "". */
    val picked: Map<String, String> = emptyMap(),
    /** Whether "Tiếp tục" was pressed, so a picked goal left without a percent is reported. */
    val attempted: Boolean = false,
) {
    /** The whole percents typed so far, goal by goal. */
    val percents: Map<String, Int>
        get() = picked.mapNotNull { (id, text) -> AllocationRules.parsePercent(text)?.let { id to it } }.toMap()

    val total: Int get() = percents.values.sum()

    /** M5: more than 100% of the asset in all. */
    val over: Boolean get() = total > AllocationRules.MAX_PERCENT

    /** Picked goals without a whole percent from 1 to 100, once "Tiếp tục" was tried. */
    val missing: Set<String>
        get() = if (attempted) picked.keys - percents.keys else emptySet()

    val canContinue: Boolean get() = !over && picked.keys == percents.keys

    fun toggle(goalId: String): GoalStep {
        val next = if (goalId in picked) picked - goalId else picked + (goalId to "")
        return copy(picked = next)
    }

    fun type(
        goalId: String,
        text: String,
    ): GoalStep = copy(picked = picked + (goalId to text.filter(Char::isDigit).take(3)))

    fun attempt(): GoalStep = copy(attempted = true)

    /** "Bỏ qua": no goal gets a share. */
    fun skip(): GoalStep = copy(picked = emptyMap(), attempted = false)

    /** M7: what the typed percent of [value] is worth, rounded to the đồng; null without a whole percent. */
    fun amountOf(
        goalId: String,
        value: BigDecimal,
    ): BigDecimal? =
        percents[goalId]?.let { (value * it.toBigDecimal().movePointLeft(2)).setScale(0, RoundingMode.HALF_UP) }
}

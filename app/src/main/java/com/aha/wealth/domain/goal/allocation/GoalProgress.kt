package com.aha.wealth.domain.goal.allocation

import com.aha.wealth.domain.asset.AssetStatus
import java.math.BigDecimal
import java.math.RoundingMode

/** One asset's share in a goal, with what M7 needs to value it. */
data class AllocatedAsset(
    val assetId: String,
    val name: String,
    val platformName: String,
    val status: AssetStatus,
    val currentValue: BigDecimal,
    val percent: Int,
) {
    /** M7, not rounded: the share of the current value, nothing once the asset is stopped. */
    val exactAmount: BigDecimal
        get() =
            if (status ==
                AssetStatus.TRACKED
            ) {
                currentValue * percent.toBigDecimal().movePointLeft(2)
            } else {
                BigDecimal.ZERO
            }

    /** The share as shown on one row, rounded half-up to the đồng. */
    val amount: BigDecimal get() = exactAmount.toWholeDong()
}

/** What a goal holds now (M7), how far along it is (M8) and what is still missing, null once enough. */
data class Progress(
    val held: BigDecimal,
    val percent: Int,
    val missing: BigDecimal?,
)

object GoalProgress {
    private val HUNDRED = BigDecimal(100)

    fun of(
        target: BigDecimal,
        allocations: List<AllocatedAsset>,
    ): Progress {
        val held = allocations.fold(BigDecimal.ZERO) { sum, it -> sum + it.exactAmount }.toWholeDong()
        val percent = (held * HUNDRED).divide(target, 0, RoundingMode.FLOOR).toInt()
        return Progress(held = held, percent = percent, missing = (target - held).takeIf { it.signum() > 0 })
    }
}

/** M11: the total not given to any goal, never below zero. */
object Unallocated {
    fun of(
        total: BigDecimal,
        held: BigDecimal,
    ): BigDecimal = (total - held).max(BigDecimal.ZERO)
}

internal fun BigDecimal.toWholeDong(): BigDecimal = setScale(0, RoundingMode.HALF_UP)

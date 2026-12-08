package com.aha.wealth.domain.asset.filter

import com.aha.wealth.domain.asset.AssetListItem
import com.aha.wealth.domain.goal.Goal
import com.aha.wealth.domain.goal.GoalOrder
import com.aha.wealth.domain.goal.GoalStatus
import java.text.Collator
import java.util.Locale

data class PlatformOption(
    val id: String,
    val name: String,
)

/** F9 of F-015: what the sheet offers for "Nền tảng" and "Mục tiêu". */
data class FilterOptions(
    /** Every platform holding at least one asset, archived ones too, by name. */
    val platforms: List<PlatformOption>,
    /** M12 of F-011: active goals by deadline, then the others by their latest change; empty when there is none. */
    val goals: List<Goal>,
) {
    companion object {
        private val collator = Collator.getInstance(Locale.forLanguageTag("vi-VN"))

        fun of(
            items: List<AssetListItem>,
            goals: List<Goal>,
        ): FilterOptions =
            FilterOptions(
                platforms =
                    items
                        .map { PlatformOption(it.asset.platformId, it.platformName) }
                        .distinctBy { it.id }
                        .sortedWith(compareBy(collator) { it.name }),
                goals =
                    GoalOrder.active(goals.filter { it.status == GoalStatus.ACTIVE }) +
                        GoalOrder.byLatestChange(goals.filter { it.status != GoalStatus.ACTIVE }),
            )
    }
}

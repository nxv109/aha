package com.aha.wealth.domain.asset.filter

/** F4 of F-015: which assets the list shows. */
enum class StatusFilter { TRACKED, STOPPED, ALL }

/** F5 of F-015: the order of assets inside each group. */
enum class AssetSort { VALUE, NAME, OLDEST_UPDATE }

/** F4 of F-015: assets of one goal, assets with no allocation at all, or every asset. */
sealed interface GoalFilter {
    data object All : GoalFilter

    data object Unallocated : GoalFilter

    data class Goal(
        val id: String,
    ) : GoalFilter
}

/** The search, the filters and the order of S4; the defaults show what S4 showed before F-015. */
data class AssetQuery(
    val text: String = "",
    val categoryId: String? = null,
    val platformId: String? = null,
    val goal: GoalFilter = GoalFilter.All,
    val status: StatusFilter = StatusFilter.TRACKED,
    val sort: AssetSort = AssetSort.VALUE,
) {
    /** F10: the choices in the sheet that differ from the default; the search and the group chip do not count. */
    val activeFilterCount: Int
        get() =
            listOf(
                platformId != null,
                goal != GoalFilter.All,
                status != StatusFilter.TRACKED,
                sort != AssetSort.VALUE,
            ).count { it }
}

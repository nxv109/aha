package com.aha.wealth.domain.stale

/**
 * F-008: how many days a group's current valuation may age before its assets read as stale. The single source of
 * the defaults: migration 4 → 5, the seed of a new database and "Đặt lại mặc định" all ask this object.
 */
object DefaultStaleThresholds {
    /** The thresholds the owner may pick (S5). */
    val ALLOWED: List<Int> = listOf(14, 35, 60, 90, 180, 365)

    private const val USUAL = 35
    private const val YEARLY = 365

    /** Real estate and bonds are valued about once a year; every other group, custom ones included, monthly. */
    private val yearlyGroups = setOf("real_estate", "bond")

    fun of(categoryId: String): Int = if (categoryId in yearlyGroups) YEARLY else USUAL
}

package com.aha.wealth.domain.backup

/** How many records a database holds, as the backup screens and the overwrite dialog show them (B4). */
data class BackupCounts(
    val assets: Int,
    val platforms: Int,
    val valuations: Int,
    val transactions: Int,
    val goals: Int,
)

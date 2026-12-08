package com.aha.wealth.domain.backup

/** What S0 says once after the restart that follows a restore or an undo (B7, B8). */
sealed interface RestoreNotice {
    data class Restored(
        val fileName: String,
    ) : RestoreNotice

    data object Undone : RestoreNotice
}

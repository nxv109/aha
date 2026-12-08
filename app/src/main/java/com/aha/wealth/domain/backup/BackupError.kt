package com.aha.wealth.domain.backup

/** Why a backup file cannot be restored (B3). */
sealed interface BackupError {
    /** Too short, wrong magic or an unknown format version. */
    data object NotAhaFile : BackupError

    /** Written by a newer version of the app. */
    data object NewerApp : BackupError

    /** The password does not open the file. */
    data object WrongPassword : BackupError

    /** The body fails its integrity tag, or the database inside fails its checks. */
    data object Corrupt : BackupError
}

package com.aha.wealth.domain.backup

enum class AutoBackupPeriod { OFF, WEEKLY, MONTHLY }

/** Why the last automatic backup did not happen (B11); the screen words each one. */
enum class AutoBackupError { NO_FOLDER_ACCESS, WRITE_FAILED, KEY_INVALID }

/** F-023 state of this device only, kept in the device file so a backup never carries it. */
interface AutoBackupSettings {
    /** The folder the user chose, as a tree URI; null until one is chosen. */
    var treeUri: String?

    var period: AutoBackupPeriod

    /** The backup password, sealed by [PasswordVault]; null until it is set (B12). */
    var sealedPassword: String?

    /** Epoch ms of the last automatic run that wrote a file; 0 when there was none. */
    var lastAt: Long

    /** Null when the last run worked. */
    var lastError: AutoBackupError?
}

/** B12: keeps the backup password on this device only, sealed by a key that cannot leave it. */
interface PasswordVault {
    fun seal(password: String): String

    /** The password, or null when the key is gone or the text was not sealed by it: the caller says `KEY_INVALID`. */
    fun open(sealed: String): String?

    /** Forgets the key, so every text sealed so far stays unreadable. */
    fun clear()
}

/** The periodic job, started and stopped by the use cases; the Android one is WorkManager. */
interface AutoBackupScheduler {
    fun schedule(period: AutoBackupPeriod)

    fun cancel()
}

/** The folder of the automatic backups, reached through `DocumentsContract`. */
interface BackupFolder {
    /** Gives the long-term permission on [treeUri] back to the system. Never throws. */
    fun release(treeUri: String)
}

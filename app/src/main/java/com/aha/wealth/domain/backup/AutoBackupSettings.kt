package com.aha.wealth.domain.backup

import kotlinx.coroutines.flow.Flow
import java.io.IOException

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

    /** Emits each time a run writes [lastAt] or [lastError], so a screen that is open hears of a run in the background. */
    val lastRunChanges: Flow<Unit>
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
    /** Runs every [period] from now on; the first run is one period away. Replaces an earlier schedule. */
    fun schedule(period: AutoBackupPeriod)

    /** One run as soon as the conditions allow (B12: right after turning on, and "Sao lưu ngay"). */
    fun runNow()

    fun cancel()
}

/** A file in the automatic-backup folder: its name, and where to reach it. */
data class FolderFile(
    val name: String,
    val destination: BackupDestination,
)

/** The folder of the automatic backups, reached through `DocumentsContract`. */
interface BackupFolder {
    /** True while Aha still holds the long-term permission to write in [treeUri] (B11). */
    fun hasAccess(treeUri: String): Boolean

    /** Asks the system to keep the permission on [treeUri] across restarts. False when it refuses. */
    fun keepAccess(treeUri: String): Boolean

    /** The name of the folder as the user sees it, or null when the provider does not tell. */
    fun displayName(treeUri: String): String?

    /** Makes an empty file called [name] in the folder. Throws [IOException] when it cannot. */
    fun create(
        treeUri: String,
        name: String,
    ): BackupDestination

    /** The files directly in the folder. Throws [IOException] when it cannot be read. */
    fun list(treeUri: String): List<FolderFile>

    /** Removes [file]. Best effort: it never throws. */
    fun delete(file: BackupDestination)

    /** Gives the long-term permission on [treeUri] back to the system. Never throws. */
    fun release(treeUri: String)
}

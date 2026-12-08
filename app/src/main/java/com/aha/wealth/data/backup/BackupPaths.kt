package com.aha.wealth.data.backup

import java.io.File

/**
 * Where the backup code reads the live database and where it puts files: temporary ones in the cache directory
 * ([workDir]), the self-backup taken before a restore in the app's files directory ([filesDir]).
 */
class BackupPaths(
    val databaseFile: File,
    private val workDir: File,
    private val filesDir: File,
) {
    val preRestoreFile: File get() = filesFile("pre-restore.db")

    fun workFile(name: String): File = File(workDir, name)

    fun filesFile(name: String): File = File(filesDir, name)
}

package com.aha.wealth.data.backup

import java.io.File

/** Where the backup code reads the live database and puts its temporary files (the app's cache directory). */
class BackupPaths(
    val databaseFile: File,
    private val workDir: File,
) {
    fun workFile(name: String): File = File(workDir, name)
}

package com.aha.wealth.data.backup

import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption

/**
 * B6: replaces the database file in a way that survives the process dying at any step.
 *
 * [stage] writes `aha.db.restore`, then the flag file; [completePending] runs at the next start, before Room opens
 * the database, and only acts when the flag is up. Every step of [completePending] can be redone, so a start that
 * stops half way is finished by the next one. The result is never half old, half new.
 */
class DatabaseSwapper(
    private val databaseFile: File,
) {
    private val restoreFile = sibling("aha.db.restore")
    private val partialFile = sibling("aha.db.restore.partial")
    private val flag = sibling("aha.db.restore_pending")

    val isPending: Boolean get() = flag.exists()

    /** Copies [source] beside the database and raises the flag. [source] is kept. */
    fun stage(source: File) {
        try {
            source.inputStream().use { input ->
                FileOutputStream(partialFile).use { input.copyTo(it).also { _ -> it.fd.sync() } }
            }
            Files.move(partialFile.toPath(), restoreFile.toPath(), StandardCopyOption.ATOMIC_MOVE)
            FileOutputStream(flag).use { it.fd.sync() }
        } catch (error: Exception) {
            partialFile.delete()
            restoreFile.delete()
            throw error
        }
    }

    /** Call before Room is built. No flag, no change. */
    fun completePending() {
        if (!flag.exists()) return
        if (restoreFile.exists()) {
            sibling("aha.db-wal").delete()
            sibling("aha.db-shm").delete()
            Files.move(restoreFile.toPath(), databaseFile.toPath(), StandardCopyOption.ATOMIC_MOVE)
        }
        flag.delete()
    }

    private fun sibling(name: String) = File(databaseFile.parentFile, name)
}

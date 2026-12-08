package com.aha.wealth.domain.backup

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import java.io.IOException

class InMemoryAutoBackupSettings : AutoBackupSettings {
    override var treeUri: String? = null
    override var period: AutoBackupPeriod = AutoBackupPeriod.OFF
    override var sealedPassword: String? = null
    private val changes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    override val lastRunChanges: Flow<Unit> = changes

    override var lastAt: Long = 0L
        set(value) {
            field = value
            changes.tryEmit(Unit)
        }
    override var lastError: AutoBackupError? = null
        set(value) {
            field = value
            changes.tryEmit(Unit)
        }
}

class FakePasswordVault : PasswordVault {
    var keyExists = true
    var clears = 0

    override fun seal(password: String): String = "sealed:$password"

    override fun open(sealed: String): String? = if (keyExists) sealed.removePrefix("sealed:") else null

    override fun clear() {
        keyExists = false
        clears++
    }
}

class FakeAutoBackupScheduler : AutoBackupScheduler {
    val calls = mutableListOf<String>()

    override fun schedule(period: AutoBackupPeriod) {
        calls += "schedule:$period"
    }

    override fun runNow() {
        calls += "runNow"
    }

    override fun cancel() {
        calls += "cancel"
    }
}

class FakeBackupFolder : BackupFolder {
    val released = mutableListOf<String>()
    val names = mutableListOf<String>()
    var access = true
    var createFailure: IOException? = null
    var listFailure: IOException? = null
    var creates = 0

    override fun hasAccess(treeUri: String): Boolean = access

    var keepRefused = false
    val kept = mutableListOf<String>()
    var folderName: String? = "Backups"

    override fun keepAccess(treeUri: String): Boolean {
        if (!keepRefused) kept += treeUri
        return !keepRefused
    }

    override fun displayName(treeUri: String): String? = folderName

    override fun create(
        treeUri: String,
        name: String,
    ): BackupDestination {
        creates++
        createFailure?.let { throw it }
        names += name
        return BackupDestination("$treeUri/$name")
    }

    override fun list(treeUri: String): List<FolderFile> {
        listFailure?.let { throw it }
        return names.map { FolderFile(it, BackupDestination("$treeUri/$it")) }
    }

    override fun delete(file: BackupDestination) {
        names.remove(file.value.substringAfterLast('/'))
    }

    override fun release(treeUri: String) {
        released += treeUri
    }
}

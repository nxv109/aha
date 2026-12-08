package com.aha.wealth.domain.backup

import javax.inject.Inject

/** B12: turning automatic backup off forgets the password and the key and lets go of the folder; files stay. */
class DisableAutoBackupUseCase
    @Inject
    constructor(
        private val settings: AutoBackupSettings,
        private val scheduler: AutoBackupScheduler,
        private val vault: PasswordVault,
        private val folder: BackupFolder,
    ) {
        operator fun invoke() {
            scheduler.cancel()
            settings.period = AutoBackupPeriod.OFF
            settings.sealedPassword = null
            vault.clear()
            settings.treeUri?.let(folder::release)
            settings.treeUri = null
            settings.lastError = null
        }
    }

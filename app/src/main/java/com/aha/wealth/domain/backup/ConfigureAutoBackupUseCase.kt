package com.aha.wealth.domain.backup

import javax.inject.Inject

/**
 * B12 of F-017: turning automatic backup on and changing it afterwards. Each change that could fix the last error
 * clears it, and runs a backup right away so the screen can show that it works.
 */
class ConfigureAutoBackupUseCase
    @Inject
    constructor(
        private val settings: AutoBackupSettings,
        private val vault: PasswordVault,
        private val scheduler: AutoBackupScheduler,
        private val folder: BackupFolder,
    ) {
        /** The folder, the password (B2) and the weekly period are all there is to it; then it runs once. */
        fun enable(
            treeUri: String,
            password: String,
        ) {
            require(
                PasswordRules.isValid(password),
            ) { "A backup password has at least ${PasswordRules.MIN_LENGTH} characters" }
            settings.treeUri = treeUri
            settings.sealedPassword = vault.seal(password)
            settings.period = AutoBackupPeriod.WEEKLY
            settings.lastError = null
            scheduler.schedule(AutoBackupPeriod.WEEKLY)
            scheduler.runNow()
        }

        fun changePassword(password: String) {
            require(
                PasswordRules.isValid(password),
            ) { "A backup password has at least ${PasswordRules.MIN_LENGTH} characters" }
            settings.sealedPassword = vault.seal(password)
            settings.lastError = null
            scheduler.runNow()
        }

        fun changePeriod(period: AutoBackupPeriod) {
            require(period != AutoBackupPeriod.OFF) { "Turning it off is DisableAutoBackupUseCase" }
            settings.period = period
            scheduler.schedule(period)
        }

        fun changeFolder(treeUri: String) {
            val old = settings.treeUri
            settings.treeUri = treeUri
            settings.lastError = null
            if (old != null && old != treeUri) folder.release(old)
            scheduler.runNow()
        }

        fun backUpNow() = scheduler.runNow()
    }

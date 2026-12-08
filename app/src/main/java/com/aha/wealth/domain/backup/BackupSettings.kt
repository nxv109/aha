package com.aha.wealth.domain.backup

/** Backup state that belongs to this device only, kept beside the lock state so a backup never carries it. */
interface BackupSettings {
    /** Epoch ms of the last export that succeeded, by hand or automatic; 0 when there was none (B1). */
    var lastBackupAt: Long
}

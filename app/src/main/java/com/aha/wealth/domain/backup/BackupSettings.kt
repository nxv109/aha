package com.aha.wealth.domain.backup

/** Backup state that belongs to this device only, kept beside the lock state so a backup never carries it. */
interface BackupSettings {
    /** Epoch ms of the last export that succeeded, by hand or automatic; 0 when there was none (B1). */
    var lastBackupAt: Long

    /** Epoch ms when the data before the last restore was saved to `pre-restore.db`; 0 when there is none (B5). */
    var preRestoreSnapshotAt: Long

    /** Shown once after the restart that follows a restore or an undo; the screen sets it to null when shown (B7). */
    var restoreNotice: RestoreNotice?
}

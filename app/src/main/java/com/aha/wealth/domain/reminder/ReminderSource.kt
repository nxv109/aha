package com.aha.wealth.domain.reminder

/** What R2 and R3c of F-019 read from the database. */
interface ReminderSource {
    /** Epoch ms of the most recently saved quick update, or null when there is none. */
    suspend fun latestQuickUpdateAt(): Long?

    suspend fun hasTrackedAssets(): Boolean
}

/** F-019 state of this device only, in the device file: it never travels in a backup. */
interface ReminderSettings {
    /** Epoch ms of the last reminder shown; 0 when there was none. */
    var lastReminderAt: Long

    /** R7: the explanation before Android's permission dialog was offered; it is never offered again by itself. */
    var notificationPromptShown: Boolean
}

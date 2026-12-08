package com.aha.wealth.domain.reminder

/** R4 of F-019: the periodic check of the update reminder; the Android one is WorkManager. */
interface ReminderScheduler {
    /** On: a check every 6 hours, keeping one already queued. Off: no check at all. */
    fun sync(enabled: Boolean)
}

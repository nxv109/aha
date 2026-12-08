package com.aha.wealth.domain.reminder

class FakeReminderSource(
    var latestQuickUpdateAt: Long? = null,
    var hasTrackedAssets: Boolean = true,
) : ReminderSource {
    override suspend fun latestQuickUpdateAt(): Long? = latestQuickUpdateAt

    override suspend fun hasTrackedAssets(): Boolean = hasTrackedAssets
}

class InMemoryReminderSettings : ReminderSettings {
    override var lastReminderAt: Long = 0L
}

class FakeNotificationAccess(
    var enabled: Boolean = true,
) : NotificationAccess {
    override fun enabled(): Boolean = enabled
}

class FakeReminderNotifier : ReminderNotifier {
    /** The day counts shown, in order; a cancel adds "cancel". */
    val calls = mutableListOf<String>()

    override fun show(days: Long) {
        calls += "show:$days"
    }

    override fun cancel() {
        calls += "cancel"
    }
}

/** Records each sync; in Hilt tests it stands in for WorkManager (`TestReminderWorkModule`). */
@javax.inject.Singleton
class RecordingReminderScheduler
    @javax.inject.Inject
    constructor() : ReminderScheduler {
        val syncs = mutableListOf<Boolean>()

        override fun sync(enabled: Boolean) {
            syncs += enabled
        }
    }

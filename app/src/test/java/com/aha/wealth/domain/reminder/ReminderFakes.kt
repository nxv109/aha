package com.aha.wealth.domain.reminder

import com.aha.wealth.domain.lock.ExternalFlowGuard
import com.aha.wealth.domain.settings.InMemoryAppSettingsRepository

class FakeReminderSource(
    var latestQuickUpdateAt: Long? = null,
    var hasTrackedAssets: Boolean = true,
) : ReminderSource {
    override suspend fun latestQuickUpdateAt(): Long? = latestQuickUpdateAt

    override suspend fun hasTrackedAssets(): Boolean = hasTrackedAssets
}

class InMemoryReminderSettings : ReminderSettings {
    override var lastReminderAt: Long = 0L
    override var notificationPromptShown: Boolean = false
}

class FakeNotificationAccess(
    var enabled: Boolean = true,
    var canAsk: Boolean = false,
) : NotificationAccess {
    override fun enabled(): Boolean = enabled

    override fun canAsk(): Boolean = canAsk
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

/** R7 for tests that are not about it: Android has no permission to ask for, as on Android 8–12. */
fun neverAskingNotificationPrompt() =
    NotificationPrompt(
        InMemoryAppSettingsRepository(),
        FakeNotificationAccess(),
        InMemoryReminderSettings(),
        ExternalFlowGuard(),
    )

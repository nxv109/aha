package com.aha.wealth.data.reminder

import com.aha.wealth.data.asset.AssetDao
import com.aha.wealth.data.quickupdate.QuickUpdateDao
import com.aha.wealth.domain.reminder.ReminderSource
import javax.inject.Inject

class RoomReminderSource
    @Inject
    constructor(
        private val quickUpdates: QuickUpdateDao,
        private val assets: AssetDao,
    ) : ReminderSource {
        override suspend fun latestQuickUpdateAt(): Long? = quickUpdates.latestSavedAt()

        override suspend fun hasTrackedAssets(): Boolean = assets.hasTracked()
    }

package com.aha.wealth

import android.app.Application
import com.aha.wealth.core.database.AHA_DATABASE_NAME
import com.aha.wealth.data.backup.DatabaseSwapper
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class AhaApplication : Application() {
    override fun onCreate() {
        // B6: finish a restore that was staged before the last exit, before Hilt can build Room.
        DatabaseSwapper(getDatabasePath(AHA_DATABASE_NAME)).completePending()
        super.onCreate()
    }
}

package com.aha.wealth

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.aha.wealth.core.database.AHA_DATABASE_NAME
import com.aha.wealth.data.backup.DatabaseSwapper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class AhaApplication :
    Application(),
    Configuration.Provider {
    @Inject lateinit var workerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()

    override fun onCreate() {
        // B6: finish a restore that was staged before the last exit, before Hilt can build Room.
        DatabaseSwapper(getDatabasePath(AHA_DATABASE_NAME)).completePending()
        super.onCreate()
    }
}

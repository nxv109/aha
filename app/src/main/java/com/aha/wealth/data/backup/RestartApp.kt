package com.aha.wealth.data.backup

import android.content.Context
import android.content.Intent
import android.os.Process
import javax.inject.Inject

/** Starts the app's launcher activity in a fresh task and ends this process, so the next start swaps the database. */
class RestartApp
    @Inject
    constructor(
        private val context: Context,
    ) {
        fun restart() {
            val launch =
                requireNotNull(context.packageManager.getLaunchIntentForPackage(context.packageName)) {
                    "No launcher activity"
                }.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
            context.startActivity(launch)
            Process.killProcess(Process.myPid())
        }
    }

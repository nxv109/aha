package com.aha.wealth.data.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.aha.wealth.MainActivity
import com.aha.wealth.R
import com.aha.wealth.core.navigation.AppDestination
import com.aha.wealth.core.navigation.QuickUpdateRoutes
import com.aha.wealth.domain.reminder.NotificationAccess
import com.aha.wealth.domain.reminder.ReminderNotifier
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

/** R8 of F-019 on Android: one channel, one notification id, and a tap that opens quick update after the lock (R6). */
class AndroidReminderNotifier
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : ReminderNotifier {
        private val manager = NotificationManagerCompat.from(context)

        // On Android 13+ notifications are off until POST_NOTIFICATIONS is granted, so the check covers the permission.
        @SuppressLint("MissingPermission")
        override fun show(days: Long) {
            if (!manager.areNotificationsEnabled()) return
            manager.createNotificationChannel(
                NotificationChannelCompat
                    .Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                    .setName(context.getString(R.string.reminder_channel_name))
                    .setDescription(context.getString(R.string.reminder_channel_description))
                    .build(),
            )
            val notification =
                NotificationCompat
                    .Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_notification)
                    .setContentTitle(context.getString(R.string.reminder_title, days))
                    .setContentText(context.getString(R.string.reminder_text))
                    .setContentIntent(openQuickUpdate())
                    .setAutoCancel(true)
                    .build()
            manager.notify(NOTIFICATION_ID, notification)
        }

        override fun cancel() = manager.cancel(NOTIFICATION_ID)

        private fun openQuickUpdate(): PendingIntent {
            val intent =
                Intent(context, MainActivity::class.java)
                    .putExtra(AppDestination.EXTRA, QuickUpdateRoutes.QUICK_UPDATE)
                    .addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
            return PendingIntent.getActivity(
                context,
                0,
                intent,
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        }

        private companion object {
            const val CHANNEL_ID = "update_reminder"
            const val NOTIFICATION_ID = 1
        }
    }

class AndroidNotificationAccess
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
    ) : NotificationAccess {
        override fun enabled(): Boolean = NotificationManagerCompat.from(context).areNotificationsEnabled()

        override fun canAsk(): Boolean =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
    }

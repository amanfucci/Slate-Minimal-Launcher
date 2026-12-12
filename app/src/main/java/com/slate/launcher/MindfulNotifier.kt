package com.slate.launcher

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.provider.Settings

internal object MindfulNotifier {
    private const val CHANNEL_ID = "mindful_time_reminders"
    private const val NOTIFICATION_ID = 1

    private fun manager(context: Context): NotificationManager {
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID, context.getString(R.string.mindful_settings_title),
                NotificationManager.IMPORTANCE_DEFAULT,
            )
        )
        return manager
    }

    fun isAvailable(context: Context): Boolean {
        val manager = manager(context)
        return manager.areNotificationsEnabled() &&
            manager.getNotificationChannel(CHANNEL_ID).importance != NotificationManager.IMPORTANCE_NONE
    }

    fun settingsIntent(context: Context): Intent =
        if (manager(context).areNotificationsEnabled()) {
            Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                .putExtra(Settings.EXTRA_CHANNEL_ID, CHANNEL_ID)
        } else {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }

    fun dismiss(context: Context, sessionId: String) {
        context.getSystemService(NotificationManager::class.java).cancel(sessionId, NOTIFICATION_ID)
    }

    fun post(context: Context, session: MindfulSession, action: Notification.Action? = null) {
        if (!isAvailable(context)) return
        val toLauncher = PendingIntent.getActivity(
            context, 0,
            Intent(context, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(context.getString(R.string.mindful_notification_title))
            .setContentText(context.getString(R.string.mindful_notification_body))
            .setContentIntent(toLauncher)
            .setVisibility(Notification.VISIBILITY_PRIVATE)
            .setAutoCancel(true)
        if (action != null) notification.addAction(action)
        runCatching { manager(context).notify(session.id, NOTIFICATION_ID, notification.build()) }
    }
}

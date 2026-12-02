package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(NotificationHelper.EXTRA_TITLE) ?: "Life Companion Reminder"
        val body = intent.getStringExtra(NotificationHelper.EXTRA_BODY) ?: "Scheduled reminder alert"
        val id = intent.getIntExtra(
            NotificationHelper.EXTRA_NOTIFICATION_ID,
            (System.currentTimeMillis() % Int.MAX_VALUE).toInt()
        )
        NotificationHelper.showImmediateNotification(context, title, body, isAlarm = false, notifId = id)
    }
}

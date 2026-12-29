package com.arzunotch.app.service.notification

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.arzunotch.app.features.island.IslandController

class IslandNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        if (sbn.isOngoing) return
        val notification = sbn.notification ?: return
        if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence("android.title")?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString()?.trim().orEmpty()

        if (title.isNotEmpty()) {
            IslandController.viewModel.showNotification(
                title = title,
                subtitle = text,
                packageName = sbn.packageName,
                key = sbn.key
            )
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        IslandController.viewModel.onNotificationRemoved(sbn?.key)
    }
}
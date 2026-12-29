package com.arzunotch.app.service.notification

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.arzunotch.app.features.island.IslandController

class IslandNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null || sbn.packageName == packageName) return
        val extras = sbn.notification?.extras ?: return
        val title = extras.getCharSequence("android.title")?.toString()?.trim().orEmpty()
        val text = extras.getCharSequence("android.text")?.toString()?.trim().orEmpty()

        if (title.isNotEmpty()) {
            IslandController.viewModel.showNotification(title, text)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Opsional: auto-idle bisa diatur sesuai preferensi timer nanti
    }
}
package com.arzunotch.app.service.notification

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.arzunotch.app.service.accessibility.SharedIslandHolder

class IslandNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val extras = sbn?.notification?.extras ?: return
        val title = extras.getString("android.title") ?: return
        val text = extras.getCharSequence("android.text")?.toString() ?: ""

        if (title.isNotBlank()) {
            SharedIslandHolder.viewModel.showNotification(title, text)
        }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        // Opsional: kembalikan ke IDLE jika tidak ada aktivitas lain
    }
}

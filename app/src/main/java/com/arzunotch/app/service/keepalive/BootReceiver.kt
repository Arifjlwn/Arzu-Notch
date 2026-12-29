package com.arzunotch.app.service.keepalive

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.arzunotch.app.core.hyperos.HyperOsPermissionHelper
import com.arzunotch.app.features.island.IslandController
import com.arzunotch.app.service.notification.IslandNotificationListener

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null) return
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            IslandController.viewModel.ensureLoaded(context)
            IslandKeepAliveService.start(context)
            if (HyperOsPermissionHelper.isNotificationListenerEnabled(context)) {
                IslandNotificationListener.requestRebind(context)
            }
        }
    }
}
package com.arzunotch.app.service.accessibility

import android.accessibilityservice.AccessibilityService
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.arzunotch.app.core.model.ChargingInfo
import com.arzunotch.app.features.island.IslandController
import com.arzunotch.app.service.overlay.OverlayWindowManager

class IslandAccessibilityService : AccessibilityService() {

    private var overlayManager: OverlayWindowManager? = null
    private var isReceiverRegistered = false

    private val batteryReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != Intent.ACTION_BATTERY_CHANGED) return
            val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
            val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
            val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
            val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)

            val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                status == BatteryManager.BATTERY_STATUS_FULL
            val pct = if (scale > 0) (level * 100) / scale else 0

            IslandController.viewModel.updateCharging(
                if (isCharging) {
                    ChargingInfo(
                        isCharging = true,
                        isFastAc = plugged == BatteryManager.BATTERY_PLUGGED_AC,
                        percentage = pct,
                        temperatureCelsius = tempTenths / 10
                    )
                } else {
                    null
                }
            )
        }
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlayManager = OverlayWindowManager(this, IslandController.viewModel).also {
            it.show()
        }
        if (!isReceiverRegistered) {
            ContextCompat.registerReceiver(
                this,
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isReceiverRegistered = true
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Siap buat deteksi app fullscreen / mode game / landscape
    }

    override fun onInterrupt() {
        overlayManager?.hide()
    }

    override fun onDestroy() {
        if (isReceiverRegistered) {
            try {
                unregisterReceiver(batteryReceiver)
            } catch (_: Exception) { }
            isReceiverRegistered = false
        }
        overlayManager?.hide()
        overlayManager = null
        super.onDestroy()
    }
}
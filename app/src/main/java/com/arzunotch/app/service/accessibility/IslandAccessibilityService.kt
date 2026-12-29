package com.arzunotch.app.service.accessibility

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.arzunotch.app.core.model.ChargingInfo
import com.arzunotch.app.features.island.IslandController
import com.arzunotch.app.service.keepalive.IslandKeepAliveService
import com.arzunotch.app.service.notification.IslandNotificationListener
import com.arzunotch.app.service.overlay.OverlayWindowManager
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class IslandAccessibilityService : AccessibilityService() {

    private var overlayManager: OverlayWindowManager? = null
    private var isReceiversRegistered = false
    private val clockFormat = SimpleDateFormat("HH:mm", Locale.getDefault())

    private val systemReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> {
                    val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
                    val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
                    val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, 0)
                    val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
                    val tempTenths = intent.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0)

                    val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
                        status == BatteryManager.BATTERY_STATUS_FULL
                    val pct = if (scale > 0) (level * 100) / scale else 0

                    IslandController.viewModel.updateBatteryStatus(
                        percent = pct,
                        info = if (isCharging) {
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

                Intent.ACTION_TIME_TICK,
                Intent.ACTION_TIME_CHANGED,
                Intent.ACTION_TIMEZONE_CHANGED -> {
                    IslandController.viewModel.updateClock(clockFormat.format(Date()))
                }
            }
        }
    }

    @SuppressLint("DiscouragedApi")
    override fun onServiceConnected() {
        super.onServiceConnected()
        IslandController.viewModel.ensureLoaded(this)
        IslandController.viewModel.updateClock(clockFormat.format(Date()))

        val resId = resources.getIdentifier("status_bar_height", "dimen", "android")
        if (resId > 0) {
            val px = resources.getDimensionPixelSize(resId)
            val dp = px / resources.displayMetrics.density
            IslandController.viewModel.updateStatusBarHeightDp(dp)
        }

        overlayManager = OverlayWindowManager(
            context = this,
            viewModel = IslandController.viewModel,
            onOpenNotifications = { performGlobalAction(GLOBAL_ACTION_NOTIFICATIONS) },
            onOpenQuickSettings = { performGlobalAction(GLOBAL_ACTION_QUICK_SETTINGS) }
        ).also { it.show() }

        if (!isReceiversRegistered) {
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_BATTERY_CHANGED)
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
            ContextCompat.registerReceiver(
                this,
                systemReceiver,
                filter,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            isReceiversRegistered = true
        }

        IslandKeepAliveService.start(this)
        IslandNotificationListener.requestRebind(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Siap buat deteksi app fullscreen / mode game / landscape
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        IslandController.viewModel.ensureLoaded(this)
        overlayManager?.show()
        IslandKeepAliveService.start(this)
        IslandNotificationListener.requestRebind(this)
    }

    override fun onInterrupt() {
        overlayManager?.hide()
    }

    override fun onDestroy() {
        if (isReceiversRegistered) {
            try {
                unregisterReceiver(systemReceiver)
            } catch (_: Exception) { }
            isReceiversRegistered = false
        }
        overlayManager?.hide()
        overlayManager = null
        super.onDestroy()
    }
}
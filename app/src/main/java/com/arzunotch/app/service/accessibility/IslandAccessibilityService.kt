package com.arzunotch.app.service.accessibility

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import com.arzunotch.app.features.island.IslandViewModel
import com.arzunotch.app.service.overlay.OverlayWindowManager

class IslandAccessibilityService : AccessibilityService() {

    private var overlayManager: OverlayWindowManager? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlayManager = OverlayWindowManager(this, SharedIslandHolder.viewModel).also {
            it.show()
        }
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        // Nantinya buat deteksi app fullscreen / mode game / landscape
    }

    override fun onInterrupt() {
        overlayManager?.hide()
    }

    override fun onDestroy() {
        overlayManager?.hide()
        overlayManager = null
        super.onDestroy()
    }
}

object SharedIslandHolder {
    val viewModel = IslandViewModel()
}

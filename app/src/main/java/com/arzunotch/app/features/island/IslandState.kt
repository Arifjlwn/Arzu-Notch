package com.arzunotch.app.features.island

import com.arzunotch.app.core.model.ChargingInfo
import com.arzunotch.app.core.model.CutoutPreset
import com.arzunotch.app.core.model.IslandMode
import com.arzunotch.app.core.model.IslandProfile

enum class IslandEventKind {
    NONE,
    NOTIFICATION,
    CHARGING,
    RECORDING
}

data class IslandUiState(
    val isEnabled: Boolean = true,
    val mode: IslandMode = IslandMode.IDLE,
    val previewMode: IslandMode = IslandMode.COMPACT,
    val profile: IslandProfile = IslandProfile.HARIAN,
    val preset: CutoutPreset = CutoutPreset.POCO_X6_PRO,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 10f,
    val widthDp: Float = 112f,
    val heightDp: Float = 34f,
    val cornerRadiusDp: Float = 18f,
    val animDurationMs: Int = 260,
    val bgColorHex: Long = 0xFF000000,
    val isHapticEnabled: Boolean = true,
    val hideInLandscape: Boolean = true,
    val activeKind: IslandEventKind = IslandEventKind.NONE,
    val activeTitle: String = "",
    val activeSubtitle: String = "",
    val activePackage: String? = null,
    val activeNotifKey: String? = null,
    val isScreenRecording: Boolean = false,
    val recordingTime: String = "00:36",
    val chargingInfo: ChargingInfo? = null
)
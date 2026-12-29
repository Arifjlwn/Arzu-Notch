package com.arzunotch.app.features.island

import android.app.PendingIntent
import android.app.RemoteInput
import android.graphics.Bitmap
import com.arzunotch.app.core.model.ChargingInfo
import com.arzunotch.app.core.model.CutoutPreset
import com.arzunotch.app.core.model.IslandMode
import com.arzunotch.app.core.model.IslandProfile

enum class IslandEventKind {
    NONE,
    NOTIFICATION,
    MEDIA,
    CHARGING,
    RECORDING
}

data class IslandActionItem(
    val id: Int,
    val label: String,
    val isReply: Boolean = false,
    val pendingIntent: PendingIntent? = null,
    val remoteInputs: List<RemoteInput> = emptyList()
)

data class MediaInfo(
    val title: String = "",
    val artist: String = "",
    val albumArt: Bitmap? = null,
    val accentColorHex: Long = 0xFF4ADE80,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val packageName: String? = null
)

data class IslandUiState(
    val isEnabled: Boolean = true,
    val mode: IslandMode = IslandMode.IDLE,
    val previewMode: IslandMode = IslandMode.COMPACT,
    val profile: IslandProfile = IslandProfile.HARIAN,
    val preset: CutoutPreset = CutoutPreset.POCO_X6_PRO,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 8f,
    val widthDp: Float = 114f,
    val heightDp: Float = 34f,
    val cornerRadiusDp: Float = 22f,
    val animDurationMs: Int = 260,
    val bgColorHex: Long = 0xFF000000,
    val isHapticEnabled: Boolean = true,
    val hideInLandscape: Boolean = true,
    val replaceStatusBar: Boolean = true,
    val statusBarHeightDp: Float = 40f,
    val clockText: String = "",
    val batteryPercent: Int = 100,
    val activeKind: IslandEventKind = IslandEventKind.NONE,
    val activeTitle: String = "",
    val activeSubtitle: String = "",
    val activePackage: String? = null,
    val activeNotifKey: String? = null,
    val activeContentIntent: PendingIntent? = null,
    val appIcon: Bitmap? = null,
    val largeIcon: Bitmap? = null,
    val notifTimestamp: String = "",
    val badgeCount: String = "",
    val accentColorHex: Long = 0xFF6EA8FF,
    val actions: List<IslandActionItem> = emptyList(),
    val isReplyMode: Boolean = false,
    val activeReplyAction: IslandActionItem? = null,
    val mediaInfo: MediaInfo? = null,
    val isScreenRecording: Boolean = false,
    val recordingTime: String = "00:36",
    val chargingInfo: ChargingInfo? = null
)
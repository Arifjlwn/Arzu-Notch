package com.arzunotch.app.features.island

import android.app.PendingIntent
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import com.arzunotch.app.core.model.ChargingInfo
import com.arzunotch.app.core.model.CutoutPreset
import com.arzunotch.app.core.model.IslandMode
import com.arzunotch.app.core.model.IslandProfile
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

interface IslandSystemBridge {
    fun onMediaPlayPause()
    fun onMediaNext()
    fun onMediaPrev()
    fun onMediaSeek(positionMs: Long)
    fun onCancelSystemNotification(key: String)
}

class IslandViewModel {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var autoHideJob: Job? = null
    private var mediaTickerJob: Job? = null
    private var wasCharging: Boolean = false
    private var bridge: IslandSystemBridge? = null

    private val _state = MutableStateFlow(IslandUiState())
    val state: StateFlow<IslandUiState> = _state.asStateFlow()

    fun attachBridge(systemBridge: IslandSystemBridge) {
        bridge = systemBridge
    }

    fun detachBridge(systemBridge: IslandSystemBridge) {
        if (bridge === systemBridge) bridge = null
    }

    fun setEnabled(enabled: Boolean) {
        autoHideJob?.cancel()
        _state.update {
            it.copy(
                isEnabled = enabled,
                mode = if (enabled) it.mode else IslandMode.IDLE,
                isReplyMode = false,
                activeReplyAction = null
            )
        }
    }

    fun setMode(mode: IslandMode) {
        if (mode == IslandMode.EXPANDED || mode == IslandMode.IDLE) {
            autoHideJob?.cancel()
        }
        _state.update {
            it.copy(
                mode = mode,
                isReplyMode = if (mode != IslandMode.EXPANDED) false else it.isReplyMode,
                activeReplyAction = if (mode != IslandMode.EXPANDED) null else it.activeReplyAction
            )
        }
    }

    fun onIslandTapped() {
        val current = _state.value
        if (current.mode == IslandMode.EXPANDED) {
            collapse()
            return
        }
        autoHideJob?.cancel()
        val hasContent = current.activeKind != IslandEventKind.NONE ||
            current.mediaInfo != null ||
            current.chargingInfo?.isCharging == true
        val targetKind = when {
            current.activeKind != IslandEventKind.NONE -> current.activeKind
            current.mediaInfo != null -> IslandEventKind.MEDIA
            current.chargingInfo?.isCharging == true -> IslandEventKind.CHARGING
            else -> IslandEventKind.NONE
        }
        if (!hasContent) return
        _state.update {
            it.copy(
                activeKind = targetKind,
                mode = IslandMode.EXPANDED,
                isReplyMode = false,
                activeReplyAction = null
            )
        }
    }

    fun collapse() {
        autoHideJob?.cancel()
        _state.update { current ->
            val hasMedia = current.mediaInfo?.isPlaying == true
            current.copy(
                mode = if (hasMedia) IslandMode.COMPACT else IslandMode.IDLE,
                activeKind = if (hasMedia) IslandEventKind.MEDIA else current.activeKind,
                isReplyMode = false,
                activeReplyAction = null
            )
        }
    }

    fun dismiss() {
        autoHideJob?.cancel()
        val key = _state.value.activeNotifKey
        if (!key.isNullOrBlank() && _state.value.activeKind == IslandEventKind.NOTIFICATION) {
            bridge?.onCancelSystemNotification(key)
        }
        _state.update { current ->
            val hasMedia = current.mediaInfo?.isPlaying == true
            current.copy(
                mode = if (hasMedia) IslandMode.COMPACT else IslandMode.IDLE,
                activeKind = if (hasMedia) IslandEventKind.MEDIA else IslandEventKind.NONE,
                activeTitle = "",
                activeSubtitle = "",
                activePackage = null,
                activeNotifKey = null,
                activeContentIntent = null,
                appIcon = null,
                largeIcon = null,
                notifTimestamp = "",
                badgeCount = "",
                actions = emptyList(),
                isReplyMode = false,
                activeReplyAction = null
            )
        }
    }

    fun cyclePreviewMode() {
        _state.update { current ->
            val next = when (current.previewMode) {
                IslandMode.IDLE -> IslandMode.COMPACT
                IslandMode.COMPACT -> IslandMode.SPLIT
                IslandMode.SPLIT -> IslandMode.EXPANDED
                IslandMode.EXPANDED -> IslandMode.IDLE
            }
            current.copy(previewMode = next)
        }
    }

    fun setProfile(profile: IslandProfile) {
        _state.update { it.copy(profile = profile) }
    }

    fun applyPreset(preset: CutoutPreset) {
        _state.update {
            it.copy(
                preset = preset,
                offsetXDp = preset.xDp,
                offsetYDp = preset.yDp,
                widthDp = preset.widthDp,
                heightDp = preset.heightDp
            )
        }
    }

    fun updateOffsetX(xDp: Float) = _state.update { it.copy(offsetXDp = xDp) }
    fun updateOffsetY(yDp: Float) = _state.update { it.copy(offsetYDp = yDp) }
    fun updateWidth(wDp: Float) = _state.update { it.copy(widthDp = wDp) }
    fun updateHeight(hDp: Float) = _state.update { it.copy(heightDp = hDp) }
    fun updateCornerRadius(rDp: Float) = _state.update { it.copy(cornerRadiusDp = rDp) }
    fun updateAnimDuration(ms: Int) = _state.update { it.copy(animDurationMs = ms) }
    fun updateBgColor(hex: Long) = _state.update { it.copy(bgColorHex = hex) }
    fun setHapticEnabled(enabled: Boolean) = _state.update { it.copy(isHapticEnabled = enabled) }
    fun setHideInLandscape(hide: Boolean) = _state.update { it.copy(hideInLandscape = hide) }

    fun resetStyle() {
        _state.update {
            it.copy(
                preset = CutoutPreset.POCO_X6_PRO,
                offsetXDp = 0f,
                offsetYDp = 10f,
                widthDp = 112f,
                heightDp = 34f,
                cornerRadiusDp = 22f,
                animDurationMs = 280,
                bgColorHex = 0xFF000000,
                isHapticEnabled = true,
                hideInLandscape = true
            )
        }
    }

    fun showNotification(
        title: String,
        subtitle: String,
        packageName: String? = null,
        key: String? = null,
        contentIntent: PendingIntent? = null,
        appIcon: Bitmap? = null,
        largeIcon: Bitmap? = null,
        timestamp: String = "",
        badgeCount: String = "",
        accentColorHex: Long = 0xFF6EA8FF,
        actions: List<IslandActionItem> = emptyList()
    ) {
        val current = _state.value
        val showBanner = current.isEnabled && current.profile != IslandProfile.GAMING
        val hasMusicPlaying = current.mediaInfo?.isPlaying == true

        _state.update {
            it.copy(
                mode = when {
                    !showBanner -> it.mode
                    hasMusicPlaying -> IslandMode.SPLIT
                    else -> IslandMode.COMPACT
                },
                activeKind = IslandEventKind.NOTIFICATION,
                activeTitle = title,
                activeSubtitle = subtitle,
                activePackage = packageName,
                activeNotifKey = key,
                activeContentIntent = contentIntent,
                appIcon = appIcon,
                largeIcon = largeIcon,
                notifTimestamp = timestamp,
                badgeCount = badgeCount,
                accentColorHex = accentColorHex,
                actions = actions,
                isReplyMode = false,
                activeReplyAction = null
            )
        }
        if (showBanner) {
            scheduleAutoCollapse(5000L)
        }
    }

    fun onNotificationRemoved(key: String?) {
        if (key != null && key == _state.value.activeNotifKey) {
            autoHideJob?.cancel()
            _state.update { current ->
                val hasMedia = current.mediaInfo?.isPlaying == true
                current.copy(
                    mode = if (hasMedia) IslandMode.COMPACT else IslandMode.IDLE,
                    activeKind = if (hasMedia) IslandEventKind.MEDIA else IslandEventKind.NONE,
                    activeTitle = "",
                    activeSubtitle = "",
                    activePackage = null,
                    activeNotifKey = null,
                    activeContentIntent = null,
                    appIcon = null,
                    largeIcon = null,
                    notifTimestamp = "",
                    badgeCount = "",
                    actions = emptyList(),
                    isReplyMode = false,
                    activeReplyAction = null
                )
            }
        }
    }

    fun updateMedia(info: MediaInfo?) {
        _state.update { current ->
            if (info == null) {
                val keepNotif = current.activeKind == IslandEventKind.NOTIFICATION && current.activeTitle.isNotBlank()
                current.copy(
                    mediaInfo = null,
                    activeKind = if (keepNotif) IslandEventKind.NOTIFICATION else IslandEventKind.NONE,
                    mode = if (current.activeKind == IslandEventKind.MEDIA) IslandMode.IDLE else current.mode
                )
            } else {
                val shouldPop = info.isPlaying && current.isEnabled &&
                    current.profile != IslandProfile.GAMING &&
                    current.mode == IslandMode.IDLE
                val nextMode = when {
                    shouldPop -> IslandMode.COMPACT
                    !info.isPlaying && current.activeKind == IslandEventKind.MEDIA &&
                        current.mode == IslandMode.COMPACT -> IslandMode.IDLE
                    else -> current.mode
                }
                val nextKind = when {
                    current.mode == IslandMode.EXPANDED -> current.activeKind
                    info.isPlaying && current.activeKind != IslandEventKind.NOTIFICATION -> IslandEventKind.MEDIA
                    current.activeKind == IslandEventKind.NONE -> IslandEventKind.MEDIA
                    else -> current.activeKind
                }
                current.copy(
                    mediaInfo = info,
                    activeKind = nextKind,
                    mode = nextMode
                )
            }
        }
        syncMediaTicker(info?.isPlaying == true)
    }

    fun onMediaPlayPause() {
        bridge?.onMediaPlayPause()
    }

    fun onMediaNext() {
        bridge?.onMediaNext()
    }

    fun onMediaPrev() {
        bridge?.onMediaPrev()
    }

    fun onMediaSeek(positionMs: Long) {
        _state.update { current ->
            current.copy(mediaInfo = current.mediaInfo?.copy(positionMs = positionMs))
        }
        bridge?.onMediaSeek(positionMs)
    }

    fun updateCharging(info: ChargingInfo?) {
        val isNowCharging = info?.isCharging == true
        val justPluggedIn = isNowCharging && !wasCharging
        wasCharging = isNowCharging

        _state.update { current ->
            when {
                !isNowCharging -> {
                    if (current.activeKind == IslandEventKind.CHARGING) {
                        val hasMedia = current.mediaInfo?.isPlaying == true
                        current.copy(
                            chargingInfo = null,
                            activeKind = if (hasMedia) IslandEventKind.MEDIA else IslandEventKind.NONE,
                            mode = if (hasMedia) IslandMode.COMPACT else IslandMode.IDLE
                        )
                    } else {
                        current.copy(chargingInfo = null)
                    }
                }

                justPluggedIn && current.isEnabled && current.mode != IslandMode.EXPANDED -> {
                    val hasMedia = current.mediaInfo?.isPlaying == true
                    current.copy(
                        chargingInfo = info,
                        activeKind = IslandEventKind.CHARGING,
                        mode = if (hasMedia) IslandMode.SPLIT else IslandMode.COMPACT
                    )
                }

                else -> current.copy(chargingInfo = info)
            }
        }

        if (justPluggedIn && _state.value.isEnabled) {
            scheduleAutoCollapse(4000L)
        }
    }

    fun triggerAction(context: Context, action: IslandActionItem) {
        if (action.isReply && action.remoteInputs.isNotEmpty()) {
            autoHideJob?.cancel()
            _state.update {
                it.copy(isReplyMode = true, activeReplyAction = action)
            }
            return
        }
        try {
            action.pendingIntent?.send()
        } catch (_: Exception) { }
        dismiss()
    }

    fun cancelReplyMode() {
        _state.update { it.copy(isReplyMode = false, activeReplyAction = null) }
    }

    fun sendReply(context: Context, text: String) {
        val trimmed = text.trim()
        val action = _state.value.activeReplyAction ?: return
        if (trimmed.isEmpty()) return
        try {
            val fillInIntent = Intent()
            val results = Bundle()
            action.remoteInputs.forEach { input ->
                results.putCharSequence(input.resultKey, trimmed)
            }
            RemoteInput.addResultsToIntent(
                action.remoteInputs.toTypedArray(),
                fillInIntent,
                results
            )
            action.pendingIntent?.send(context, 0, fillInIntent)
        } catch (_: Exception) { }
        _state.update { it.copy(isReplyMode = false, activeReplyAction = null) }
        dismiss()
    }

    fun openSourceApp(context: Context) {
        val current = _state.value
        val contentIntent = if (current.activeKind == IslandEventKind.NOTIFICATION) {
            current.activeContentIntent
        } else {
            null
        }
        var launched = false
        if (contentIntent != null) {
            try {
                contentIntent.send()
                launched = true
            } catch (_: Exception) { }
        }
        if (!launched) {
            val targetPkg = when (current.activeKind) {
                IslandEventKind.MEDIA -> current.mediaInfo?.packageName
                else -> current.activePackage
            } ?: context.packageName
            val launchIntent = context.packageManager.getLaunchIntentForPackage(targetPkg)
                ?: context.packageManager.getLaunchIntentForPackage(context.packageName)
            launchIntent?.let {
                it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                try {
                    context.startActivity(it)
                } catch (_: Exception) { }
            }
        }
        collapse()
    }

    fun clearToIdle() = collapse()

    private fun scheduleAutoCollapse(delayMs: Long) {
        autoHideJob?.cancel()
        autoHideJob = scope.launch {
            delay(delayMs)
            _state.update { current ->
                if (current.mode == IslandMode.COMPACT || current.mode == IslandMode.SPLIT) {
                    val hasMedia = current.mediaInfo?.isPlaying == true
                    current.copy(
                        mode = if (hasMedia) IslandMode.COMPACT else IslandMode.IDLE,
                        activeKind = if (hasMedia) IslandEventKind.MEDIA else current.activeKind
                    )
                } else {
                    current
                }
            }
        }
    }

    private fun syncMediaTicker(isPlaying: Boolean) {
        if (isPlaying) {
            if (mediaTickerJob?.isActive == true) return
            mediaTickerJob = scope.launch {
                while (true) {
                    delay(500L)
                    _state.update { current ->
                        val media = current.mediaInfo ?: return@update current
                        if (!media.isPlaying || media.durationMs <= 0L) return@update current
                        val nextPos = (media.positionMs + 500L).coerceAtMost(media.durationMs)
                        current.copy(mediaInfo = media.copy(positionMs = nextPos))
                    }
                }
            }
        } else {
            mediaTickerJob?.cancel()
            mediaTickerJob = null
        }
    }
}

object IslandController {
    val viewModel = IslandViewModel()
}
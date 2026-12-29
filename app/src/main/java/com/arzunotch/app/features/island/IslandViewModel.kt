package com.arzunotch.app.features.island

import android.content.Context
import android.content.Intent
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

class IslandViewModel {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var autoHideJob: Job? = null
    private var wasCharging: Boolean = false

    private val _state = MutableStateFlow(IslandUiState())
    val state: StateFlow<IslandUiState> = _state.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        autoHideJob?.cancel()
        _state.update {
            it.copy(
                isEnabled = enabled,
                mode = if (enabled) it.mode else IslandMode.IDLE
            )
        }
    }

    fun setMode(mode: IslandMode) {
        if (mode == IslandMode.EXPANDED || mode == IslandMode.IDLE) {
            autoHideJob?.cancel()
        }
        _state.update { it.copy(mode = mode) }
    }

    fun collapse() {
        autoHideJob?.cancel()
        _state.update { it.copy(mode = IslandMode.IDLE) }
    }

    fun dismiss() {
        autoHideJob?.cancel()
        _state.update {
            it.copy(
                mode = IslandMode.IDLE,
                activeKind = IslandEventKind.NONE,
                activeTitle = "",
                activeSubtitle = "",
                activePackage = null,
                activeNotifKey = null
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
                cornerRadiusDp = 18f,
                animDurationMs = 260,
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
        key: String? = null
    ) {
        val current = _state.value
        val showBanner = current.isEnabled && current.profile != IslandProfile.GAMING
        _state.update {
            it.copy(
                mode = if (showBanner) IslandMode.COMPACT else IslandMode.IDLE,
                activeKind = IslandEventKind.NOTIFICATION,
                activeTitle = title,
                activeSubtitle = subtitle,
                activePackage = packageName,
                activeNotifKey = key
            )
        }
        if (showBanner) {
            scheduleAutoCollapse(4500L)
        }
    }

    fun onNotificationRemoved(key: String?) {
        if (key != null && key == _state.value.activeNotifKey) {
            dismiss()
        }
    }

    fun updateCharging(info: ChargingInfo?) {
        val isNowCharging = info?.isCharging == true
        val justPluggedIn = isNowCharging && !wasCharging
        wasCharging = isNowCharging

        _state.update { current ->
            when {
                !isNowCharging -> {
                    if (current.activeKind == IslandEventKind.CHARGING) {
                        current.copy(
                            chargingInfo = null,
                            activeKind = IslandEventKind.NONE,
                            mode = IslandMode.IDLE
                        )
                    } else {
                        current.copy(chargingInfo = null)
                    }
                }

                justPluggedIn && current.isEnabled && current.mode != IslandMode.EXPANDED -> {
                    current.copy(
                        chargingInfo = info,
                        activeKind = IslandEventKind.CHARGING,
                        mode = IslandMode.COMPACT
                    )
                }

                else -> current.copy(chargingInfo = info)
            }
        }

        if (justPluggedIn && _state.value.isEnabled) {
            scheduleAutoCollapse(4000L)
        }
    }

    fun openSourceApp(context: Context) {
        val targetPkg = _state.value.activePackage ?: context.packageName
        val launchIntent = context.packageManager.getLaunchIntentForPackage(targetPkg)
            ?: context.packageManager.getLaunchIntentForPackage(context.packageName)
        launchIntent?.let {
            it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                context.startActivity(it)
            } catch (_: Exception) {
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
                    current.copy(mode = IslandMode.IDLE)
                } else {
                    current
                }
            }
        }
    }
}

object IslandController {
    val viewModel = IslandViewModel()
}
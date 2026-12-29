package com.arzunotch.app.features.island

import com.arzunotch.app.core.model.ChargingInfo
import com.arzunotch.app.core.model.CutoutPreset
import com.arzunotch.app.core.model.IslandMode
import com.arzunotch.app.core.model.IslandProfile
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class IslandViewModel {
    private val _state = MutableStateFlow(IslandUiState())
    val state: StateFlow<IslandUiState> = _state.asStateFlow()

    fun setEnabled(enabled: Boolean) {
        _state.update { it.copy(isEnabled = enabled) }
    }

    fun setMode(mode: IslandMode) {
        _state.update { it.copy(mode = mode) }
    }

    fun cyclePreviewMode() {
        _state.update { current ->
            val next = when (current.mode) {
                IslandMode.IDLE -> IslandMode.COMPACT
                IslandMode.COMPACT -> IslandMode.SPLIT
                IslandMode.SPLIT -> IslandMode.EXPANDED
                IslandMode.EXPANDED -> IslandMode.IDLE
            }
            current.copy(mode = next)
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
        val defaultPreset = CutoutPreset.POCO_X6_PRO
        _state.update {
            it.copy(
                preset = defaultPreset,
                offsetXDp = defaultPreset.xDp,
                offsetYDp = defaultPreset.yDp,
                widthDp = defaultPreset.widthDp,
                heightDp = defaultPreset.heightDp,
                cornerRadiusDp = 22f,
                animDurationMs = 300,
                bgColorHex = 0xFF000000,
                isHapticEnabled = true,
                hideInLandscape = true
            )
        }
    }

    fun showNotification(title: String, subtitle: String) {
        _state.update {
            it.copy(
                mode = if (it.profile == IslandProfile.GAMING) IslandMode.IDLE else IslandMode.COMPACT,
                activeTitle = title,
                activeSubtitle = subtitle
            )
        }
    }

    fun updateCharging(info: ChargingInfo?) {
        _state.update { current ->
            val nextMode = if (info?.isCharging == true && current.mode == IslandMode.IDLE) {
                IslandMode.COMPACT
            } else {
                current.mode
            }
            current.copy(chargingInfo = info, mode = nextMode)
        }
    }

    fun clearToIdle() {
        _state.update {
            it.copy(
                mode = IslandMode.IDLE,
                activeTitle = "",
                activeSubtitle = ""
            )
        }
    }
}

object IslandController {
    val viewModel = IslandViewModel()
}
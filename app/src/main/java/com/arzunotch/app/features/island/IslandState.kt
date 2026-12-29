package com.arzunotch.app.features.island

import com.arzunotch.app.core.model.CutoutPreset
import com.arzunotch.app.core.model.IslandMode

data class IslandUiState(
    val mode: IslandMode = IslandMode.IDLE,
    val preset: CutoutPreset = CutoutPreset.POCO_X6_PRO,
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 8f,
    val isHapticEnabled: Boolean = true,
    val activeTitle: String = "",
    val activeSubtitle: String = "",
    val isScreenRecording: Boolean = false
)

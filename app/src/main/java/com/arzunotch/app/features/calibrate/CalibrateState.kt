package com.arzunotch.app.features.calibrate

import com.arzunotch.app.core.model.CutoutPreset

data class CalibrateUiState(
    val selectedPreset: CutoutPreset = CutoutPreset.POCO_X6_PRO,
    val showGridOverlay: Boolean = true,
    val refreshRateHz: Int = 120,
    val hasLinearHaptic: Boolean = true
)

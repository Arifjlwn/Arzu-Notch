package com.arzunotch.app.core.model

enum class IslandMode {
    IDLE,
    COMPACT,
    SPLIT,
    EXPANDED
}

enum class CutoutPreset(val label: String, val xDp: Float, val yDp: Float, val widthDp: Float, val heightDp: Float) {
    POCO_X6_PRO("POCO X6 Pro 5G (1220x2712)", 0f, 8f, 120f, 34f),
    AUTO_DETECT("Auto Detect (DisplayCutout API)", 0f, 6f, 118f, 34f),
    LEFT_CORNER("Sudut Kiri", -140f, 8f, 110f, 32f),
    RIGHT_CORNER("Sudut Kanan", 140f, 8f, 110f, 32f)
}

data class ChargingInfo(
    val percentage: Int = 0,
    val wattage: Int = 0,
    val temperatureCelsius: Int = 0,
    val minutesToFull: Int = 0,
    val isHyperCharge: Boolean = false
)

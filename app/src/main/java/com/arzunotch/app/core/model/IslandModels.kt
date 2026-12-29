package com.arzunotch.app.core.model

enum class IslandMode {
    IDLE,
    COMPACT,
    SPLIT,
    EXPANDED
}

enum class IslandProfile(val label: String) {
    HARIAN("Harian"),
    GAMING("Gaming"),
    FOKUS("Fokus")
}

enum class CutoutPreset(
    val label: String,
    val description: String,
    val xDp: Float,
    val yDp: Float,
    val widthDp: Float,
    val heightDp: Float
) {
    POCO_X6_PRO(
        label = "POCO X6 Pro 5G",
        description = "1220×2712 · Punch-hole tengah",
        xDp = 0f,
        yDp = 8f,
        widthDp = 120f,
        heightDp = 34f
    ),
    AUTO_DETECT(
        label = "Auto Cutout",
        description = "DisplayCutout API (Android 11+)",
        xDp = 0f,
        yDp = 6f,
        widthDp = 118f,
        heightDp = 34f
    ),
    LEFT_CORNER(
        label = "Sudut Kiri",
        description = "Kamera depan pojok kiri",
        xDp = -120f,
        yDp = 8f,
        widthDp = 110f,
        heightDp = 32f
    ),
    RIGHT_CORNER(
        label = "Sudut Kanan",
        description = "Kamera depan pojok kanan",
        xDp = 120f,
        yDp = 8f,
        widthDp = 110f,
        heightDp = 32f
    )
}

enum class IslandThemeColor(val label: String, val hex: Long) {
    AMOLED_BLACK("Hitam AMOLED", 0xFF000000),
    MIDNIGHT("Midnight Blue", 0xFF0A0F1F),
    CARBON("Carbon Dark", 0xFF14161C)
}

data class ChargingInfo(
    val isCharging: Boolean = false,
    val isFastAc: Boolean = false,
    val percentage: Int = 0,
    val temperatureCelsius: Int = 0
)
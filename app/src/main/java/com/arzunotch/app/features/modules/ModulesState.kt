package com.arzunotch.app.features.modules

data class ModuleItem(
    val id: String,
    val title: String,
    val description: String,
    val accentHex: Long,
    val isEnabled: Boolean = true
)

data class ModulesUiState(
    val items: List<ModuleItem> = listOf(
        ModuleItem("media", "Media", "Kontrol, progres, visualizer", 0xFF4ADE80, true),
        ModuleItem("call", "Telepon", "Jawab, tolak, durasi", 0xFF4ADE80, true),
        ModuleItem("notif", "Notifikasi", "Filter per aplikasi", 0xFF6EA8FF, true),
        ModuleItem("timer", "Timer & alarm", "Hitung mundur, stopwatch", 0xFFFFB257, true),
        ModuleItem("battery", "Baterai", "Charging, suhu, baterai lemah", 0xFF4ADE80, true),
        ModuleItem("nav", "Navigasi", "Belokan berikutnya", 0xFF6EA8FF, true),
        ModuleItem("device", "Perangkat", "Bluetooth TWS, hotspot", 0xFF6EA8FF, true),
        ModuleItem("privacy", "Privasi", "Indikator mic & kamera", 0xFFFFB257, true),
        ModuleItem("shortcut", "Shortcut", "Senter, screenshot, DND, clipboard", 0xFFA78BFA, true),
        ModuleItem("otp", "OTP", "Salin kode sekali ketuk", 0xFFFF6B6B, false)
    )
) {
    fun toggle(id: String): ModulesUiState {
        return copy(
            items = items.map { item ->
                if (item.id == id) item.copy(isEnabled = !item.isEnabled) else item
            }
        )
    }
}
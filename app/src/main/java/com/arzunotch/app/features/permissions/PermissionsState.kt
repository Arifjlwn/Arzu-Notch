package com.arzunotch.app.features.permissions

data class PermissionItem(
    val id: String,
    val title: String,
    val description: String,
    val isGranted: Boolean = false,
    val isHyperOsSpecific: Boolean = false
)

data class PermissionsUiState(
    val items: List<PermissionItem> = listOf(
        PermissionItem("restricted", "Setelan terbatas", "Untuk APK sideload"),
        PermissionItem("overlay", "Tampil di atas app lain", "Menggambar overlay island"),
        PermissionItem("accessibility", "Aksesibilitas", "Gestur & posisi cutout"),
        PermissionItem("notif_listener", "Akses notifikasi", "Notifikasi, media & OTP"),
        PermissionItem("hyperos_popup", "Pop-up di background (HyperOS)", "Wajib agar animasi expand mulus", isHyperOsSpecific = true),
        PermissionItem("hyperos_autostart", "Autostart & Baterai Tanpa Batasan", "Hidup terus setelah restart", isHyperOsSpecific = true)
    )
)

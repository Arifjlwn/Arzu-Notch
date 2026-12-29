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
        PermissionItem(
            id = "hyperos_popup",
            title = "Pop-up di background (HyperOS)",
            description = "Wajib agar animasi expand mulus",
            isHyperOsSpecific = true
        ),
        PermissionItem(
            id = "hyperos_autostart",
            title = "Autostart (HyperOS)",
            description = "Hidup terus setelah restart",
            isHyperOsSpecific = true
        ),
        PermissionItem(
            id = "battery",
            title = "Baterai: tanpa batasan",
            description = "Supaya service tidak dimatikan sistem",
            isHyperOsSpecific = true
        )
    )
)
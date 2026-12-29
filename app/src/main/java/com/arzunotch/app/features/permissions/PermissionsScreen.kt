package com.arzunotch.app.features.permissions

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.arzunotch.app.core.hyperos.HyperOsPermissionHelper
import com.arzunotch.app.core.theme.ArzuColors

private const val ADB_DISABLE_HEADSUP = "adb shell settings put global heads_up_notifications_enabled 0"

@Composable
fun PermissionsScreen() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val clipboard = LocalClipboardManager.current
    var state by remember { mutableStateOf(PermissionsUiState()) }

    fun refreshStatuses() {
        val overlay = HyperOsPermissionHelper.isOverlayGranted(context)
        val a11y = HyperOsPermissionHelper.isAccessibilityEnabled(context)
        val notif = HyperOsPermissionHelper.isNotificationListenerEnabled(context)
        val battery = HyperOsPermissionHelper.isIgnoringBatteryOptimizations(context)
        val restrictedUnlocked = a11y || notif

        state = state.copy(
            items = state.items.map { item ->
                when (item.id) {
                    "restricted" -> item.copy(
                        isGranted = restrictedUnlocked,
                        description = if (restrictedUnlocked) {
                            "Terbuka (Aksesibilitas/Notifikasi aktif)"
                        } else {
                            "Info aplikasi › ⋮ › Izinkan setelan terbatas"
                        }
                    )
                    "overlay" -> item.copy(isGranted = overlay)
                    "accessibility" -> item.copy(isGranted = a11y)
                    "notif_listener" -> item.copy(isGranted = notif)
                    "battery" -> item.copy(isGranted = battery)
                    "hyperos_popup" -> item.copy(description = "Cek manual (tanpa deteksi otomatis)")
                    "hyperos_autostart" -> item.copy(description = "Cek manual (tanpa deteksi otomatis)")
                    else -> item
                }
            }
        )
    }

    DisposableEffect(lifecycleOwner) {
        refreshStatuses()
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                refreshStatuses()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Setup izin",
            color = ArzuColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = "Urut dari atas. Wajib juga kunci Arzu Notch (ikon gembok) di menu Recents agar tidak ter-kill HyperOS.",
            color = ArzuColors.TextSecondary,
            fontSize = 12.sp,
            lineHeight = 17.sp
        )

        state.items.forEach { item ->
            val borderColor = when {
                item.isGranted -> ArzuColors.Success.copy(alpha = 0.45f)
                item.isHyperOsSpecific -> ArzuColors.PrimaryLight.copy(alpha = 0.4f)
                else -> ArzuColors.Border
            }
            val badgeColor = when {
                item.isGranted -> ArzuColors.Success
                item.isHyperOsSpecific -> ArzuColors.PrimaryLight
                else -> ArzuColors.Warning
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ArzuColors.Surface)
                    .border(1.dp, borderColor, RoundedCornerShape(16.dp))
                    .clickable {
                        when (item.id) {
                            "restricted" -> HyperOsPermissionHelper.openAppDetails(context)
                            "overlay" -> HyperOsPermissionHelper.openOverlayPermission(context)
                            "accessibility" -> HyperOsPermissionHelper.openAccessibilitySettings(context)
                            "notif_listener" -> HyperOsPermissionHelper.openNotificationListenerSettings(context)
                            "hyperos_popup" -> HyperOsPermissionHelper.openBackgroundPopupPermission(context)
                            "hyperos_autostart" -> HyperOsPermissionHelper.openAutoStartSettings(context)
                            "battery" -> HyperOsPermissionHelper.openBatterySettings(context)
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 11.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Text(
                        item.description,
                        color = if (item.isHyperOsSpecific && !item.isGranted) ArzuColors.PrimaryLight else ArzuColors.TextSecondary,
                        fontSize = 11.sp
                    )
                }
                Text(
                    text = if (item.isGranted) "Aktif" else "Buka",
                    color = badgeColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1017))
                .border(1.dp, ArzuColors.Warning.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .clickable {
                    clipboard.setText(AnnotatedString(ADB_DISABLE_HEADSUP))
                    Toast.makeText(context, "Perintah ADB disalin", Toast.LENGTH_SHORT).show()
                }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Matikan pop-up notif bawaan Android (ketuk salin ADB)",
                color = ArzuColors.Warning,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                text = ADB_DISABLE_HEADSUP,
                color = Color.White,
                fontSize = 11.sp
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1017))
                .border(1.dp, ArzuColors.BorderGlow, RoundedCornerShape(16.dp))
                .clickable { HyperOsPermissionHelper.openAppListForNotifications(context) }
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Matikan notifikasi mengambang per app (ketuk)",
                color = ArzuColors.PrimaryLight,
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
            Text(
                text = "Jika HyperOS tetap memunculkan banner WA/app tertentu: buka app › Notifikasi › matikan Notifikasi mengambang saja.",
                color = ArzuColors.TextSecondary,
                fontSize = 11.sp,
                lineHeight = 16.sp
            )
        }
    }
}
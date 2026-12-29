package com.arzunotch.app.features.home

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzunotch.app.BuildConfig
import com.arzunotch.app.core.model.IslandProfile
import com.arzunotch.app.core.theme.ArzuColors
import com.arzunotch.app.core.updater.AutoUpdateChecker
import com.arzunotch.app.core.updater.UpdateResult
import com.arzunotch.app.features.island.IslandController
import com.arzunotch.app.features.island.IslandOverlayView
import com.arzunotch.app.features.island.IslandUiState
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    state: IslandUiState,
    onToggleEnabled: (Boolean) -> Unit,
    onPreviewTap: () -> Unit,
    onSelectProfile: (IslandProfile) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var updateInfo by remember { mutableStateOf<UpdateResult.UpdateAvailable?>(null) }
    var isChecking by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Arzu Notch",
            color = ArzuColors.TextPrimary,
            fontSize = 24.sp,
            fontWeight = FontWeight.Bold
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ArzuColors.Surface)
                .border(1.dp, ArzuColors.Border, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Island aktif", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(
                    "POCO X6 Pro 5G · v${BuildConfig.VERSION_NAME}",
                    color = ArzuColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Switch(
                checked = state.isEnabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = ArzuColors.Primary
                )
            )
        }

        Text(
            text = "Pratinjau (terpisah dari notch asli)",
            color = ArzuColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(172.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xFF0E1017))
                .border(1.dp, ArzuColors.Border, RoundedCornerShape(18.dp))
                .padding(top = 14.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            IslandOverlayView(
                state = state.copy(mode = state.previewMode),
                onTap = onPreviewTap,
                onCollapse = onPreviewTap,
                onDismiss = onPreviewTap,
                onOpenApp = onPreviewTap
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ArzuColors.Surface)
                .border(1.dp, ArzuColors.Success.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .clickable {
                    IslandController.viewModel.showNotification(
                        title = "Tes Notifikasi",
                        subtitle = "Akan menutup otomatis dalam 4,5 detik",
                        packageName = context.packageName,
                        key = "test_notif"
                    )
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Kirim tes notif ke Notch", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("Uji popup asli & auto-hide", color = ArzuColors.TextSecondary, fontSize = 12.sp)
            }
            Text("Tes ›", color = ArzuColors.Success, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }

        Text(
            text = "Profil",
            color = ArzuColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IslandProfile.entries.forEach { profile ->
                val selected = state.profile == profile
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(22.dp))
                        .background(if (selected) ArzuColors.Primary else ArzuColors.SurfaceAlt)
                        .clickable { onSelectProfile(profile) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = profile.label,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        Text(
            text = "Gestur aktif di Notch",
            color = ArzuColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
        GestureRow("Ketuk", "Perluas / ringkas island")
        GestureRow("Ketuk luar area", "Tutup otomatis saat diperluas")
        GestureRow("Geser atas", "Sembunyikan ke mode idle")

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ArzuColors.Surface)
                .border(1.dp, ArzuColors.Primary.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                .clickable(enabled = !isChecking) {
                    isChecking = true
                    scope.launch {
                        when (val res = AutoUpdateChecker.checkLatestUpdate()) {
                            is UpdateResult.UpdateAvailable -> updateInfo = res
                            UpdateResult.NoUpdate -> Toast.makeText(
                                context,
                                "Arzu Notch sudah versi terbaru (v${BuildConfig.VERSION_NAME})",
                                Toast.LENGTH_SHORT
                            ).show()

                            is UpdateResult.Error -> Toast.makeText(
                                context,
                                "Cek update gagal: ${res.message}",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                        isChecking = false
                    }
                }
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Cek update GitHub", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text(
                    text = if (isChecking) "Memeriksa rilis terbaru..." else "Auto-update dari Releases",
                    color = ArzuColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Text("Cek ›", color = ArzuColors.PrimaryLight, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
    }

    updateInfo?.let { info ->
        AlertDialog(
            onDismissRequest = { updateInfo = null },
            title = { Text("Update v${info.version} tersedia") },
            text = { Text("Versi baru Arzu Notch tersedia di GitHub Releases. Unduh dan pasang sekarang?") },
            confirmButton = {
                TextButton(onClick = {
                    updateInfo = null
                    val url = info.downloadUrl
                    if (url != null) {
                        scope.launch {
                            val result = AutoUpdateChecker.downloadAndInstall(context, url)
                            result.onFailure {
                                Toast.makeText(context, it.message ?: "Gagal install", Toast.LENGTH_SHORT).show()
                            }
                        }
                    } else {
                        Toast.makeText(context, "APK tidak ditemukan di release", Toast.LENGTH_SHORT).show()
                    }
                }) {
                    Text("Update")
                }
            },
            dismissButton = {
                TextButton(onClick = { updateInfo = null }) {
                    Text("Nanti")
                }
            }
        )
    }
}

@Composable
private fun GestureRow(title: String, desc: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ArzuColors.Surface)
            .border(1.dp, ArzuColors.Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
            Text(desc, color = ArzuColors.TextSecondary, fontSize = 12.sp)
        }
        Text("›", color = ArzuColors.TextSecondary, fontSize = 20.sp)
    }
}
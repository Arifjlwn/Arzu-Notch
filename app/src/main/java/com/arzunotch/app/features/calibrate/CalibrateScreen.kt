package com.arzunotch.app.features.calibrate

import android.content.Context
import android.os.Build
import android.view.WindowManager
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzunotch.app.core.hyperos.HyperOsPermissionHelper
import com.arzunotch.app.core.model.CutoutPreset
import com.arzunotch.app.core.theme.ArzuColors
import com.arzunotch.app.features.island.IslandUiState

@Composable
fun CalibrateScreen(
    islandState: IslandUiState,
    onSelectPreset: (CutoutPreset) -> Unit,
    onTestHaptic: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val metrics = context.resources.displayMetrics
    val refreshRate = remember { getScreenRefreshRate(context) }
    val overlayReady = remember { HyperOsPermissionHelper.isOverlayGranted(context) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "‹ Kembali",
                color = ArzuColors.PrimaryLight,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable { onBack() }
            )
            Text(
                text = "Kalibrasi Layar",
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold
            )
            Box(modifier = Modifier.width(60.dp))
        }

        // Visual Grid Area
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(126.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0E1017))
                .border(1.dp, ArzuColors.BorderGlow, RoundedCornerShape(20.dp))
                .padding(top = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .width(islandState.widthDp.dp)
                    .height(islandState.heightDp.dp)
                    .clip(RoundedCornerShape(islandState.cornerRadiusDp.dp))
                    .background(Color.Black)
                    .border(2.dp, ArzuColors.PrimaryLight, RoundedCornerShape(islandState.cornerRadiusDp.dp)),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF1B1E28))
                        .border(1.dp, ArzuColors.Success, CircleShape)
                )
            }
            Text(
                text = "${metrics.widthPixels} × ${metrics.heightPixels} px · ${islandState.preset.label}",
                color = ArzuColors.PrimaryLight,
                fontSize = 11.sp,
                modifier = Modifier.padding(top = 24.dp)
            )
        }

        Text(
            text = "Preset Perangkat",
            color = ArzuColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )

        CutoutPreset.entries.forEach { preset ->
            val selected = islandState.preset == preset
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(ArzuColors.Surface)
                    .border(1.dp, if (selected) ArzuColors.Primary else ArzuColors.Border, RoundedCornerShape(16.dp))
                    .clickable { onSelectPreset(preset) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(preset.label, color = Color.White, fontWeight = FontWeight.SemiBold)
                    Text(
                        preset.description,
                        color = if (selected) ArzuColors.PrimaryLight else ArzuColors.TextSecondary,
                        fontSize = 12.sp
                    )
                }
                Text(
                    text = if (selected) "Dipakai" else "Pilih",
                    color = if (selected) ArzuColors.Success else ArzuColors.TextSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        Text(
            text = "Diagnostik Hardware",
            color = ArzuColors.TextSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ArzuColors.Surface)
                .border(1.dp, ArzuColors.Border, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            DiagRow("Refresh Rate Layar", "$refreshRate Hz", ArzuColors.Success)
            DiagRow("Resolusi Fisik", "${metrics.widthPixels} × ${metrics.heightPixels}", ArzuColors.PrimaryLight)
            DiagRow(
                "Status Overlay",
                if (overlayReady) "Siap" else "Belum diizinkan",
                if (overlayReady) ArzuColors.Success else ArzuColors.Warning
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(ArzuColors.SurfaceAlt)
                    .clickable { onTestHaptic() },
                contentAlignment = Alignment.Center
            ) {
                Text("Tes Getar", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(ArzuColors.Primary)
                    .clickable {
                        Toast.makeText(context, "Preset ${islandState.preset.label} disimpan", Toast.LENGTH_SHORT).show()
                        onBack()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Simpan Preset", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun DiagRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, color = ArzuColors.TextSecondary, fontSize = 12.sp)
        Text(value, color = valueColor, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}

private fun getScreenRefreshRate(context: Context): Int {
    return try {
        val rate = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            context.display?.refreshRate
        } else {
            @Suppress("DEPRECATION")
            (context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager)?.defaultDisplay?.refreshRate
        }
        rate?.toInt() ?: 60
    } catch (_: Exception) {
        60
    }
}
package com.arzunotch.app.features.style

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzunotch.app.core.model.CutoutPreset
import com.arzunotch.app.core.model.IslandThemeColor
import com.arzunotch.app.core.theme.ArzuColors
import com.arzunotch.app.features.island.IslandUiState
import kotlin.math.roundToInt

@Composable
fun StyleScreen(
    state: IslandUiState,
    onOpenCalibrate: () -> Unit,
    onApplyPreset: (CutoutPreset) -> Unit,
    onUpdateOffsetX: (Float) -> Unit,
    onUpdateOffsetY: (Float) -> Unit,
    onUpdateWidth: (Float) -> Unit,
    onUpdateHeight: (Float) -> Unit,
    onUpdateRadius: (Float) -> Unit,
    onUpdateDuration: (Int) -> Unit,
    onSelectBgColor: (Long) -> Unit,
    onToggleHaptic: (Boolean) -> Unit,
    onToggleLandscape: (Boolean) -> Unit,
    onToggleReplaceStatusBar: (Boolean) -> Unit,
    onReset: () -> Unit
) {
    val context = LocalContext.current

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
                text = "Tampilan",
                color = ArzuColors.TextPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArzuColors.PrimaryLight.copy(alpha = 0.14f))
                    .border(1.dp, ArzuColors.PrimaryLight.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                    .clickable { onOpenCalibrate() }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "Kalibrasi Grid",
                    color = ArzuColors.PrimaryLight,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        ToggleCard(
            title = "Ganti status bar bawaan",
            subtitle = "Clean Bar AMOLED (geser bawah kiri: Notif, kanan: Control Center)",
            checked = state.replaceStatusBar,
            onCheckedChange = onToggleReplaceStatusBar
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(CutoutPreset.POCO_X6_PRO, CutoutPreset.AUTO_DETECT, CutoutPreset.LEFT_CORNER).forEach { preset ->
                val selected = state.preset == preset
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) ArzuColors.Primary else ArzuColors.Surface)
                        .border(1.dp, if (selected) ArzuColors.Primary else ArzuColors.Border, RoundedCornerShape(14.dp))
                        .clickable { onApplyPreset(preset) },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (preset == CutoutPreset.POCO_X6_PRO) "POCO X6 Pro" else preset.label,
                        color = if (selected) Color.White else ArzuColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }

        SliderCard("Posisi horizontal (X)", "${state.offsetXDp.roundToInt()} dp", state.offsetXDp, -160f..160f, onUpdateOffsetX)
        SliderCard("Posisi vertikal (Y)", "${state.offsetYDp.roundToInt()} dp", state.offsetYDp, 0f..60f, onUpdateOffsetY)
        SliderCard("Lebar", "${state.widthDp.roundToInt()} dp", state.widthDp, 80f..220f, onUpdateWidth)
        SliderCard("Tinggi", "${state.heightDp.roundToInt()} dp", state.heightDp, 28f..48f, onUpdateHeight)
        SliderCard("Radius sudut", "${state.cornerRadiusDp.roundToInt()} dp", state.cornerRadiusDp, 14f..32f, onUpdateRadius)
        SliderCard(
            "Kecepatan animasi",
            "${state.animDurationMs} ms",
            state.animDurationMs.toFloat(),
            120f..600f
        ) { onUpdateDuration(it.roundToInt()) }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(ArzuColors.Surface)
                .border(1.dp, ArzuColors.Border, RoundedCornerShape(16.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("Warna latar", color = Color.White, fontWeight = FontWeight.SemiBold)
                Text("Ketuk swatch untuk ganti", color = ArzuColors.TextSecondary, fontSize = 12.sp)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                IslandThemeColor.entries.forEach { theme ->
                    val selected = state.bgColorHex == theme.hex
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(9.dp))
                            .background(Color(theme.hex))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) ArzuColors.PrimaryLight else ArzuColors.Border,
                                shape = RoundedCornerShape(9.dp)
                            )
                            .clickable { onSelectBgColor(theme.hex) }
                    )
                }
            }
        }

        ToggleCard(
            title = "Haptic Engine Sync",
            subtitle = "Getar halus linear motor saat morph",
            checked = state.isHapticEnabled,
            onCheckedChange = onToggleHaptic
        )

        ToggleCard(
            title = "Sembunyi saat landscape",
            subtitle = "Otomatis saat game dan video",
            checked = state.hideInLandscape,
            onCheckedChange = onToggleLandscape
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(ArzuColors.SurfaceAlt)
                    .clickable {
                        onReset()
                        Toast.makeText(context, "Direset ke default POCO X6 Pro", Toast.LENGTH_SHORT).show()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Reset", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(ArzuColors.Primary)
                    .clickable {
                        Toast.makeText(context, "Tersimpan otomatis ke memori", Toast.LENGTH_SHORT).show()
                    },
                contentAlignment = Alignment.Center
            ) {
                Text("Simpan", color = Color.White, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SliderCard(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ArzuColors.Surface)
            .border(1.dp, ArzuColors.Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = Color.White, fontSize = 13.sp)
            Text(valueText, color = ArzuColors.TextSecondary, fontSize = 12.sp)
        }
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = ArzuColors.PrimaryLight,
                activeTrackColor = ArzuColors.PrimaryLight,
                inactiveTrackColor = Color(0xFF2A2E3A)
            )
        )
    }
}

@Composable
private fun ToggleCard(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(ArzuColors.Surface)
            .border(1.dp, ArzuColors.Border, RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Text(subtitle, color = ArzuColors.TextSecondary, fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = ArzuColors.Primary
            )
        )
    }
}
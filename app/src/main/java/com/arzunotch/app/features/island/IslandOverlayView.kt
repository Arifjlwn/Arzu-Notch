package com.arzunotch.app.features.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzunotch.app.core.model.IslandMode
import com.arzunotch.app.core.theme.ArzuColors

@Composable
fun IslandOverlayView(
    state: IslandUiState,
    onTap: () -> Unit,
    onCollapse: () -> Unit = {},
    onDismiss: () -> Unit = {},
    onOpenApp: () -> Unit = {},
    onSwipeUp: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!state.isEnabled) return

    val morphSpring = spring<Dp>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    val targetWidth = when (state.mode) {
        IslandMode.IDLE -> state.widthDp.dp
        IslandMode.COMPACT -> 224.dp
        IslandMode.SPLIT -> 268.dp
        IslandMode.EXPANDED -> 344.dp
    }

    val targetHeight = when (state.mode) {
        IslandMode.IDLE -> state.heightDp.dp
        IslandMode.COMPACT, IslandMode.SPLIT -> 36.dp
        IslandMode.EXPANDED -> 144.dp
    }

    val targetRadius = when (state.mode) {
        IslandMode.EXPANDED -> 28.dp
        else -> state.cornerRadiusDp.dp
    }

    val width by animateDpAsState(targetWidth, morphSpring, label = "island_w")
    val height by animateDpAsState(targetHeight, morphSpring, label = "island_h")
    val radius by animateDpAsState(targetRadius, morphSpring, label = "island_r")

    val borderColor = when {
        state.mode == IslandMode.IDLE -> Color(0xFF232838)
        state.isScreenRecording -> ArzuColors.Danger.copy(alpha = 0.65f)
        state.activeKind == IslandEventKind.CHARGING -> ArzuColors.Success.copy(alpha = 0.65f)
        else -> ArzuColors.BorderGlow
    }

    Box(
        modifier = modifier
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(Color(state.bgColorHex))
            .border(1.dp, borderColor, RoundedCornerShape(radius))
            .pointerInput(Unit) {
                var triggered = false
                detectVerticalDragGestures(
                    onDragStart = { triggered = false },
                    onDragEnd = { triggered = false },
                    onDragCancel = { triggered = false },
                    onVerticalDrag = { _, dragAmount ->
                        if (!triggered && dragAmount < -18f) {
                            triggered = true
                            onSwipeUp()
                        }
                    }
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
            .padding(
                horizontal = if (state.mode == IslandMode.EXPANDED) 14.dp else 12.dp,
                vertical = if (state.mode == IslandMode.EXPANDED) 10.dp else 4.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = state.mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "island_content"
        ) { mode ->
            when (mode) {
                IslandMode.IDLE -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.size(6.dp))
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF141822))
                        )
                        if (state.chargingInfo?.isCharging == true) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(ArzuColors.Success)
                            )
                        } else {
                            Box(modifier = Modifier.size(6.dp))
                        }
                    }
                }

                IslandMode.COMPACT -> {
                    val charge = state.chargingInfo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        when {
                            state.isScreenRecording -> {
                                Text("● REC", color = ArzuColors.Danger, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text(state.recordingTime, color = Color.White, fontSize = 11.sp)
                            }

                            state.activeKind == IslandEventKind.NOTIFICATION && state.activeTitle.isNotBlank() -> {
                                Text(
                                    text = state.activeTitle,
                                    color = ArzuColors.PrimaryLight,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "●",
                                    color = ArzuColors.PrimaryLight,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }

                            state.activeKind == IslandEventKind.CHARGING && charge?.isCharging == true -> {
                                Text(
                                    text = if (charge.isFastAc) "⚡ Mengisi" else "Mengisi",
                                    color = ArzuColors.Success,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${charge.percentage}%",
                                    color = ArzuColors.Success,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            else -> {
                                Text(
                                    text = "Arzu Notch",
                                    color = ArzuColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text("•", color = ArzuColors.Success, fontSize = 12.sp)
                            }
                        }
                    }
                }

                IslandMode.SPLIT -> {
                    val leftText = state.activeTitle.ifBlank { "Siap" }
                    val rightText = if (state.chargingInfo?.isCharging == true) {
                        "${state.chargingInfo.percentage}%"
                    } else {
                        state.profile.label
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = leftText,
                            color = ArzuColors.PrimaryLight,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 8.dp)
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1B1E28))
                        )
                        Text(
                            text = rightText,
                            color = ArzuColors.Success,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IslandMode.EXPANDED -> {
                    val charge = state.chargingInfo
                    val isChargingView = state.activeKind == IslandEventKind.CHARGING ||
                            (state.activeKind == IslandEventKind.NONE && charge?.isCharging == true)

                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        isChargingView -> "Mengisi Daya"
                                        state.activeTitle.isNotBlank() -> state.activeTitle
                                        else -> "Arzu Notch"
                                    },
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        isChargingView && charge != null ->
                                            "Baterai ${charge.percentage}% · Suhu ${charge.temperatureCelsius}°C"

                                        state.activeSubtitle.isNotBlank() -> state.activeSubtitle
                                        else -> "Profil ${state.profile.label} · Geser atas untuk tutup"
                                    },
                                    color = ArzuColors.TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .padding(start = 8.dp)
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(ArzuColors.SurfaceAlt)
                                    .clickable { onCollapse() },
                                contentAlignment = Alignment.Center
                            ) {
                                Text("✕", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        if (isChargingView && charge != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFF2A2E3A))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((charge.percentage / 100f).coerceIn(0f, 1f))
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(ArzuColors.Success)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IslandActionPill(
                                label = "Buka",
                                bgColor = ArzuColors.Primary,
                                modifier = Modifier.weight(1f),
                                onClick = onOpenApp
                            )
                            IslandActionPill(
                                label = "Hapus",
                                bgColor = ArzuColors.SurfaceAlt,
                                modifier = Modifier.weight(1f),
                                onClick = onDismiss
                            )
                            IslandActionPill(
                                label = "Tutup",
                                bgColor = ArzuColors.SurfaceAlt,
                                modifier = Modifier.weight(1f),
                                onClick = onCollapse
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IslandActionPill(
    label: String,
    bgColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(34.dp)
            .clip(RoundedCornerShape(17.dp))
            .background(bgColor)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}
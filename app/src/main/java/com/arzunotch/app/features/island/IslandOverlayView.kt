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
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
    modifier: Modifier = Modifier
) {
    if (!state.isEnabled) return

    val morphSpring = spring<Dp>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val targetWidth = when (state.mode) {
        IslandMode.IDLE -> state.widthDp.dp
        IslandMode.COMPACT -> 244.dp
        IslandMode.SPLIT -> 290.dp
        IslandMode.EXPANDED -> 354.dp
    }

    val targetHeight = when (state.mode) {
        IslandMode.IDLE -> state.heightDp.dp
        IslandMode.COMPACT, IslandMode.SPLIT -> 38.dp
        IslandMode.EXPANDED -> 114.dp
    }

    val targetRadius = when (state.mode) {
        IslandMode.EXPANDED -> 30.dp
        else -> state.cornerRadiusDp.dp
    }

    val width by animateDpAsState(targetWidth, morphSpring, label = "island_w")
    val height by animateDpAsState(targetHeight, morphSpring, label = "island_h")
    val radius by animateDpAsState(targetRadius, morphSpring, label = "island_r")

    val borderColor = when {
        state.isScreenRecording -> ArzuColors.Danger.copy(alpha = 0.6f)
        state.chargingInfo?.isCharging == true -> ArzuColors.Success.copy(alpha = 0.6f)
        state.mode == IslandMode.IDLE -> Color(0xFF1F2433)
        else -> ArzuColors.BorderGlow
    }

    Box(
        modifier = modifier
            .offset(x = state.offsetXDp.dp, y = state.offsetYDp.dp)
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(Color(state.bgColorHex))
            .border(1.dp, borderColor, RoundedCornerShape(radius))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
            .padding(horizontal = 14.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        AnimatedContent(
            targetState = state.mode,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "island_content"
        ) { mode ->
            when (mode) {
                IslandMode.IDLE -> {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF12141C))
                    )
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
                                Text(
                                    text = "● REC",
                                    color = ArzuColors.Danger,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.recordingTime,
                                    color = Color.White,
                                    fontSize = 12.sp
                                )
                            }

                            charge?.isCharging == true -> {
                                Text(
                                    text = if (charge.isFastAc) "⚡ Mengisi" else "Mengisi",
                                    color = ArzuColors.Success,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${charge.percentage}%",
                                    color = ArzuColors.Success,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            else -> {
                                Text(
                                    text = state.activeTitle.ifEmpty { "♪ Arzu Notch" },
                                    color = ArzuColors.Success,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = "▮▮▮",
                                    color = ArzuColors.Success,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                }

                IslandMode.SPLIT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "♪ Musik",
                            color = ArzuColors.Success,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1B1E28))
                        )
                        Text(
                            text = if (state.chargingInfo?.isCharging == true) {
                                "${state.chargingInfo.percentage}%"
                            } else {
                                "04:59"
                            },
                            color = ArzuColors.Warning,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                IslandMode.EXPANDED -> {
                    val charge = state.chargingInfo
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = when {
                                        charge?.isCharging == true -> "Mengisi Daya"
                                        state.activeTitle.isNotBlank() -> state.activeTitle
                                        else -> "Arzu Notch Aktif"
                                    },
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = when {
                                        charge?.isCharging == true -> "${charge.percentage}% · ${charge.temperatureCelsius}°C"
                                        state.activeSubtitle.isNotBlank() -> state.activeSubtitle
                                        else -> "POCO X6 Pro 5G · Profil ${state.profile.label}"
                                    },
                                    color = ArzuColors.TextSecondary,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = if (charge?.isCharging == true) "${charge.percentage}%" else "●",
                                color = ArzuColors.Success,
                                fontSize = if (charge?.isCharging == true) 20.sp else 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        val progress = if (charge?.isCharging == true) {
                            (charge.percentage / 100f).coerceIn(0f, 1f)
                        } else {
                            0.55f
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF2A2E3A))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(progress)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (charge?.isCharging == true) ArzuColors.Success
                                        else ArzuColors.Primary
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}
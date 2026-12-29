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
import androidx.compose.foundation.layout.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzunotch.app.core.model.IslandMode

@Composable
fun IslandOverlayView(
    state: IslandUiState,
    onTap: () -> Unit,
    modifier: Modifier = Modifier
) {
    val morphSpring = spring<androidx.compose.ui.unit.Dp>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow
    )

    val targetWidth = when (state.mode) {
        IslandMode.IDLE -> state.preset.widthDp.dp
        IslandMode.COMPACT -> 240.dp
        IslandMode.SPLIT -> 290.dp
        IslandMode.EXPANDED -> 358.dp
    }

    val targetHeight = when (state.mode) {
        IslandMode.IDLE -> state.preset.heightDp.dp
        IslandMode.COMPACT, IslandMode.SPLIT -> 38.dp
        IslandMode.EXPANDED -> 112.dp
    }

    val targetRadius = when (state.mode) {
        IslandMode.EXPANDED -> 30.dp
        else -> 22.dp
    }

    val width by animateDpAsState(targetWidth, morphSpring, label = "island_w")
    val height by animateDpAsState(targetHeight, morphSpring, label = "island_h")
    val radius by animateDpAsState(targetRadius, morphSpring, label = "island_r")

    Box(
        modifier = modifier
            .offset(x = state.offsetXDp.dp, y = state.offsetYDp.dp)
            .width(width)
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(Color.Black)
            .border(
                width = 1.dp,
                color = if (state.mode == IslandMode.IDLE) Color(0xFF1F2433) else Color(0xFF3B4666),
                shape = RoundedCornerShape(radius)
            )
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.activeTitle.ifEmpty { "♪ Arzu Notch" },
                            color = Color(0xFF4ADE80),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            text = "▮▮▮",
                            color = Color(0xFF4ADE80),
                            fontSize = 11.sp
                        )
                    }
                }

                IslandMode.SPLIT -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("♪ Musik", color = Color(0xFF4ADE80), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        Text("04:59", color = Color(0xFFFFB257), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                IslandMode.EXPANDED -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = state.activeTitle.ifEmpty { "Arzu Notch Aktif" },
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = state.activeSubtitle.ifEmpty { "POCO X6 Pro 5G · 120Hz" },
                                    color = Color(0xFF9AA3B5),
                                    fontSize = 12.sp
                                )
                            }
                            Text("●", color = Color(0xFF4ADE80), fontSize = 14.sp)
                        }

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(Color(0xFF2A2E3A))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(Color(0xFF2F6FE0))
                            )
                        }
                    }
                }
            }
        }
    }
}

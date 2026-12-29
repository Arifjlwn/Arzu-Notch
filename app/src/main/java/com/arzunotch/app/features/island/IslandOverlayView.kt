package com.arzunotch.app.features.island

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzunotch.app.core.model.IslandMode
import com.arzunotch.app.core.theme.ArzuColors
import java.util.Locale

@Composable
fun IslandOverlayView(
    state: IslandUiState,
    onTap: () -> Unit,
    onCollapse: () -> Unit = {},
    onDismiss: () -> Unit = {},
    onOpenApp: () -> Unit = {},
    onSwipeUp: () -> Unit = {},
    onMediaPlayPause: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onMediaPrev: () -> Unit = {},
    onMediaSeek: (Long) -> Unit = {},
    onActionClick: (IslandActionItem) -> Unit = {},
    onSendReply: (String) -> Unit = {},
    onCancelReply: () -> Unit = {},
    showStatusBarStrip: Boolean = false,
    onOpenNotifications: () -> Unit = {},
    onOpenQuickSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    if (!state.isEnabled) return

    val barBg = Color(state.bgColorHex)
    val stripHeight = state.statusBarHeightDp.coerceIn(36f, 54f).dp

    if (showStatusBarStrip) {
        Box(
            modifier = modifier.fillMaxWidth(),
            contentAlignment = Alignment.TopCenter
        ) {
            // AMOLED Clean Top Bar yang menutup status bar bawaan HyperOS
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(stripHeight)
                    .background(barBg),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Area kiri: Jam + swipe down buka Notifikasi
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(stripHeight)
                        .pointerInput(Unit) {
                            var fired = false
                            detectVerticalDragGestures(
                                onDragStart = { fired = false },
                                onDragEnd = { fired = false },
                                onDragCancel = { fired = false },
                                onVerticalDrag = { _, drag ->
                                    if (!fired && drag > 18f) {
                                        fired = true
                                        onOpenNotifications()
                                    }
                                }
                            )
                        }
                        .padding(start = 16.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    AnimatedVisibility(
                        visible = state.mode != IslandMode.EXPANDED,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(100))
                    ) {
                        Text(
                            text = state.clockText.ifBlank { "--:--" },
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                // Ruang tengah khusus Dynamic Island / punch-hole
                Spacer(modifier = Modifier.width(120.dp))

                // Area kanan: Baterai % + swipe down buka Control Center
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(stripHeight)
                        .pointerInput(Unit) {
                            var fired = false
                            detectVerticalDragGestures(
                                onDragStart = { fired = false },
                                onDragEnd = { fired = false },
                                onDragCancel = { fired = false },
                                onVerticalDrag = { _, drag ->
                                    if (!fired && drag > 18f) {
                                        fired = true
                                        onOpenQuickSettings()
                                    }
                                }
                            )
                        }
                        .padding(end = 16.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    AnimatedVisibility(
                        visible = state.mode != IslandMode.EXPANDED,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(100))
                    ) {
                        val isCharging = state.chargingInfo?.isCharging == true
                        val batColor = when {
                            isCharging -> ArzuColors.Success
                            state.batteryPercent <= 15 -> ArzuColors.Danger
                            else -> Color.White
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            if (isCharging) {
                                BoltIcon(color = ArzuColors.Success, size = 11.dp)
                            }
                            Text(
                                text = "${state.batteryPercent}%",
                                color = batColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            MiniBatteryIcon(
                                percent = state.batteryPercent,
                                color = batColor
                            )
                        }
                    }
                }
            }

            // Pill Dynamic Island mengambang presisi di tengah strip
            IslandPillCore(
                state = state,
                showStatusBarStrip = true,
                stripHeight = stripHeight,
                onTap = onTap,
                onCollapse = onCollapse,
                onDismiss = onDismiss,
                onOpenApp = onOpenApp,
                onSwipeUp = onSwipeUp,
                onMediaPlayPause = onMediaPlayPause,
                onMediaNext = onMediaNext,
                onMediaPrev = onMediaPrev,
                onMediaSeek = onMediaSeek,
                onActionClick = onActionClick,
                onSendReply = onSendReply,
                onCancelReply = onCancelReply,
                modifier = Modifier.padding(
                    top = if (state.mode == IslandMode.EXPANDED) 4.dp else 0.dp
                )
            )
        }
    } else {
        IslandPillCore(
            state = state,
            showStatusBarStrip = false,
            stripHeight = stripHeight,
            onTap = onTap,
            onCollapse = onCollapse,
            onDismiss = onDismiss,
            onOpenApp = onOpenApp,
            onSwipeUp = onSwipeUp,
            onMediaPlayPause = onMediaPlayPause,
            onMediaNext = onMediaNext,
            onMediaPrev = onMediaPrev,
            onMediaSeek = onMediaSeek,
            onActionClick = onActionClick,
            onSendReply = onSendReply,
            onCancelReply = onCancelReply,
            modifier = modifier
        )
    }
}

@Composable
private fun IslandPillCore(
    state: IslandUiState,
    showStatusBarStrip: Boolean,
    stripHeight: Dp,
    onTap: () -> Unit,
    onCollapse: () -> Unit,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onSwipeUp: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaSeek: (Long) -> Unit,
    onActionClick: (IslandActionItem) -> Unit,
    onSendReply: (String) -> Unit,
    onCancelReply: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeAccentHex = when (state.activeKind) {
        IslandEventKind.MEDIA -> state.mediaInfo?.accentColorHex ?: 0xFF4ADE80
        IslandEventKind.CHARGING -> 0xFF4ADE80
        IslandEventKind.RECORDING -> 0xFFFF6B6B
        IslandEventKind.NOTIFICATION -> state.accentColorHex
        IslandEventKind.NONE -> state.mediaInfo?.accentColorHex ?: 0xFF6EA8FF
    }

    val accentColor by animateColorAsState(
        targetValue = Color(activeAccentHex),
        animationSpec = tween(300),
        label = "accent_color"
    )

    val isExpanding = state.mode == IslandMode.EXPANDED
    val morphSpring = spring<Dp>(
        dampingRatio = if (isExpanding) 0.72f else 0.82f,
        stiffness = if (isExpanding) 360f else 440f
    )

    val compactNotifWidth = if (showStatusBarStrip) 220.dp else 238.dp
    val compactMediaWidth = if (showStatusBarStrip) 168.dp else 186.dp
    val targetWidth = when (state.mode) {
        IslandMode.IDLE -> state.widthDp.coerceAtLeast(96f).dp
        IslandMode.COMPACT -> if (state.activeKind == IslandEventKind.MEDIA) compactMediaWidth else compactNotifWidth
        IslandMode.SPLIT -> if (showStatusBarStrip) 156.dp else 178.dp
        IslandMode.EXPANDED -> 352.dp
    }

    val pillHeight = state.heightDp.coerceIn(30f, 40f).dp
    val targetRadius = when (state.mode) {
        IslandMode.EXPANDED -> 32.dp
        else -> (state.cornerRadiusDp.coerceAtLeast(17f)).dp
    }

    val width by animateDpAsState(targetWidth, morphSpring, label = "island_w")
    val radius by animateDpAsState(targetRadius, morphSpring, label = "island_r")

    val borderColor by animateColorAsState(
        targetValue = when (state.mode) {
            IslandMode.IDLE -> Color.Transparent
            IslandMode.EXPANDED -> accentColor.copy(alpha = 0.30f)
            else -> accentColor.copy(alpha = 0.24f)
        },
        animationSpec = tween(240),
        label = "border_color"
    )

    val pillShape = RoundedCornerShape(radius)
    val baseBg = Color(state.bgColorHex)
    val gradientBg = if (state.mode == IslandMode.EXPANDED) {
        Brush.verticalGradient(
            colors = listOf(
                baseBg,
                accentColor.copy(alpha = 0.16f),
                baseBg.copy(alpha = 0.98f)
            )
        )
    } else {
        Brush.verticalGradient(colors = listOf(baseBg, baseBg))
    }

    val hasValidMedia = state.mediaInfo?.title?.isNotBlank() == true
    val expandedTopPad = if (showStatusBarStrip) (stripHeight - 10.dp).coerceAtLeast(24.dp) else 16.dp

    Row(
        modifier = modifier
            .height(if (state.mode == IslandMode.EXPANDED) Dp.Unspecified else stripHeight)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .width(width)
                .animateContentSize(
                    animationSpec = spring<IntSize>(
                        dampingRatio = if (isExpanding) 0.74f else 0.84f,
                        stiffness = 380f
                    )
                )
                .clip(pillShape)
                .background(gradientBg)
                .border(0.75.dp, borderColor, pillShape)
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
                    start = if (state.mode == IslandMode.EXPANDED) 16.dp else 10.dp,
                    end = if (state.mode == IslandMode.EXPANDED) 16.dp else 10.dp,
                    top = if (state.mode == IslandMode.EXPANDED) expandedTopPad else 0.dp,
                    bottom = if (state.mode == IslandMode.EXPANDED) 14.dp else 0.dp
                ),
            contentAlignment = Alignment.Center
        ) {
            AnimatedContent(
                targetState = state.mode,
                transitionSpec = {
                    (fadeIn(tween(180, delayMillis = 30)) + scaleIn(
                        initialScale = 0.90f,
                        animationSpec = spring(0.78f, 400f)
                    )) togetherWith (fadeOut(tween(100)) + scaleOut(targetScale = 0.92f))
                },
                label = "island_content"
            ) { mode ->
                when (mode) {
                    IslandMode.IDLE -> IdleContent(state, pillHeight)
                    IslandMode.COMPACT -> CompactContent(state, accentColor, pillHeight)
                    IslandMode.SPLIT -> {
                        if (hasValidMedia) {
                            CompactContent(
                                state = state.copy(activeKind = IslandEventKind.MEDIA),
                                accentColor = Color(state.mediaInfo?.accentColorHex ?: 0xFF4ADE80),
                                heightDp = pillHeight
                            )
                        } else {
                            CompactContent(state, accentColor, pillHeight)
                        }
                    }
                    IslandMode.EXPANDED -> ExpandedContent(
                        state = state,
                        accentColor = accentColor,
                        onCollapse = onCollapse,
                        onDismiss = onDismiss,
                        onOpenApp = onOpenApp,
                        onMediaPlayPause = onMediaPlayPause,
                        onMediaNext = onMediaNext,
                        onMediaPrev = onMediaPrev,
                        onMediaSeek = onMediaSeek,
                        onActionClick = onActionClick,
                        onSendReply = onSendReply,
                        onCancelReply = onCancelReply
                    )
                }
            }
        }

        if (state.mode == IslandMode.SPLIT) {
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .size(pillHeight - 2.dp)
                    .clip(CircleShape)
                    .background(baseBg)
                    .border(0.75.dp, Color(state.accentColorHex).copy(alpha = 0.35f), CircleShape)
                    .clickable { onTap() },
                contentAlignment = Alignment.Center
            ) {
                val secondaryIcon = state.largeIcon ?: state.appIcon
                when {
                    state.activeKind == IslandEventKind.CHARGING && state.chargingInfo != null -> {
                        BoltIcon(color = ArzuColors.Success, size = 13.dp)
                    }
                    secondaryIcon != null -> {
                        Image(
                            bitmap = secondaryIcon.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                    else -> {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(Color(state.accentColorHex))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun IdleContent(state: IslandUiState, heightDp: Dp) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Spacer(modifier = Modifier.size(6.dp))
        Box(
            modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(Color(0xFF0A0C12))
        )
        if (state.chargingInfo?.isCharging == true) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(ArzuColors.Success)
            )
        } else {
            Spacer(modifier = Modifier.size(6.dp))
        }
    }
}

@Composable
private fun CompactContent(
    state: IslandUiState,
    accentColor: Color,
    heightDp: Dp
) {
    // Layout dua sisi (kiri & kanan kamera) biar teks tidak ketutup lubang punch-hole
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(heightDp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when (state.activeKind) {
            IslandEventKind.MEDIA -> {
                val art = state.mediaInfo?.albumArt
                if (art != null) {
                    Image(
                        bitmap = art.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(6.dp)),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                WaveformBars(
                    color = accentColor,
                    isAnimating = state.mediaInfo?.isPlaying == true
                )
            }

            IslandEventKind.CHARGING -> {
                val charge = state.chargingInfo
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BoltIcon(color = ArzuColors.Success, size = 13.dp)
                    Text(
                        text = if (charge?.isFastAc == true) "Fast" else "Cas",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                Text(
                    text = "${charge?.percentage ?: state.batteryPercent}%",
                    color = ArzuColors.Success,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            IslandEventKind.NOTIFICATION -> {
                val icon = state.largeIcon ?: state.appIcon
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (icon != null) {
                        Image(
                            bitmap = icon.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(18.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.25f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(accentColor)
                            )
                        }
                    }
                    Text(
                        text = state.activeTitle.ifBlank { "Notif" },
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Ruang aman kamera depan
                Spacer(modifier = Modifier.width(24.dp))

                Box(
                    modifier = Modifier.widthIn(min = 24.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    if (state.badgeCount.isNotBlank()) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(accentColor.copy(alpha = 0.22f))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = state.badgeCount,
                                color = accentColor,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                    }
                }
            }

            else -> {
                Spacer(modifier = Modifier.size(8.dp))
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(ArzuColors.Success)
                )
            }
        }
    }
}

@Composable
private fun ExpandedContent(
    state: IslandUiState,
    accentColor: Color,
    onCollapse: () -> Unit,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaSeek: (Long) -> Unit,
    onActionClick: (IslandActionItem) -> Unit,
    onSendReply: (String) -> Unit,
    onCancelReply: () -> Unit
) {
    when {
        state.activeKind == IslandEventKind.MEDIA && state.mediaInfo != null -> {
            ExpandedMediaCard(
                media = state.mediaInfo,
                accentColor = accentColor,
                onOpenApp = onOpenApp,
                onPlayPause = onMediaPlayPause,
                onNext = onMediaNext,
                onPrev = onMediaPrev,
                onSeek = onMediaSeek
            )
        }

        state.activeKind == IslandEventKind.CHARGING && state.chargingInfo != null -> {
            ExpandedChargingCard(state)
        }

        else -> {
            ExpandedNotificationCard(
                state = state,
                accentColor = accentColor,
                onCollapse = onCollapse,
                onDismiss = onDismiss,
                onOpenApp = onOpenApp,
                onActionClick = onActionClick,
                onSendReply = onSendReply,
                onCancelReply = onCancelReply
            )
        }
    }
}

@Composable
private fun ExpandedMediaCard(
    media: MediaInfo,
    accentColor: Color,
    onOpenApp: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeek: (Long) -> Unit
) {
    var barWidthPx by remember { mutableStateOf(1f) }
    val progress = if (media.durationMs > 0L) {
        (media.positionMs.toFloat() / media.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenApp() },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (media.albumArt != null) {
                Image(
                    bitmap = media.albumArt.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp)),
                    contentScale = ContentScale.Crop
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(accentColor.copy(alpha = 0.25f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text("♪", color = accentColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = media.title.ifBlank { "Memutar media" },
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = media.artist.ifBlank { "Arzu Media" },
                    color = Color(0xFFB4BDCB),
                    fontSize = 12.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            WaveformBars(color = accentColor, isAnimating = media.isPlaying)
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .onSizeChanged { if (it.width > 0) barWidthPx = it.width.toFloat() }
                    .pointerInput(media.durationMs) {
                        detectTapGestures { offset ->
                            if (media.durationMs > 0L) {
                                val ratio = (offset.x / barWidthPx).coerceIn(0f, 1f)
                                onSeek((ratio * media.durationMs).toLong())
                            }
                        }
                    },
                contentAlignment = Alignment.CenterStart
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.16f))
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.92f))
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(formatMs(media.positionMs), color = Color(0xFF9AA3B5), fontSize = 10.sp)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(26.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onPrev() },
                        contentAlignment = Alignment.Center
                    ) {
                        SkipIcon(isNext = false, color = Color.White, size = 18.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable { onPlayPause() },
                        contentAlignment = Alignment.Center
                    ) {
                        PlayPauseIcon(isPlaying = media.isPlaying, color = Color.White, size = 18.dp)
                    }
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .clickable { onNext() },
                        contentAlignment = Alignment.Center
                    ) {
                        SkipIcon(isNext = true, color = Color.White, size = 18.dp)
                    }
                }
                Text(formatMs(media.durationMs), color = Color(0xFF9AA3B5), fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun ExpandedChargingCard(state: IslandUiState) {
    val charge = state.chargingInfo ?: return
    val pct = charge.percentage.coerceIn(0, 100)
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(ArzuColors.Success.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    BoltIcon(color = ArzuColors.Success, size = 18.dp)
                }
                Column {
                    Text(
                        text = if (charge.isFastAc) "Fast Charging" else "Mengisi Daya",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Suhu ${charge.temperatureCelsius}°C",
                        color = Color(0xFF9AA3B5),
                        fontSize = 11.sp
                    )
                }
            }
            Text(
                text = "$pct%",
                color = ArzuColors.Success,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color.White.copy(alpha = 0.14f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(pct / 100f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(ArzuColors.Success)
            )
        }
    }
}

@Composable
private fun ExpandedNotificationCard(
    state: IslandUiState,
    accentColor: Color,
    onCollapse: () -> Unit,
    onDismiss: () -> Unit,
    onOpenApp: () -> Unit,
    onActionClick: (IslandActionItem) -> Unit,
    onSendReply: (String) -> Unit,
    onCancelReply: () -> Unit
) {
    var replyText by remember { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.isReplyMode) {
        if (state.isReplyMode) {
            try {
                focusRequester.requestFocus()
            } catch (_: Exception) { }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenApp() },
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.size(44.dp)) {
                val mainIcon = state.largeIcon ?: state.appIcon
                if (mainIcon != null) {
                    Image(
                        bitmap = mainIcon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(accentColor.copy(alpha = 0.22f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = state.activeTitle.take(1).uppercase(Locale.getDefault()).ifBlank { "A" },
                            color = accentColor,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                if (state.largeIcon != null && state.appIcon != null) {
                    Image(
                        bitmap = state.appIcon.asImageBitmap(),
                        contentDescription = null,
                        modifier = Modifier
                            .size(16.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .border(1.5.dp, Color.Black, CircleShape),
                        contentScale = ContentScale.Crop
                    )
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = state.activeTitle.ifBlank { "Arzu Notch" },
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.notifTimestamp.isNotBlank()) {
                        Text(
                            text = state.notifTimestamp,
                            color = Color(0xFF9AA3B5),
                            fontSize = 11.sp,
                            modifier = Modifier.padding(start = 6.dp)
                        )
                    }
                }
                if (state.activeSubtitle.isNotBlank()) {
                    Text(
                        text = state.activeSubtitle,
                        color = Color(0xFFD5DCE8),
                        fontSize = 12.sp,
                        lineHeight = 16.sp,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.12f))
                    .clickable { onCollapse() },
                contentAlignment = Alignment.Center
            ) {
                CloseIcon(color = Color.White, size = 10.dp)
            }
        }

        if (state.isReplyMode) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White.copy(alpha = 0.12f))
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (replyText.isEmpty()) {
                        Text("Balas pesan...", color = Color(0xFF9AA3B5), fontSize = 12.sp)
                    }
                    BasicTextField(
                        value = replyText,
                        onValueChange = { replyText = it },
                        singleLine = true,
                        textStyle = TextStyle(color = Color.White, fontSize = 12.sp),
                        cursorBrush = SolidColor(accentColor),
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = {
                            if (replyText.isNotBlank()) {
                                onSendReply(replyText)
                                replyText = ""
                            }
                        }),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester)
                    )
                }
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable { onCancelReply() },
                    contentAlignment = Alignment.Center
                ) {
                    CloseIcon(color = Color.White, size = 10.dp)
                }
                Box(
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(17.dp))
                        .background(accentColor)
                        .clickable {
                            if (replyText.isNotBlank()) {
                                onSendReply(replyText)
                                replyText = ""
                            }
                        }
                        .padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Kirim", color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.actions.isNotEmpty()) {
                    state.actions.take(3).forEachIndexed { idx, action ->
                        ActionPill(
                            label = action.label,
                            bgColor = if (idx == 0) accentColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f),
                            textColor = if (idx == 0) accentColor else Color.White,
                            modifier = Modifier.weight(1f),
                            onClick = { onActionClick(action) }
                        )
                    }
                } else {
                    ActionPill(
                        label = "Buka",
                        bgColor = accentColor.copy(alpha = 0.26f),
                        textColor = accentColor,
                        modifier = Modifier.weight(1f),
                        onClick = onOpenApp
                    )
                    ActionPill(
                        label = "Hapus",
                        bgColor = Color.White.copy(alpha = 0.10f),
                        textColor = Color.White,
                        modifier = Modifier.weight(1f),
                        onClick = onDismiss
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionPill(
    label: String,
    bgColor: Color,
    textColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(32.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .clickable { onClick() }
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = textColor,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun MiniBatteryIcon(percent: Int, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(18.dp)
                .height(9.dp)
                .clip(RoundedCornerShape(2.5.dp))
                .border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(2.5.dp))
                .padding(1.5.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth((percent / 100f).coerceIn(0.08f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(color)
            )
        }
        Spacer(modifier = Modifier.width(1.dp))
        Box(
            modifier = Modifier
                .width(1.5.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(1.dp))
                .background(color.copy(alpha = 0.7f))
        )
    }
}

@Composable
private fun WaveformBars(color: Color, isAnimating: Boolean) {
    val transition = rememberInfiniteTransition(label = "wave")
    val barFactors = if (isAnimating) {
        listOf(
            transition.animateFloat(0.30f, 1.00f, infiniteRepeatable(tween(420, easing = FastOutSlowInEasing), RepeatMode.Reverse), "b1").value,
            transition.animateFloat(0.85f, 0.25f, infiniteRepeatable(tween(340, easing = FastOutSlowInEasing), RepeatMode.Reverse), "b2").value,
            transition.animateFloat(0.45f, 0.95f, infiniteRepeatable(tween(510, easing = FastOutSlowInEasing), RepeatMode.Reverse), "b3").value,
            transition.animateFloat(0.95f, 0.35f, infiniteRepeatable(tween(380, easing = FastOutSlowInEasing), RepeatMode.Reverse), "b4").value,
            transition.animateFloat(0.28f, 0.78f, infiniteRepeatable(tween(460, easing = FastOutSlowInEasing), RepeatMode.Reverse), "b5").value
        )
    } else {
        listOf(0.28f, 0.42f, 0.30f, 0.45f, 0.26f)
    }

    Canvas(modifier = Modifier.width(20.dp).height(14.dp)) {
        val barWidth = size.width / 8.5f
        val gap = (size.width - (barWidth * 5f)) / 4f
        barFactors.forEachIndexed { idx, factor ->
            val h = (size.height * factor).coerceAtLeast(3f)
            val top = (size.height - h) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(idx * (barWidth + gap), top),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

@Composable
private fun PlayPauseIcon(isPlaying: Boolean, color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        if (isPlaying) {
            val barW = this.size.width * 0.22f
            val h = this.size.height * 0.68f
            val top = (this.size.height - h) / 2f
            drawRoundRect(color, Offset(this.size.width * 0.20f, top), Size(barW, h), CornerRadius(3f, 3f))
            drawRoundRect(color, Offset(this.size.width * 0.58f, top), Size(barW, h), CornerRadius(3f, 3f))
        } else {
            val path = Path().apply {
                moveTo(this@Canvas.size.width * 0.26f, this@Canvas.size.height * 0.16f)
                lineTo(this@Canvas.size.width * 0.84f, this@Canvas.size.height * 0.50f)
                lineTo(this@Canvas.size.width * 0.26f, this@Canvas.size.height * 0.84f)
                close()
            }
            drawPath(path, color)
        }
    }
}

@Composable
private fun SkipIcon(isNext: Boolean, color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            if (isNext) {
                moveTo(w * 0.18f, h * 0.20f)
                lineTo(w * 0.68f, h * 0.50f)
                lineTo(w * 0.18f, h * 0.80f)
                close()
            } else {
                moveTo(w * 0.82f, h * 0.20f)
                lineTo(w * 0.32f, h * 0.50f)
                lineTo(w * 0.82f, h * 0.80f)
                close()
            }
        }
        drawPath(path, color)
        val barX = if (isNext) w * 0.72f else w * 0.16f
        drawRoundRect(color, Offset(barX, h * 0.22f), Size(w * 0.12f, h * 0.56f), CornerRadius(2f, 2f))
    }
}

@Composable
private fun CloseIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        drawLine(color, Offset(0f, 0f), Offset(this.size.width, this.size.height), strokeWidth = 3f, cap = StrokeCap.Round)
        drawLine(color, Offset(this.size.width, 0f), Offset(0f, this.size.height), strokeWidth = 3f, cap = StrokeCap.Round)
    }
}

@Composable
private fun BoltIcon(color: Color, size: Dp) {
    Canvas(modifier = Modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val path = Path().apply {
            moveTo(w * 0.58f, h * 0.05f)
            lineTo(w * 0.18f, h * 0.56f)
            lineTo(w * 0.50f, h * 0.56f)
            lineTo(w * 0.42f, h * 0.95f)
            lineTo(w * 0.82f, h * 0.44f)
            lineTo(w * 0.50f, h * 0.44f)
            close()
        }
        drawPath(path, color)
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", min, sec)
}
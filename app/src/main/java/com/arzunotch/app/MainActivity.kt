package com.arzunotch.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arzunotch.app.core.hardware.HapticEngineHelper
import com.arzunotch.app.core.hyperos.HyperOsPermissionHelper
import com.arzunotch.app.core.storage.IslandPrefs
import com.arzunotch.app.core.theme.ArzuColors
import com.arzunotch.app.core.theme.ArzuNotchTheme
import com.arzunotch.app.features.calibrate.CalibrateScreen
import com.arzunotch.app.features.home.HomeScreen
import com.arzunotch.app.features.island.IslandController
import com.arzunotch.app.features.modules.ModulesScreen
import com.arzunotch.app.features.modules.ModulesUiState
import com.arzunotch.app.features.permissions.PermissionsScreen
import com.arzunotch.app.features.style.StyleScreen
import com.arzunotch.app.service.keepalive.IslandKeepAliveService
import com.arzunotch.app.service.notification.IslandNotificationListener

private enum class AppTab(val label: String) {
    HOME("Beranda"),
    MODULES("Modul"),
    STYLE("Tampilan"),
    PERMISSIONS("Izin")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        IslandController.viewModel.ensureLoaded(this)
        IslandKeepAliveService.start(this)
        if (HyperOsPermissionHelper.isNotificationListenerEnabled(this)) {
            IslandNotificationListener.requestRebind(this)
        }

        val hapticHelper = HapticEngineHelper(this)
        val initialModules = ModulesUiState().let { base ->
            base.copy(
                items = base.items.map { item ->
                    item.copy(isEnabled = IslandPrefs.isModuleEnabled(item.id, item.isEnabled))
                }
            )
        }

        setContent {
            ArzuNotchTheme {
                var activeTab by remember { mutableStateOf(AppTab.HOME) }
                var showCalibrate by remember { mutableStateOf(false) }
                var modulesState by remember { mutableStateOf(initialModules) }
                val islandState by IslandController.viewModel.state.collectAsState()

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ArzuColors.Background)
                        .statusBarsPadding()
                        .navigationBarsPadding()
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        if (showCalibrate) {
                            CalibrateScreen(
                                islandState = islandState,
                                onSelectPreset = { preset ->
                                    IslandController.viewModel.applyPreset(preset)
                                    if (islandState.isHapticEnabled) hapticHelper.tick()
                                },
                                onTestHaptic = { hapticHelper.tick() },
                                onBack = { showCalibrate = false }
                            )
                        } else {
                            when (activeTab) {
                                AppTab.HOME -> HomeScreen(
                                    state = islandState,
                                    onToggleEnabled = { enabled ->
                                        IslandController.viewModel.setEnabled(enabled)
                                        if (islandState.isHapticEnabled) hapticHelper.tick()
                                    },
                                    onPreviewTap = {
                                        IslandController.viewModel.cyclePreviewMode()
                                        if (islandState.isHapticEnabled) hapticHelper.tick()
                                    },
                                    onSelectProfile = { profile ->
                                        IslandController.viewModel.setProfile(profile)
                                        if (islandState.isHapticEnabled) hapticHelper.tick()
                                    }
                                )

                                AppTab.MODULES -> ModulesScreen(
                                    state = modulesState,
                                    onToggleModule = { id ->
                                        val updated = modulesState.toggle(id)
                                        val enabled = updated.items.firstOrNull { it.id == id }?.isEnabled ?: true
                                        IslandPrefs.setModuleEnabled(id, enabled)
                                        modulesState = updated
                                        if (islandState.isHapticEnabled) hapticHelper.tick()
                                    }
                                )

                                AppTab.STYLE -> StyleScreen(
                                    state = islandState,
                                    onOpenCalibrate = { showCalibrate = true },
                                    onApplyPreset = { IslandController.viewModel.applyPreset(it) },
                                    onUpdateOffsetX = { IslandController.viewModel.updateOffsetX(it) },
                                    onUpdateOffsetY = { IslandController.viewModel.updateOffsetY(it) },
                                    onUpdateWidth = { IslandController.viewModel.updateWidth(it) },
                                    onUpdateHeight = { IslandController.viewModel.updateHeight(it) },
                                    onUpdateRadius = { IslandController.viewModel.updateCornerRadius(it) },
                                    onUpdateDuration = { IslandController.viewModel.updateAnimDuration(it) },
                                    onSelectBgColor = { IslandController.viewModel.updateBgColor(it) },
                                    onToggleHaptic = { IslandController.viewModel.setHapticEnabled(it) },
                                    onToggleLandscape = { IslandController.viewModel.setHideInLandscape(it) },
                                    onToggleReplaceStatusBar = { IslandController.viewModel.setReplaceStatusBar(it) },
                                    onReset = { IslandController.viewModel.resetStyle() }
                                )

                                AppTab.PERMISSIONS -> PermissionsScreen()
                            }
                        }
                    }

                    if (!showCalibrate) {
                        BottomPillNav(
                            activeTab = activeTab,
                            onSelectTab = { tab ->
                                activeTab = tab
                                if (islandState.isHapticEnabled) hapticHelper.tick()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BottomPillNav(
    activeTab: AppTab,
    onSelectTab: (AppTab) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AppTab.entries.forEach { tab ->
            val isActive = tab == activeTab
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (isActive) ArzuColors.Primary else ArzuColors.Surface)
                    .border(
                        width = if (isActive) 0.dp else 1.dp,
                        color = ArzuColors.Border,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable { onSelectTab(tab) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = tab.label,
                    color = ArzuColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
            }
        }
    }
}
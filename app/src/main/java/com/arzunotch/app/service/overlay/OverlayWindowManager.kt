package com.arzunotch.app.service.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.arzunotch.app.core.hardware.HapticEngineHelper
import com.arzunotch.app.core.model.IslandMode
import com.arzunotch.app.features.island.IslandOverlayView
import com.arzunotch.app.features.island.IslandViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class OverlayWindowManager(
    private val context: Context,
    private val viewModel: IslandViewModel
) : LifecycleOwner, SavedStateRegistryOwner {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val hapticHelper = HapticEngineHelper(context)
    private val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var composeView: ComposeView? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var observerJob: Job? = null

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (composeView != null) return

        try {
            savedStateRegistryController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

            val density = context.resources.displayMetrics.density
            val initial = viewModel.state.value

            val layoutType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            } else {
                @Suppress("DEPRECATION")
                WindowManager.LayoutParams.TYPE_PHONE
            }

            val params = WindowManager.LayoutParams(
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.WRAP_CONTENT,
                layoutType,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                x = (initial.offsetXDp * density).roundToInt()
                y = (initial.offsetYDp * density).roundToInt().coerceAtLeast(0)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            windowParams = params

            val view = ComposeView(context).apply {
                setViewTreeLifecycleOwner(this@OverlayWindowManager)
                setViewTreeSavedStateRegistryOwner(this@OverlayWindowManager)
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_OUTSIDE &&
                        viewModel.state.value.mode == IslandMode.EXPANDED
                    ) {
                        viewModel.collapse()
                    }
                    false
                }
                setContent {
                    val state by viewModel.state.collectAsState()
                    IslandOverlayView(
                        state = state,
                        onTap = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.onIslandTapped()
                        },
                        onCollapse = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.collapse()
                        },
                        onDismiss = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.dismiss()
                        },
                        onOpenApp = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.openSourceApp(context)
                        },
                        onSwipeUp = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.collapse()
                        },
                        onMediaPlayPause = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.onMediaPlayPause()
                        },
                        onMediaNext = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.onMediaNext()
                        },
                        onMediaPrev = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.onMediaPrev()
                        },
                        onMediaSeek = { pos -> viewModel.onMediaSeek(pos) },
                        onActionClick = { action ->
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.triggerAction(context, action)
                        },
                        onSendReply = { text ->
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.sendReply(context, text)
                        },
                        onCancelReply = { viewModel.cancelReplyMode() }
                    )
                }
            }

            composeView = view
            windowManager.addView(view, params)

            observerJob?.cancel()
            observerJob = uiScope.launch {
                viewModel.state.collectLatest { st ->
                    val currentView = composeView ?: return@collectLatest
                    val lp = windowParams ?: return@collectLatest
                    val newX = (st.offsetXDp * density).roundToInt()
                    val newY = (st.offsetYDp * density).roundToInt().coerceAtLeast(0)
                    val newFlags = if (st.isReplyMode && st.mode == IslandMode.EXPANDED) {
                        lp.flags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                    } else {
                        lp.flags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                    }
                    if (lp.x != newX || lp.y != newY || lp.flags != newFlags) {
                        lp.x = newX
                        lp.y = newY
                        lp.flags = newFlags
                        try {
                            windowManager.updateViewLayout(currentView, lp)
                        } catch (_: Exception) { }
                    }
                }
            }
        } catch (_: Exception) {
            composeView = null
        }
    }

    fun hide() {
        observerJob?.cancel()
        observerJob = null
        composeView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) { }
            composeView = null
        }
        windowParams = null
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }
}package com.arzunotch.app.service.overlay

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.arzunotch.app.core.hardware.HapticEngineHelper
import com.arzunotch.app.core.model.IslandMode
import com.arzunotch.app.features.island.IslandOverlayView
import com.arzunotch.app.features.island.IslandViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class OverlayWindowManager(
    private val context: Context,
    private val viewModel: IslandViewModel,
    private val onOpenNotifications: () -> Unit = {},
    private val onOpenQuickSettings: () -> Unit = {}
) : LifecycleOwner, SavedStateRegistryOwner {

    private val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
    private val hapticHelper = HapticEngineHelper(context)
    private val uiScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var composeView: ComposeView? = null
    private var windowParams: WindowManager.LayoutParams? = null
    private var observerJob: Job? = null

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry
        get() = savedStateRegistryController.savedStateRegistry

    @SuppressLint("ClickableViewAccessibility")
    fun show() {
        if (composeView != null) return

        try {
            savedStateRegistryController.performRestore(null)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

            val density = context.resources.displayMetrics.density
            val initial = viewModel.state.value
            val baseFlags = WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH

            val params = WindowManager.LayoutParams(
                if (initial.replaceStatusBar) {
                    WindowManager.LayoutParams.MATCH_PARENT
                } else {
                    WindowManager.LayoutParams.WRAP_CONTENT
                },
                WindowManager.LayoutParams.WRAP_CONTENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                baseFlags,
                PixelFormat.TRANSLUCENT
            ).apply {
                gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
                softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_NOTHING
                x = if (initial.replaceStatusBar) 0 else (initial.offsetXDp * density).roundToInt()
                y = if (initial.replaceStatusBar) 0 else (initial.offsetYDp * density).roundToInt().coerceAtLeast(0)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    layoutInDisplayCutoutMode =
                        WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
                }
            }
            windowParams = params

            val view = ComposeView(context).apply {
                setViewTreeLifecycleOwner(this@OverlayWindowManager)
                setViewTreeSavedStateRegistryOwner(this@OverlayWindowManager)
                setOnTouchListener { _, event ->
                    if (event.action == MotionEvent.ACTION_OUTSIDE &&
                        viewModel.state.value.mode == IslandMode.EXPANDED
                    ) {
                        viewModel.collapse()
                    }
                    false
                }
                setContent {
                    val state by viewModel.state.collectAsState()
                    IslandOverlayView(
                        state = state,
                        showStatusBarStrip = state.replaceStatusBar,
                        onOpenNotifications = onOpenNotifications,
                        onOpenQuickSettings = onOpenQuickSettings,
                        onTap = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.onIslandTapped()
                        },
                        onCollapse = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.collapse()
                        },
                        onDismiss = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.dismiss()
                        },
                        onOpenApp = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.openSourceApp(context)
                        },
                        onSwipeUp = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.collapse()
                        },
                        onMediaPlayPause = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.onMediaPlayPause()
                        },
                        onMediaNext = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.onMediaNext()
                        },
                        onMediaPrev = {
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.onMediaPrev()
                        },
                        onMediaSeek = { pos -> viewModel.onMediaSeek(pos) },
                        onActionClick = { action ->
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.triggerAction(context, action)
                        },
                        onSendReply = { text ->
                            if (state.isHapticEnabled) hapticHelper.tick()
                            viewModel.sendReply(context, text)
                        },
                        onCancelReply = { viewModel.cancelReplyMode() }
                    )
                }
            }

            composeView = view
            windowManager.addView(view, params)

            observerJob?.cancel()
            observerJob = uiScope.launch {
                viewModel.state.collectLatest { st ->
                    val currentView = composeView ?: return@collectLatest
                    val lp = windowParams ?: return@collectLatest
                    val newWidth = if (st.replaceStatusBar) {
                        WindowManager.LayoutParams.MATCH_PARENT
                    } else {
                        WindowManager.LayoutParams.WRAP_CONTENT
                    }
                    val newX = if (st.replaceStatusBar) 0 else (st.offsetXDp * density).roundToInt()
                    val newY = if (st.replaceStatusBar) 0 else (st.offsetYDp * density).roundToInt().coerceAtLeast(0)
                    val newFlags = if (st.isReplyMode && st.mode == IslandMode.EXPANDED) {
                        baseFlags and WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE.inv()
                    } else {
                        baseFlags
                    }
                    if (lp.width != newWidth || lp.x != newX || lp.y != newY || lp.flags != newFlags) {
                        lp.width = newWidth
                        lp.x = newX
                        lp.y = newY
                        lp.flags = newFlags
                        try {
                            windowManager.updateViewLayout(currentView, lp)
                        } catch (_: Exception) { }
                    }
                }
            }
        } catch (_: Exception) {
            composeView = null
        }
    }

    fun hide() {
        observerJob?.cancel()
        observerJob = null
        composeView?.let {
            try {
                windowManager.removeView(it)
            } catch (_: Exception) { }
            composeView = null
        }
        windowParams = null
        if (lifecycleRegistry.currentState != Lifecycle.State.DESTROYED) {
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
            lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        }
    }
}
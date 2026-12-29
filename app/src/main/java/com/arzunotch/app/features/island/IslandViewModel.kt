package com.arzunotch.app.features.island

import com.arzunotch.app.core.model.IslandMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

class IslandViewModel {
    private val _state = MutableStateFlow(IslandUiState())
    val state: StateFlow<IslandUiState> = _state.asStateFlow()

    fun setMode(mode: IslandMode) {
        _state.update { it.copy(mode = mode) }
    }

    fun updateOffsets(xDp: Float, yDp: Float) {
        _state.update { it.copy(offsetXDp = xDp, offsetYDp = yDp) }
    }

    fun showNotification(title: String, subtitle: String) {
        _state.update {
            it.copy(
                mode = IslandMode.COMPACT,
                activeTitle = title,
                activeSubtitle = subtitle
            )
        }
    }

    fun clearToIdle() {
        _state.update {
            it.copy(
                mode = IslandMode.IDLE,
                activeTitle = "",
                activeSubtitle = ""
            )
        }
    }
}
